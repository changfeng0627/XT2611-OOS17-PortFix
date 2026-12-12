package android.widget;
import android.content.Context;
public abstract class CompoundButton extends TextView {
    public CompoundButton(Context ctx) { super(ctx); }
    public void setChecked(boolean checked) {}
    public boolean isChecked() { return false; }
    public void setOnCheckedChangeListener(OnCheckedChangeListener l) {}
    public interface OnCheckedChangeListener { void onCheckedChanged(CompoundButton buttonView, boolean isChecked); }
}
