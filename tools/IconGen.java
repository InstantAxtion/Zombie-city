import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Draws the launcher icon at every density. The same mark as the menu's logo (Menu.drawBadge): the city from above -
 * three by three blocks between the streets - with the outbreak spreading green from one corner block, the dead as
 * dots thick round it and a few people still out on the far side, in a rounded tile with a bite out of its corner.
 */
public class IconGen {
    public static void main(String[] args) throws Exception {
        String res = args[0];
        String[] dirs = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
        int[] sizes = {48, 72, 96, 144, 192};
        for (int i = 0; i < dirs.length; i++) {
            File dir = new File(res, "mipmap-" + dirs[i]);
            dir.mkdirs();
            ImageIO.write(draw(sizes[i]), "png", new File(dir, "ic_launcher.png"));
        }
        // ((1.0) The round icon for launchers that ask for one, and the adaptive icon's front layer (on Android 8 and
        // later the launcher cuts the shape itself, over the background colour in values/ic_launcher_bg.xml).
        for (int i = 0; i < dirs.length; i++) {
            File dir = new File(res, "mipmap-" + dirs[i]);
            ImageIO.write(round(sizes[i]), "png", new File(dir, "ic_launcher_round.png"));
            ImageIO.write(foreground(sizes[i] * 108 / 48), "png", new File(dir, "ic_launcher_fg.png"));
        }
        if (args.length > 1) ImageIO.write(draw(512), "png", new File(args[1]));
    }

    /** The mark inside the adaptive icon's safe zone (the middle 66 of its 108). */
    static BufferedImage foreground(int s) {
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        int m = Math.round(s * 64f / 108f);
        g.drawImage(draw(m * 2), (s - m) / 2, (s - m) / 2, m, m, null);
        g.dispose();
        return img;
    }

    /** On a dark disc, for launchers that use round icons. */
    static BufferedImage round(int s) {
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setColor(new Color(0x0C0F13));
        g.fill(new Ellipse2D.Double(s * 0.02, s * 0.02, s * 0.96, s * 0.96));
        int m = Math.round(s * 0.7f);
        g.drawImage(draw(m * 2), (s - m) / 2, (s - m) / 2, m, m, null);
        g.dispose();
        return img;
    }

    static final Color ACCENT = new Color(0x7CE04A), BASE = new Color(0x10150F), ROAD = new Color(0x3A4342),
            BLOCK = new Color(0x1A2318), ROOF = new Color(0x2C3A27), PERSON = new Color(0xF2D58A), DEAD = new Color(0xA6F06E);

    /** The tile's outline in units of its half-size, centred on 0: a rounded square with a bite out of the top right. */
    static Area shape(double cx, double cy, double r) {
        Area a = new Area(new RoundRectangle2D.Double(cx - r, cy - r, r * 2, r * 2, r * 0.64, r * 0.64));
        for (double[] b : BITE) a.subtract(new Area(new Ellipse2D.Double(cx + (b[0] - b[2]) * r, cy + (b[1] - b[2]) * r, b[2] * 2 * r, b[2] * 2 * r)));
        return a;
    }

    /** The bite: x, y, radius (the same numbers as Menu.BITE). */
    static final double[][] BITE = {{1.0, -1.0, 0.4}, {0.6, -0.92, 0.16}, {0.84, -0.78, 0.16}, {0.92, -0.6, 0.16}};
    /** The dead (x, y) and the people still out (the same as Menu.DEAD and Menu.ALIVE). */
    static final double[][] DEAD_AT = {{-0.62, 0.38}, {-0.44, 0.6}, {-0.7, 0.66}, {-0.3, 0.42}, {-0.52, 0.2}, {-0.12, 0.62},
            {-0.08, 0.3}, {-0.36, 0.05}, {0.12, 0.5}, {-0.66, -0.06}};
    static final double[][] ALIVE_AT = {{0.42, -0.36}, {0.62, -0.12}, {0.3, -0.62}, {0.66, 0.4}};

    static BufferedImage draw(int s) {
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.scale(s / 96.0, s / 96.0);
        double cx = 48, cy = 48, r = 44;
        Area tile = shape(cx, cy, r);
        g.setClip(tile);
        g.setColor(BASE);
        g.fill(tile);
        // The streets: two each way, dividing it into three by three blocks.
        g.setColor(ROAD);
        double rw = 0.14;
        for (int k = -1; k <= 1; k += 2) {
            g.fill(new Rectangle2D.Double(cx + (k * 0.34 - rw / 2) * r, cy - r, rw * r, r * 2));
            g.fill(new Rectangle2D.Double(cx - r, cy + (k * 0.34 - rw / 2) * r, r * 2, rw * r));
        }
        // The blocks, a roof or two on each.
        for (int bx = -1; bx <= 1; bx++)
            for (int by = -1; by <= 1; by++) {
                double x0 = cx + (bx * 0.68 - 0.27) * r, y0 = cy + (by * 0.68 - 0.27) * r, bs = 0.54 * r;
                g.setColor(BLOCK);
                g.fill(new RoundRectangle2D.Double(x0, y0, bs, bs, r * 0.08, r * 0.08));
                g.setColor(ROOF);
                boolean two = ((bx + 2) * 3 + by) % 2 == 0;
                g.fill(new Rectangle2D.Double(x0 + bs * 0.12, y0 + bs * 0.12, bs * (two ? 0.34 : 0.76), bs * 0.5));
                if (two) g.fill(new Rectangle2D.Double(x0 + bs * 0.54, y0 + bs * 0.12, bs * 0.34, bs * 0.76));
            }
        // The outbreak, spreading from the bottom-left block.
        double ox = cx - 0.5 * r, oy = cy + 0.5 * r;
        g.setPaint(new RadialGradientPaint(new Point2D.Double(ox, oy), (float) (r * 1.25), new float[]{0, 0.45f, 1},
                new Color[]{new Color(0xB07CE04A, true), new Color(0x447CE04A, true), new Color(0x007CE04A, true)}));
        g.fill(tile);
        g.setColor(new Color(0x887CE04A, true));
        g.setStroke(new BasicStroke((float) (r * 0.035)));
        g.draw(new Ellipse2D.Double(ox - r * 0.78, oy - r * 0.78, r * 1.56, r * 1.56));
        double dr = r * 0.055;
        g.setColor(DEAD);
        for (double[] d : DEAD_AT) g.fill(new Ellipse2D.Double(cx + d[0] * r - dr, cy + d[1] * r - dr, dr * 2, dr * 2));
        g.setColor(PERSON);
        for (double[] d : ALIVE_AT) g.fill(new Ellipse2D.Double(cx + d[0] * r - dr, cy + d[1] * r - dr, dr * 2, dr * 2));
        // The edge.
        g.setClip(null);
        g.setColor(ACCENT);
        g.setStroke(new BasicStroke((float) (r * 0.07), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape(cx, cy, r - r * 0.035));
        g.dispose();
        return img;
    }
}
