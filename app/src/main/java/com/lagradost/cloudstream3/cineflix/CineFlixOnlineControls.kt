package com.lagradost.cloudstream3.cineflix

import android.content.Context
import com.google.firebase.database.DataSnapshot
import com.google.firebase.functions.FirebaseFunctions
import org.json.JSONArray
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Cached recommendations, not automatic extension installation. Opt-in daily statistics. */
object CineFlixOnlineControls {
    private const val PREFS = "cineflix_online_controls"
    private const val REPOS = "recommended_repositories"
    private val pending = mutableSetOf<String>()

    private fun safeUrl(value: String): Boolean = value.length <= 500 && runCatching {
        val uri = URI(value)
        uri.scheme.equals("https", true) && !uri.host.isNullOrBlank() &&
            uri.userInfo == null && uri.fragment == null
    }.getOrDefault(false)

    fun storeRepositories(context: Context, snapshot: DataSnapshot) {
        val urls = snapshot.children.mapNotNull { it.value as? String }
            .filter(::safeUrl).distinct().take(5)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(REPOS, JSONArray(urls).toString()).apply()
    }

    fun recommendedRepositories(context: Context): List<String> = runCatching {
        val json = JSONArray(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(REPOS, "[]") ?: "[]")
        (0 until json.length()).map { json.getString(it) }.filter(::safeUrl).distinct().take(5)
    }.getOrDefault(emptyList())

    fun reportOpen(context: Context, uid: String) {
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
        val key = "reported_$uid"
        if (prefs.getString(key, null) == day) return
        synchronized(pending) { if (!pending.add(key)) return }
        try {
            FirebaseFunctions.getInstance().getHttpsCallable("reportAppOpen")
                .call(mapOf("installationId" to CineFlixDevices.installationId(app)))
                .addOnCompleteListener { result ->
                    synchronized(pending) { pending.remove(key) }
                    if (result.isSuccessful) {
                        val value = result.result?.data as? Map<*, *>
                        val serverDay = value?.get("day") as? String
                        if (value?.get("accepted") == true && serverDay != null) {
                            prefs.edit().putString(key, serverDay).apply()
                        }
                    }
                }
        } catch (_: Exception) {
            synchronized(pending) { pending.remove(key) }
        }
    }
}
