package android.graphics;
public class RadialGradient extends Shader {
    public RadialGradient(float cx, float cy, float r, int[] colors, float[] stops, TileMode mode) {
        java.awt.Color[] cs = new java.awt.Color[colors.length];
        for (int i = 0; i < cs.length; i++) cs[i] = new java.awt.Color(colors[i], true);
        float[] st = stops;
        if (st == null) {
            st = new float[colors.length];
            for (int i = 0; i < st.length; i++) st[i] = i / (float) Math.max(1, st.length - 1);
        }
        awt = new java.awt.RadialGradientPaint(cx, cy, Math.max(0.001f, r), st, cs);
    }

    public RadialGradient(float cx, float cy, float r, int c0, int c1, TileMode mode) {
        this(cx, cy, r, new int[]{c0, c1}, null, mode);
    }
}
