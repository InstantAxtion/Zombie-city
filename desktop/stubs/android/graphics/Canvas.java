package android.graphics;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.HashMap;

/**
 * Desktop stand-in for Android's Canvas, drawing with Java2D. A matrix with perspective (Matrix.setPolyToPoly, for
 * the walls of buildings) is applied to each shape's points before it's drawn.
 */
public class Canvas {
    private Graphics2D g;
    private final Bitmap bitmap;
    private int width, height;

    private static final class State {
        AffineTransform t;
        Shape clip;
        Matrix persp;
    }

    private final ArrayList<State> stack = new ArrayList<State>();
    private Matrix persp;

    private final Rectangle2D.Float rect = new Rectangle2D.Float();
    private final Ellipse2D.Float ell = new Ellipse2D.Float();
    private final Line2D.Float line = new Line2D.Float();
    private final RoundRectangle2D.Float rrect = new RoundRectangle2D.Float();
    private final Arc2D.Float arc = new Arc2D.Float();
    private final double[] pt = new double[2];
    private static final HashMap<Long, BasicStroke> STROKES = new HashMap<Long, BasicStroke>();
    private int lastColor = 0;
    private Color lastAwt = new Color(0, true);

    public Canvas() {
        bitmap = null;
    }

    public Canvas(Bitmap b) {
        bitmap = b;
        width = b.getWidth();
        height = b.getHeight();
        setGraphics(b.img.createGraphics());
    }

    /** (Desktop) Drawing onto a window's frame. */
    public Canvas(Graphics2D g, int w, int h) {
        bitmap = null;
        width = w;
        height = h;
        setGraphics(g);
    }

    public void setGraphics(Graphics2D g) {
        this.g = g;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
        stack.clear();
        persp = null;
    }

    public void setSize(int w, int h) {
        width = w;
        height = h;
    }

    public void setBitmap(Bitmap b) {
        throw new UnsupportedOperationException();
    }

    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public boolean isHardwareAccelerated() { return false; }
    public void setDensity(int d) { }

    // ------------------------------------------------------------------ the state

    public int save() {
        State s = new State();
        s.t = g.getTransform();
        s.clip = g.getClip();
        s.persp = persp;
        stack.add(s);
        return stack.size();
    }

    public int saveLayer(RectF bounds, Paint p) { return save(); }
    public int saveLayerAlpha(RectF bounds, int alpha) { return save(); }
    public int saveLayerAlpha(float l, float t, float r, float b, int alpha) { return save(); }

    public void restore() {
        if (stack.isEmpty()) return;
        State s = stack.remove(stack.size() - 1);
        g.setTransform(s.t);
        g.setClip(s.clip);
        persp = s.persp;
    }

    public int getSaveCount() { return stack.size() + 1; }

    public void restoreToCount(int n) {
        while (stack.size() + 1 > n && !stack.isEmpty()) restore();
    }

    public void translate(float x, float y) { g.translate(x, y); }
    public void scale(float x, float y) { g.scale(x, y); }
    public void scale(float x, float y, float px, float py) {
        g.translate(px, py);
        g.scale(x, y);
        g.translate(-px, -py);
    }
    public void rotate(float deg) { g.rotate(Math.toRadians(deg)); }
    public void rotate(float deg, float px, float py) { g.rotate(Math.toRadians(deg), px, py); }
    public void skew(float sx, float sy) { g.shear(sx, sy); }

    public void concat(Matrix m) {
        if (m == null) return;
        if (m.affine() && persp == null) g.transform(m.toAffine());
        else {
            Matrix c = new Matrix();
            c.m = persp == null ? m.m.clone() : Matrix.mul(persp.m, m.m);
            persp = c;
        }
    }

    public void setMatrix(Matrix m) {
        g.setTransform(m == null ? new AffineTransform() : m.toAffine());
        persp = null;
    }

