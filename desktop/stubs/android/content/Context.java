package android.content;

import java.io.File;
import java.util.HashMap;
import java.util.Properties;

/** The desktop app's context: its folders in the user's home, its settings kept in a file there. */
public class Context {
    public static final int MODE_PRIVATE = 0;
    public static final String CLIPBOARD_SERVICE = "clipboard";
    private final ClipboardManager clipboard = new ClipboardManager();
    private final android.content.res.Resources res = new android.content.res.Resources();
    private final android.content.pm.PackageManager pm = new android.content.pm.PackageManager();
    private static File home;

    public static synchronized File home() {
        if (home == null) {
            String os = System.getProperty("os.name", "").toLowerCase();
            String appData = System.getenv("APPDATA");
            File base = os.contains("win") && appData != null ? new File(appData, "ZombieCitySandbox")
                    : os.contains("mac") ? new File(System.getProperty("user.home"), "Library/Application Support/ZombieCitySandbox")
                    : new File(System.getProperty("user.home"), ".zombiecitysandbox");
            base.mkdirs();
            home = base;
        }
        return home;
    }

    public Context getApplicationContext() { return this; }
    public String getPackageName() { return "com.instantaxtion.zombiesandbox"; }
    public android.content.pm.PackageManager getPackageManager() { return pm; }
    public android.content.res.Resources getResources() { return res; }
    public Object getSystemService(String n) { return CLIPBOARD_SERVICE.equals(n) ? clipboard : null; }

    public File getFilesDir() {
        File d = new File(home(), "files");
        d.mkdirs();
        return d;
    }

    public File getCacheDir() {
        File d = new File(home(), "cache");
        d.mkdirs();
        return d;
    }

    private static final HashMap<String, Prefs> PREFS = new HashMap<String, Prefs>();

    public SharedPreferences getSharedPreferences(String name, int mode) {
        synchronized (PREFS) {
            Prefs p = PREFS.get(name);
            if (p == null) {
                p = new Prefs(new File(home(), name + ".properties"));
                PREFS.put(name, p);
            }
            return p;
        }
    }

    /** Settings kept as text in a properties file: "i:" ints, "s:" strings and so on. */
    static final class Prefs implements SharedPreferences {
        private final File file;
        private final HashMap<String, Object> map = new HashMap<String, Object>();

        Prefs(File f) {
            file = f;
            if (!f.exists()) return;
            Properties p = new Properties();
            try {
                java.io.FileInputStream in = new java.io.FileInputStream(f);
                p.load(in);
                in.close();
            } catch (Exception e) {
                return;
            }
            for (String k : p.stringPropertyNames()) {
                String v = p.getProperty(k);
                if (v.length() < 2) continue;
                String body = v.substring(2);
                try {
                    switch (v.charAt(0)) {
                        case 'i': map.put(k, Integer.parseInt(body)); break;
                        case 'l': map.put(k, Long.parseLong(body)); break;
                        case 'f': map.put(k, Float.parseFloat(body)); break;
                        case 'b': map.put(k, Boolean.parseBoolean(body)); break;
                        default: map.put(k, body); break;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }

        private synchronized void save() {
            Properties p = new Properties();
            for (java.util.Map.Entry<String, Object> e : map.entrySet()) {
                Object v = e.getValue();
                char t = v instanceof Integer ? 'i' : v instanceof Long ? 'l' : v instanceof Float ? 'f' : v instanceof Boolean ? 'b' : 's';
                p.setProperty(e.getKey(), t + ":" + v);
            }
            try {
                File tmp = new File(file.getPath() + ".tmp");
                java.io.FileOutputStream out = new java.io.FileOutputStream(tmp);
                p.store(out, "Zombie City Sandbox");
                out.close();
                file.delete();
                tmp.renameTo(file);
            } catch (Exception ignored) {
            }
        }

        public synchronized int getInt(String k, int d) { Object v = map.get(k); return v instanceof Integer ? (Integer) v : d; }
        public synchronized long getLong(String k, long d) { Object v = map.get(k); return v instanceof Long ? (Long) v : v instanceof Integer ? (Integer) v : d; }
        public synchronized float getFloat(String k, float d) { Object v = map.get(k); return v instanceof Float ? (Float) v : d; }
        public synchronized boolean getBoolean(String k, boolean d) { Object v = map.get(k); return v instanceof Boolean ? (Boolean) v : d; }
        public synchronized String getString(String k, String d) { Object v = map.get(k); return v instanceof String ? (String) v : d; }
        public synchronized boolean contains(String k) { return map.containsKey(k); }
        public synchronized java.util.Map<String, ?> getAll() { return new HashMap<String, Object>(map); }

        public Editor edit() {
            final HashMap<String, Object> put = new HashMap<String, Object>();
            final java.util.HashSet<String> gone = new java.util.HashSet<String>();
            final boolean[] clear = {false};
            return new Editor() {
                public Editor putInt(String k, int v) { put.put(k, v); return this; }
                public Editor putLong(String k, long v) { put.put(k, v); return this; }
                public Editor putFloat(String k, float v) { put.put(k, v); return this; }
                public Editor putBoolean(String k, boolean v) { put.put(k, v); return this; }
                public Editor putString(String k, String v) { if (v == null) gone.add(k); else put.put(k, v); return this; }
                public Editor remove(String k) { gone.add(k); return this; }
                public Editor clear() { clear[0] = true; return this; }
                public void apply() { commit(); }
                public boolean commit() {
                    synchronized (Prefs.this) {
                        if (clear[0]) map.clear();
                        for (String k : gone) map.remove(k);
                        map.putAll(put);
                        save();
                    }
                    return true;
                }
            };
        }
    }
}
