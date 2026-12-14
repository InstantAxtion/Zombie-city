package com.instantaxtion.zombiesandbox;

import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseWheelEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferStrategy;
import java.awt.image.BufferedImage;
import java.util.ArrayList;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * ((1.0) Desktop) The game in a window on a computer: the same game as on the phone, drawn with Java2D, with the mouse
 * for touch (the wheel zooms, a right-drag pinches), the keyboard as on a phone with a keyboard, and F11 for full
 * screen. Higher limits for everything (see Platform).
 */
public final class DesktopMain {
    private static JFrame frame;
    private static java.awt.Canvas surface;
    private static GameView game;
    private static final ArrayList<Runnable> input = new ArrayList<Runnable>();
    private static volatile boolean running = true, resized = true;
    private static volatile int winW, winH;
    private static Rect windowed;

    private static final class Rect {
        int x, y, w, h;
    }

    public static void main(String[] args) throws Exception {
        // Draw at the screen's real pixels; the game scales its own buttons and text.
        System.setProperty("sun.java2d.uiScale", "1");
        System.setProperty("sun.java2d.uiScale.enabled", "false");
        System.setProperty("sun.java2d.opengl", System.getProperty("sun.java2d.opengl", "false"));
        Platform.DESKTOP = true;
        recordCrashes();
        SwingUtilities.invokeAndWait(new Runnable() {
            @Override
            public void run() {
                open();
            }
        });
        loop();
    }

    // ------------------------------------------------------------------ the window

