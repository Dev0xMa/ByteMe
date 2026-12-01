package app.byteme.fontawesome;

import android.content.Context;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.widget.TextView;

public class Fontawesome_solid extends TextView {
    public Fontawesome_solid(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        init();
    }

    public Fontawesome_solid(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public Fontawesome_solid(Context context) {
        super(context);
        init();
    }

    private void init() {

        Typeface tf = Typeface.createFromAsset(getContext().getAssets(),
                "fa-solid-900.ttf");
        setTypeface(tf);
    }
}
