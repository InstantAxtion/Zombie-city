package android.content.pm;
public class PackageManager {
    public static final int PERMISSION_GRANTED = 0;
    public static class NameNotFoundException extends Exception { }
    final PackageInfo info = new PackageInfo();
    public PackageManager() {
        info.firstInstallTime = info.lastUpdateTime = System.currentTimeMillis();
    }
    public PackageInfo getPackageInfo(String name, int flags) throws NameNotFoundException { return info; }
}
