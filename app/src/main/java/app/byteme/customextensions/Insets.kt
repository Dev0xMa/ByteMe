package app.byteme.customextensions

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

fun View.applySystemBarsPadding(top: Boolean = true) {
    val start = paddingLeft
    val initialTop = paddingTop
    val end = paddingRight
    val bottom = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        v.setPadding(
            start + bars.left,
            initialTop + if (top) bars.top else 0,
            end + bars.right,
            bottom + bars.bottom
        )
        insets
    }
}
