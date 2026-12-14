package android.content.res;
public class Resources {
    final android.util.DisplayMetrics m = new android.util.DisplayMetrics();
    final Configuration c = new Configuration();
    public android.util.DisplayMetrics getDisplayMetrics() { return m; }
    public Configuration getConfiguration() { return c; }
}
