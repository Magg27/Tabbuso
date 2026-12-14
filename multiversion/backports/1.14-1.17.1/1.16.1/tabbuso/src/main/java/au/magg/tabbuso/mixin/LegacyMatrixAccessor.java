package au.magg.tabbuso.mixin.v1_16_1;

import com.mojang.math.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Matrix4f.class)
public interface LegacyMatrixAccessor {
    @Accessor("m00") float tabbuso$m00();
    @Accessor("m10") float tabbuso$m01();
    @Accessor("m20") float tabbuso$m02();
    @Accessor("m30") float tabbuso$m03();
    @Accessor("m01") float tabbuso$m10();
    @Accessor("m11") float tabbuso$m11();
    @Accessor("m21") float tabbuso$m12();
    @Accessor("m31") float tabbuso$m13();
    @Accessor("m02") float tabbuso$m20();
    @Accessor("m12") float tabbuso$m21();
    @Accessor("m22") float tabbuso$m22();
    @Accessor("m32") float tabbuso$m23();
    @Accessor("m03") float tabbuso$m30();
    @Accessor("m13") float tabbuso$m31();
    @Accessor("m23") float tabbuso$m32();
    @Accessor("m33") float tabbuso$m33();
    @Accessor("m00") void tabbuso$setM00(float value);
    @Accessor("m11") void tabbuso$setM11(float value);
}
