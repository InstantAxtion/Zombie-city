package android.graphics;

public class Typeface {
    public static final int NORMAL = 0, BOLD = 1, ITALIC = 2, BOLD_ITALIC = 3;
    public static final Typeface DEFAULT = new Typeface(false), DEFAULT_BOLD = new Typeface(true),
            SANS_SERIF = DEFAULT, MONOSPACE = DEFAULT;
    final boolean bold;

    Typeface(boolean bold) { this.bold = bold; }

    public static Typeface create(Typeface family, int style) {
        return (style & BOLD) != 0 ? DEFAULT_BOLD : DEFAULT;
    }

    public static Typeface defaultFromStyle(int style) { return create(DEFAULT, style); }
}
