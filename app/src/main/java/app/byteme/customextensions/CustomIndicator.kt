package app.byteme.customextensions

import android.content.Context
import android.view.View
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import com.google.android.material.progressindicator.CircularProgressIndicator

class CustomIndicator(context: Context, private val constraintLayout: ConstraintLayout) {
    private var progressBar: CircularProgressIndicator

    init {
        progressBar = CircularProgressIndicator(context).apply {
            id = View.generateViewId()
            isIndeterminate = true
        }

        constraintLayout.addView(progressBar)

        ConstraintSet().apply {
            clone(constraintLayout)
            connect(progressBar.id, ConstraintSet.TOP, constraintLayout.id, ConstraintSet.TOP)
            connect(progressBar.id, ConstraintSet.BOTTOM, constraintLayout.id, ConstraintSet.BOTTOM)
            connect(progressBar.id, ConstraintSet.START, constraintLayout.id, ConstraintSet.START)
            connect(progressBar.id, ConstraintSet.END, constraintLayout.id, ConstraintSet.END)
            applyTo(constraintLayout)
        }
    }

    fun show() {
        progressBar.visibility = View.VISIBLE
        progressBar.bringToFront()
        constraintLayout.invalidate()
    }

    fun hide() {
        progressBar.visibility = View.GONE
    }
}
