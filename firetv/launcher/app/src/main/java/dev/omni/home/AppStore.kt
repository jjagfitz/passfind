package dev.omni.home

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri

/** A tile on the home grid. [pkg] is null when the app isn't installed yet. */
data class AppEntry(val token: String, val pkg: String?, val label: String)

/**
 * Installed apps plus the user's pinned list, stored as comma-separated tokens:
 * a package name, or "?Name" for a default app that isn't installed yet.
 */
class AppStore(private val ctx: Context) {
    private val pm = ctx.packageManager
    private val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun launchable(): List<AppEntry> {
        val seen = LinkedHashMap<String, AppEntry>()
        for (category in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
            for (ri in pm.queryIntentActivities(intent, 0)) {
                val pkg = ri.activityInfo.packageName
                if (pkg == ctx.packageName || pkg in seen) continue
                seen[pkg] = AppEntry(pkg, pkg, ri.loadLabel(pm).toString())
            }
        }
        return seen.values.sortedBy { it.label.lowercase() }
    }

    fun pinned(): List<AppEntry> {
        val tokens = storedTokens() ?: DEFAULTS.map { "?" + it.name }
        var apps: List<AppEntry>? = null
        val resolved = tokens.map { token ->
            if (token.startsWith("?")) resolveDefault(token.drop(1)) { apps ?: launchable().also { apps = it } }
            else token
        }
        if (resolved != tokens || storedTokens() == null) save(resolved)
        return resolved.map(::entryFor)
    }

    fun pinnedPackages(): Set<String> = storedTokens().orEmpty().filterNot { it.startsWith("?") }.toSet()

    /** Adds [pkg] to the end of the home grid, or removes it. Returns true if it is now pinned. */
    fun togglePin(pkg: String): Boolean {
        val tokens = (storedTokens() ?: pinned().map { it.token }).toMutableList()
        val added = !tokens.remove(pkg)
        if (added) tokens.add(pkg)
        save(tokens)
        return added
    }

    fun move(from: Int, to: Int) {
        val tokens = storedTokens()?.toMutableList() ?: return
        if (from !in tokens.indices || to !in tokens.indices) return
        tokens.add(to, tokens.removeAt(from))
        save(tokens)
    }

    /** The app's TV banner if it has one (true), otherwise its icon (false). */
    fun art(pkg: String): Pair<Drawable, Boolean>? = try {
        val banner = pm.getApplicationBanner(pkg)
            ?: pm.getLeanbackLaunchIntentForPackage(pkg)?.let { pm.getActivityBanner(it) }
        if (banner != null) banner to true else pm.getApplicationIcon(pkg) to false
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }

    fun launchIntent(pkg: String): Intent? =
        pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg)

    fun storeIntent(name: String): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("amzn://apps/android?s=" + Uri.encode(name)))

    private fun entryFor(token: String): AppEntry {
        if (token.startsWith("?")) return AppEntry(token, null, token.drop(1))
        return try {
            val info = pm.getApplicationInfo(token, 0)
            AppEntry(token, token, pm.getApplicationLabel(info).toString())
        } catch (e: PackageManager.NameNotFoundException) {
            AppEntry(token, null, token)
        }
    }

    private fun resolveDefault(name: String, apps: () -> List<AppEntry>): String {
        val default = DEFAULTS.firstOrNull { it.name == name } ?: return "?$name"
        return default.packages.firstOrNull { launchIntent(it) != null }
            ?: apps().firstOrNull { default.matches(it.label) }?.pkg
            ?: "?$name"
    }

    private fun storedTokens(): List<String>? =
        prefs.getString(KEY_PINNED, null)?.split(',')?.filter { it.isNotBlank() }

    private fun save(tokens: List<String>) {
        prefs.edit().putString(KEY_PINNED, tokens.joinToString(",")).apply()
    }

    private class Default(val name: String, val packages: List<String>, val matches: (String) -> Boolean)

    companion object {
        const val PREFS = "omni"
        private const val KEY_PINNED = "pinned"

        // Known Fire TV package names first; if none is installed, match by the app's label.
        private val DEFAULTS = listOf(
            Default("Netflix", listOf("com.netflix.ninja")) { it.equals("Netflix", true) },
            Default("HBO Max", listOf("com.wbd.stream", "com.hbo.hbonow")) {
                it.contains("HBO", true) || it.equals("Max", true)
            },
            Default("Paramount+", listOf("com.cbs.ott")) { it.contains("Paramount", true) },
            Default("Prime Video", listOf("com.amazon.firebat", "com.amazon.avod")) {
                it.contains("Prime Video", true)
            },
            Default("YouTube", listOf("com.amazon.firetv.youtube", "com.google.android.youtube.tv")) {
                it.equals("YouTube", true)
            },
            Default("Crunchyroll", listOf("com.crunchyroll.crunchyroid")) { it.contains("Crunchyroll", true) },
        )
    }
}