    public boolean clipRect(float l, float t, float r, float b) {
        rect.setRect(l, t, r - l, b - t);
        g.clip(rect);
        return true;
    }
    public boolean clipRect(RectF r) { return clipRect(r.left, r.top, r.right, r.bottom); }
    public boolean clipRect(Rect r) { return clipRect(r.left, r.top, r.right, r.bottom); }
    public boolean clipRect(int l, int t, int r, int b) { return clipRect((float) l, (float) t, (float) r, (float) b); }
    public boolean clipPath(Path p) {
        g.clip(p.p);
        return true;
    }
    public boolean clipOutRect(float l, float t, float r, float b) {
        java.awt.geom.Area a = new java.awt.geom.Area(g.getClip() != null ? g.getClip() : new Rectangle2D.Float(-1e6f, -1e6f, 2e6f, 2e6f));
        a.subtract(new java.awt.geom.Area(new Rectangle2D.Float(l, t, r - l, b - t)));
        g.setClip(a);
        return true;
    }

    public boolean getClipBounds(Rect out) {
        java.awt.Rectangle r = g.getClipBounds();
        if (r == null) out.set(0, 0, width, height);
        else out.set(r.x, r.y, r.x + r.width, r.y + r.height);
        return !out.isEmpty();
    }

    public boolean quickReject(float l, float t, float r, float b, EdgeType e) {
        Shape c = g.getClip();
        return c != null && !c.intersects(l, t, r - l, b - t);
    }
    public boolean quickReject(RectF r, EdgeType e) { return quickReject(r.left, r.top, r.right, r.bottom, e); }
    public enum EdgeType { BW, AA }

    // ------------------------------------------------------------------ painting

    private Color color(int c) {
        if (c != lastColor || lastAwt == null) {
            lastColor = c;
            lastAwt = new Color(c, true);
        }
        return lastAwt;
    }

    private static BasicStroke stroke(float w, Paint.Cap cap, Paint.Join join) {
        long key = ((long) Float.floatToIntBits(w) << 4) | (cap.ordinal() << 2) | join.ordinal();
        synchronized (STROKES) {
            BasicStroke s = STROKES.get(key);
            if (s == null) {
                int c = cap == Paint.Cap.ROUND ? BasicStroke.CAP_ROUND : cap == Paint.Cap.SQUARE ? BasicStroke.CAP_SQUARE : BasicStroke.CAP_BUTT;
                int j = join == Paint.Join.ROUND ? BasicStroke.JOIN_ROUND : join == Paint.Join.BEVEL ? BasicStroke.JOIN_BEVEL : BasicStroke.JOIN_MITER;
                s = new BasicStroke(w, c, j, 4f);
                if (STROKES.size() > 4096) STROKES.clear();
                STROKES.put(key, s);
            }
            return s;
        }
    }

    private Composite oldComposite;

    private void begin(Paint p) {
        if (p.shader != null) g.setPaint(p.shader.awt);
        else g.setColor(color(p.color));
        oldComposite = null;
        if (p.xfer instanceof PorterDuffXfermode) {
            PorterDuff.Mode m = ((PorterDuffXfermode) p.xfer).mode;
            oldComposite = g.getComposite();
            if (m == PorterDuff.Mode.SRC) g.setComposite(AlphaComposite.Src);
            else if (m == PorterDuff.Mode.CLEAR) g.setComposite(AlphaComposite.Clear);
            else if (m == PorterDuff.Mode.DST_OUT) g.setComposite(AlphaComposite.DstOut);
            else if (m == PorterDuff.Mode.DST_IN) g.setComposite(AlphaComposite.DstIn);
            else if (m == PorterDuff.Mode.SRC_ATOP) g.setComposite(AlphaComposite.SrcAtop);
            else if (m == PorterDuff.Mode.ADD || m == PorterDuff.Mode.SCREEN || m == PorterDuff.Mode.LIGHTEN) g.setComposite(AddComposite.INSTANCE);
            else oldComposite = null;
        }
    }

    private void end() {
        if (oldComposite != null) g.setComposite(oldComposite);
        oldComposite = null;
    }

    /** The shape through the perspective matrix, if there is one. */
    private Shape persp(Shape s) {
        if (persp == null) return s;
        Path2D.Float out = new Path2D.Float();
        PathIterator it = s.getPathIterator(null, 0.25);
        float[] c = new float[6];
        while (!it.isDone()) {
            int type = it.currentSegment(c);
            if (type == PathIterator.SEG_CLOSE) out.closePath();
            else {
                persp.map(c[0], c[1], pt);
                if (type == PathIterator.SEG_MOVETO) out.moveTo(pt[0], pt[1]);
                else out.lineTo(pt[0], pt[1]);
            }
            it.next();
        }
        return out;
    }

