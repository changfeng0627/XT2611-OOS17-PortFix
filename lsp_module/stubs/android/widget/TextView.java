package android.widget;
import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
public class TextView extends View {
    public TextView(Context ctx) { super(ctx); }
    public void setText(CharSequence text) {}
    public void setTextColor(int color) {}
    public void setTextSize(int unit, float size) {}
    public void setTypeface(Typeface tf) {}
    public void setGravity(int gravity) {}
    public void setMinWidth(int minPixels) {}
    public void setMinHeight(int minPixels) {}
    public void setIncludeFontPadding(boolean includepad) {}
    public void setLetterSpacing(float letterSpacing) {}
    public void setLineSpacing(float add, float mult) {}
}
