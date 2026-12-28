package dev.omni.home

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.view.View
import android.widget.GridLayout
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var store: AppStore
    private lateinit var grid: GridLayout
    private var entries: List<AppEntry> = emptyList()
    private var movingIndex = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        store = AppStore(this)
        grid = findViewById(R.id.grid)

        bind(R.id.btn_inputs) { showInputs() }
        bind(R.id.btn_apps) { startActivity(Intent(this, AllAppsActivity::class.java)) }
        bind(R.id.btn_settings) { openSettings() }
        bind(R.id.btn_stock) { openStockHome() }
    }

    override fun onResume() {
        super.onResume()
        Redirect.resume(this)
        val focusedTile = (0 until grid.childCount).firstOrNull { grid.getChildAt(it).isFocused }
        render(focusedTile ?: if (currentFocus == null) 0 else -1)
    }

    override fun onPause() {
        super.onPause()
        if (movingIndex >= 0) movingIndex = -1
    }

    private fun bind(id: Int, action: () -> Unit) {
        val view = findViewById<View>(id)
        view.setOnClickListener { action() }
        Tiles.zoomOnFocus(view, 1.06f)
    }

    private fun render(focus: Int = -1) {
        entries = store.pinned()
        grid.removeAllViews()
        // Six or fewer apps: 3 big columns. More: 4 smaller columns, scrolling past 8.
        val wide = entries.size > 6
        grid.columnCount = if (wide) 4 else 3
        entries.forEachIndexed { i, entry ->
            val tile = if (wide) Tiles.make(this, grid, entry, store, 184, 104) else Tiles.make(this, grid, entry, store, 240, 135)
            tile.isActivated = i == movingIndex
            tile.setOnClickListener { open(entry) }
            tile.setOnKeyListener { _, code, event ->
                if (code != KeyEvent.KEYCODE_MENU) return@setOnKeyListener false
                if (event.action == KeyEvent.ACTION_UP) startMoving(i)
                true
            }
            grid.addView(tile)
        }
        if (focus in entries.indices) grid.getChildAt(focus).requestFocus()
    }

    // While a tile is being moved, arrows swap it with its neighbour and Select/Back/Menu drop it.
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (movingIndex < 0) return super.dispatchKeyEvent(event)
        val delta = when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> -1
            KeyEvent.KEYCODE_DPAD_RIGHT -> 1
            KeyEvent.KEYCODE_DPAD_UP -> -grid.columnCount
            KeyEvent.KEYCODE_DPAD_DOWN -> grid.columnCount
            else -> 0
        }
        if (delta != 0) {
            if (event.action == KeyEvent.ACTION_DOWN) moveBy(delta)
        } else if (event.action == KeyEvent.ACTION_UP && event.keyCode in DROP_KEYS) {
            val at = movingIndex
            movingIndex = -1
            render(at)
        }
        return true
    }

    private fun startMoving(index: Int) {
        movingIndex = index
        render(index)
        Toast.makeText(this, R.string.moving, Toast.LENGTH_SHORT).show()
    }

    private fun moveBy(delta: Int) {
        val to = (movingIndex + delta).coerceIn(0, entries.lastIndex)
        if (to == movingIndex) return
        store.move(movingIndex, to)
        movingIndex = to
        render(to)
    }

    @Deprecated("Home screen: Back does nothing")
    override fun onBackPressed() = Unit

    private fun open(entry: AppEntry) {
        val intent = entry.pkg?.let { store.launchIntent(it) } ?: store.storeIntent(entry.label)
        tryStart(intent, entry.label)
    }

    private fun showInputs() {
        val tim = getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager
        val inputs = tim?.tvInputList.orEmpty()
            .filter { it.type == TvInputInfo.TYPE_HDMI && it.parentId == null && !it.isHidden(this) }
        val labels = inputs.map { (it.loadCustomLabel(this) ?: it.loadLabel(this)).toString() } +
            getString(R.string.input_settings)
        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(R.string.choose_input)
            .setItems(labels.toTypedArray()) { _, which ->
                val input = inputs.getOrNull(which)
                if (input == null) openSettings()
                else tryStart(Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(input.id)), labels[which])
            }
            .show()
    }

    private fun openSettings() {
        val fallback = store.launchIntent("com.amazon.tv.settings.v2")
        if (!tryStart(Intent(Settings.ACTION_SETTINGS), null) && fallback != null) tryStart(fallback, getString(R.string.settings))
    }

    private fun openStockHome() {
        val home = StockHome.target(this) ?: return
        Redirect.pause(this, 5 * 60_000L)
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setComponent(home.component)
        if (tryStart(intent, getString(R.string.stock_home))) {
            Toast.makeText(this, R.string.stock_paused, Toast.LENGTH_SHORT).show()
        } else {
            Redirect.resume(this)
        }
    }

    private fun tryStart(intent: Intent, label: String?): Boolean = try {
        startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        if (label != null) Toast.makeText(this, getString(R.string.cant_open, label), Toast.LENGTH_SHORT).show()
        false
    } catch (e: SecurityException) {
        if (label != null) Toast.makeText(this, getString(R.string.cant_open, label), Toast.LENGTH_SHORT).show()
        false
    }

    private companion object {
        val DROP_KEYS = setOf(
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_MENU,
        )
    }
}
