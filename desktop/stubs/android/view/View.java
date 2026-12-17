package android.view;

import android.content.Context;
import android.graphics.Canvas;

/** Desktop stand-in for Android's View: the desktop window sizes it, draws it when asked, and hands it input. */
public class View {
    private final Context ctx;
    private int w, h;
    private boolean keepOn;
    /** When it next wants drawing (ms, System.nanoTime based), or MAX_VALUE for not until asked. */
    private volatile long due = 0;

    public View(Context c) { ctx = c; }

    public Context getContext() { return ctx; }
    public android.content.res.Resources getResources() { return ctx.getResources(); }
    public int getWidth() { return w; }
    public int getHeight() { return h; }

    /** (Desktop) The window's size changed. */
    /** ((1.9) For the tests: the same as layoutTo. */
    public void layout(int nw, int nh) { layoutTo(nw, nh); }

    public void layoutTo(int nw, int nh) {
        int ow = w, oh = h;
        w = nw;
        h = nh;
        if (nw != ow || nh != oh) onSizeChanged(nw, nh, ow, oh);
    }

    /** (Desktop) Whether it's time to draw again; and the drawing. */
    public boolean wantsDraw(long nowMs) { return nowMs >= due; }

    public void drawFrame(Canvas c) {
        due = Long.MAX_VALUE;
        onDraw(c);
    }

    private static long now() { return System.nanoTime() / 1000000L; }

    public void invalidate() { due = 0; }
    public void postInvalidate() { due = 0; }
    public void postInvalidateOnAnimation() { due = 0; }
    public void postInvalidateDelayed(long ms) {
        long t = now() + ms;
        if (t < due) due = t;
    }

    protected void onSizeChanged(int w, int h, int ow, int oh) { }
    protected void onDraw(Canvas c) { }
    public boolean onTouchEvent(MotionEvent e) { return false; }
    public boolean onKeyDown(int k, KeyEvent e) { return false; }
    public boolean onKeyUp(int k, KeyEvent e) { return false; }
    public boolean onGenericMotionEvent(MotionEvent e) { return false; }
    public boolean performHapticFeedback(int c) { return false; }
    public void setFocusable(boolean f) { }
    public void setFocusableInTouchMode(boolean f) { }
    public boolean requestFocus() { return true; }
    public boolean getKeepScreenOn() { return keepOn; }
    public void setKeepScreenOn(boolean b) { keepOn = b; }
    public void setLayerType(int type, android.graphics.Paint p) { }
    public static final int LAYER_TYPE_NONE = 0, LAYER_TYPE_SOFTWARE = 1, LAYER_TYPE_HARDWARE = 2;
    public boolean post(Runnable r) { Poster.post(r, 0); return true; }
    public boolean postDelayed(Runnable r, long ms) { Poster.post(r, ms); return true; }
    public boolean removeCallbacks(Runnable r) { Poster.remove(r); return true; }

    /** (Desktop) Things posted to run on the drawing thread, run before each frame. */
    public static final class Poster {
        private static final java.util.ArrayList<Object[]> Q = new java.util.ArrayList<Object[]>();

        static synchronized void post(Runnable r, long ms) { Q.add(new Object[]{r, now() + ms}); }
        static synchronized void remove(Runnable r) {
            for (int i = Q.size() - 1; i >= 0; i--) if (Q.get(i)[0] == r) Q.remove(i);
        }

        public static void runDue() {
            java.util.ArrayList<Runnable> run = new java.util.ArrayList<Runnable>();
            synchronized (Poster.class) {
                long t = now();
                for (int i = 0; i < Q.size(); i++)
                    if ((Long) Q.get(i)[1] <= t) {
                        run.add((Runnable) Q.get(i)[0]);
                        Q.remove(i--);
                    }
            }
            for (Runnable r : run) r.run();
        }
    }
}
