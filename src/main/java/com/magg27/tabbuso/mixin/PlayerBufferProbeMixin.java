package com.magg27.tabbuso.mixin;

import com.magg27.tabbuso.NativeEngine;
import com.magg27.tabbuso.PlayerBuffer;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.world.GameMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerListHud.class)
public abstract class PlayerBufferProbeMixin {
    @Shadow @Final private MinecraftClient client;
    @Unique private static final Logger tabbuso$batchLogger = LoggerFactory.getLogger("Tabbuso");
    @Unique private boolean tabbuso$batchEnabled = Boolean.parseBoolean(System.getProperty("tabbuso.batchProbe", "false"));
    @Unique private PlayerBuffer tabbuso$buffer;
    @Unique private long tabbuso$lastSample;

    @Inject(method = "collectPlayerEntries", at = @At("RETURN"))
    private void tabbuso$probe(CallbackInfoReturnable<List<PlayerListEntry>> cir) {
        if (!tabbuso$batchEnabled) {
            return;
        }
        long now = System.nanoTime();
        if (tabbuso$lastSample != 0 && now - tabbuso$lastSample < 5_000_000_000L) {
            return;
        }
        tabbuso$lastSample = now;
        try {
            var entries = cir.getReturnValue();
            int count = entries.size();
            if (count > PlayerBuffer.MAX_PLAYERS) {
                return;
            }
            if (tabbuso$buffer == null) {
                tabbuso$buffer = new PlayerBuffer();
            }
            var backend = NativeEngine.backend();
            var hud = (PlayerListHud) (Object) this;
            long start = System.nanoTime();
            tabbuso$buffer.prepare(count);
            int i = 0;
            for (var entry : entries) {
                int width = client.textRenderer.getWidth(hud.getPlayerName(entry));
                int flags = entry.getGameMode() == GameMode.SPECTATOR ? 1 : 0;
                tabbuso$buffer.set(i++, width, entry.getLatency(), flags, entry.getListOrder());
            }
            long packed = System.nanoTime();
            tabbuso$buffer.compute(backend, 40);
            long end = System.nanoTime();
            if (count > 0 && (tabbuso$buffer.column(count - 1) != (count - 1) / tabbuso$buffer.rows() || tabbuso$buffer.row(count - 1) != (count - 1) % tabbuso$buffer.rows())) {
                throw new IllegalStateException("Invalid final player position");
            }
            tabbuso$batchLogger.info("[Tabbuso batch] backend={} players={} capacity_bytes={} columns={} rows={} pack_us={} native_us={}", backend.name(), count, tabbuso$buffer.capacityBytes(), tabbuso$buffer.columns(), tabbuso$buffer.rows(), (packed - start) / 1000, (end - packed) / 1000);
        } catch (RuntimeException | LinkageError error) {
            tabbuso$batchEnabled = false;
            tabbuso$batchLogger.error("Tabbuso batch probe disabled; renderer unchanged", error);
        }
    }
}
