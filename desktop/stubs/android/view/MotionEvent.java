package android.view;

public class MotionEvent {
    public static final int ACTION_DOWN = 0, ACTION_UP = 1, ACTION_MOVE = 2, ACTION_CANCEL = 3, ACTION_OUTSIDE = 4,
            ACTION_POINTER_DOWN = 5, ACTION_POINTER_UP = 6, ACTION_HOVER_MOVE = 7, ACTION_SCROLL = 8, ACTION_MASK = 0xFF,
            AXIS_VSCROLL = 9, AXIS_HSCROLL = 10, BUTTON_PRIMARY = 1, BUTTON_SECONDARY = 2, BUTTON_TERTIARY = 4;
    final int action, index, source, buttons;
    final float[] xs, ys;
    final int[] ids;
    final float scroll;
    final long time;

    /** (Desktop) A pointer event: the action, which pointer it's about, and where each pointer is. */
    public MotionEvent(int action, int index, int[] ids, float[] xs, float[] ys, int source, float scroll, int buttons) {
        this.action = action;
        this.index = index;
        this.ids = ids;
        this.xs = xs;
        this.ys = ys;
        this.source = source;
        this.scroll = scroll;
        this.buttons = buttons;
        time = System.nanoTime() / 1000000L;
    }

    public int getAction() { return action | (index << 8); }
    public int getActionMasked() { return action; }
    public int getActionIndex() { return index; }
    public int getPointerCount() { return xs.length; }
    public int getPointerId(int i) { return ids[i]; }
    public int findPointerIndex(int id) {
        for (int i = 0; i < ids.length; i++) if (ids[i] == id) return i;
        return -1;
    }
    public float getX() { return xs[0]; }
    public float getY() { return ys[0]; }
    public float getX(int i) { return xs[i]; }
    public float getY(int i) { return ys[i]; }
    public float getRawX() { return xs[0]; }
    public float getRawY() { return ys[0]; }
    public int getSource() { return source; }
    public boolean isFromSource(int s) { return (source & s) == s; }
    public float getAxisValue(int axis) { return axis == AXIS_VSCROLL ? scroll : 0; }
    public int getButtonState() { return buttons; }
    public long getEventTime() { return time; }
    public int getToolType(int i) { return 3; }
}
