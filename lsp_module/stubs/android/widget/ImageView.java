package android.widget;
import android.content.Context;
import android.graphics.PorterDuff;
import android.view.View;
public class ImageView extends View {
    public enum ScaleType { CENTER_INSIDE }
    public ImageView(Context c) { super(c); }
    public void setImageResource(int resId) {}
    public void setColorFilter(int color, PorterDuff.Mode mode) {}
    public void setScaleType(ScaleType scaleType) {}
}
