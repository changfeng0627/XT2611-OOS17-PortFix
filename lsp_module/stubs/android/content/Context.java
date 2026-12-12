package android.content;
import android.content.res.Resources;
public class Context {
    public static final String BATTERY_SERVICE = "batterymanager";
    public static final int MODE_PRIVATE = 0;
    public Intent registerReceiver(BroadcastReceiver receiver, IntentFilter filter) { return null; }
    public Object getSystemService(String name) { return null; }
    public Resources getResources() { return null; }
    public SharedPreferences getSharedPreferences(String name, int mode) { return null; }
    public int getColor(int id) { return 0; }
}
