package dev.omni.home

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.TextView

object Tiles {
    fun make(
        activity: Activity,
        parent: ViewGroup,
        entry: AppEntry,
        store: AppStore,
        widthDp: Int,
        heightDp: Int,
        badge: Boolean = false,
    ): View {
        val density = activity.resources.displayMetrics.density
        val tile = activity.layoutInflater.inflate(R.layout.tile, parent, false)
        val margin = (12 * density).toInt()
        tile.layoutParams = GridLayout.LayoutParams().apply {
            width = (widthDp * density).toInt()
            height = (heightDp * density).toInt()
            setMargins(margin, margin, margin, margin)
        }
        val art = tile.findViewById<ImageView>(R.id.art)
        val label = tile.findViewById<TextView>(R.id.label)
        tile.findViewById<View>(R.id.badge).visibility = if (badge) View.VISIBLE else View.GONE
        tile.contentDescription = entry.label

        val drawable = entry.pkg?.let { store.art(it) }
        when {
            drawable == null -> {
                art.visibility = View.GONE
                label.text = activity.getString(R.string.not_installed).let { "${entry.label}\n$it" }
            }
            drawable.second -> {
                art.setImageDrawable(drawable.first)
                art.scaleType = ImageView.ScaleType.CENTER_CROP
                label.visibility = View.GONE
            }
            else -> {
                val pad = (heightDp * density / 5).toInt()
                art.setImageDrawable(drawable.first)
                art.scaleType = ImageView.ScaleType.FIT_CENTER
                art.setPadding(pad, pad / 2, pad, pad + pad / 2)
                label.text = entry.label
            }
        }
        tile.clipToOutline = true
        zoomOnFocus(tile, 1.08f)
        return tile
    }

    fun zoomOnFocus(view: View, scale: Float) {
        val lift = 12 * view.resources.displayMetrics.density
        view.setOnFocusChangeListener { v, focused ->
            v.animate()
                .scaleX(if (focused) scale else 1f)
                .scaleY(if (focused) scale else 1f)
                .translationZ(if (focused) lift else 0f)
                .setDuration(120)
                .start()
        }
    }
}
