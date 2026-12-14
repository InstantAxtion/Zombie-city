package android.graphics;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.HashMap;

/** The fonts for each size, made once, and their measurements. */
final class Fonts {
    private static final HashMap<Integer, Font> CACHE = new HashMap<Integer, Font>();
    private static final HashMap<Font, FontMetrics> METRICS = new HashMap<Font, FontMetrics>();
    private static final Graphics2D G;
    static {
        G = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
        G.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        G.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    }

    static synchronized Font get(boolean bold, float size) {
        int key = (Math.round(size * 4) << 1) | (bold ? 1 : 0);
        Font f = CACHE.get(key);
        if (f == null) {
            f = new Font(Font.SANS_SERIF, bold ? Font.BOLD : Font.PLAIN, 1).deriveFont(Math.max(1f, Math.round(size * 4) / 4f));
            CACHE.put(key, f);
        }
        return f;
    }

    static synchronized FontMetrics metrics(Font f) {
        FontMetrics m = METRICS.get(f);
        if (m == null) {
            m = G.getFontMetrics(f);
            METRICS.put(f, m);
        }
        return m;
    }

    static synchronized double width(Font f, String s) {
        return f.getStringBounds(s, G.getFontRenderContext()).getWidth();
    }
}
