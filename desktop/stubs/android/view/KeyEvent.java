package android.view;

public class KeyEvent {
    public static final int ACTION_DOWN = 0, ACTION_UP = 1;
    public static final int KEYCODE_UNKNOWN = 0, KEYCODE_BACK = 4, KEYCODE_0 = 7, KEYCODE_1 = 8, KEYCODE_2 = 9, KEYCODE_3 = 10, KEYCODE_4 = 11,
            KEYCODE_5 = 12, KEYCODE_6 = 13, KEYCODE_7 = 14, KEYCODE_8 = 15, KEYCODE_9 = 16,
            KEYCODE_DPAD_UP = 19, KEYCODE_DPAD_DOWN = 20, KEYCODE_DPAD_LEFT = 21, KEYCODE_DPAD_RIGHT = 22,
            KEYCODE_A = 29, KEYCODE_B = 30, KEYCODE_C = 31, KEYCODE_D = 32, KEYCODE_E = 33, KEYCODE_F = 34, KEYCODE_G = 35, KEYCODE_H = 36,
            KEYCODE_I = 37, KEYCODE_J = 38, KEYCODE_K = 39, KEYCODE_L = 40, KEYCODE_M = 41, KEYCODE_N = 42, KEYCODE_O = 43, KEYCODE_P = 44,
            KEYCODE_Q = 45, KEYCODE_R = 46, KEYCODE_S = 47, KEYCODE_T = 48, KEYCODE_U = 49, KEYCODE_V = 50, KEYCODE_W = 51, KEYCODE_X = 52,
            KEYCODE_Y = 53, KEYCODE_Z = 54, KEYCODE_COMMA = 55, KEYCODE_PERIOD = 56, KEYCODE_TAB = 61, KEYCODE_SPACE = 62,
            KEYCODE_ENTER = 66, KEYCODE_DEL = 67, KEYCODE_MINUS = 69, KEYCODE_EQUALS = 70, KEYCODE_PLUS = 81, KEYCODE_PAGE_UP = 92,
            KEYCODE_PAGE_DOWN = 93, KEYCODE_ESCAPE = 111, KEYCODE_FORWARD_DEL = 112, KEYCODE_MOVE_HOME = 122, KEYCODE_MOVE_END = 123,
            KEYCODE_F1 = 131, KEYCODE_F2 = 132, KEYCODE_F11 = 141, KEYCODE_F12 = 142,
            KEYCODE_NUMPAD_SUBTRACT = 156, KEYCODE_NUMPAD_ADD = 157;
    final int action, code, repeat;
    final boolean shift, ctrl;

    public KeyEvent(int action, int code) { this(action, code, 0, false, false); }

    public KeyEvent(int action, int code, int repeat, boolean shift, boolean ctrl) {
        this.action = action;
        this.code = code;
        this.repeat = repeat;
        this.shift = shift;
        this.ctrl = ctrl;
    }

    public int getAction() { return action; }
    public int getKeyCode() { return code; }
    public int getRepeatCount() { return repeat; }
    public boolean isShiftPressed() { return shift; }
    public boolean isCtrlPressed() { return ctrl; }
    public int getUnicodeChar() { return 0; }
}