    private void shape(Shape s, Paint p) {
        begin(p);
        Shape d = persp(s);
        if (p.style == Paint.Style.STROKE) {
            g.setStroke(stroke(p.strokeWidth, p.cap, p.join));
            g.draw(d);
        } else {
            g.fill(d);
            if (p.style == Paint.Style.FILL_AND_STROKE && p.strokeWidth > 0) {
                g.setStroke(stroke(p.strokeWidth, p.cap, p.join));
                g.draw(d);
            }
        }
        end();
        if (bitmap != null) bitmap.version++;
    }

    public void drawRect(float l, float t, float r, float b, Paint p) {
        if (r < l) { float x = l; l = r; r = x; }
        if (b < t) { float x = t; t = b; b = x; }
        rect.setRect(l, t, r - l, b - t);
        shape(rect, p);
    }
    public void drawRect(RectF r, Paint p) { drawRect(r.left, r.top, r.right, r.bottom, p); }
    public void drawRect(Rect r, Paint p) { drawRect(r.left, r.top, r.right, r.bottom, p); }

    public void drawCircle(float x, float y, float r, Paint p) {
        if (r <= 0) return;
        ell.setFrame(x - r, y - r, 2 * r, 2 * r);
        shape(ell, p);
    }

    public void drawOval(RectF o, Paint p) { drawOval(o.left, o.top, o.right, o.bottom, p); }
    public void drawOval(float l, float t, float r, float b, Paint p) {
        ell.setFrame(Math.min(l, r), Math.min(t, b), Math.abs(r - l), Math.abs(b - t));
        shape(ell, p);
    }

    public void drawRoundRect(RectF o, float rx, float ry, Paint p) { drawRoundRect(o.left, o.top, o.right, o.bottom, rx, ry, p); }
    public void drawRoundRect(float l, float t, float r, float b, float rx, float ry, Paint p) {
        rrect.setRoundRect(l, t, r - l, b - t, rx * 2, ry * 2);
        shape(rrect, p);
    }

    public void drawArc(RectF o, float start, float sweep, boolean useCenter, Paint p) {
        drawArc(o.left, o.top, o.right, o.bottom, start, sweep, useCenter, p);
    }
    public void drawArc(float l, float t, float r, float b, float start, float sweep, boolean useCenter, Paint p) {
        arc.setArc(l, t, r - l, b - t, -start, -sweep, useCenter ? Arc2D.PIE : Arc2D.OPEN);
        shape(arc, p);
    }

    public void drawLine(float a, float b, float c, float d, Paint p) {
        line.setLine(a, b, c, d);
        begin(p);
        g.setStroke(stroke(p.strokeWidth, p.cap, p.join));
        g.draw(persp(line));
        end();
        if (bitmap != null) bitmap.version++;
    }

    public void drawLines(float[] pts, int offset, int count, Paint p) {
        for (int i = offset; i + 3 < offset + count; i += 4) drawLine(pts[i], pts[i + 1], pts[i + 2], pts[i + 3], p);
    }
    public void drawLines(float[] pts, Paint p) { drawLines(pts, 0, pts.length, p); }

    public void drawPath(Path path, Paint p) { shape(path.p, p); }

    public void drawPoints(float[] pts, int offset, int count, Paint p) {
        float w = Math.max(p.strokeWidth, 1);
        begin(p);
        boolean round = p.cap == Paint.Cap.ROUND;
        for (int i = offset; i + 1 < offset + count; i += 2) {
            float x = pts[i], y = pts[i + 1];
            if (round) {
                ell.setFrame(x - w / 2, y - w / 2, w, w);
                g.fill(persp(ell));
            } else {
                rect.setRect(x - w / 2, y - w / 2, w, w);
                g.fill(persp(rect));
            }
        }
        end();
    }
    public void drawPoints(float[] pts, Paint p) { drawPoints(pts, 0, pts.length, p); }
    public void drawPoint(float x, float y, Paint p) { drawPoints(new float[]{x, y}, 0, 2, p); }

