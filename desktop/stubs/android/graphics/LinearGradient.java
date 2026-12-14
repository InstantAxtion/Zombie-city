package android.graphics;
public class LinearGradient extends Shader {
    public LinearGradient(float x0, float y0, float x1, float y1, int[] colors, float[] stops, TileMode mode) {
        java.awt.Color[] cs = new java.awt.Color[colors.length];
        for (int i = 0; i < cs.length; i++) cs[i] = new java.awt.Color(colors[i], true);
        float[] st = stops;
        if (st == null) {
            st = new float[colors.length];
            for (int i = 0; i < st.length; i++) st[i] = i / (float) Math.max(1, st.length - 1);
        }
        if (x0 == x1 && y0 == y1) y1 += 0.01f;
        awt = new java.awt.LinearGradientPaint(x0, y0, x1, y1, st, cs);
    }

    public LinearGradient(float x0, float y0, float x1, float y1, int c0, int c1, TileMode mode) {
        this(x0, y0, x1, y1, new int[]{c0, c1}, null, mode);
    }
}
