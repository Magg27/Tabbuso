package au.magg.tabbuso.v1_16_4;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import au.magg.tabbuso.v1_16_4.LegacyGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

final class BetterPingBridge {
    private static final Logger LOGGER = LogManager.getLogger("Tabbuso");
    private Method renderer;

    private BetterPingBridge() {}

    static BetterPingBridge create() {
        BetterPingBridge bridge = new BetterPingBridge();
        if (!FabricLoader.getInstance().isModLoaded("betterpingdisplay")) return bridge;
        try {
            Class<?> type = Class.forName("com.vladmarica.betterpingdisplay.hud.CustomPlayerListHud");
            bridge.renderer = type.getMethod("renderPingDisplay", Minecraft.class, PlayerTabOverlay.class, com.mojang.blaze3d.vertex.PoseStack.class, int.class, int.class, int.class, PlayerInfo.class);
            LOGGER.info("[Tabbuso compatibility] Better Ping Display bridge enabled");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            LOGGER.warn("[Tabbuso compatibility] Better Ping Display bridge unavailable; using vanilla ping", error);
        }
        return bridge;
    }

    boolean active() { return renderer != null; }

    boolean draw(Minecraft client, PlayerTabOverlay hud, LegacyGraphics graphics, int width, int x, int y, PlayerInfo player) {
        if (renderer == null) return false;
        try {
            renderer.invoke(null, client, hud, graphics.pose(), width, x, y, player);
            return true;
        } catch (InvocationTargetException error) {
            if (error.getCause() instanceof VirtualMachineError) throw (VirtualMachineError)error.getCause();
            if (error.getCause() instanceof ThreadDeath) throw (ThreadDeath)error.getCause();
            disable(error.getCause());
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            disable(error);
        }
        return false;
    }

    private void disable(Throwable error) {
        renderer = null;
        LOGGER.warn("[Tabbuso compatibility] Better Ping Display bridge disabled; using vanilla ping", error);
    }
}
