package app.byteme.customextensions

import android.view.View
import android.view.ViewGroup

fun ViewGroup.hideWhenEmpty() {
    visibility = if (childCount == 0) View.GONE else View.VISIBLE
    setOnHierarchyChangeListener(object : ViewGroup.OnHierarchyChangeListener {
        override fun onChildViewAdded(parent: View?, child: View?) { visibility = View.VISIBLE }
        override fun onChildViewRemoved(parent: View?, child: View?) {
            if (childCount == 0) visibility = View.GONE
        }
    })
}
