package au.magg.tabbuso.mixin;

import au.magg.tabbuso.TabProfile;
import au.magg.tabbuso.TabRenderer;
import java.util.Comparator;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerTabOverlay.class)
public abstract class PlayerListProfileMixin implements au.magg.tabbuso.TabPreviewAccess {
    @Unique private static final Logger tabbuso$logger = LoggerFactory.getLogger("Tabbuso");
    @Unique private static final boolean tabbuso$enabled = TabProfile.ENABLED;
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private static Comparator<PlayerInfo> PLAYER_COMPARATOR;
    @Shadow private Component header;
    @Shadow private Component footer;
    @Unique private Component tabbuso$originalHeader;
    @Unique private Component tabbuso$originalFooter;
    @Shadow protected abstract void extractPingIcon(GuiGraphicsExtractor context, int width, int x, int y, PlayerInfo entry);
    @Unique private TabProfile tabbuso$profile;
    @Unique private TabRenderer tabbuso$renderer;
    @Unique private boolean tabbuso$replacement = Boolean.parseBoolean(System.getProperty("tabbuso.renderer", "true"));

    @Override
    public TabRenderer tabbuso$createPreview() {
        return new TabRenderer(minecraft, (PlayerTabOverlay)(Object)this, PLAYER_COMPARATOR, this::extractPingIcon);
    }

    @Override
    public boolean tabbuso$preparePreview(TabRenderer renderer, GuiGraphicsExtractor graphics, au.magg.tabbuso.TabSettings settings) {
        if (minecraft.level == null) return false;
        var scoreboard = minecraft.level.getScoreboard();
        var objective = scoreboard.getDisplayObjective(net.minecraft.world.scores.DisplaySlot.LIST);
        return renderer.prepareWithSettings(graphics, graphics.guiWidth(), scoreboard, objective, header, footer, null, settings);
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), order = 900)
    private void tabbuso$snapshotText(GuiGraphicsExtractor context, int width, Scoreboard scoreboard, Objective objective, CallbackInfo ci) {
        tabbuso$originalHeader = header;
        tabbuso$originalFooter = footer;
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true, order = 1100)
    private void tabbuso$renderBegin(GuiGraphicsExtractor context, int width, Scoreboard scoreboard, Objective objective, CallbackInfo ci) {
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
                tabbuso$renderer = new TabRenderer(minecraft, (PlayerTabOverlay) (Object) this, PLAYER_COMPARATOR, this::extractPingIcon);
            }
            if (!tabbuso$renderer.prepare(context, width, scoreboard, objective, header, footer, tabbuso$profile)) {
                return;
            }
        } catch (RuntimeException | LinkageError error) {
            tabbuso$replacement = false;
            tabbuso$logger.error("Tabbuso renderer preparation failed; returning to vanilla", error);
            return;
        }
        try {
            tabbuso$renderer.draw(context);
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

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void tabbuso$renderEnd(GuiGraphicsExtractor context, int width, Scoreboard scoreboard, Objective objective, CallbackInfo ci) {
        tabbuso$originalHeader = null;
        tabbuso$originalFooter = null;
        if (tabbuso$profile != null) {
            tabbuso$log(tabbuso$profile.end(System.nanoTime()));
        }
    }

    @Inject(method = "getPlayerInfos", at = @At("HEAD"))
    private void tabbuso$collectBegin(CallbackInfoReturnable<List<PlayerInfo>> cir) {
        if (tabbuso$profile != null) {
            tabbuso$profile.collectBegin(System.nanoTime());
        }
    }

    @Inject(method = "getPlayerInfos", at = @At("RETURN"))
    private void tabbuso$collectEnd(CallbackInfoReturnable<List<PlayerInfo>> cir) {
        if (tabbuso$profile != null) {
            tabbuso$profile.collectEnd(System.nanoTime(), cir.getReturnValue().size());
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
