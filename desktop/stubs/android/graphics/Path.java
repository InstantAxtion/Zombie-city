package android.graphics;

import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

public class Path {
    public enum Direction { CW, CCW }
    public enum FillType { WINDING, EVEN_ODD, INVERSE_WINDING, INVERSE_EVEN_ODD }
    public enum Op { DIFFERENCE, INTERSECT, UNION, XOR, REVERSE_DIFFERENCE }

    Path2D.Float p = new Path2D.Float(Path2D.WIND_NON_ZERO);
    private float lx, ly;
    private boolean started;

    public Path() { }
    public Path(Path o) { set(o); }

    public void set(Path o) { p = (Path2D.Float) o.p.clone(); lx = o.lx; ly = o.ly; started = o.started; }
    public void reset() { p.reset(); started = false; }
    public void rewind() { reset(); }
    public boolean isEmpty() { return !started; }
    public void setFillType(FillType t) { p.setWindingRule(t == FillType.EVEN_ODD || t == FillType.INVERSE_EVEN_ODD ? Path2D.WIND_EVEN_ODD : Path2D.WIND_NON_ZERO); }

    private void ensure() {
        if (!started) { p.moveTo(lx, ly); started = true; }
    }

    public void moveTo(float x, float y) { p.moveTo(x, y); lx = x; ly = y; started = true; }
    public void rMoveTo(float dx, float dy) { moveTo(lx + dx, ly + dy); }
    public void lineTo(float x, float y) { ensure(); p.lineTo(x, y); lx = x; ly = y; }
    public void rLineTo(float dx, float dy) { lineTo(lx + dx, ly + dy); }
    public void quadTo(float a, float b, float x, float y) { ensure(); p.quadTo(a, b, x, y); lx = x; ly = y; }
    public void cubicTo(float a, float b, float c, float d, float x, float y) { ensure(); p.curveTo(a, b, c, d, x, y); lx = x; ly = y; }
    public void close() { if (started) p.closePath(); }

    public void addRect(float l, float t, float r, float b, Direction d) { p.append(new Rectangle2D.Float(l, t, r - l, b - t), false); started = true; }
    public void addRect(RectF r, Direction d) { addRect(r.left, r.top, r.right, r.bottom, d); }
    public void addCircle(float x, float y, float r, Direction d) { p.append(new Ellipse2D.Float(x - r, y - r, 2 * r, 2 * r), false); started = true; }
    public void addOval(RectF o, Direction d) { p.append(new Ellipse2D.Float(o.left, o.top, o.width(), o.height()), false); started = true; }
    public void addRoundRect(RectF o, float rx, float ry, Direction d) {
        p.append(new RoundRectangle2D.Float(o.left, o.top, o.width(), o.height(), rx * 2, ry * 2), false);
        started = true;
    }
    public void addPath(Path o) { p.append(o.p, false); started |= o.started; }
    public void addPath(Path o, float dx, float dy) {
        p.append(o.p.createTransformedShape(java.awt.geom.AffineTransform.getTranslateInstance(dx, dy)), false);
        started |= o.started;
    }
    public void offset(float dx, float dy) { p.transform(java.awt.geom.AffineTransform.getTranslateInstance(dx, dy)); lx += dx; ly += dy; }
    public void computeBounds(RectF out, boolean exact) {
        Rectangle2D r = p.getBounds2D();
        out.set((float) r.getMinX(), (float) r.getMinY(), (float) r.getMaxX(), (float) r.getMaxY());
    }

    public boolean op(Path o, Op op) {
        Area a = new Area(p), b = new Area(o.p);
        switch (op) {
            case DIFFERENCE: a.subtract(b); break;
            case INTERSECT: a.intersect(b); break;
            case UNION: a.add(b); break;
            case XOR: a.exclusiveOr(b); break;
            case REVERSE_DIFFERENCE: b.subtract(a); a = b; break;
        }
        p = new Path2D.Float(a);
        started = true;
        return true;
    }
}
