package au.magg.tabbuso.neo.bootstrap;

import java.util.*;
import java.io.*;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class NeoSelector implements IMixinConfigPlugin {
    private boolean enabled;
    @Override public void onLoad(String pkg) {
        enabled = NeoRoute.active() && NeoRoute.client();
        if (enabled) {
            String v = NeoRoute.version();
            String level = v.startsWith("26.") || !(v.equals("1.20.1") || v.equals("1.20.2") || v.equals("1.20.3") || v.equals("1.20.4")) ? "JAVA_21" : "JAVA_17";
            MixinEnvironment.CompatibilityLevel target = MixinEnvironment.CompatibilityLevel.valueOf(level);
            if (MixinEnvironment.getCompatibilityLevel().isLessThan(target)) MixinEnvironment.setCompatibilityLevel(target);
        }
    }
    @Override public String getRefMapperConfig() { return enabled && NeoRoute.version().equals("1.20.1") ? "tabbuso-neo-1.20.1-refmap.json" : null; }
    @Override public boolean shouldApplyMixin(String target, String mixin) { return enabled; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}
    @Override public List<String> getMixins() {
        if (!enabled) return Collections.emptyList();
        try {
            List<String> out = new ArrayList<String>();
            for (String line : NeoRoute.resource("tabbuso-neo-" + NeoRoute.version() + "-mixins.txt").split("\\R")) if (!line.isEmpty()) out.add(line);
            if (out.isEmpty()) throw new IllegalStateException("Empty NeoForge mixin registry");
            return out;
        } catch (IOException e) { throw new IllegalStateException(e); }
    }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
