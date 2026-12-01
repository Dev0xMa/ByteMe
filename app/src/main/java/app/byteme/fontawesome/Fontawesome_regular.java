package app.byteme.fontawesome;

import android.content.Context;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.widget.TextView;

public class Fontawesome_regular extends TextView {
    public Fontawesome_regular(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        init();
    }

    public Fontawesome_regular(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public Fontawesome_regular(Context context) {
        super(context);
        init();
    }

    private void init() {

        Typeface tf = Typeface.createFromAsset(getContext().getAssets(),
                "fa-regular-400.ttf");
        setTypeface(tf);
    }
}