    public void drawColor(int c) {
        AffineTransform t = g.getTransform();
        g.setTransform(new AffineTransform());
        Composite oc = g.getComposite();
        if ((c >>> 24) == 255) g.setComposite(AlphaComposite.SrcOver);
        g.setColor(color(c));
        g.fillRect(0, 0, Math.max(width, 1), Math.max(height, 1));
        g.setComposite(oc);
        g.setTransform(t);
        if (bitmap != null) bitmap.version++;
    }

    public void drawColor(int c, PorterDuff.Mode mode) {
        if (mode == PorterDuff.Mode.CLEAR || mode == PorterDuff.Mode.SRC) {
            AffineTransform t = g.getTransform();
            g.setTransform(new AffineTransform());
            Composite oc = g.getComposite();
            g.setComposite(AlphaComposite.Src);
            g.setColor(color(mode == PorterDuff.Mode.CLEAR ? 0 : c));
            g.fillRect(0, 0, Math.max(width, 1), Math.max(height, 1));
            g.setComposite(oc);
            g.setTransform(t);
            if (bitmap != null) bitmap.version++;
        } else drawColor(c);
    }

    public void drawARGB(int a, int r, int gr, int b) { drawColor((a << 24) | (r << 16) | (gr << 8) | b); }
    public void drawPaint(Paint p) {
        AffineTransform t = g.getTransform();
        g.setTransform(new AffineTransform());
        rect.setRect(0, 0, Math.max(width, 1), Math.max(height, 1));
        begin(p);
        g.fill(rect);
        end();
        g.setTransform(t);
    }

    // ------------------------------------------------------------------ text

    public void drawText(String s, float x, float y, Paint p) {
        if (s == null || s.isEmpty()) return;
        java.awt.Font f = p.font();
        g.setFont(f);
        if (p.align != Paint.Align.LEFT) {
            float w = (float) Fonts.width(f, s);
            x -= p.align == Paint.Align.CENTER ? w / 2 : w;
        }
        begin(p);
        if (persp != null) {
            persp.map(x, y, pt);
            x = (float) pt[0];
            y = (float) pt[1];
        }
        g.drawString(s, x, y);
        if (p.style != Paint.Style.FILL && p.strokeWidth > 0 && p.style == Paint.Style.STROKE) {
            // (Outlined text: drawn as its outline.)
            java.awt.font.GlyphVector gv = f.createGlyphVector(g.getFontRenderContext(), s);
            g.setStroke(stroke(p.strokeWidth, p.cap, Paint.Join.ROUND));
            g.draw(gv.getOutline(x, y));
        }
        end();
        if (bitmap != null) bitmap.version++;
    }

    public void drawText(CharSequence s, int start, int end, float x, float y, Paint p) {
        drawText(s.toString().substring(start, end), x, y, p);
    }

    public void drawText(char[] s, int index, int count, float x, float y, Paint p) {
        drawText(new String(s, index, count), x, y, p);
    }

    // ------------------------------------------------------------------ bitmaps

