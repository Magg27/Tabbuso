package au.magg.tabbench;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Regression {
    public static final boolean ENABLED=Boolean.getBoolean("tabbench.regression");
    private static final Logger LOG=LoggerFactory.getLogger("TabListBenchmark");
    private static final List<RegressionCases.Case> CASES=RegressionCases.cases();
    private static final Map<Class<?>,Map<String,Field>> FIELDS=new HashMap<>();
    private static final LinkedHashSet<String> ERRORS=new LinkedHashSet<>();
    private static long started,caseStart,previousFrame,nextCheck;
    private static int index=-1,passed,failed,checks,cacheChecks;
    private static boolean finished,active,cacheEligible,reportedMissing;
    private static Object original,expected,override;
    private static Method parse,values;
    private static Class<?> cache;
    private static Thread thread;
    private static FrameStats all=new FrameStats(),steady=new FrameStats();
    private static final Component HEADER_A=Component.literal("Server header A"), HEADER_B=Component.literal("Server header B");
    private static final Component FOOTER_A=Component.literal("Server footer A"), FOOTER_B=Component.literal("Server footer B");
    private static Component header,footer;
    private Regression() {}

    public static RegressionCases.Case begin(Minecraft mc,long now) {
        active=false;
        if(!ENABLED) return null;
        if(!FabricLoader.getInstance().isModLoaded("tabbuso")) {
            if(!reportedMissing) { LOG.error("[TabBench regression] Tabbuso not installed; regression not started"); reportedMissing=true; }
            return null;
        }
        if(!mc.isLocalServer() || mc.gui.screen()!=null || mc.player==null || mc.level==null || mc.getConnection()==null || !mc.options.keyPlayerList.isDown()) {
            interrupt();
            return null;
        }
        if(finished) return null;
        if(started==0) {
            started=now; index=0; caseStart=now; previousFrame=0; passed=failed=0;
            LOG.info("[TabBench regression] START cases={} duration_per_case_s=2 settings=in_memory backend={} tabbuso={}",CASES.size(),com.mojang.blaze3d.systems.RenderSystem.getDevice().getDeviceInfo().backendName(),FabricLoader.getInstance().getModContainer("tabbuso").orElseThrow().getMetadata().getVersion().getFriendlyString());
            initCase();
        }
        if(previousFrame!=0) {
            all.add(now-previousFrame);
            if(previousFrame-caseStart>=RegressionCases.SETTLE) steady.add(now-previousFrame);
        }
        if(now-caseStart>=RegressionCases.DURATION) {
            report();
            index++;
            if(index>=CASES.size()) {
                finished=true; active=false; override=null; expected=null;
                LOG.info("[TabBench regression] COMPLETE passed={} failed={} total={} settings_override_removed=true pixels_verified=false",passed,failed,CASES.size());
                return null;
            }
            caseStart=now; previousFrame=0; initCase();
        }
        previousFrame=now;
        var c=CASES.get(index);
        boolean changed=c.serverChange() && now-caseStart>=500_000_000L;
        header=changed?HEADER_B:HEADER_A;
        footer=changed?FOOTER_B:FOOTER_A;
        active=true; thread=Thread.currentThread();
        return c;
    }
    private static void initCase() {
        ERRORS.clear(); checks=cacheChecks=0; cacheEligible=false; override=expected=null; nextCheck=0;
        all=new FrameStats(); steady=new FrameStats();
        var c=CASES.get(index);
        LOG.info("[TabBench regression] CASE {}/{} name={} population={} settings={}",index+1,CASES.size(),c.name(),c.population(),c.restore()?"original":c.values());
    }
    public static Component header(){return header;}
    public static Component footer(){return footer;}
    public static Object settings(Object actual) {
        if(!active || thread!=Thread.currentThread() || actual==null) return actual;
        try {
            if(original==null) {
                original=actual;
                parse=actual.getClass().getMethod("parse",Properties.class);
                values=Class.forName("au.magg.tabbuso.TabConfigFile",true,actual.getClass().getClassLoader()).getMethod("values",actual.getClass());
                cache=Class.forName("au.magg.tabbuso.TabTextureCache",false,actual.getClass().getClassLoader());
            }
            var c=CASES.get(index);
            if(c.restore()) { expected=original; return actual; }
            if(override==null) override=parse.invoke(null,c.properties());
            expected=override;
            return override;
        } catch(ReflectiveOperationException | RuntimeException | LinkageError e) {
            ERRORS.add("settings override: "+e); return actual;
        }
    }
    private static Object field(Class<?> type,Object instance,String name) throws ReflectiveOperationException {
        var map=FIELDS.computeIfAbsent(type,k->new HashMap<>());
        var f=map.get(name);
        if(f==null) { f=type.getDeclaredField(name); f.setAccessible(true); map.put(name,f); }
        return f.get(instance);
    }
    private static Object field(Object instance,String name) throws ReflectiveOperationException {return field(instance.getClass(),instance,name);}
    private static int integer(Object instance,String name) throws ReflectiveOperationException {return ((Number)field(instance,name)).intValue();}
    private static float number(Object instance,String name) throws ReflectiveOperationException {return ((Number)field(instance,name)).floatValue();}
    private static List<?> list(Object instance,String name) throws ReflectiveOperationException {return (List<?>)field(instance,name);}
    private static String text(FormattedCharSequence s) {
        var b=new StringBuilder();
        s.accept((i,style,cp)->{if(!Character.isWhitespace(cp))b.appendCodePoint(cp);return true;});
        return b.toString();
    }
    private static String lines(List<?> lines) throws ReflectiveOperationException {
        var b=new StringBuilder();
        for(Object l:lines) b.append(text((FormattedCharSequence)field(l,"text")));
        return b.toString();
    }
    private static void checkText(String key,String value,Component server,List<?> actual) throws ReflectiveOperationException {
        if(value.equals("null")) { if(!actual.isEmpty()) ERRORS.add(key+" was not hidden"); return; }
        Component desired=value.isEmpty()?server:Component.literal(value);
        if(actual.isEmpty() || !lines(actual).equals(text(desired.getVisualOrderText()))) ERRORS.add(key+" text mismatch");
    }
    public static void observe(Minecraft mc) {
        if(!active || thread!=Thread.currentThread()) return;
        long now=System.nanoTime();
        if(now-caseStart<RegressionCases.SETTLE || now<nextCheck) return;
        nextCheck=now+250_000_000L; checks++;
        try {
            if(expected==null) { ERRORS.add("settings hook not called"); return; }
            PlayerTabOverlay overlay=mc.gui.hud.getTabList();
            Object r=field(overlay,"tabbuso$renderer");
            if(r==null || !Boolean.TRUE.equals(field(overlay,"tabbuso$replacement"))) { ERRORS.add("Tabbuso renderer unavailable"); return; }
            if(!expected.equals(field(r,"lastSettings"))) ERRORS.add("renderer did not apply expected settings");
            var c=CASES.get(index);
            Properties p=(Properties)values.invoke(null,expected);
            var map=new HashMap<String,String>();
            for(String k:p.stringPropertyNames())map.put(k,p.getProperty(k));
            if(!map.keySet().equals(RegressionCases.BASE.keySet())) ERRORS.add("settings schema changed: "+map.keySet());
            if(!c.restore()) {
                for(var entry:c.values().entrySet()) {
                    String key=entry.getKey(), desired=entry.getValue(), actual=map.get(key);
                    boolean same=key.equals("tabGuiScale") || key.equals("positionX") || key.equals("positionY") ? actual!=null && Float.compare(Float.parseFloat(desired),Float.parseFloat(actual))==0 : desired.equals(actual);
                    if(!same) ERRORS.add("parsed setting mismatch: "+key);
                }
            }
            var rows=list(r,"rows"); var layout=field(r,"layout");
            var geometry=new RegressionMath.Geometry(rows.size(),integer(layout,"columns"),integer(layout,"rows"),integer(r,"contentWidth"),integer(r,"totalHeight"),integer(r,"screenWidth"),integer(r,"screenHeight"),number(r,"scale"),number(r,"originX"),number(r,"originY"),mc.getWindow().getGuiScale());
            ERRORS.addAll(RegressionMath.check(map,c.population(),geometry));
            if(integer(r,"lastAvailable")!=c.population()) ERRORS.add("synthetic population not consumed");
            var hs=list(r,"headerLines"); var fs=list(r,"footerLines");
            if(!c.restore()) {
                checkText("header",map.get("customHeader"),header,hs);
                checkText("footer",map.get("customFooter"),footer,fs);
            }
            int gridY=hs.isEmpty()?0:hs.size()*9+1;
            int footerY=gridY+geometry.rows()*9+(rows.isEmpty()?0:1);
            int total=Math.max(1,footerY+fs.size()*9+2);
            int gridWidth=geometry.columns()==0?0:geometry.columns()*(integer(r,"cellWidth")+5)-5;
            if(integer(r,"gridY")!=gridY || integer(r,"footerY")!=footerY || geometry.height()!=total || integer(r,"gridWidth")!=gridWidth || geometry.width()<gridWidth+2) ERRORS.add("inconsistent backdrop geometry");
            if(!rows.isEmpty()) {
                for(Object row:List.of(rows.getFirst(),rows.getLast())) {
                    if(text((FormattedCharSequence)field(row,"name")).isEmpty()) ERRORS.add("empty player name");
                    if(field(r,"lastObjective")!=null && field(row,"score")==null) ERRORS.add("missing scoreboard text");
                }
            }
            if(Boolean.TRUE.equals(field(cache,null,"failed"))) ERRORS.add("texture cache failure");
            long pixels=(long)mc.getWindow().getWidth()*mc.getWindow().getHeight();
            cacheEligible=Boolean.TRUE.equals(field(cache,null,"ENABLED")) && pixels>0 && pixels<=3840L*2160 && !Boolean.TRUE.equals(field(r,"animatedText"));
            if(cacheEligible && Boolean.TRUE.equals(field(cache,null,"ready")) && field(cache,null,"owner")==r && field(cache,null,"generation").equals(field(r,"textureGeneration"))) cacheChecks++;
            if(checks==1) LOG.info("[TabBench regression] observed {} geometry={} header_lines={} footer_lines={} objective={} cache_eligible={}",c.name(),geometry,hs.size(),fs.size(),field(r,"lastObjective")!=null,cacheEligible);
        } catch(ReflectiveOperationException | RuntimeException | LinkageError e) { ERRORS.add("inspection: "+e); }
    }
    private static void report() {
        if(checks<2) ERRORS.add("insufficient steady-state samples: "+checks);
        if(steady.count()<8) ERRORS.add("insufficient steady-state frames: "+steady.count());
        if(cacheEligible && cacheChecks==0) ERRORS.add("no valid current-generation cached texture observed");
        boolean ok=ERRORS.isEmpty(); if(ok)passed++;else failed++;
        LOG.info("[TabBench regression] {} name={} checks={} cache_current_samples={} cache_expected={} all: {} steady: {} errors={}",ok?"PASS":"FAIL",CASES.get(index).name(),checks,cacheChecks,cacheEligible,all.report(),steady.report(),ERRORS);
    }
    public static void endFrame() {active=false;thread=null;}
    public static void interrupt() {
        endFrame();
        if(started!=0 && !finished) LOG.warn("[TabBench regression] INTERRUPTED completed={} failed={} settings_override_removed=true",passed+failed,failed);
        started=caseStart=previousFrame=0; index=-1; finished=false; original=expected=override=null; parse=values=null; cache=null;
    }
}
