package au.magg.tabbuso.bootstrap;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
public final class MixinSelector implements IMixinConfigPlugin {
    @Override
    public void onLoad(String mixinPackage) {
        if (VersionGate.baseline() || VersionGate.isolatedRenderer()) {
            MixinEnvironment.CompatibilityLevel level = VersionGate.java17Renderer() ? MixinEnvironment.CompatibilityLevel.JAVA_17 : MixinEnvironment.CompatibilityLevel.JAVA_21;
            if (MixinEnvironment.getCompatibilityLevel().isLessThan(level)) MixinEnvironment.setCompatibilityLevel(level);
        }
    }
    @Override
    public String getRefMapperConfig() { return null; }
    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) { return true; }
    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override
    public List<String> getMixins() {
        List<String> selected = new ArrayList<String>();
        if ("1.14".equals(VersionGate.version()) || "1.14.1".equals(VersionGate.version()) || "1.14.2".equals(VersionGate.version()) || "1.14.3".equals(VersionGate.version()) || "1.14.4".equals(VersionGate.version()) || "1.15".equals(VersionGate.version()) || "1.15.1".equals(VersionGate.version()) || "1.15.2".equals(VersionGate.version())) selected.add("LegacyTitleProbeMixin0");
        else if (!VersionGate.isolatedRenderer()) selected.add(VersionGate.nativeNames() ? "NativeTitleProbeMixin" : "IntermediaryTitleProbeMixin");
        if (VersionGate.baseline() || VersionGate.isolatedRenderer()) {
            InputStream stream = MixinSelector.class.getResourceAsStream(VersionGate.nativeRenderer() ? "/tabbuso-native-" + VersionGate.version() + "-mixins.txt" : VersionGate.backportRenderer() ? "/tabbuso-backport-" + VersionGate.version() + "-mixins.txt" : "/tabbuso-baseline-mixins.txt");
            if (stream == null) throw new IllegalStateException("Missing baseline mixin registry");
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) if (!line.isEmpty()) selected.add(line);
            } catch (IOException e) {
                throw new IllegalStateException("Unable to read baseline mixin registry", e);
            }
        }
        return selected;
    }
    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
