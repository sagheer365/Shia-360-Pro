package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"
private const val META_PREFS_NAME = "shia360_appcheck_meta"
private const val KEY_HARNESS_TOKEN_RECEIVED = "harness_debug_token_received"

// Tracks whether App Check has been properly initialized in this process with a valid provider/token.
private val appCheckInstalledInProcess = AtomicBoolean(false)

/**
 * Configures Firebase App Check before any Compose UI, ViewModel, or Firebase AI Logic call.
 * Must be invoked from MainActivity.onCreate(savedInstanceState) with the launch Intent.
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        val appContext = context.applicationContext
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val prefs = appContext.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )
            val metaPrefs = appContext.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)

            if (!debugToken.isNullOrEmpty()) {
                // Synchronous commit() is required before DebugAppCheckProviderFactory initializes
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                metaPrefs.edit()
                    .putBoolean(KEY_HARNESS_TOKEN_RECEIVED, true)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else if (metaPrefs.getBoolean(KEY_HARNESS_TOKEN_RECEIVED, false) &&
                !prefs.getString(DEBUG_SECRET_KEY, null).isNullOrEmpty()
            ) {
                Log.d(TAG, "Using previously persisted App Check debug secret.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            appCheckInstalledInProcess.set(true)
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = appContext.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", appContext.packageName)
            if (resId != 0) {
                val siteKey = appContext.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    appCheckInstalledInProcess.set(true)
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

/**
 * Safely verifies (and installs if already provisioned) App Check for background WorkManager
 * jobs without prematurely initializing DebugAppCheckProviderFactory before MainActivity
 * delivers the FIREBASE_APPCHECK_DEBUG_TOKEN intent extra.
 */
fun ensureAppCheckReadyForBackgroundWorker(context: Context): Boolean {
    return try {
        val appContext = context.applicationContext
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }

        if (!BuildConfig.DEBUG) {
            if (!appCheckInstalledInProcess.get()) {
                configureAppCheck(appContext, null)
            }
            return appCheckInstalledInProcess.get()
        }

        // In DEBUG builds, only allow background Firebase AI calls when a real debug token
        // has been delivered by MainActivity.onCreate(intent) and persisted synchronously.
        val metaPrefs = appContext.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)
        if (!metaPrefs.getBoolean(KEY_HARNESS_TOKEN_RECEIVED, false)) {
            return false
        }
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val prefs = appContext.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )
        val hasPersistedSecret = !prefs.getString(DEBUG_SECRET_KEY, null).isNullOrBlank()
        if (!hasPersistedSecret) {
            return false
        }

        if (!appCheckInstalledInProcess.get()) {
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            appCheckInstalledInProcess.set(true)
        }
        true
    } catch (e: Exception) {
        Log.w(TAG, "Background App Check readiness check deferred: ${e.message}")
        false
    }
}
