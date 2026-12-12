package android.view;
import android.content.Context;
import android.graphics.drawable.Drawable;
public class View {
    public static final int VISIBLE = 0;
    public static final int GONE = 8;
    public static final int SYSTEM_UI_FLAG_LIGHT_STATUS_BAR = 0x00002000;
    public static final int SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR = 0x00000010;
    public View(Context ctx) {}
    public void setVisibility(int v) {}
    public void setTag(Object tag) {}
    public void setPadding(int l, int t, int r, int b) {}
    public void setBackground(Drawable bg) {}
    public void setBackgroundColor(int color) {}
    public void setElevation(float elevation) {}
    public void setClickable(boolean clickable) {}
    public void setFocusable(boolean focusable) {}
    public void setEnabled(boolean enabled) {}
    public boolean isEnabled() { return true; }
    public void setAlpha(float alpha) {}
    public void setSystemUiVisibility(int visibility) {}
    public ViewGroup.LayoutParams getLayoutParams() { return null; }
    public void setLayoutParams(ViewGroup.LayoutParams p) {}
    public void setOnClickListener(OnClickListener l) {}
    public void setOnApplyWindowInsetsListener(OnApplyWindowInsetsListener l) {}
    public interface OnClickListener { void onClick(View v); }
    public interface OnApplyWindowInsetsListener { WindowInsets onApplyWindowInsets(View v, WindowInsets insets); }
}
