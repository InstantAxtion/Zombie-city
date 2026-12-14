package android.graphics;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

/** Desktop stand-in for Android's Bitmap, over a BufferedImage. An ALPHA_8 bitmap is a mask, tinted by the paint it's drawn with. */
public class Bitmap {
    public enum Config { ALPHA_8, RGB_565, ARGB_4444, ARGB_8888 }
    public enum CompressFormat { PNG, JPEG, WEBP }

    public final BufferedImage img;
    final Config config;
    final boolean mask;
    /** Bumped whenever it's drawn on, so the tinted copies of a mask are made again. */
    int version;
    private int tintKey = -1, tintVersion = -1;
    private BufferedImage tinted;

    Bitmap(int w, int h, Config c) {
        config = c == null ? Config.ARGB_8888 : c;
        mask = config == Config.ALPHA_8;
        img = new BufferedImage(Math.max(1, w), Math.max(1, h), config == Config.RGB_565 ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB);
    }

    public static Bitmap createBitmap(int w, int h, Config c) { return new Bitmap(w, h, c); }

    public static Bitmap createBitmap(int[] colors, int w, int h, Config c) {
        Bitmap b = new Bitmap(w, h, c);
        b.img.setRGB(0, 0, w, h, colors, 0, w);
        return b;
    }

    public static Bitmap createBitmap(int[] colors, int offset, int stride, int w, int h, Config c) {
        Bitmap b = new Bitmap(w, h, c);
        b.img.setRGB(0, 0, w, h, colors, offset, stride);
        return b;
    }

    public static Bitmap createScaledBitmap(Bitmap src, int w, int h, boolean filter) {
        Bitmap b = new Bitmap(w, h, src.config);
        java.awt.Graphics2D g = b.img.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, filter ? java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR
                : java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(src.img, 0, 0, w, h, null);
        g.dispose();
        return b;
    }

    public int getWidth() { return img.getWidth(); }
    public int getHeight() { return img.getHeight(); }
    public Config getConfig() { return config; }
    public void recycle() { }
    public boolean isRecycled() { return false; }
    public void setHasAlpha(boolean b) { }
    public void prepareToDraw() { }
    public int getPixel(int x, int y) { return img.getRGB(x, y); }
    public void setPixel(int x, int y, int c) { img.setRGB(x, y, c); version++; }
    public void getPixels(int[] out, int offset, int stride, int x, int y, int w, int h) { img.getRGB(x, y, w, h, out, offset, stride); }
    public void setPixels(int[] in, int offset, int stride, int x, int y, int w, int h) { img.setRGB(x, y, w, h, in, offset, stride); version++; }
    public int getByteCount() { return getWidth() * getHeight() * 4; }
    public int getAllocationByteCount() { return getByteCount(); }

    public void eraseColor(int c) {
        int[] px = ((DataBufferInt) img.getRaster().getDataBuffer()).getData();
        java.util.Arrays.fill(px, c);
        version++;
    }

    public void copyPixelsFromBuffer(java.nio.Buffer buf) {
        int w = getWidth(), h = getHeight();
        int[] px = ((DataBufferInt) img.getRaster().getDataBuffer()).getData();
        if (buf instanceof java.nio.ByteBuffer && mask) {
            java.nio.ByteBuffer b = (java.nio.ByteBuffer) buf;
            for (int i = 0; i < w * h && b.hasRemaining(); i++) px[i] = ((b.get() & 0xFF) << 24) | 0xFFFFFF;
        } else if (buf instanceof java.nio.IntBuffer) {
            java.nio.IntBuffer b = (java.nio.IntBuffer) buf;
            for (int i = 0; i < w * h && b.hasRemaining(); i++) px[i] = b.get();
        } else if (buf instanceof java.nio.ByteBuffer) {
            java.nio.ByteBuffer b = (java.nio.ByteBuffer) buf;
            for (int i = 0; i < w * h && b.remaining() >= 4; i++) {
                int r = b.get() & 0xFF, g = b.get() & 0xFF, bl = b.get() & 0xFF, a = b.get() & 0xFF;
                px[i] = (a << 24) | (r << 16) | (g << 8) | bl;
            }
        }
        version++;
    }

    public Bitmap copy(Config c, boolean mutable) {
        Bitmap b = new Bitmap(getWidth(), getHeight(), c);
        java.awt.Graphics2D g = b.img.createGraphics();
        g.drawImage(img, 0, 0, null);
        g.dispose();
        return b;
    }

    public boolean compress(CompressFormat f, int quality, java.io.OutputStream out) {
        try {
            BufferedImage im = img;
            if (f == CompressFormat.JPEG) {
                im = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_RGB);
                java.awt.Graphics2D g = im.createGraphics();
                g.drawImage(img, 0, 0, null);
                g.dispose();
            }
            return javax.imageio.ImageIO.write(im, f == CompressFormat.JPEG ? "jpg" : "png", out);
        } catch (java.io.IOException e) {
            return false;
        }
    }

    /** What to draw for this paint colour: the bitmap itself, or (a mask) a copy in the paint's colour. */
    BufferedImage drawable(int color) {
        if (!mask) return img;
        int rgb = color & 0xFFFFFF;
        if (tinted != null && tintKey == rgb && tintVersion == version) return tinted;
        int w = getWidth(), h = getHeight();
        if (tinted == null) tinted = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int[] src = ((DataBufferInt) img.getRaster().getDataBuffer()).getData();
        int[] dst = ((DataBufferInt) tinted.getRaster().getDataBuffer()).getData();
        for (int i = 0; i < src.length; i++) dst[i] = (src[i] & 0xFF000000) | rgb;
        tintKey = rgb;
        tintVersion = version;
        return tinted;
    }
}
