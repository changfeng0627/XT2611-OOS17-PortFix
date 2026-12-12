package android.view;
import android.content.Context;
public abstract class ViewGroup extends View {
    public ViewGroup(Context ctx) { super(ctx); }
    public static class LayoutParams {
        public static final int MATCH_PARENT = -1;
        public static final int WRAP_CONTENT = -2;
        public int width;
        public int height;
        public LayoutParams(int w, int h) { width = w; height = h; }
    }
    public static class MarginLayoutParams extends LayoutParams {
        public int leftMargin, topMargin, rightMargin, bottomMargin;
        public MarginLayoutParams(int w, int h) { super(w, h); }
        public void setMargins(int l, int t, int r, int b) {}
    }
    public View findViewWithTag(Object tag) { return null; }
    public void addView(View child) {}
    public void addView(View child, int index) {}
    public void addView(View child, LayoutParams params) {}
}
