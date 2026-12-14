package au.magg.tabbench;

import au.magg.tabbench.mixin.PlayerInfoAccessor;
import au.magg.tabbench.mixin.OverlayAccessor;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Benchmark {
    private static final Logger LOG = LoggerFactory.getLogger("TabListBenchmark");
    private static final boolean PING = Boolean.getBoolean("tabbench.pingChanges");
    private static final boolean ANIMATE = Boolean.parseBoolean(System.getProperty("tabbench.animate","true"));
    private static final String MODE = System.getProperty("tabbench.label",FabricLoader.getInstance().isModLoaded("tabbuso") ? "tabbuso" : FabricLoader.getInstance().isModLoaded("tabby") ? "tabby" : "vanilla");
    private static final ArrayList<PlayerInfo> PLAYERS = new ArrayList<>(1200);
    private static ClientPacketListener connection;
    private static boolean scoped, complete, held, baselineReported;
    private static Thread scopeThread;
    private static List<PlayerInfo> currentRoster;
    private static long start, last, baselineStart, previousElapsed, lastPing = -1, decoration = -1;
    private static int phase = -1, target, supplied, collected = -1, collectedMax = -1;
    private static FrameStats all = new FrameStats(), stable = new FrameStats(), baseline = new FrameStats();
    private static Component oldHeader, oldFooter, header, footer;
    private static PlayerTabOverlay overlay;
    private Benchmark() {}
    public static void begin(Minecraft mc) {
        end();
        long now = System.nanoTime();
        var network = mc.getConnection();
        if (Regression.ENABLED) { beginRegression(mc, now, network); return; }
        if (!mc.isLocalServer() || mc.gui.screen() != null || network == null || mc.player == null || mc.level == null) {
            if (connection != null || held) reset();
            connection = null;
            return;
        }
        if (network != connection) { reset(); connection = network; }
        if (!mc.options.keyPlayerList.isDown()) {
            if (held) { if (!complete) LOG.info("[TabBench] interrupted; hold Tab continuously for 90 seconds to complete"); resetRun(); }
            held = false;
            if (baselineStart == 0) { baselineStart = now; last = now; }
            if (!baselineReported) {
                baseline.add(now - last);
                if (now - baselineStart >= Population.PHASE_NANOS) { LOG.info("[TabBench] mode={} baseline_tab_closed {}", MODE,baseline.report()); baselineReported=true; }
            }
            last = now;
            return;
        }
        if (!held) {
            held = true;
            start = now;
            last = now;
            phase = -1;
            previousElapsed = 0;
            LOG.info("[TabBench] mode={} started; 90-second run animate={} ping_changes={} framebuffer={}x{} gui_scale={}",MODE,ANIMATE,PING,mc.getWindow().getWidth(),mc.getWindow().getHeight(),mc.getWindow().getGuiScale());
        }
        if (complete) return;
        long elapsed = now - start;
        int next = Population.phase(elapsed);
        if (phase >= 0) {
            all.add(now-last);
            if (previousElapsed % Population.PHASE_NANOS >= 2_000_000_000L) stable.add(now-last);
        }
        if (next != phase) {
            if (phase >= 0) report();
            if (next >= Population.PHASES) { complete=true; LOG.info("[TabBench] mode={} COMPLETE", MODE); return; }
            phase=next; all=new FrameStats(); stable=new FrameStats(); supplied=0; collectedMax=-1; collected=-1;
            LOG.info("[TabBench] mode={} phase={} target={}",MODE,phase,Population.count(elapsed));
        }
        last=now; previousElapsed=elapsed;
        target=Population.count(elapsed);
        long textFrame=ANIMATE ? elapsed / 200_000_000L : 0;
        if (decoration != textFrame || header == null) {
            decoration=textFrame;
            String suffix=String.format(Locale.ROOT,"%04d",textFrame%10000);
            header=Component.literal("Header "+suffix); footer=Component.literal("Footer "+suffix);
        }
        overlay=mc.gui.hud.getTabList();
        var accessor=(OverlayAccessor)(Object)overlay;
        oldHeader=accessor.tabbench$header(); oldFooter=accessor.tabbench$footer();
        overlay.setHeader(header); overlay.setFooter(footer);
        scopeThread=Thread.currentThread();
        scoped=true;
    }
    private static void beginRegression(Minecraft mc, long now, ClientPacketListener network) {
        if (network != connection) { Regression.interrupt(); reset(); connection=network; }
        var c=Regression.begin(mc,now);
        if (c==null) { currentRoster=null; PLAYERS.clear(); return; }
        target=c.population(); previousElapsed=now;
        overlay=mc.gui.hud.getTabList();
        var accessor=(OverlayAccessor)(Object)overlay;
        oldHeader=accessor.tabbench$header(); oldFooter=accessor.tabbench$footer();
        overlay.setHeader(Regression.header()); overlay.setFooter(Regression.footer());
        scopeThread=Thread.currentThread(); scoped=true;
    }
    public static void finish(Minecraft mc) {
        try { if (Regression.ENABLED) Regression.observe(mc); }
        finally { end(); }
    }
    public static void end() {
        if (Regression.ENABLED) Regression.endFrame();
        scoped=false;
        scopeThread=null;
        if (overlay != null) { overlay.setHeader(oldHeader); overlay.setFooter(oldFooter); overlay=null; oldHeader=null; oldFooter=null; }
    }
    public static Collection<PlayerInfo> roster(ClientPacketListener network, Collection<PlayerInfo> original) {
        if (!scoped || Thread.currentThread()!=scopeThread || network != connection || original.isEmpty()) return original;
        if (PLAYERS.isEmpty()) {
            var skin = original.iterator().next().getSkin();
            for (int i=0;i<1200;i++) {
                var info=new PlayerInfo(new GameProfile(new UUID(0x54414242454e4348L,i+1),String.format(Locale.ROOT,"Bench%04d",i)),false);
                var acc=(PlayerInfoAccessor)(Object)info;
                acc.tabbench$skin(() -> skin); acc.tabbench$mode(GameType.SURVIVAL); acc.tabbench$latency(25+i%5*150);
                info.setTabListDisplayName(Component.literal(Population.name(i)));
                info.setShowHat(true);
                PLAYERS.add(info);
            }
        }
        if (PING) {
            long tick=previousElapsed / 1_000_000_000L;
            if (lastPing != tick) {
                lastPing=tick;
                var acc=(PlayerInfoAccessor)(Object)PLAYERS.getFirst();
                acc.tabbench$latency(tick%2==0 ? 25 : 700);
            }
        }
        supplied=Math.max(supplied,target);
        if (currentRoster == null || currentRoster.size() != target) currentRoster=List.copyOf(PLAYERS.subList(0,target));
        return currentRoster;
    }
    public static void collected(int count) { if (scoped) { collected=count; collectedMax=Math.max(collectedMax,count); } }
    private static void report() {
        LOG.info("[TabBench] mode={} phase={} supplied_max={} vanilla_collector_last={} vanilla_collector_max={} all: {} steady_after_2s: {}",MODE,phase,supplied,collected,collectedMax,all.report(),stable.report());
        if (supplied==0) LOG.warn("[TabBench] renderer did not read the synthetic roster during this phase; comparison invalid");
    }
    private static void resetRun() {
        end(); complete=false; phase=-1; start=last=previousElapsed=0; lastPing=decoration=-1; header=footer=null; currentRoster=null; PLAYERS.clear();
        baselineStart=0; baselineReported=false; baseline=new FrameStats();
    }
    private static void reset() { resetRun(); held=false; }
}
