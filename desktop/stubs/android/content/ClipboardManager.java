package android.content;

/** The desktop's own clipboard. */
public class ClipboardManager {
    public void setPrimaryClip(ClipData c) {
        try {
            java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new java.awt.datatransfer.StringSelection(String.valueOf(c.text)), null);
        } catch (Exception ignored) {
        }
    }

    public boolean hasPrimaryClip() { return getPrimaryClip() != null; }

    public ClipData getPrimaryClip() {
        try {
            Object o = java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().getData(java.awt.datatransfer.DataFlavor.stringFlavor);
            return o == null ? null : ClipData.newPlainText("text", o.toString());
        } catch (Exception e) {
            return null;
        }
    }
}
