package com.lagradost.cloudstream3.cineflix

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.functions.FirebaseFunctions
import com.lagradost.cloudstream3.BuildConfig
import com.lagradost.cloudstream3.R
import qrcode.QRCode
import java.util.Locale

/** Gated until the dedicated backend and App Check provider are configured. */
object CineFlixPairing {
    fun enabled(context: Context) = context.resources.getBoolean(R.bool.cineflix_tv_pairing_enabled)

    private fun alive(activity: Activity) = !activity.isFinishing && !activity.isDestroyed

    private fun toast(activity: Activity, message: Int) {
        if (alive(activity)) Toast.makeText(activity, message, Toast.LENGTH_LONG).show()
    }

    fun showTv(activity: Activity, auth: FirebaseAuth) {
        if (!enabled(activity) || !alive(activity)) return
        val handler = Handler(Looper.getMainLooper())
        val fields = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (24 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
        }
        val qr = ImageView(activity)
        val codeText = TextView(activity).apply {
            textSize = 26f
            gravity = android.view.Gravity.CENTER
            setTextIsSelectable(true)
        }
        fields.addView(qr, LinearLayout.LayoutParams(-1, (180 * activity.resources.displayMetrics.density).toInt()))
        fields.addView(codeText)
        fields.addView(TextView(activity).apply { setText(R.string.cineflix_pair_wait) })
        var closed = false
        var success = false
        val dialog = AlertDialog.Builder(activity).setTitle(R.string.cineflix_pair_tv)
            .setView(fields).setNegativeButton(android.R.string.cancel, null).create()
        dialog.setOnDismissListener {
            closed = true
            handler.removeCallbacksAndMessages(null)
            if (alive(activity)) activity.recreate()
        }
        fun fail() {
            if (!closed && alive(activity)) {
                toast(activity, R.string.cineflix_pair_failed)
                dialog.dismiss()
            }
        }
        dialog.show()
        try {
            val functions = FirebaseFunctions.getInstance()
            functions.getHttpsCallable("createTvPairing").call(mapOf(
                "id" to CineFlixDevices.installationId(activity),
                "label" to (Build.MANUFACTURER + " " + Build.MODEL).take(80),
                "version" to BuildConfig.VERSION_NAME.take(32)
            )).addOnCompleteListener(activity) { created ->
                if (closed || !alive(activity)) return@addOnCompleteListener
                val data = if (created.isSuccessful) created.result?.data as? Map<*, *> else null
                val code = data?.get("code") as? String
                val secret = data?.get("secret") as? String
                if (code == null || secret == null) { fail(); return@addOnCompleteListener }
                codeText.text = code
                runCatching {
                    QRCode.ofRoundedSquares().withColor(Color.BLACK).withBackgroundColor(Color.WHITE)
                        .build(code).render().nativeImage() as Bitmap
                }.onSuccess { qr.setImageBitmap(it) }
                val deadline = SystemClock.elapsedRealtime() + 300000L
                val poll = object : Runnable {
                    override fun run() {
                        if (closed || !alive(activity) || success) return
                        if (SystemClock.elapsedRealtime() >= deadline) { fail(); return }
                        functions.getHttpsCallable("pollTvPairing").call(mapOf("code" to code, "secret" to secret))
                            .addOnCompleteListener(activity) { result ->
                                if (closed || !alive(activity)) return@addOnCompleteListener
                                val row = if (result.isSuccessful) result.result?.data as? Map<*, *> else null
                                when (row?.get("status")) {
                                    "pending" -> handler.postDelayed(this, 5000)
                                    "approved" -> {
                                        val token = row["token"] as? String
                                        if (token == null) { fail(); return@addOnCompleteListener }
                                        auth.signInWithCustomToken(token).addOnCompleteListener(activity) { login ->
                                            if (!closed && alive(activity)) {
                                                if (login.isSuccessful) { success = true; dialog.dismiss() }
                                                else fail()
                                            }
                                        }
                                    }
                                    else -> fail()
                                }
                            }
                    }
                }
                handler.postDelayed(poll, 5000)
            }
        } catch (_: Exception) { fail() }
    }

    fun approveOnPhone(activity: Activity) {
        if (!enabled(activity) || !alive(activity)) return
        val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull() ?: return
        val user = auth.currentUser ?: return
        user.reload().addOnCompleteListener(activity) { reload ->
            if (!alive(activity)) return@addOnCompleteListener
            if (!reload.isSuccessful) { toast(activity, R.string.cineflix_pair_failed); return@addOnCompleteListener }
            if (!user.isEmailVerified) {
                AlertDialog.Builder(activity).setMessage(R.string.cineflix_pair_verified)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.cineflix_pair_send_verification) { _, _ ->
                        if (!user.isAnonymous) user.sendEmailVerification().addOnCompleteListener(activity) {
                            toast(activity, if (it.isSuccessful) R.string.cineflix_pair_verification_sent else R.string.cineflix_pair_failed)
                        }
                    }.show()
                return@addOnCompleteListener
            }
            val field = EditText(activity).apply { setSingleLine(true); setHint(R.string.cineflix_pair_code) }
            AlertDialog.Builder(activity).setTitle(R.string.cineflix_pair_tv).setView(field)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok) { _, _ ->
                    val code = field.text.toString().trim().uppercase(Locale.ROOT)
                    if (!Regex("^[0-9A-F]{12}$").matches(code)) { toast(activity, R.string.cineflix_pair_failed); return@setPositiveButton }
                    val functions = FirebaseFunctions.getInstance()
                    functions.getHttpsCallable("previewTvPairing").call(mapOf("code" to code))
                        .addOnCompleteListener(activity) { preview ->
                            if (!alive(activity)) return@addOnCompleteListener
                            val row = if (preview.isSuccessful) preview.result?.data as? Map<*, *> else null
                            val label = row?.get("label") as? String
                            if (label.isNullOrBlank()) { toast(activity, R.string.cineflix_pair_failed); return@addOnCompleteListener }
                            AlertDialog.Builder(activity).setTitle(R.string.cineflix_pair_approve)
                                .setMessage(activity.getString(R.string.cineflix_pair_confirm, label))
                                .setNegativeButton(android.R.string.cancel, null)
                                .setPositiveButton(R.string.cineflix_pair_approve) { _, _ ->
                                    functions.getHttpsCallable("approveTvPairing").call(mapOf("code" to code))
                                        .addOnCompleteListener(activity) { approved ->
                                            toast(activity, if (approved.isSuccessful) R.string.cineflix_pair_approved else R.string.cineflix_pair_failed)
                                        }
                                }.show()
                        }
                }.show()
        }
    }
}
