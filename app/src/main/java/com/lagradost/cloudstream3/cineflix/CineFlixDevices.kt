package com.lagradost.cloudstream3.cineflix

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.os.Build
import android.widget.Toast
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.lagradost.cloudstream3.BuildConfig
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.ui.settings.Globals.TV
import com.lagradost.cloudstream3.ui.settings.Globals.isLayout
import java.io.File
import java.util.UUID

/** Registration inventory, not a remote logout or playback authorization mechanism. */
object CineFlixDevices {
    @Synchronized
    internal fun installationId(context: Context): String {
        val file = File(context.noBackupFilesDir, "cineflix-installation-id")
        val existing = runCatching { file.readText().trim() }.getOrNull()
        if (existing != null && runCatching { UUID.fromString(existing).toString() == existing }.getOrDefault(false)) return existing
        return UUID.randomUUID().toString().also { file.writeText(it) }
    }

    private fun register(activity: Activity, complete: (Boolean, Boolean) -> Unit) {
        try {
            FirebaseFunctions.getInstance().getHttpsCallable("registerDevice").call(mapOf(
                "id" to installationId(activity),
                "kind" to if (isLayout(TV)) "tv" else "mobile",
                "label" to (Build.MANUFACTURER + " " + Build.MODEL).take(80),
                "version" to BuildConfig.VERSION_NAME.take(32)
            )).addOnCompleteListener(activity) { task ->
                val limit = (task.exception as? FirebaseFunctionsException)?.code ==
                    FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED
                complete(task.isSuccessful, limit)
            }
        } catch (_: Exception) {
            complete(false, false)
        }
    }

    fun registerOnStartup(activity: Activity) {
        if (CineFlixCloud.hasSession(activity)) register(activity) { _, _ -> }
    }

    fun show(activity: Activity) {
        if (!CineFlixCloud.hasSession(activity) || activity.isFinishing || activity.isDestroyed) return
        register(activity) { success, limit ->
            if (!success && !limit) {
                Toast.makeText(activity, R.string.cineflix_devices_unavailable, Toast.LENGTH_LONG).show()
            } else {
                if (limit) Toast.makeText(activity, R.string.cineflix_devices_limit, Toast.LENGTH_LONG).show()
                list(activity)
            }
        }
    }

    private fun list(activity: Activity) {
        try {
            val ownId = installationId(activity)
            FirebaseFunctions.getInstance().getHttpsCallable("listDevices").call()
                .addOnCompleteListener(activity) { task ->
                    if (!task.isSuccessful || activity.isFinishing || activity.isDestroyed) {
                        if (!activity.isFinishing && !activity.isDestroyed) Toast.makeText(activity, R.string.cineflix_devices_unavailable, Toast.LENGTH_LONG).show()
                        return@addOnCompleteListener
                    }
                    val result = task.result?.data as? Map<*, *>
                    val rows = (result?.get("devices") as? List<*>)?.mapNotNull { it as? Map<*, *> }.orEmpty()
                    val names = rows.map { row ->
                        val label = (row["label"] as? String).orEmpty()
                        val kind = if (row["kind"] == "tv") "TV" else "Mobile"
                        val current = if (row["id"] == ownId) " • " + activity.getString(R.string.cineflix_device_current) else ""
                        "$label ($kind)$current"
                    }
                    val dialog = AlertDialog.Builder(activity).setTitle(R.string.cineflix_devices)
                        .setNegativeButton(android.R.string.cancel, null)
                    if (rows.isEmpty()) dialog.setMessage(R.string.cineflix_devices_empty)
                    else dialog.setItems(names.toTypedArray()) { _, index ->
                        val id = rows[index]["id"] as? String ?: return@setItems
                        if (id == ownId) return@setItems
                        AlertDialog.Builder(activity)
                            .setTitle(R.string.cineflix_device_remove)
                            .setMessage(R.string.cineflix_device_remove_description)
                            .setNegativeButton(android.R.string.cancel, null)
                            .setPositiveButton(android.R.string.ok) { _, _ ->
                                FirebaseFunctions.getInstance().getHttpsCallable("removeDevice")
                                    .call(mapOf("id" to id)).addOnCompleteListener(activity) { removal ->
                                        if (removal.isSuccessful) show(activity)
                                        else Toast.makeText(activity, R.string.cineflix_devices_unavailable, Toast.LENGTH_LONG).show()
                                    }
                            }.show()
                    }
                    dialog.show()
                }
        } catch (_: Exception) {
            Toast.makeText(activity, R.string.cineflix_devices_unavailable, Toast.LENGTH_LONG).show()
        }
    }
}
