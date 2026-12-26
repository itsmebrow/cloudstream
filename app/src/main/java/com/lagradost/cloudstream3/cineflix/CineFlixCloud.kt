package com.lagradost.cloudstream3.cineflix

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import kotlinx.coroutines.launch
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.lagradost.cloudstream3.BuildConfig
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.ui.account.AccountSelectActivity2

/** Independent Firebase client. Never embed administrator credentials. */
object CineFlixCloud {
    private const val RELEASES = "https://github.com/itsmebrow/cloudstream/releases"

    private fun auth(context: Context): FirebaseAuth? = runCatching {
        val app = FirebaseApp.getApps(context).firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
            ?: FirebaseApp.initializeApp(context)
            ?: return null
        FirebaseAuth.getInstance(app)
    }.getOrNull()

    fun hasSession(context: Context): Boolean = auth(context)?.currentUser != null

    /** Returns true while the login gate owns the launcher screen. */
    fun requireLogin(activity: Activity): Boolean {
        val auth = auth(activity)
        if (auth == null) {
            if (BuildConfig.DEBUG) return false
            showLoginBackground(activity)
            AlertDialog.Builder(activity)
                .setTitle(R.string.cineflix_login)
                .setMessage(R.string.cineflix_cloud_unconfigured)
                .setCancelable(false)
                .setPositiveButton(android.R.string.ok) { _, _ -> activity.finish() }
                .show()
            return true
        }
        if (auth.currentUser != null) return false
        showLoginBackground(activity)

        val density = activity.resources.displayMetrics.density
        val email = EditText(activity).apply {
            setHint(R.string.cineflix_email)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            setSingleLine(true)
        }
        val password = EditText(activity).apply {
            setHint(R.string.cineflix_password)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setSingleLine(true)
            isSaveEnabled = false
        }
        val fields = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            val inset = (24 * density).toInt()
            setPadding(inset, 0, inset, 0)
            addView(email)
            addView(password)
        }
        val pairButton = android.widget.Button(activity).apply {
            setText(R.string.cineflix_pair_tv)
            visibility = if (CineFlixPairing.enabled(activity) && com.lagradost.cloudstream3.ui.settings.Globals.isLayout(com.lagradost.cloudstream3.ui.settings.Globals.TV)) android.view.View.VISIBLE else android.view.View.GONE
        }
        fields.addView(pairButton)
        val dialog = AlertDialog.Builder(activity)
            .setTitle(R.string.cineflix_login)
            .setView(fields)
            .setCancelable(false)
            .setPositiveButton(R.string.cineflix_login, null)
            .setNegativeButton(R.string.cineflix_signup, null)
            .setNeutralButton(R.string.cineflix_guest, null)
            .create()
        pairButton.setOnClickListener {
            dialog.dismiss()
            CineFlixPairing.showTv(activity, auth)
        }
        dialog.setOnShowListener {
            val buttons = listOf(
                dialog.getButton(AlertDialog.BUTTON_POSITIVE),
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE),
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL),
                pairButton
            )
            var guestAllowed = false
            var submitting = false
            fun refreshButtons() {
                buttons.forEach { it.isEnabled = !submitting }
                buttons[2].isEnabled = !submitting && guestAllowed
                buttons[2].visibility = if (guestAllowed) android.view.View.VISIBLE else android.view.View.GONE
            }
            refreshButtons()
            runCatching {
                FirebaseDatabase.getInstance().getReference("publicConfig/guestLoginEnabled").get()
                    .addOnCompleteListener { result ->
                        if (activity.isFinishing || activity.isDestroyed || !dialog.isShowing) return@addOnCompleteListener
                        guestAllowed = result.isSuccessful && result.result?.value != false
                        refreshButtons()
                    }
            }
            fun submit(task: () -> Task<AuthResult>) {
                if (submitting) return
                submitting = true
                refreshButtons()
                try {
                    // Activity-scoped listeners are removed at onStop, leaving the form disabled.
                    // Keep the completion callback across background/resume and reject destroyed hosts.
                    task().addOnCompleteListener { result ->
                        if (activity.isFinishing || activity.isDestroyed) return@addOnCompleteListener
                        if (result.isSuccessful && auth.currentUser != null) {
                            password.text?.clear()
                            dialog.dismiss()
                            activity.recreate()
                        } else {
                            submitting = false
                            refreshButtons()
                            Toast.makeText(activity, R.string.cineflix_auth_failed, Toast.LENGTH_LONG).show()
                        }
                    }
                } catch (_: Exception) {
                    submitting = false
                            refreshButtons()
                    Toast.makeText(activity, R.string.cineflix_auth_failed, Toast.LENGTH_LONG).show()
                }
            }
            fun emailAuth(signup: Boolean) {
                val address = email.text.toString().trim()
                val pass = password.text.toString()
                if (!android.util.Patterns.EMAIL_ADDRESS.matcher(address).matches() || pass.length < 6) {
                    Toast.makeText(activity, R.string.cineflix_auth_fields, Toast.LENGTH_SHORT).show()
                    return
                }
                submit {
                    if (signup) auth.createUserWithEmailAndPassword(address, pass)
                    else auth.signInWithEmailAndPassword(address, pass)
                }
            }
            buttons[0].setOnClickListener { emailAuth(false) }
            buttons[1].setOnClickListener { emailAuth(true) }
            buttons[2].setOnClickListener { if (guestAllowed) submit { auth.signInAnonymously() } }
        }
        dialog.show()
        return true
    }

    private fun showLoginBackground(activity: Activity) {
        // Provide a real first content frame so the platform splash can dismiss before login.
        activity.setContentView(android.widget.FrameLayout(activity).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
        })
    }

    fun signOut(context: Context) {
        val auth = auth(context) ?: return
        auth.signOut()
        AccountSelectActivity2.hasLoggedIn = false
        context.startActivity(Intent(context, AccountSelectActivity2::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
    }

    /** Read only once at MainActivity startup; no realtime listener or heartbeat. */
    fun checkStartupConfig(activity: ComponentActivity) {
        val uid = auth(activity)?.currentUser?.uid ?: return
        val ref = runCatching {
            FirebaseDatabase.getInstance().getReference("publicConfig")
        }.getOrNull() ?: return
        ref.get().addOnCompleteListener { task ->
            if (!task.isSuccessful || activity.isFinishing || activity.isDestroyed) return@addOnCompleteListener
            val data = task.result ?: return@addOnCompleteListener
            // Firebase's Activity-scoped completion listener is removed onStop.
            // Wait for a visible host, cancel on destruction, and reject stale sessions.
            activity.lifecycleScope.launch {
                activity.lifecycle.withResumed {
                    if (activity.isFinishing || activity.isDestroyed ||
                        auth(activity)?.currentUser?.uid != uid) return@withResumed
                    CineFlixOnlineControls.storeRepositories(activity, data.child("recommendedRepositories"))
                    if (data.child("statisticsEnabled").value == true) {
                        CineFlixOnlineControls.reportOpen(activity, uid)
                    }
                    val minimum = (data.child("minimumVersionCode").value as? Number)?.toLong() ?: 0L
                    if (!BuildConfig.DEBUG && minimum > BuildConfig.VERSION_CODE.toLong()) {
                        AlertDialog.Builder(activity)
                            .setTitle(R.string.cineflix_update_required)
                            .setMessage(R.string.cineflix_update_message)
                            .setCancelable(false)
                            .setPositiveButton(R.string.cineflix_open_releases, null)
                            .create().apply {
                                setOnShowListener {
                                    getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                                        runCatching { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES))) }
                                    }
                                }
                                show()
                            }
                        return@withResumed
                    }
                    val maintenance = data.child("maintenance")
                    if (maintenance.child("enabled").value == true) {
                        val message = (maintenance.child("message").value as? String)
                            ?.take(500)?.takeIf { it.isNotBlank() }
                            ?: activity.getString(R.string.cineflix_maintenance_message)
                        AlertDialog.Builder(activity)
                            .setTitle(R.string.cineflix_maintenance_title)
                            .setMessage(message)
                            .setCancelable(false)
                            .setPositiveButton(android.R.string.ok) { _, _ -> activity.finishAffinity() }
                            .show()
                        return@withResumed
                    }
                    if (data.child("devicesEnabled").value == true) {
                        CineFlixDevices.registerOnStartup(activity)
                    }
                    val notice = data.child("notice")
                    val id = (notice.child("id").value as? String)?.take(100).orEmpty()
                    val body = (notice.child("message").value as? String)?.take(2000).orEmpty()
                    val prefs = activity.getSharedPreferences("cineflix_notice", Context.MODE_PRIVATE)
                    if (notice.child("enabled").value == true && id.isNotBlank() && body.isNotBlank()
                        && prefs.getString("seen", null) != id) {
                        AlertDialog.Builder(activity)
                            .setTitle(R.string.cineflix_notice)
                            .setMessage(body)
                            .setPositiveButton(android.R.string.ok) { _, _ ->
                                prefs.edit().putString("seen", id).apply()
                            }.show()
                    }
                }
            }
        }
    }
}
