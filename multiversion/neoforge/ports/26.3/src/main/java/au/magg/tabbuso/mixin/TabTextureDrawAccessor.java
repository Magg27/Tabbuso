package au.magg.tabbuso.mixin;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GuiGraphicsExtractor.class)
public interface TabTextureDrawAccessor {
    @Invoker("innerBlit")
    void tabbuso$drawTexture(RenderPipeline pipeline, GpuTextureView texture, GpuSampler sampler,
                            int x1, int y1, int x2, int y2, float u0, float u1, float v0, float v1, int color);
}
