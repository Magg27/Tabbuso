import argparse, datetime, hashlib, json, os, re, shutil, signal, subprocess, sys, tempfile, time, zipfile
from pathlib import Path

p=argparse.ArgumentParser()
p.add_argument('--versions',nargs='+')
p.add_argument('--jobs',default='auto')
p.add_argument('--timeout',type=int,default=300)
p.add_argument('--dwell',type=int,default=4)
p.add_argument('--output',type=Path)
a=p.parse_args()
cpu_limit=len(os.sched_getaffinity(0)) if hasattr(os,'sched_getaffinity') else (os.cpu_count() or 1)
if a.jobs=='auto': a.jobs=min(49,cpu_limit)
else: a.jobs=int(a.jobs)
if not 1<=a.jobs<=49 or not 30<=a.timeout<=1800 or not 1<=a.dwell<=30: p.error('Invalid jobs, timeout or dwell')
reserve_mib=int(os.environ.get('TABBUSO_TEST_RESERVE_MIB','5120'))
client_mib=int(os.environ.get('TABBUSO_TEST_CLIENT_MIB','3072'))
if reserve_mib<2048 or client_mib<2048: p.error('Memory budgets must be at least 2048 MiB')
root=Path(os.environ.get('TABBUSO_PRISM_ROOT',Path.home()/'.local/share/PrismLauncher')).resolve()
registry=json.loads((root/'tabbuso-test-matrix.json').read_text())
rows=registry['instances']
assert registry['format']==1 and len(rows)==49 and len({r['id'] for r in rows})==49
if a.versions:
    wanted=set(a.versions)
    assert wanted<=set(r['version'] for r in rows), 'Unknown requested version'
    rows=[r for r in rows if r['version'] in wanted]
launcher=shutil.which('prismlauncher'); wmctrl=shutil.which('wmctrl')
assert launcher and wmctrl and os.environ.get('DISPLAY') and os.environ.get('XDG_SESSION_TYPE')!='wayland', 'Prism, wmctrl and X11 required'
subprocess.run([wmctrl,'-m'],check=True,stdout=subprocess.DEVNULL)


def redact(text):
    text=text.replace(str(Path.home()),'~')
    text=re.sub(r'(?i)(--(?:accessToken|clientToken|refreshToken|xuid|userProperties)(?:\s+|=))[^\s,]+',r'\1[REDACTED]',text)
    text=re.sub(r'(?i)(["\']?(?:accessToken|refreshToken|clientToken|authorization)["\']?\s*[:=]\s*["\']?)[^\s,"\'}]+',r'\1[REDACTED]',text)
    return re.sub(r'(?i)Bearer\s+[\w.\-]+','Bearer [REDACTED]',text)


def java_processes(games):
    result={g:{} for g in games}
    for proc in Path('/proc').iterdir():
        if not proc.name.isdigit(): continue
        try:
            if proc.stat().st_uid!=os.getuid() or (proc/'exe').resolve(strict=True).name not in ('java','javaw'): continue
            cwd=(proc/'cwd').resolve(strict=True)
            for g in games:
                if cwd==g or g in cwd.parents:
                    stat=(proc/'stat').read_text().rsplit(')',1)[1].split()
                    if stat[0]!='Z': result[g][int(proc.name)]=stat[19]
                    break
        except (OSError,ValueError,IndexError): pass
    return result


def windows():
    for attempt in range(5):
        try:
            proc=subprocess.run([wmctrl,'-lp'],stdout=subprocess.PIPE,stderr=subprocess.PIPE,text=True,errors='replace',timeout=5)
        except subprocess.TimeoutExpired:
            time.sleep(0.15)
            continue
        if proc.returncode:
            if 'BadWindow' not in proc.stderr:
                raise RuntimeError(f'wmctrl -lp failed ({proc.returncode}): {proc.stderr.strip()}')
            time.sleep(0.15)
            continue
        result={}
        for line in proc.stdout.splitlines():
            fields=line.split(None,4)
            if len(fields)>=4 and fields[2].isdigit(): result.setdefault(int(fields[2]),[]).append(fields[0])
        return result
    return None


