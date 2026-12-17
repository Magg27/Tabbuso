import concurrent.futures
import json
import os
import re
import time
from pathlib import Path


def setting(name, default, minimum=1):
    value = int(os.environ.get(name, str(default)))
    if value < minimum:
        raise ValueError(f'{name} must be at least {minimum}')
    return value


def cpu_count():
    return len(os.sched_getaffinity(0))


def memory():
    values = dict(re.findall(r'^(MemTotal|MemAvailable):\s+(\d+)', Path('/proc/meminfo').read_text(), re.M))
    return int(values['MemTotal']) // 1024, int(values['MemAvailable']) // 1024


def cpu_ticks():
    affinity = os.sched_getaffinity(0)
    total = idle = 0
    for line in Path('/proc/stat').read_text().splitlines():
        fields = line.split()
        if not fields or not re.fullmatch(r'cpu\d+', fields[0]) or int(fields[0][3:]) not in affinity:
            continue
        ticks = list(map(int, fields[1:9]))
        total += sum(ticks)
        idle += ticks[3] + ticks[4]
    return total, idle


def cpu_busy(previous, current):
    delta = current[0] - previous[0]
    return 100 * (1 - (current[1] - previous[1]) / delta) if delta > 0 else 0.0


def can_admit(available, total, reserve, active_costs, cost, startup_cost, active_slots, slots, cpus, busy, busy_limit):
    return (available >= reserve + cost + startup_cost and sum(active_costs) + cost <= total - reserve and active_slots + slots <= cpus and (not active_costs or busy < busy_limit))


class Scheduler:
    def __init__(self, phase, mode, cap_name=None):
        self.phase = phase
        self.cpus = cpu_count()
        self.reserve = setting('TABBUSO_RAM_RESERVE_MIB', 5120)
        self.busy_limit = setting('TABBUSO_CPU_BUSY_LIMIT', 92)
        if self.busy_limit > 100:
            raise ValueError('TABBUSO_CPU_BUSY_LIMIT must be <= 100')
        self.stagger = setting('TABBUSO_LAUNCH_STAGGER_SEC', 3, 0)
        self.startup = setting('TABBUSO_STARTUP_RESERVE_SEC', 15)
        self.max_wait = setting('TABBUSO_RESOURCE_WAIT_SEC', 120)
        self.mode = mode
        self.total, avail = memory()
        self.cap = min(self.cpus, setting(cap_name, self.cpus)) if cap_name else self.cpus
        self.build_cost = setting('TABBUSO_BUILD_JOB_MIB', 5120)
        self.prism_cost = setting('TABBUSO_PRISM_CLIENT_MIB', 3600)
        self.neo_cost = setting('TABBUSO_NEO_CLIENT_MIB', 5000)
        self.test_slots = min(self.cpus, setting('TABBUSO_TEST_CPU_SLOTS', 3))
        self.neo_slots = min(self.cpus, self.test_slots + 1)
        if mode == 'build':
            self.cap = min(self.cap, max(1, self.cpus // 2), max(1, (self.total - self.reserve) // self.build_cost))
            initial = min(self.cap, max(1, (avail - self.reserve) // self.build_cost))
            self.workers = max(1, self.cpus // initial)
        else:
            self.workers = max(1, self.neo_slots - self.test_slots)
        self.log = os.environ.get('TABBUSO_SCHED_LOG')
        self.report('configuration', avail, 0.0, 0, 0, 0, workers=self.workers, cpu_threads=self.cpus, ceiling=self.cap, reserve_mib=self.reserve, build_mib=self.build_cost, prism_mib=self.prism_cost, neo_mib=self.neo_cost)

    def resources(self, job):
        if self.mode == 'build':
            return self.build_cost, self.workers
        if job[0] == 'NeoForge':
            return self.neo_cost, self.neo_slots
        return self.prism_cost, self.test_slots

    def report(self, event, avail, busy, active, queued, reserved, **extra):
        row = dict(time=time.time(), phase=self.phase, event=event, available_mib=avail, cpu_busy_pct=round(busy, 1), active=active, queued=queued, startup_reserved_mib=reserved, **extra)
        if self.log:
            with open(self.log, 'a') as f:
                f.write(json.dumps(row, default=str) + '\n')
        if event != 'sample':
            print('[scheduler]', self.phase, event, f'active={active} queued={queued} RAM={avail}MiB CPU={busy:.0f}%', extra, flush=True)

    def run(self, jobs, fn, stopped=lambda: False):
        queue = list(jobs)
        active = {}
        last_launch = float('-inf')
        blocked_since = None
        ticks = cpu_ticks()
        tick_time = time.monotonic()
        busy = 0.0
        last_report = float('-inf')
        with concurrent.futures.ThreadPoolExecutor(max_workers=self.cap) as pool:
            while queue or active:
                for f in list(active):
                    if f.done():
                        job, _, _, _ = active.pop(f)
                        yield job, f
                if stopped():
                    queue.clear()
                if not queue and not active:
                    break
                now = time.monotonic()
                if now - tick_time >= 1:
                    new = cpu_ticks()
                    busy = cpu_busy(ticks, new)
                    ticks, tick_time = new, now
                total, avail = memory()
                costs = [a[1] for a in active.values()]
                slots = sum(a[2] for a in active.values())
                reserved = sum(a[1] for a in active.values() if now - a[3] < self.startup)
                if now - last_report >= 5:
                    self.report('sample', avail, busy, len(active), len(queue), reserved)
                    last_report = now
                if queue and len(active) < self.cap and (not active or now - last_launch >= self.stagger):
                    for i, job in enumerate(queue):
                        cost, needed = self.resources(job)
                        if can_admit(avail, total, self.reserve, costs, cost, reserved, slots, needed, self.cpus, busy, self.busy_limit):
                            queue.pop(i)
                            active[pool.submit(fn, job)] = (job, cost, needed, now)
                            last_launch = now
                            blocked_since = None
                            self.report('launch', avail, busy, len(active), len(queue), reserved, job=job, job_mib=cost, cpu_slots=needed)
                            break
                if queue and not active:
                    blocked_since = now if blocked_since is None else blocked_since
                    if now - blocked_since >= self.max_wait:
                        self.report('resource_blocked', avail, busy, 0, len(queue), reserved)
                        for job in queue:
                            f = concurrent.futures.Future()
                            f.set_exception(RuntimeError('Insufficient available resources to start job'))
                            yield job, f
                        queue.clear()
                else:
                    blocked_since = None
                if queue or active:
                    time.sleep(.5)
