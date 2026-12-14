package android.graphics;

/** A 3x3 matrix, row by row: an ordinary transform, or (from setPolyToPoly) one with perspective. */
public class Matrix {
    public double[] m = {1, 0, 0, 0, 1, 0, 0, 0, 1};

    public void reset() { m = new double[]{1, 0, 0, 0, 1, 0, 0, 0, 1}; }
    public boolean isIdentity() { return m[0] == 1 && m[1] == 0 && m[2] == 0 && m[3] == 0 && m[4] == 1 && m[5] == 0 && m[6] == 0 && m[7] == 0 && m[8] == 1; }
    public void set(Matrix o) { m = o.m.clone(); }
    public void setTranslate(float x, float y) { reset(); m[2] = x; m[5] = y; }
    public void setScale(float x, float y) { reset(); m[0] = x; m[4] = y; }
    public void setRotate(float deg) {
        reset();
        double r = Math.toRadians(deg), c = Math.cos(r), s = Math.sin(r);
        m[0] = c; m[1] = -s; m[3] = s; m[4] = c;
    }

    private void post(double[] o) { m = mul(o, m); }
    private void pre(double[] o) { m = mul(m, o); }

    static double[] mul(double[] a, double[] b) {
        double[] r = new double[9];
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++) r[i * 3 + j] = a[i * 3] * b[j] + a[i * 3 + 1] * b[3 + j] + a[i * 3 + 2] * b[6 + j];
        return r;
    }

    public boolean postTranslate(float x, float y) { post(new double[]{1, 0, x, 0, 1, y, 0, 0, 1}); return true; }
    public boolean postScale(float x, float y) { post(new double[]{x, 0, 0, 0, y, 0, 0, 0, 1}); return true; }
    public boolean preTranslate(float x, float y) { pre(new double[]{1, 0, x, 0, 1, y, 0, 0, 1}); return true; }
    public boolean preScale(float x, float y) { pre(new double[]{x, 0, 0, 0, y, 0, 0, 0, 1}); return true; }
    public boolean postRotate(float deg) {
        double r = Math.toRadians(deg), c = Math.cos(r), s = Math.sin(r);
        post(new double[]{c, -s, 0, s, c, 0, 0, 0, 1});
        return true;
    }

    public boolean setPolyToPoly(float[] s, int si, float[] d, int di, int n) {
        if (n != 4) return false;
        double[][] a = new double[8][9];
        for (int i = 0; i < 4; i++) {
            double x = s[si + 2 * i], y = s[si + 2 * i + 1], u = d[di + 2 * i], v = d[di + 2 * i + 1];
            a[2 * i] = new double[]{x, y, 1, 0, 0, 0, -u * x, -u * y, u};
            a[2 * i + 1] = new double[]{0, 0, 0, x, y, 1, -v * x, -v * y, v};
        }
        for (int c = 0; c < 8; c++) {
            int p = c;
            for (int r = c + 1; r < 8; r++) if (Math.abs(a[r][c]) > Math.abs(a[p][c])) p = r;
            double[] t = a[c]; a[c] = a[p]; a[p] = t;
            if (Math.abs(a[c][c]) < 1e-12) return false;
            for (int r = 0; r < 8; r++) {
                if (r == c) continue;
                double f = a[r][c] / a[c][c];
                for (int k = c; k < 9; k++) a[r][k] -= f * a[c][k];
            }
        }
        double[] out = new double[9];
        for (int i = 0; i < 8; i++) out[i] = a[i][8] / a[i][i];
        out[8] = 1;
        m = out;
        return true;
    }

    boolean affine() { return Math.abs(m[6]) < 1e-12 && Math.abs(m[7]) < 1e-12 && Math.abs(m[8] - 1) < 1e-12; }

    java.awt.geom.AffineTransform toAffine() { return new java.awt.geom.AffineTransform(m[0], m[3], m[1], m[4], m[2], m[5]); }

    void map(double x, double y, double[] out) {
        double w = m[6] * x + m[7] * y + m[8];
        out[0] = (m[0] * x + m[1] * y + m[2]) / w;
        out[1] = (m[3] * x + m[4] * y + m[5]) / w;
    }

    public void mapPoints(float[] pts) {
        double[] o = new double[2];
        for (int i = 0; i + 1 < pts.length; i += 2) {
            map(pts[i], pts[i + 1], o);
            pts[i] = (float) o[0];
            pts[i + 1] = (float) o[1];
        }
    }
}
