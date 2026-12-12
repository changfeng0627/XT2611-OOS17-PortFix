package android.app;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
public abstract class Activity extends Context {
    protected void onCreate(Bundle savedInstanceState) {}
    public void setContentView(View view) {}
    public Window getWindow() { return null; }
    public final void runOnUiThread(Runnable action) {}
}
