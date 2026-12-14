package android.graphics;

/** Desktop stand-in for Android's Paint: the colour (alpha included), style, stroke, text and blending. */
public class Paint {
    public static final int ANTI_ALIAS_FLAG = 1, FILTER_BITMAP_FLAG = 2;
    public enum Style { FILL, STROKE, FILL_AND_STROKE }
    public enum Cap { BUTT, ROUND, SQUARE }
    public enum Join { MITER, ROUND, BEVEL }
    public enum Align { LEFT, CENTER, RIGHT }

    int color = 0xFF000000;
    Style style = Style.FILL;
    float strokeWidth = 0;
    Cap cap = Cap.BUTT;
    Join join = Join.MITER;
    float textSize = 12;
    Align align = Align.LEFT;
    Typeface typeface = Typeface.DEFAULT;
    boolean fakeBold, filter, antiAlias;
    Xfermode xfer;
    Shader shader;

    public Paint() {
    }

    public Paint(int flags) {
        antiAlias = (flags & ANTI_ALIAS_FLAG) != 0;
        filter = (flags & FILTER_BITMAP_FLAG) != 0;
    }

    public Paint(Paint o) {
        set(o);
    }

    public void set(Paint o) {
        color = o.color; style = o.style; strokeWidth = o.strokeWidth; cap = o.cap; join = o.join; textSize = o.textSize;
        align = o.align; typeface = o.typeface; fakeBold = o.fakeBold; filter = o.filter; antiAlias = o.antiAlias; xfer = o.xfer; shader = o.shader;
    }

    public void reset() { set(new Paint()); }
    public void setColor(int c) { color = c; }
    public int getColor() { return color; }
    public void setAlpha(int a) { color = (color & 0xFFFFFF) | (Math.max(0, Math.min(255, a)) << 24); }
    public int getAlpha() { return color >>> 24; }
    public void setARGB(int a, int r, int g, int b) { color = (a << 24) | (r << 16) | (g << 8) | b; }
    public void setStyle(Style s) { style = s; }
    public Style getStyle() { return style; }
    public void setStrokeWidth(float w) { strokeWidth = w; }
    public float getStrokeWidth() { return strokeWidth; }
    public void setStrokeCap(Cap c) { cap = c; }
    public Cap getStrokeCap() { return cap; }
    public void setStrokeJoin(Join j) { join = j; }
    public void setAntiAlias(boolean b) { antiAlias = b; }
    public void setFilterBitmap(boolean b) { filter = b; }
    public void setDither(boolean b) { }
    public void setTypeface(Typeface t) { typeface = t == null ? Typeface.DEFAULT : t; }
    public Typeface getTypeface() { return typeface; }
    public void setFakeBoldText(boolean b) { fakeBold = b; }
    public void setTextSize(float s) { textSize = s; }
    public float getTextSize() { return textSize; }
    public void setTextAlign(Align a) { align = a; }
    public Align getTextAlign() { return align; }
    public Xfermode setXfermode(Xfermode x) { xfer = x; return x; }
    public Shader setShader(Shader s) { shader = s; return s; }
    public Shader getShader() { return shader; }

    java.awt.Font font() { return Fonts.get(typeface.bold || fakeBold, textSize); }

    public float measureText(String s) {
        return s == null ? 0 : (float) Fonts.width(font(), s);
    }

    public float measureText(CharSequence s, int start, int end) {
        return measureText(s.toString().substring(start, end));
    }

    public float ascent() { return -Fonts.metrics(font()).getAscent(); }
    public float descent() { return Fonts.metrics(font()).getDescent(); }

    public int breakText(String s, boolean forwards, float maxWidth, float[] measured) {
        java.awt.Font f = font();
        int n = 0;
        float w = 0;
        while (n < s.length()) {
            float c = (float) Fonts.width(f, s.substring(0, n + 1));
            if (c > maxWidth) break;
            w = c;
            n++;
        }
        if (measured != null && measured.length > 0) measured[0] = w;
        return n;
    }

    public static class FontMetrics {
        public float ascent, descent, top, bottom, leading;
    }

    public FontMetrics getFontMetrics() {
        java.awt.FontMetrics m = Fonts.metrics(font());
        FontMetrics r = new FontMetrics();
        r.ascent = -m.getAscent();
        r.top = -m.getMaxAscent();
        r.descent = m.getDescent();
        r.bottom = m.getMaxDescent();
        r.leading = m.getLeading();
        return r;
    }

    public float getFontSpacing() {
        return Fonts.metrics(font()).getHeight();
    }
}
