// ToggleWear Mini: starting the app.
//
// What to look for in this file:
//   1. Reading the mobile key              -> readKey()
//   2. Starting the SDK with a context     -> startLaunchDarkly()
//
// The flags are read in Store.kt. The screen is in StoreScreen.kt.

package com.example.ldsampleappandroid

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.launchdarkly.sdk.android.LDClient
import com.launchdarkly.sdk.android.LDConfig
import java.util.Properties
import kotlin.concurrent.thread

// Messages from this app are written to Logcat with this tag.
const val TAG = "ToggleWear"

// The values the screen shows. There is one Store for the whole app, so it
// is still there when Android makes a new activity (when the screen turns,
// for example).
val store = Store()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))

        // Start the SDK once, not every time Android makes a new activity.
        if (!store.started) {
            store.started = true
            startLaunchDarkly()
        }

        setContent {
            StoreScreen(store)
        }
    }

    private fun startLaunchDarkly() {
        // The mobile key comes from the secrets.properties file.
        val mobileKey = readKey("LD_MOBILE_KEY")
        if (mobileKey == null) {
            val message = "LD_MOBILE_KEY is not set. Add it to the secrets.properties file."
            Log.e(TAG, message)
            store.message = message
            return
        }

        // AutoEnvAttributes can add details about the app and the device to
        // every context. It is off here so that LaunchDarkly sees exactly
        // the context built in buildContext().
        //
        // evaluationReasons asks LaunchDarkly to also send the reason for
        // each flag value. The SDK leaves reasons out unless you ask.
        val config = LDConfig.Builder(LDConfig.Builder.AutoEnvAttributes.Disabled)
            .mobileKey(mobileKey)
            .evaluationReasons(true)
            .build()

        // init() waits for the first set of flag values, so it is called on
        // another thread. The screen is not frozen during the wait, and the
        // "Shop as" menu is locked until it is over.
        store.switching = true
        thread {
            // Start the SDK. It opens a streaming connection to LaunchDarkly,
            // and waits up to 5 seconds for the first set of flag values. The
            // first shopper (Guest) is the context it starts with.
            val ldClient = LDClient.init(application, config, buildContext(SHOPPERS[0]), 5)

            if (ldClient.isInitialized) {
                Log.i(TAG, "LaunchDarkly SDK successfully initialized!")
            } else {
                Log.e(TAG, "LaunchDarkly SDK failed to initialize. Flags will use fallback values.")
            }

            runOnUiThread {
                // Listen for flag changes, then show the values we have now.
                store.observeFlags()
                store.switching = false
                store.showEverything()
            }
        }
    }

    // Reads a value from app/src/main/res/raw/secrets.properties. The file is
    // looked up by name, so the app still builds when the file is missing.
    private fun readKey(name: String): String? {
        val file = resources.getIdentifier("secrets", "raw", packageName)
        if (file == 0) {
            return null
        }
        val properties = Properties()
        resources.openRawResource(file).use { properties.load(it) }
        return properties.getProperty(name)?.trim()?.ifEmpty { null }
    }
}