class BackgroundWindows:
    def __init__(self):
        self.foreground = self.focus()
        self.enabled = os.environ.get("TABBUSO_TEST_BACKGROUND","0") == "1"
        self.lowered = set()

    @staticmethod
    def command(args):
        try:
            result = subprocess.run(args, stdout=subprocess.PIPE, stderr=subprocess.DEVNULL, text=True, errors="replace", timeout=1.0)
            return result.stdout if result.returncode == 0 else None
        except (OSError, subprocess.TimeoutExpired):
            return None

    @classmethod
    def focus(cls):
        output = cls.command(["xprop", "-root", "_NET_ACTIVE_WINDOW"])
        match = re.search(r"0x[0-9a-fA-F]+", output or "")
        return int(match.group(),16) if match and int(match.group(),16) else None

    def update(self, current, wins):
        if not self.enabled: return
        test = {int(w,16):(pid,stamp) for processes in current.values() for pid,stamp in processes.items() for w in wins.get(pid,[])}
        live = {(w,pid,stamp) for w,(pid,stamp) in test.items()}
        self.lowered.intersection_update(live)
        focused = self.focus()
        if focused and focused not in test:
            self.foreground = focused
        new = live-self.lowered
        for w,pid,stamp in new:
            if self.command([wmctrl,"-ir",hex(w),"-b","add,below"]) is not None:
                self.lowered.add((w,pid,stamp))
        if new and self.foreground and self.foreground not in test and self.focus() in {w for w,pid,stamp in new}:
            self.command([wmctrl,"-ia",hex(self.foreground)])


def close_windows(t, wins):
    current=java_processes({t['game']})[t['game']]
    for pid,stamp in current.items():
        if t['observed'].get(pid)!=stamp: continue
        for win in wins.get(pid,[]):
            try:
                subprocess.run([wmctrl,'-ic',win],check=False,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL,timeout=5)
            except subprocess.TimeoutExpired: pass


def identity(path):
    try:
        st=path.stat(); return (st.st_ino,st.st_mtime_ns,st.st_size)
    except FileNotFoundError: return None


def fresh_log(t):
    path=t['game']/'logs/latest.log'
    current=identity(path)
    if current is None or current==t['previous_log']: return ''
    try: return path.read_text(errors='replace')
    except OSError: return ''


def jar_info(game):
    found=[]
    for jar in (game/'mods').glob('*.jar'):
        try:
            with zipfile.ZipFile(jar) as z: m=json.loads(z.read('fabric.mod.json'))
            if m.get('id')=='tabbuso': found.append((jar,m['version'],hashlib.sha256(jar.read_bytes()).hexdigest()))
        except (OSError,ValueError,KeyError,zipfile.BadZipFile): pass
    assert len(found)==1 and found[0][1].startswith('1.3.0-test.'), f'Expected one experimental Tabbuso JAR: {game}'
    return found[0]


def atomic(path,data):
    fd,name=tempfile.mkstemp(prefix='.tabbuso-',dir=path.parent)
    try:
        with os.fdopen(fd,'wb') as f: f.write(data)
        os.replace(name,path)
    finally:
        Path(name).unlink(missing_ok=True)