    private void image(Bitmap bm, float sx0, float sy0, float sx1, float sy1, float dx0, float dy0, float dx1, float dy1, Paint p) {
        if (bm == null || sx1 <= sx0 || sy1 <= sy0) return;
        java.awt.image.BufferedImage img = bm.drawable(p != null ? p.color : 0xFF000000);
        Composite oc = g.getComposite();
        int alpha = p != null ? p.color >>> 24 : 255;
        if (p != null && p.xfer instanceof PorterDuffXfermode) {
            PorterDuff.Mode m = ((PorterDuffXfermode) p.xfer).mode;
            if (m == PorterDuff.Mode.ADD || m == PorterDuff.Mode.SCREEN || m == PorterDuff.Mode.LIGHTEN)
                g.setComposite(alpha < 255 ? new AddComposite(alpha / 255f) : AddComposite.INSTANCE);
            else if (m == PorterDuff.Mode.SRC) g.setComposite(AlphaComposite.Src);
            else if (alpha < 255) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha / 255f));
        } else if (alpha < 255) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha / 255f));
        Object oi = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, p != null && p.filter ? RenderingHints.VALUE_INTERPOLATION_BILINEAR
                : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        int ix0 = Math.max(0, (int) Math.floor(sx0)), iy0 = Math.max(0, (int) Math.floor(sy0));
        int ix1 = Math.min(img.getWidth(), (int) Math.ceil(sx1)), iy1 = Math.min(img.getHeight(), (int) Math.ceil(sy1));
        if (ix1 > ix0 && iy1 > iy0) {
            java.awt.image.BufferedImage sub = ix0 == 0 && iy0 == 0 && ix1 == img.getWidth() && iy1 == img.getHeight() ? img
                    : img.getSubimage(ix0, iy0, ix1 - ix0, iy1 - iy0);
            AffineTransform at = new AffineTransform();
            at.translate(dx0, dy0);
            at.scale((dx1 - dx0) / (sx1 - sx0), (dy1 - dy0) / (sy1 - sy0));
            at.translate(ix0 - sx0, iy0 - sy0);
            g.drawImage(sub, at, null);
        }
        if (oi != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oi);
        g.setComposite(oc);
        if (bitmap != null) bitmap.version++;
    }

    public void drawBitmap(Bitmap bm, Rect src, RectF dst, Paint p) {
        if (src == null) image(bm, 0, 0, bm.getWidth(), bm.getHeight(), dst.left, dst.top, dst.right, dst.bottom, p);
        else image(bm, src.left, src.top, src.right, src.bottom, dst.left, dst.top, dst.right, dst.bottom, p);
    }

    public void drawBitmap(Bitmap bm, Rect src, Rect dst, Paint p) {
        if (src == null) image(bm, 0, 0, bm.getWidth(), bm.getHeight(), dst.left, dst.top, dst.right, dst.bottom, p);
        else image(bm, src.left, src.top, src.right, src.bottom, dst.left, dst.top, dst.right, dst.bottom, p);
    }

    public void drawBitmap(Bitmap bm, float x, float y, Paint p) {
        image(bm, 0, 0, bm.getWidth(), bm.getHeight(), x, y, x + bm.getWidth(), y + bm.getHeight(), p);
    }

    public void drawBitmap(Bitmap bm, Matrix m, Paint p) {
        save();
        concat(m);
        drawBitmap(bm, 0, 0, p);
        restore();
    }

    /** Light added to what's under it (Android's ADD blend), clamped. */
    static final class AddComposite implements Composite {
        static final AddComposite INSTANCE = new AddComposite(1);
        final float extra;

        AddComposite(float extra) { this.extra = extra; }

        @Override
        public java.awt.CompositeContext createContext(java.awt.image.ColorModel src, java.awt.image.ColorModel dst, RenderingHints hints) {
            return new java.awt.CompositeContext() {
                @Override
                public void dispose() { }

                @Override
                public void compose(java.awt.image.Raster s, java.awt.image.Raster d, java.awt.image.WritableRaster out) {
                    int w = Math.min(s.getWidth(), d.getWidth()), h = Math.min(s.getHeight(), d.getHeight());
                    int[] sp = new int[4], dp = new int[4];
                    int sb = s.getNumBands(), db = d.getNumBands();
                    int[] srow = new int[w * sb], drow = new int[w * db];
                    for (int y = 0; y < h; y++) {
                        s.getPixels(s.getMinX(), s.getMinY() + y, w, 1, srow);
                        d.getPixels(d.getMinX(), d.getMinY() + y, w, 1, drow);
                        for (int x = 0; x < w; x++) {
                            int sa = sb >= 4 ? srow[x * sb + 3] : 255;
                            float k = sa / 255f * extra;
                            for (int c = 0; c < 3 && c < db; c++) {
                                int v = drow[x * db + c] + (int) (srow[x * sb + Math.min(c, sb - 1)] * k);
                                drow[x * db + c] = v > 255 ? 255 : v;
                            }
                            if (db >= 4) drow[x * db + 3] = Math.max(drow[x * db + 3], (int) (sa * extra));
                        }
                        out.setPixels(out.getMinX(), out.getMinY() + y, w, 1, drow);
                    }
                }
            };
        }
    }
}
