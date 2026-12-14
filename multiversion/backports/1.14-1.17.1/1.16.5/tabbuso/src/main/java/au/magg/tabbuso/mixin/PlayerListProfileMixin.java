package au.magg.tabbuso.mixin.v1_16_5;

import au.magg.tabbuso.v1_16_5.TabProfile;
import au.magg.tabbuso.v1_16_5.TabRenderer;
import java.util.Comparator;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import java.util.List;
import net.minecraft.client.Minecraft;
import au.magg.tabbuso.v1_16_5.LegacyGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerTabOverlay.class)
public abstract class PlayerListProfileMixin implements au.magg.tabbuso.v1_16_5.TabPreviewAccess {
    @Unique private static final Logger tabbuso$logger = LogManager.getLogger("Tabbuso");
    @Unique private static final boolean tabbuso$enabled = TabProfile.ENABLED;
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private static com.google.common.collect.Ordering<PlayerInfo> PLAYER_ORDERING;
    @Shadow private Component header;
    @Shadow private Component footer;
    @Unique private Component tabbuso$originalHeader;
    @Unique private Component tabbuso$originalFooter;
    @Shadow protected abstract void renderPingIcon(com.mojang.blaze3d.vertex.PoseStack context, int width, int x, int y, PlayerInfo entry);
    @Unique private TabProfile tabbuso$profile;
    @Unique private TabRenderer tabbuso$renderer;
    @Unique private boolean tabbuso$replacement = Boolean.parseBoolean(System.getProperty("tabbuso.renderer", "true"));

    @Override
    public TabRenderer tabbuso$createPreview() {
        return new TabRenderer(minecraft, (PlayerTabOverlay)(Object)this, PLAYER_ORDERING, (g,w,x,y,e) -> renderPingIcon(g.pose(),w,x,y,e));
    }

    @Override
    public boolean tabbuso$preparePreview(TabRenderer renderer, LegacyGraphics graphics, au.magg.tabbuso.v1_16_5.TabSettings settings) {
        if (minecraft.level == null) return false;
        Scoreboard scoreboard = minecraft.level.getScoreboard();
        Objective objective = scoreboard.getDisplayObjective(0);
        return renderer.prepareWithSettings(graphics, graphics.guiWidth(), scoreboard, objective, header, footer, null, settings);
    }

    @Inject(method = "render", at = @At("HEAD"), order = 900)
    private void tabbuso$snapshotText(com.mojang.blaze3d.vertex.PoseStack context, int width, Scoreboard scoreboard, Objective objective, CallbackInfo ci) {
        tabbuso$originalHeader = header;
        tabbuso$originalFooter = footer;
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true, order = 1100)
    private void tabbuso$renderBegin(com.mojang.blaze3d.vertex.PoseStack context, int width, Scoreboard scoreboard, Objective objective, CallbackInfo ci) {
        if (tabbuso$enabled) {
            if (tabbuso$profile == null) {
                tabbuso$profile = new TabProfile();
            }
            tabbuso$profile.begin(System.nanoTime());
        }
        if (!tabbuso$replacement) {
            return;
        }
        try {
            if (tabbuso$renderer == null) {
                tabbuso$renderer = new TabRenderer(minecraft, (PlayerTabOverlay) (Object) this, PLAYER_ORDERING, (g,w,x,y,e) -> renderPingIcon(g.pose(),w,x,y,e));
            }
            if (!tabbuso$renderer.prepare(new LegacyGraphics(context), width, scoreboard, objective, header, footer, tabbuso$profile)) {
                return;
            }
        } catch (RuntimeException | LinkageError error) {
            tabbuso$replacement = false;
            tabbuso$logger.error("Tabbuso renderer preparation failed; returning to vanilla", error);
            return;
        }
        try {
            tabbuso$renderer.draw(new LegacyGraphics(context));
            if (tabbuso$profile != null) {
                tabbuso$log(tabbuso$profile.end(System.nanoTime()));
            }
            ci.cancel();
        } finally {
            header = tabbuso$originalHeader;
            footer = tabbuso$originalFooter;
            tabbuso$originalHeader = null;
            tabbuso$originalFooter = null;
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void tabbuso$renderEnd(com.mojang.blaze3d.vertex.PoseStack context, int width, Scoreboard scoreboard, Objective objective, CallbackInfo ci) {
        tabbuso$originalHeader = null;
        tabbuso$originalFooter = null;
        if (tabbuso$profile != null) {
            tabbuso$log(tabbuso$profile.end(System.nanoTime()));
        }
    }

    @Inject(method = "setVisible", at = @At("HEAD"))
    private void tabbuso$visibility(boolean visible, CallbackInfo ci) {
        if (!visible && tabbuso$renderer != null) {
            tabbuso$renderer.hidden();
        }
        if (!visible && tabbuso$profile != null) {
            tabbuso$log(tabbuso$profile.close());
            tabbuso$profile = null;
        }
    }

    @Inject(method = "reset", at = @At("HEAD"))
    private void tabbuso$clear(CallbackInfo ci) {
        if (tabbuso$renderer != null) {
            tabbuso$renderer.invalidate();
        }
        if (tabbuso$profile != null) {
            tabbuso$log(tabbuso$profile.close());
            tabbuso$profile = null;
        }
    }

    @Unique
    private static void tabbuso$log(String message) {
        if (message != null) {
            tabbuso$logger.info(message);
        }
    }
}
