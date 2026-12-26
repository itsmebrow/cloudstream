package com.lagradost.cloudstream3.cineflix

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/** Local development only; register the generated token privately in the new Firebase project. */
object CineFlixAppCheck {
    fun initialize(context: Context) {
        runCatching {
            val app = FirebaseApp.getApps(context).firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
                ?: FirebaseApp.initializeApp(context) ?: return
            FirebaseAppCheck.getInstance(app)
                .installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
        }.onFailure {
            // Do not block offline playback or expose attestation details.
            android.util.Log.w("CineFlixAppCheck", "App Check initialization failed")
        }
    }
}
