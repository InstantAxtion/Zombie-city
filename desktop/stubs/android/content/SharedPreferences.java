package android.content;
public interface SharedPreferences {
    int getInt(String k, int d);
    long getLong(String k, long d);
    float getFloat(String k, float d);
    boolean getBoolean(String k, boolean d);
    String getString(String k, String d);
    boolean contains(String k);
    java.util.Map<String, ?> getAll();
    Editor edit();

    interface Editor {
        Editor putInt(String k, int v);
        Editor putLong(String k, long v);
        Editor putFloat(String k, float v);
        Editor putBoolean(String k, boolean v);
        Editor putString(String k, String v);
        Editor remove(String k);
        Editor clear();
        void apply();
        boolean commit();
    }
}
