package android.content;
public class ClipData {
    public CharSequence label, text;
    public static ClipData newPlainText(CharSequence l, CharSequence t) { ClipData c = new ClipData(); c.label = l; c.text = t; return c; }
    public int getItemCount() { return 1; }
    public Item getItemAt(int i) { return new Item(text); }
    public static class Item {
        final CharSequence t;
        Item(CharSequence t) { this.t = t; }
        public CharSequence getText() { return t; }
        public CharSequence coerceToText(Context c) { return t; }
    }
}