def prepare_options(t,backup):
    path=t['game']/'options.txt'
    if path.is_symlink(): raise RuntimeError(f'Symlinked options file: {path}')
    before=path.read_bytes() if path.exists() else None
    settings={'maxFps':'30','fullscreen':'false','pauseOnLostFocus':'false','renderDistance':'4','simulationDistance':'5','enableVsync':'false','soundCategory_music':'0.0','inactivityFpsLimit':'"minimized"'}
    version=tuple(map(int,t['row']['version'].split('.')))
    if version>=(26,2): settings['preferredGraphicsBackend']=json.dumps(os.environ['TABBUSO_EXPECT_BACKEND'])
    if version>=(1,19,4): settings.update(onboardAccessibility='false',narrator='0')
    text=before.decode('utf-8') if before is not None else ''
    lines=[line for line in text.splitlines() if line.partition(':')[0] not in settings]
    lines.extend(f'{k}:{v}' for k,v in settings.items())
    after=('\n'.join(lines)+'\n').encode()
    if after!=before:
        sub=backup/t['row']['id']; sub.mkdir(parents=True,exist_ok=True)
        if before is not None: (sub/'options.txt').write_bytes(before)
        else: (sub/'options-was-absent').touch()
        atomic(path,after)


def available_mib():
    return int(re.search(r'^MemAvailable:\s+(\d+)',Path('/proc/meminfo').read_text(),re.M)[1])//1024


def process_rss_mib(pid):
    try:
        match=re.search(r'^VmRSS:\s+(\d+)',Path(f'/proc/{pid}/status').read_text(),re.M)
        return int(match[1])//1024 if match else 0
    except OSError:
        return 0


def launch_memory_required(active,current):
    reserved=sum(max(0,client_mib-sum(process_rss_mib(pid) for pid in current.get(t['game'],{}))) for t in active)
    return reserve_mib+client_mib+reserved


def actual_backend(log):
    values=re.findall(r'\[TabBench regression\] START .*? backend=(.*?) tabbuso=',log)
    return values[-1].strip() if values else None


def backend_matches(log):
    actual=actual_backend(log)
    if actual is None: return False
    expected=os.environ['TABBUSO_EXPECT_BACKEND']
    normalized=actual.lower().strip()
    if expected=='opengl':
        strict=any(re.search(r'Loading Minecraft '+re.escape(v)+r'(?:\s|$)',log) for v in os.environ.get('TABBUSO_STRICT_VERSIONS','').split(',' ) if v)
        return normalized=='opengl' and (not strict or bool(re.search(r'\[TabBench backend\] gl_version=.+? gl_renderer=.+',log)))
    return normalized in {'vulkan','vulkanmod'}


def classify(log,version,build):
    target=bool(re.search(r'Loading Minecraft '+re.escape(version)+r'(?:\s|$)',log))
    mod=bool(re.search(r'^\s*- tabbuso '+re.escape(build)+r'\s*$',log,re.M))
    strict=version in os.environ.get('TABBUSO_STRICT_VERSIONS','').split(',')
    init=f'[Tabbuso universal] minecraft={version} implementation=renderer-{version}' in log and (not strict or f'[Tabbuso backport] minecraft={version} implementation=renderer-{version}' in log)
    menu='[Tabbuso smoke] TITLE_INIT' in log
    return target and mod and init and menu and '[TabBench auto] TICK_HOOK enabled=true regression=true activation=marker' in log and (not strict or '[TabBench auto] COMMAND_READY tabbuso config' in log) and '[TabBench auto] WORLD_READY scoreboard=tabbench' in log and bool(re.search(r'\[TabBench regression\] COMPLETE passed=\d+ failed=\d+ total=\d+',log))


def crash_paths(t):
    paths=[]
    for d,pattern in ((t['game']/'crash-reports','*.txt'),(t['game'],'hs_err_pid*.log'),(t['folder'],'hs_err_pid*.log')):
        paths.extend(x for x in d.glob(pattern) if x.is_file() and x.stat().st_mtime>=t['wall'])
    return sorted(set(paths))


