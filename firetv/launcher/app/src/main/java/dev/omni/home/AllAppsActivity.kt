package dev.omni.home

import android.app.Activity
import android.content.ActivityNotFoundException
import android.os.Bundle
import android.view.KeyEvent
import android.widget.GridLayout
import android.widget.Toast

class AllAppsActivity : Activity() {
    private lateinit var store: AppStore
    private lateinit var grid: GridLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_all_apps)
        store = AppStore(this)
        grid = findViewById(R.id.grid)
    }

    override fun onResume() {
        super.onResume()
        render(null)
    }

    private fun render(focusPkg: String?) {
        val pinned = store.pinnedPackages()
        grid.removeAllViews()
        for (entry in store.launchable()) {
            val pkg = entry.pkg ?: continue
            val tile = Tiles.make(this, grid, entry, store, 168, 94, badge = pkg in pinned)
            tile.setOnClickListener {
                val intent = store.launchIntent(pkg) ?: return@setOnClickListener
                try {
                    startActivity(intent)
                } catch (e: ActivityNotFoundException) {
                    Toast.makeText(this, getString(R.string.cant_open, entry.label), Toast.LENGTH_SHORT).show()
                }
            }
            tile.setOnKeyListener { _, code, event ->
                if (code != KeyEvent.KEYCODE_MENU) return@setOnKeyListener false
                if (event.action == KeyEvent.ACTION_UP) {
                    val added = store.togglePin(pkg)
                    Toast.makeText(this, if (added) R.string.pinned else R.string.unpinned, Toast.LENGTH_SHORT).show()
                    render(pkg)
                }
                true
            }
            grid.addView(tile)
            if (pkg == focusPkg) tile.requestFocus()
        }
        if (focusPkg == null && grid.childCount > 0) grid.getChildAt(0).requestFocus()
    }
}
