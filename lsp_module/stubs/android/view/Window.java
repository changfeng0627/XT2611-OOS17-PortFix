package android.view;
public abstract class Window {
    public abstract void setStatusBarColor(int color);
    public abstract void setNavigationBarColor(int color);
    public abstract View getDecorView();
    public void setDecorFitsSystemWindows(boolean decorFitsSystemWindows) {}
}
