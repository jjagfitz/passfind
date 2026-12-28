package dev.omni.home

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent

/**
 * Fire OS sends the Home button to Amazon's launcher no matter what. This service watches for
 * Amazon's home activity coming to the front and immediately opens Omni Home instead.
 * It only listens to window changes from the launcher package and reads no screen content.
 */
class HomeRedirectService : AccessibilityService() {
    private var home: StockHome.Target? = null
    private var lastRedirect = 0L

    override fun onServiceConnected() {
        val target = StockHome.target(this) ?: return
        home = target
        serviceInfo = serviceInfo.apply { packageNames = arrayOf(target.pkg) }
        Log.i(TAG, "watching ${target.pkg} ${target.classes}")
        if (rootInActiveWindow?.packageName == target.pkg) redirect("service start")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val target = home ?: return
        if (event.packageName?.toString() != target.pkg) return
        val cls = event.className?.toString() ?: return
        Log.d(TAG, "launcher window: $cls")
        if (cls in target.classes) redirect(cls)
    }

    override fun onInterrupt() = Unit

    private fun redirect(reason: String) {
        if (Redirect.isPaused(this)) return
        val now = SystemClock.uptimeMillis()
        if (now - lastRedirect < 1500) return
        lastRedirect = now
        Log.i(TAG, "redirect: $reason")
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        )
    }

    private companion object {
        const val TAG = "OmniHome"
    }
}

/** Amazon's own home screen, found the same way the system finds it. */
object StockHome {
    class Target(val pkg: String, val classes: Set<String>, val component: ComponentName)

    private val IGNORED = setOf("android", "com.android.settings", "com.android.tv.settings")

    fun target(ctx: Context): Target? {
        val homes = ctx.packageManager
            .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
            .filter { it.activityInfo.packageName != ctx.packageName && it.activityInfo.packageName !in IGNORED }
        val best = homes.firstOrNull { it.activityInfo.packageName == "com.amazon.tv.launcher" }
            ?: homes.maxByOrNull { it.priority }
            ?: return null
        val pkg = best.activityInfo.packageName
        val classes = homes.filter { it.activityInfo.packageName == pkg }
            .flatMap { listOfNotNull(it.activityInfo.name, it.activityInfo.targetActivity) }
            .toSet()
        return Target(pkg, classes, ComponentName(pkg, best.activityInfo.name))
    }
}

/** Lets "Amazon Home" on the grid reach the stock screen for a few minutes. */
object Redirect {
    private const val KEY = "paused_until"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(AppStore.PREFS, Context.MODE_PRIVATE)

    fun pause(ctx: Context, millis: Long) =
        prefs(ctx).edit().putLong(KEY, System.currentTimeMillis() + millis).apply()

    fun resume(ctx: Context) = prefs(ctx).edit().remove(KEY).apply()

    fun isPaused(ctx: Context) = System.currentTimeMillis() < prefs(ctx).getLong(KEY, 0)
}
