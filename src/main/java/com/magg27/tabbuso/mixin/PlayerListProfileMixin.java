package com.magg27.tabbuso.mixin;

import com.magg27.tabbuso.TabProfile;
import com.magg27.tabbuso.TabRenderer;
import java.util.Comparator;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerListHud.class)
public abstract class PlayerListProfileMixin {
    @Unique private static final Logger tabbuso$logger = LoggerFactory.getLogger("Tabbuso");
    @Unique private static final boolean tabbuso$enabled = Boolean.parseBoolean(System.getProperty("tabbuso.profile", "true"));
    @Shadow @Final private MinecraftClient client;
    @Shadow @Final private static Comparator<PlayerListEntry> ENTRY_ORDERING;
    @Shadow private Text header;
    @Shadow private Text footer;
    @Shadow protected abstract void renderLatencyIcon(DrawContext context, int width, int x, int y, PlayerListEntry entry);
    @Unique private TabProfile tabbuso$profile;
    @Unique private TabRenderer tabbuso$renderer;
    @Unique private boolean tabbuso$replacement = Boolean.parseBoolean(System.getProperty("tabbuso.renderer", "true"));

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void tabbuso$renderBegin(DrawContext context, int width, Scoreboard scoreboard, ScoreboardObjective objective, CallbackInfo ci) {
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
                tabbuso$renderer = new TabRenderer(client, (PlayerListHud) (Object) this, ENTRY_ORDERING, this::renderLatencyIcon);
            }
            if (!tabbuso$renderer.prepare(context, width, scoreboard, objective, header, footer, tabbuso$profile)) {
                return;
            }
        } catch (RuntimeException | LinkageError error) {
            tabbuso$replacement = false;
            tabbuso$logger.error("Tabbuso renderer preparation failed; returning to vanilla", error);
            return;
        }
        tabbuso$renderer.draw(context);
        if (tabbuso$profile != null) {
            tabbuso$log(tabbuso$profile.end(System.nanoTime()));
        }
        ci.cancel();
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void tabbuso$renderEnd(DrawContext context, int width, Scoreboard scoreboard, ScoreboardObjective objective, CallbackInfo ci) {
        if (tabbuso$profile != null) {
            tabbuso$log(tabbuso$profile.end(System.nanoTime()));
        }
    }

    @Inject(method = "collectPlayerEntries", at = @At("HEAD"))
    private void tabbuso$collectBegin(CallbackInfoReturnable<List<PlayerListEntry>> cir) {
        if (tabbuso$profile != null) {
            tabbuso$profile.collectBegin(System.nanoTime());
        }
    }

    @Inject(method = "collectPlayerEntries", at = @At("RETURN"))
    private void tabbuso$collectEnd(CallbackInfoReturnable<List<PlayerListEntry>> cir) {
        if (tabbuso$profile != null) {
            tabbuso$profile.collectEnd(System.nanoTime(), cir.getReturnValue().size());
        }
    }

    @Inject(method = "setVisible", at = @At("HEAD"))
    private void tabbuso$visibility(boolean visible, CallbackInfo ci) {
        if (!visible && tabbuso$renderer != null) {
            tabbuso$renderer.invalidate();
        }
        if (!visible && tabbuso$profile != null) {
            tabbuso$log(tabbuso$profile.close());
            tabbuso$profile = null;
        }
    }

    @Inject(method = "clear", at = @At("HEAD"))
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
