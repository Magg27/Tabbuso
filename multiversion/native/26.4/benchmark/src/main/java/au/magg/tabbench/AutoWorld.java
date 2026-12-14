package au.magg.tabbench;

import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.scores.DisplaySlot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AutoWorld {
    private static final Logger LOG = LoggerFactory.getLogger("TabListBenchmark");
    private static final String WORLD = "TabbusoBenchmark-26.4";
    private static final boolean ENABLED = Boolean.getBoolean("tabbench.auto");
    private static boolean requested, commands, ready, forced, previous;
    private static int ticks, diagnosticTicks;
    private static String lastState;
    private static boolean announced;
    private AutoWorld() {}

    public static void tick(Minecraft mc) {
        if (!announced) {
            announced = true;
            LOG.info("[TabBench auto] TICK_HOOK enabled={} regression={} activation={} directory={}", ENABLED, Boolean.getBoolean("tabbench.regression"), System.getProperty("tabbench.auto.activation","none"), mc.gameDirectory);
        }
        if (!ENABLED) return;
        if (!ready) {
            String state = "screen=" + (mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getName()) + " overlay=" + (mc.gui.overlay() == null ? "none" : mc.gui.overlay().getClass().getName()) + " local=" + mc.isLocalServer() + " player=" + (mc.player != null) + " requested=" + requested;
            if (!state.equals(lastState) || ++diagnosticTicks >= 100) {
                diagnosticTicks = 0;
                lastState = state;
                LOG.info("[TabBench auto] STATE {}",state);
            }
        }
        if (!requested && mc.gui.screen() instanceof TitleScreen && mc.gui.overlay() == null) {
            requested = true;
            Path game = mc.gameDirectory.toPath();
            if (!Files.isRegularFile(game.resolve(".tabbench-world-v1"))) throw new IllegalStateException("Missing dedicated benchmark marker");
            Path save = game.resolve("saves").resolve(WORLD);
            if (Files.isSymbolicLink(save) || Files.isSymbolicLink(save.getParent())) throw new IllegalStateException("Refusing symlinked world");
            var flows = mc.createWorldOpenFlows();
            if (Files.isRegularFile(save.resolve("level.dat"))) {
                LOG.info("[TabBench auto] OPEN_WORLD " + WORLD);
                flows.openWorld(WORLD, () -> { throw new IllegalStateException("Benchmark world load cancelled"); });
            } else {
                if (Files.exists(save)) throw new IllegalStateException("Incomplete benchmark world; refusing overwrite");
                LOG.info("[TabBench auto] CREATE_WORLD " + WORLD);
                var config = WorldDataConfiguration.DEFAULT;
                var settings = new LevelSettings(WORLD, GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, config);
                flows.createFreshLevel(WORLD, settings, new WorldOptions(12345L, false, false), provider -> provider.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.gui.screen());
            }
            return;
        }
        if (!requested || !mc.isLocalServer() || mc.level == null || mc.player == null || mc.gui.screen() != null || mc.getConnection() == null || mc.gui.overlay() != null) return;
        if (!commands) {
            commands = true;
            if (mc.level.getScoreboard().getObjective("tabbench") == null) mc.getConnection().sendCommand("scoreboard objectives add tabbench dummy");
            mc.getConnection().sendCommand("scoreboard objectives setdisplay list tabbench");
            LOG.info("[TabBench auto] SCOREBOARD_REQUESTED");
        }
        var objective = mc.level.getScoreboard().getDisplayObjective(DisplaySlot.LIST);
        if (objective == null || !objective.getName().equals("tabbench")) { ticks = 0; return; }
        if (!ready && ++ticks >= 100) {
            ready = true;
            LOG.info("[TabBench auto] WORLD_READY scoreboard=tabbench");
        }
    }

    public static void beforeHud(Minecraft mc) {
        if (!ENABLED || !ready || !mc.isLocalServer() || mc.gui.screen() != null || mc.level == null || mc.player == null) return;
        previous = mc.options.keyPlayerList.isDown();
        mc.options.keyPlayerList.setDown(true);
        forced = true;
    }

    public static void afterHud(Minecraft mc) {
        if (!forced) return;
        forced = false;
        mc.options.keyPlayerList.setDown(previous);
    }
}
