package android.os;
public class Build {
    public static String MANUFACTURER = "Desktop", MODEL = System.getProperty("os.name", "PC");
    public static class VERSION {
        public static final int SDK_INT = 36;
        public static final String RELEASE = "Desktop";
    }
}