def main():
    plans=[]
    for row in rows:
        folder=Path(row['directory']).resolve(strict=True)
        marker=json.loads((folder/'.tabbuso-test.json').read_text())
        assert marker['id']==row['id']==folder.name and marker['version']==row['version']
        assert folder.parent==(root/'instances').resolve()
        games={x.resolve() for x in (folder/'minecraft',folder/'.minecraft') if x.is_dir()}
        assert len(games)==1
        game=games.pop(); assert game.parent==folder
        pack=json.loads((folder/'mmc-pack.json').read_text())
        assert any(c['uid']=='net.minecraft' and c['version']==row['version'] for c in pack['components'])
        plans.append(dict(row=row,folder=folder,game=game,jar=jar_info(game)))
    assert len({t['game'] for t in plans})==len(plans)
    manifest=json.loads(Path(os.environ['TABBUSO_NATIVE_MANIFEST']).read_text())
    assert all(manifest[t['row']['version']]==t['jar'][2] for t in plans), 'Candidate SHA mismatch'
    all_games={t['game'] for t in plans}
    assert not any(java_processes(all_games).values()),'Close all selected test games first'
    backup_root=root/'tabbuso-backups'; backup_root.mkdir(exist_ok=True)
    backup=Path(tempfile.mkdtemp(prefix='1.3.0-run-options-',dir=backup_root))
    for t in plans: prepare_options(t,backup)
    out=(a.output or Path('/tmp')/('tabbuso-1.3.0-auto-'+datetime.datetime.now().strftime('%Y%m%d-%H%M%S-%f')+'.txt')).expanduser().resolve()
    assert not out.exists(),f'Report exists: {out}'
    print('Combined report:',out,flush=True)
    print('Test options backups:',backup,flush=True)
    active=[]; queue=sorted(plans,key=lambda t:t['row']['version']!='1.18.2'); results={}; halted=False; interrupted=False; last_launch=-100.; wait_memory=None; initial=time.monotonic(); window_failure=None; background=BackgroundWindows()
    with out.open('x',encoding='utf-8') as report:
        def emit(text):
            report.write(redact(str(text))+'\n'); report.flush()
        def finish(t,status):
            v=t['row']['version']; log=fresh_log(t); crashes=crash_paths(t)
            if status=='MENU SMOKE PASS':
                if 'Stopping!' not in log or not classify(log,v,t['jar'][1]): status='REGRESSION / CLEAN SHUTDOWN NOT VERIFIED'
                elif not re.search(r'\[TabBench regression\] COMPLETE passed=48 failed=0 total=48 settings_override_removed=true',log): status='RENDER REGRESSION FAIL'
                elif 'Tabbuso renderer preparation failed' in log or 'disabled after offscreen cache failure' in log or 'disabled after immediate cache failure' in log: status='RENDER REGRESSION FAIL / FALLBACK'
                elif v in os.environ.get('TABBUSO_STRICT_VERSIONS','').split(',') and not re.search(r'\[Tabbuso texture\].*?\bhits=[1-9]\d*',log): status='RENDER REGRESSION FAIL / NO CACHE HITS'
                elif not backend_matches(log): status='BACKEND MISMATCH / expected '+os.environ['TABBUSO_EXPECT_BACKEND']+' actual '+str(actual_backend(log))
                else: status='RENDER REGRESSION PASS'
            if crashes or re.search(r'Minecraft has crashed!|Mixin apply for mod tabbuso failed|Fatal error',log): status+=' / CRASH EVIDENCE'
            results[v]=status
            emit('\n'+'='*80); emit(f'Minecraft {v} | Fabric {t["row"]["loader"]} | expected Java {t["row"]["java"]}')
            emit(f'JAR {t["jar"][0].name} | sha256={t["jar"][2]}')
            if log: emit('--- latest.log ---'); emit(log); emit('--- END ---')
            else: emit('No fresh game log. Inspect Prism console if launch failed; launcher output intentionally omitted.')
            for path in crashes: emit(f'--- {path.name} ---'); emit(path.read_text(errors='replace')); emit('--- END ---')
            emit(f'Status: {status} | elapsed={time.monotonic()-t["start"]:.1f}s')
            print(f'[{len(results)}/{len(plans)}] {v}: {status}',flush=True)
        emit('TABBUSO 1.3.0 AUTOMATED IN-WORLD REGRESSION REPORT | requested backend='+os.environ['TABBUSO_EXPECT_BACKEND'])
        emit(f'Started: {datetime.datetime.now().astimezone().isoformat()} | worker ceiling={a.jobs} | RAM reserve={reserve_mib} MiB | client budget={client_mib} MiB | test options backups={backup}')
        emit('Requires WORLD_READY, 48/48 regression cases and clean shutdown. Does not verify pixels or establish comparable performance.')
        try:
            while queue or active:
                now=time.monotonic(); current=java_processes(all_games); wins=windows()
                if wins is None:
                    if window_failure is None:
                        window_failure=time.monotonic(); emit('Transient X11 window-list race; retrying without changing test state.')
                    if time.monotonic()-window_failure>30: raise RuntimeError('X11 window enumeration unavailable for 30 seconds')
                    time.sleep(0.5); continue
                window_failure=None
                background.update(current,wins)
                for t in list(active):
                    cur=current[t['game']]; t['observed'].update(cur)
                    log=fresh_log(t); v=t['row']['version']
                    progress=[line for line in log.splitlines() if any(marker in line for marker in ('[Tabbuso smoke] TITLE_INIT','[TabBench auto]','[TabBench regression]')) and ' observed ' not in line]
                    seen=t.get('progress_seen',0)
                    if len(progress)<seen: seen=0
                    for line in progress[seen:]:
                        print(f'{v} | {line}',flush=True)
                        emit(f'LIVE {v} | {line}')
                    t['progress_seen']=len(progress)
                    if v=='1.18.2' and '[TabBench auto] STATE screen=net.minecraft.class_410' in log and 'WORLD_READY' not in log and not t.get('confirmation_notice'):
                        message='1.18.2 may need manual confirmation. Alt+Tab into Minecraft and press Proceed on the dedicated benchmark world.'
                        print(message,flush=True); emit(message); t['confirmation_notice']=True
                        try: subprocess.Popen(['notify-send','-a','Tabbuso','Minecraft 1.18.2',message],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
                        except OSError: pass
                    if now-t.get('heartbeat',-1000)>=10:
                        state=('regression running' if 'WORLD_READY' in log else 'world / scoreboard loading' if '[TabBench auto] ' in log else 'waiting for world automation' if 'TITLE_INIT' in log else 'starting Minecraft')
                        cases=sum(bool(re.search(r'\[TabBench regression\] (PASS|FAIL) name=',line)) for line in progress)
                        print(f'{v} | {state} | cases={cases}/48 | elapsed={now-t["start"]:.0f}s',flush=True)
                        t['heartbeat']=now
                    if t['closing'] is not None:
                        if not cur:
                            finish(t,t['status']); active.remove(t); continue
                        if now-t['closing']>=25:
                            finish(t,t['status']+' / GAME STILL RUNNING'); active.remove(t); halted=True; continue
                        if now-t['last_close']>=3:
                            close_windows(t,wins); t['last_close']=now
                        continue
                    if not cur and (t['observed'] or re.search(r'Minecraft has crashed!|Mixin apply for mod tabbuso failed|\bStopping!',log)):
                        finish(t,('EXIT DURING WORLD / REGRESSION' if 'TITLE_INIT' in log else 'EXIT BEFORE MENU') if t['ready'] is None else 'EXIT BEFORE REQUESTED SHUTDOWN'); active.remove(t); continue
                    if not cur and t['proc'].poll() not in (None,0):
                        finish(t,f'LAUNCHER EXIT {t["proc"].returncode}'); active.remove(t); halted=True; continue
                    ready=classify(log,v,t['jar'][1]) and bool(cur) and any(pid in wins for pid in cur)
                    if ready and t['ready'] is None: t['ready']=now
                    if not ready: t['ready']=None
                    passed=ready and now-t['ready']>=a.dwell
                    if 'TITLE_INIT' in log and 'menu_seen' not in t: t['menu_seen']=now
                    no_trigger='menu_seen' in t and now-t['menu_seen']>=45 and not any(x in log for x in ('[TabBench auto] CREATE_WORLD','[TabBench auto] OPEN_WORLD'))
                    timed=now-t['start']>=a.timeout or no_trigger
                    wrong_backend=actual_backend(log) is not None and not backend_matches(log)
                    if passed or timed or halted or wrong_backend:
                        t['status']='BACKEND MISMATCH / actual '+str(actual_backend(log)) if wrong_backend else 'MENU SMOKE PASS' if passed else ('WORLD AUTOMATION DID NOT TRIGGER' if no_trigger else 'TIMEOUT' if timed else 'STOPPED BY RUNNER')
                        if not cur:
                            finish(t,t['status']+' / CHECK PRISM'); active.remove(t); halted=True; continue
                        ids=[w for pid in cur for w in wins.get(pid,[])]
                        if not ids:
                            finish(t,t['status']+' / NO GAME WINDOW TO CLOSE'); active.remove(t); halted=True; continue
                        close_windows(t,wins)
                        t['closing']=now; t['last_close']=now
                if halted and not active: break
                if not halted and queue and len(active)<a.jobs and now-last_launch>=2.0:
                    pending=any(not current[t['game']] and not t['observed'] for t in active)
                    if not pending:
                        mem=available_mib()
                        needed=launch_memory_required(active,current)
                        if mem>=needed:
                            t=queue.pop(0); t.update(start=now,wall=time.time(),previous_log=identity(t['game']/'logs/latest.log'),observed={},ready=None,closing=None,status='TIMEOUT')
                            t['proc']=subprocess.Popen([launcher,'--dir',str(root),'--launch',t['row']['id']],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
                            active.append(t); last_launch=now; wait_memory=None
                            print(f'Launching {t["row"]["id"]} | active={len(active)}/{a.jobs} | available RAM={mem} MiB',flush=True)
                        elif not active:
                            if wait_memory is None: wait_memory=now; print(f'Waiting for memory: {mem} MiB available; need {needed} MiB',flush=True)
                            if now-wait_memory>30: halted=True; emit('Stopped: insufficient available memory for another launch.')
                time.sleep(0.2)
        except (KeyboardInterrupt,Exception) as exc:
            interrupted=True; emit(f'Runner interrupted: {type(exc).__name__}: {exc}')
            for t in active:
                emit(f'--- interrupted snapshot {t["row"]["version"]} ---')
                emit(fresh_log(t) or 'No fresh game log yet')
                emit('--- END SNAPSHOT ---')
        finally:
            if active:
                try:
                    deadline=time.monotonic()+25
                    while time.monotonic()<deadline:
                        if not any(java_processes({t['game'] for t in active}).values()): break
                        wins=windows()
                        if wins is not None:
                            for t in active: close_windows(t,wins)
                        time.sleep(1)
                except Exception as exc: emit(f'Cleanup error: {exc}')
                for t in active: finish(t,'INTERRUPTED / CHECK PRISM')
            emit('\n'+'='*80); emit('SUMMARY')
            for t in plans:
                v=t['row']['version']; emit(f'{v:10} {results.get(v,"NOT RUN")}')
            count=sum(v=='RENDER REGRESSION PASS' for v in results.values())
            emit(f'Passed rendering regression: {count}/{len(plans)} | wall time={time.monotonic()-initial:.1f}s')
            emit('Review for usernames or other private information before sharing. Settings and cache regression only; no pixel comparison.')
    print('Combined report:',out,flush=True)
    return int(interrupted or count!=len(plans))


if __name__=='__main__': sys.exit(main())