    private static void open() {
        final android.app.Activity ctx = new android.app.Activity() {
            @Override
            public void finish() {
                close();
            }
        };
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        // Buttons and text a comfortable size: about the same share of the screen as on a big phone held sideways.
        float density = Math.max(1f, Math.min(3f, screen.height / 720f));
        String scale = System.getProperty("zcs.scale");
        if (scale != null) {
            try {
                density = Math.max(0.5f, Math.min(4f, Float.parseFloat(scale)));
            } catch (NumberFormatException ignored) {
            }
        }
        android.util.DisplayMetrics m = ctx.getResources().getDisplayMetrics();
        m.density = m.scaledDensity = density;
        m.densityDpi = Math.round(density * 160);
        m.widthPixels = screen.width;
        m.heightPixels = screen.height;

        frame = new JFrame("Zombie City Sandbox " + PatchNotes.VERSION);
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        surface = new java.awt.Canvas();
        surface.setPreferredSize(new Dimension(Math.min(1600, screen.width - 80), Math.min(900, screen.height - 120)));
        surface.setFocusTraversalKeysEnabled(false);
        surface.setIgnoreRepaint(true);
        frame.add(surface);
        frame.pack();
        frame.setLocationRelativeTo(null);
        try {
            java.net.URL icon = DesktopMain.class.getResource("/icon.png");
            if (icon != null) frame.setIconImage(Toolkit.getDefaultToolkit().getImage(icon));
        } catch (Throwable ignored) {
        }

        game = new GameView(ctx);
        game.threadedSim = true;
        game.codePrompt = new GameView.CodePrompt() {
            @Override
            public void ask(final String current) {
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        final Object got = JOptionPane.showInputDialog(frame, "City code", "City code",
                                JOptionPane.PLAIN_MESSAGE, null, null, current == null ? "" : current);
                        if (got != null) queue(new Runnable() {
                            @Override
                            public void run() {
                                game.cityCodeEntered(got.toString());
                            }
                        });
                    }
                });
            }
        };
        game.shareHandler = new GameView.ShareHandler() {
            @Override
            public void share(android.graphics.Bitmap picture) {
                savePicture(picture);
            }
        };

        surface.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                winW = surface.getWidth();
                winH = surface.getHeight();
                resized = true;
            }

            @Override
            public void componentShown(ComponentEvent e) {
                resized = true;
            }
        });
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                close();
            }

            @Override
            public void windowIconified(WindowEvent e) {
                queue(new Runnable() {
                    @Override
                    public void run() {
                        game.pause();
                    }
                });
            }

            @Override
            public void windowDeiconified(WindowEvent e) {
                queue(new Runnable() {
                    @Override
                    public void run() {
                        game.resume();
                        game.invalidate();
                    }
                });
            }
        });
        Mouse mouse = new Mouse();
        surface.addMouseListener(mouse);
        surface.addMouseMotionListener(mouse);
        surface.addMouseWheelListener(mouse);
        surface.addKeyListener(new Keys());

        frame.setVisible(true);
        surface.createBufferStrategy(2);
        surface.requestFocus();
        winW = surface.getWidth();
        winH = surface.getHeight();
    }

    private static void fullScreen() {
        GraphicsDevice dev = frame.getGraphicsConfiguration().getDevice();
        boolean on = windowed == null;
        frame.dispose();
        if (on) {
            windowed = new Rect();
            windowed.x = frame.getX();
            windowed.y = frame.getY();
            windowed.w = frame.getWidth();
            windowed.h = frame.getHeight();
            frame.setUndecorated(true);
            frame.setBounds(dev.getDefaultConfiguration().getBounds());
        } else {
            frame.setUndecorated(false);
            frame.setBounds(windowed.x, windowed.y, windowed.w, windowed.h);
            windowed = null;
        }
        frame.setVisible(true);
        surface.createBufferStrategy(2);
        surface.requestFocus();
        resized = true;
    }

    private static boolean closing;

    private static void close() {
        if (closing) return;
        closing = true;
        queue(new Runnable() {
            @Override
            public void run() {
                running = false;
            }
        });
    }

    // ------------------------------------------------------------------ the drawing thread (the game's "UI thread")

    private static void loop() {
        game.resume();
        BufferedImage image = null;
        android.graphics.Canvas canvas = null;
        Graphics2D ig = null;
        boolean fresh = false;
        long frameNs = 1000000000L / 60;
        long next = System.nanoTime();
        while (running) {
            try {
                View.Poster.runDue();
                runInput();
                if (!running) break;
                int w = Math.max(1, winW), h = Math.max(1, winH);
                if (resized || image == null || image.getWidth() != w || image.getHeight() != h) {
                    resized = false;
                    if (image == null || image.getWidth() != w || image.getHeight() != h) {
                        if (ig != null) ig.dispose();
                        image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
                        ig = image.createGraphics();
                        ig.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        ig.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                        ig.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                        if (canvas == null) canvas = new android.graphics.Canvas(ig, w, h);
                        else {
                            canvas.setGraphics(ig);
                            canvas.setSize(w, h);
                        }
                        game.layoutTo(w, h);
                    }
                    game.invalidate();
                }
                long nowMs = System.nanoTime() / 1000000L;
                if (game.wantsDraw(nowMs)) {
                    game.drawFrame(canvas);
                    fresh = true;
                }
                BufferStrategy bs = surface.getBufferStrategy();
                if (bs != null && fresh) {
                    do {
                        do {
                            Graphics g = bs.getDrawGraphics();
                            g.drawImage(image, 0, 0, null);
                            g.dispose();
                        } while (bs.contentsRestored());
                        bs.show();
                    } while (bs.contentsLost());
                    Toolkit.getDefaultToolkit().sync();
                    fresh = false;
                }
            } catch (Throwable t) {
                Thread.UncaughtExceptionHandler h = Thread.getDefaultUncaughtExceptionHandler();
                if (h != null) h.uncaughtException(Thread.currentThread(), t);
                return;
            }
            next += frameNs;
            long wait = next - System.nanoTime();
            if (wait > 0) {
                try {
                    Thread.sleep(wait / 1000000L, (int) (wait % 1000000L));
                } catch (InterruptedException e) {
                    break;
                }
            } else if (wait < -frameNs * 4) next = System.nanoTime();
        }
        try {
            game.pause();
            game.release();
        } catch (Throwable ignored) {
        }
        frame.dispose();
        System.exit(0);
    }

    static void queue(Runnable r) {
        synchronized (input) {
            input.add(r);
        }
    }

    private static void runInput() {
        Runnable[] run;
        synchronized (input) {
            if (input.isEmpty()) return;
            run = input.toArray(new Runnable[0]);
            input.clear();
        }
        for (Runnable r : run) r.run();
    }

    // ------------------------------------------------------------------ the mouse as touch

    /**
     * The left button is a finger. The wheel zooms. A right- (or middle-) drag is a pinch: a second finger mirrored
     * about where the drag began, so dragging away zooms in and towards zooms out.
     */
    private static final class Mouse extends MouseAdapter {
        boolean down, pinch;
        float px, py;

        private static void send(final int action, final int index, final int[] ids, final float[] xs, final float[] ys,
                                 final float scroll, final int buttons) {
            queue(new Runnable() {
                @Override
                public void run() {
                    MotionEvent e = new MotionEvent(action, index, ids, xs, ys, 0x1002, scroll, buttons);
                    if (action == MotionEvent.ACTION_SCROLL || action == MotionEvent.ACTION_HOVER_MOVE)
                        game.onGenericMotionEvent(e);
                    else game.onTouchEvent(e);
                }
            });
        }

        private void one(int action, java.awt.event.MouseEvent e) {
            send(action, 0, new int[]{0}, new float[]{e.getX()}, new float[]{e.getY()}, 0, MotionEvent.BUTTON_PRIMARY);
        }

        private void pinch(int action, int index, java.awt.event.MouseEvent e) {
            float x = e.getX(), y = e.getY();
            float ox = 2 * px - x, oy = 2 * py - y;
            send(action, index, new int[]{0, 1}, new float[]{ox, x}, new float[]{oy, y}, 0, MotionEvent.BUTTON_SECONDARY);
        }

        @Override
        public void mousePressed(java.awt.event.MouseEvent e) {
            surface.requestFocus();
            if (down || pinch) return;
            if (SwingUtilities.isLeftMouseButton(e) && (e.getModifiersEx() & InputEvent.CTRL_DOWN_MASK) == 0) {
                down = true;
                one(MotionEvent.ACTION_DOWN, e);
            } else {
                // The pinch starts with both fingers a little apart, around the pointer.
                pinch = true;
                px = e.getX() - 40;
                py = e.getY();
                float[] xs = {e.getX() - 80, e.getX()}, ys = {e.getY(), e.getY()};
                send(MotionEvent.ACTION_DOWN, 0, new int[]{0}, new float[]{xs[0]}, new float[]{ys[0]}, 0, 0);
                send(MotionEvent.ACTION_POINTER_DOWN, 1, new int[]{0, 1}, xs, ys, 0, 0);
            }
        }

        @Override
        public void mouseDragged(java.awt.event.MouseEvent e) {
            if (down) one(MotionEvent.ACTION_MOVE, e);
            else if (pinch) pinch(MotionEvent.ACTION_MOVE, 0, e);
        }

        @Override
        public void mouseMoved(java.awt.event.MouseEvent e) {
            send(MotionEvent.ACTION_HOVER_MOVE, 0, new int[]{0}, new float[]{e.getX()}, new float[]{e.getY()}, 0, 0);
        }

        @Override
        public void mouseReleased(java.awt.event.MouseEvent e) {
            if (down && SwingUtilities.isLeftMouseButton(e)) {
                down = false;
                one(MotionEvent.ACTION_UP, e);
            } else if (pinch) {
                pinch = false;
                pinch(MotionEvent.ACTION_POINTER_UP, 1, e);
                float x = e.getX(), y = e.getY();
                send(MotionEvent.ACTION_UP, 0, new int[]{0}, new float[]{2 * px - x}, new float[]{2 * py - y}, 0, 0);
            }
        }

        @Override
        public void mouseWheelMoved(MouseWheelEvent e) {
            float amount = (float) -e.getPreciseWheelRotation();
            if (amount == 0) return;
            send(MotionEvent.ACTION_SCROLL, 0, new int[]{0}, new float[]{e.getX()}, new float[]{e.getY()}, amount, 0);
        }
    }

    // ------------------------------------------------------------------ the keyboard

    private static final class Keys extends KeyAdapter {
        private final boolean[] held = new boolean[1024];

        @Override
        public void keyPressed(java.awt.event.KeyEvent e) {
            int k = e.getKeyCode();
            if (k == java.awt.event.KeyEvent.VK_F11
                    || k == java.awt.event.KeyEvent.VK_ENTER && (e.getModifiersEx() & InputEvent.ALT_DOWN_MASK) != 0) {
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        fullScreen();
                    }
                });
                return;
            }
            key(e, true);
        }

        @Override
        public void keyReleased(java.awt.event.KeyEvent e) {
            key(e, false);
        }

        private void key(java.awt.event.KeyEvent e, final boolean down) {
            final int code = android(e.getKeyCode());
            if (code == KeyEvent.KEYCODE_UNKNOWN) return;
            final boolean shift = e.isShiftDown(), ctrl = e.isControlDown();
            int slot = code & 1023;
            final int repeat = down && held[slot] ? 1 : 0;
            held[slot] = down;
            queue(new Runnable() {
                @Override
                public void run() {
                    KeyEvent ke = new KeyEvent(down ? KeyEvent.ACTION_DOWN : KeyEvent.ACTION_UP, code, repeat, shift, ctrl);
                    if (down) game.onKeyDown(code, ke);
                    else game.onKeyUp(code, ke);
                }
            });
        }

        private static int android(int vk) {
            if (vk >= java.awt.event.KeyEvent.VK_A && vk <= java.awt.event.KeyEvent.VK_Z)
                return KeyEvent.KEYCODE_A + (vk - java.awt.event.KeyEvent.VK_A);
            if (vk >= java.awt.event.KeyEvent.VK_0 && vk <= java.awt.event.KeyEvent.VK_9)
                return KeyEvent.KEYCODE_0 + (vk - java.awt.event.KeyEvent.VK_0);
            if (vk >= java.awt.event.KeyEvent.VK_NUMPAD0 && vk <= java.awt.event.KeyEvent.VK_NUMPAD9)
                return KeyEvent.KEYCODE_0 + (vk - java.awt.event.KeyEvent.VK_NUMPAD0);
            switch (vk) {
                case java.awt.event.KeyEvent.VK_ESCAPE: return KeyEvent.KEYCODE_ESCAPE;
                case java.awt.event.KeyEvent.VK_BACK_SPACE: return KeyEvent.KEYCODE_DEL;
                case java.awt.event.KeyEvent.VK_DELETE: return KeyEvent.KEYCODE_FORWARD_DEL;
                case java.awt.event.KeyEvent.VK_ENTER: return KeyEvent.KEYCODE_ENTER;
                case java.awt.event.KeyEvent.VK_SPACE: return KeyEvent.KEYCODE_SPACE;
                case java.awt.event.KeyEvent.VK_TAB: return KeyEvent.KEYCODE_TAB;
                case java.awt.event.KeyEvent.VK_UP: return KeyEvent.KEYCODE_DPAD_UP;
                case java.awt.event.KeyEvent.VK_DOWN: return KeyEvent.KEYCODE_DPAD_DOWN;
                case java.awt.event.KeyEvent.VK_LEFT: return KeyEvent.KEYCODE_DPAD_LEFT;
                case java.awt.event.KeyEvent.VK_RIGHT: return KeyEvent.KEYCODE_DPAD_RIGHT;
                case java.awt.event.KeyEvent.VK_MINUS: return KeyEvent.KEYCODE_MINUS;
                case java.awt.event.KeyEvent.VK_EQUALS: return KeyEvent.KEYCODE_EQUALS;
                case java.awt.event.KeyEvent.VK_PLUS: return KeyEvent.KEYCODE_PLUS;
                case java.awt.event.KeyEvent.VK_SUBTRACT: return KeyEvent.KEYCODE_NUMPAD_SUBTRACT;
                case java.awt.event.KeyEvent.VK_ADD: return KeyEvent.KEYCODE_NUMPAD_ADD;
                case java.awt.event.KeyEvent.VK_COMMA: return KeyEvent.KEYCODE_COMMA;
                case java.awt.event.KeyEvent.VK_PERIOD: return KeyEvent.KEYCODE_PERIOD;
                case java.awt.event.KeyEvent.VK_PAGE_UP: return KeyEvent.KEYCODE_PAGE_UP;
                case java.awt.event.KeyEvent.VK_PAGE_DOWN: return KeyEvent.KEYCODE_PAGE_DOWN;
                case java.awt.event.KeyEvent.VK_HOME: return KeyEvent.KEYCODE_MOVE_HOME;
                case java.awt.event.KeyEvent.VK_END: return KeyEvent.KEYCODE_MOVE_END;
                case java.awt.event.KeyEvent.VK_F1: return KeyEvent.KEYCODE_F1;
                case java.awt.event.KeyEvent.VK_F2: return KeyEvent.KEYCODE_F2;
                case java.awt.event.KeyEvent.VK_F12: return KeyEvent.KEYCODE_F12;
                default: return KeyEvent.KEYCODE_UNKNOWN;
            }
        }
    }

    // ------------------------------------------------------------------ screenshots and crashes

    private static void savePicture(android.graphics.Bitmap picture) {
        try {
            java.io.File dir = new java.io.File(System.getProperty("user.home"), "Pictures");
            if (!dir.isDirectory() && !dir.mkdirs()) dir = new java.io.File(System.getProperty("user.home"));
            String name = "ZombieCity-" + new java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
                    .format(new java.util.Date()) + ".png";
            java.io.File out = new java.io.File(dir, name);
            java.io.FileOutputStream os = new java.io.FileOutputStream(out);
            picture.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, os);
            os.close();
            game.world.say("Screenshot saved: " + out.getPath());
        } catch (Throwable t) {
            game.world.say("Couldn't save the screenshot");
        }
    }

    private static void recordCrashes() {
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread t, Throwable e) {
                java.io.StringWriter sw = new java.io.StringWriter();
                java.io.PrintWriter pw = new java.io.PrintWriter(sw);
                pw.println("Zombie City Sandbox " + PatchNotes.VERSION + " (desktop)");
                pw.println(System.getProperty("os.name") + " " + System.getProperty("os.version") + ", Java "
                        + System.getProperty("java.version"));
                Runtime r = Runtime.getRuntime();
                pw.println("Memory: " + ((r.totalMemory() - r.freeMemory()) >> 20) + " of " + (r.maxMemory() >> 20) + " MB");
                pw.println("Thread: " + t.getName());
                e.printStackTrace(pw);
                pw.flush();
                System.err.print(sw);
                try {
                    java.io.FileWriter out = new java.io.FileWriter(new java.io.File(android.content.Context.home(), "last_crash.txt"));
                    out.write(sw.toString());
                    out.close();
                } catch (Throwable ignored) {
                }
                try {
                    JOptionPane.showMessageDialog(frame, "The game closed unexpectedly.\nDetails were saved to "
                            + new java.io.File(android.content.Context.home(), "last_crash.txt"), "Zombie City Sandbox",
                            JOptionPane.ERROR_MESSAGE);
                } catch (Throwable ignored) {
                }
                System.exit(1);
            }
        });
    }
}
