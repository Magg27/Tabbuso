package au.magg.tabbuso.v1_13_2;

import au.magg.tabbuso.core.*;

final class TabCachePose {
    private TabCachePose() {}

    static boolean depthOnly(float m00, float m01, float m02, float m03,
                             float m10, float m11, float m12, float m13,
                             float m20, float m21, float m22, float m23,
                             float m30, float m31, float m32, float m33) {
        return m00 == 1f && m11 == 1f && m22 == 1f && m33 == 1f
            && m01 == 0f && m02 == 0f && m03 == 0f
            && m10 == 0f && m12 == 0f && m13 == 0f
            && m20 == 0f && m21 == 0f && m23 == 0f
            && m30 == 0f && m31 == 0f && Float.isFinite(m32);
    }
}
