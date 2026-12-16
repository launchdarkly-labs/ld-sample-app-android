// ToggleWear Mini: sample data and the LaunchDarkly calls.
//
// What to look for in this file:
//   1. Building a context                  -> buildContext()
//   2. Listening for flag changes          -> observeFlags()
//   3. Reading flag values                 -> showAnnouncement(), showEarlyAccess(), showProducts()
//   4. Switching to a different context    -> switchShopper()
//   5. Finding out why a flag has its value -> showFlags(), describeReason()
//   6. Sending a custom event              -> addToCart()

package com.example.ldsampleappandroid

import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.DrawableRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.launchdarkly.sdk.EvaluationReason
import com.launchdarkly.sdk.LDContext
import com.launchdarkly.sdk.LDValue
import com.launchdarkly.sdk.android.LDClient
import com.launchdarkly.sdk.android.LaunchDarklyException
import com.launchdarkly.sdk.json.JsonSerialization
import org.json.JSONObject
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// Sample data
// ---------------------------------------------------------------------------

data class Shopper(
    val key: String,
    val name: String,
    val role: String,
    val tier: String,
    val anonymous: Boolean,
)

data class Product(
    val name: String,
    val price: Int,                  // whole US dollars
    @param:DrawableRes val image: Int,
    val earlyAccess: Boolean,
    val memberPrice: Int? = null,    // null when there is no member price
)

// One row of the flag table.
data class FlagRow(val key: String, val value: String, val reason: String)

// The people you can "shop as". The first one (Guest) starts selected.
val SHOPPERS = listOf(
    Shopper(key = "guest", name = "Guest", role = "shopper", tier = "none", anonymous = true),
    Shopper(key = "alex-rivera", name = "Alex Rivera", role = "shopper", tier = "gold", anonymous = false),
    Shopper(key = "diane-whitaker", name = "Diane Whitaker", role = "shopper", tier = "platinum", anonymous = false),
    Shopper(key = "megan-caldwell", name = "Megan Caldwell", role = "beta", tier = "none", anonymous = false),
    Shopper(key = "chris-donovan", name = "Chris Donovan", role = "developer", tier = "none", anonymous = false),
)

val PRODUCTS = listOf(
    Product(name = "ToggleWear Hoodie", price = 68, image = R.drawable.hoodie, earlyAccess = true),
    Product(name = "ToggleWear Tee", price = 34, image = R.drawable.tee, earlyAccess = true),
    Product(name = "Bucket Hat", price = 34, image = R.drawable.bucket_hat, earlyAccess = true),
    Product(name = "Checkerboard Socks", price = 18, image = R.drawable.socks, earlyAccess = true),
    Product(name = "ToggleWear Cap", price = 32, image = R.drawable.cap, earlyAccess = false),
    Product(name = "Enamel Mug Set", price = 28, image = R.drawable.mugs, earlyAccess = false),
    Product(name = "Sticker Pack", price = 12, image = R.drawable.stickers, earlyAccess = false),
    Product(name = "Canvas Tote", price = 24, image = R.drawable.tote, earlyAccess = false),
)

// ---------------------------------------------------------------------------
// LaunchDarkly
// ---------------------------------------------------------------------------

// A context tells LaunchDarkly who a flag is being evaluated for.
// Targeting rules match on its attributes (here: role and tier).
fun buildContext(shopper: Shopper): LDContext {
    return LDContext.builder(shopper.key)
        .kind("user")
        .name(shopper.name)
        .anonymous(shopper.anonymous)
        .set("role", shopper.role)
        .set("tier", shopper.tier)
        .build()
}

// The values the screen shows. Compose draws a part of the screen again when
// a value it uses changes, so the functions below only have to set these.
class Store {
    var started = false                               // true once MainActivity has started the SDK

    var shopper by mutableStateOf(SHOPPERS[0])
    var switching by mutableStateOf(false)            // true while the menu is locked
    var message by mutableStateOf<String?>(null)      // a problem to show in the bar at the top

    var announcementOffer by mutableStateOf("free-shipping")
    var earlyAccessDrop by mutableStateOf(false)
    var memberPricing by mutableStateOf(false)
    var products by mutableStateOf(PRODUCTS)

    var context by mutableStateOf("")                 // the current context, as JSON

    // The rows of the flag table. They start with the fallback values.
    var flags by mutableStateOf(
        listOf(
            FlagRow("announcementOffer", "free-shipping", ""),
            FlagRow("earlyAccessDrop", "false", ""),
            FlagRow("memberPricing", "false", ""),
        ),
    )

    val changeLog = mutableStateListOf<String>()      // newest first
    val eventLog = mutableStateListOf<String>()       // newest first

    // The flag values we saw last, for the change log.
    private val lastValues = mutableMapOf<String, LDValue>()

    // Listen for flag changes. Each listener runs when someone changes that
    // flag in LaunchDarkly and the change affects the current context. The
    // SDK calls the listeners on the main thread.
    fun observeFlags() {
        val ldClient = client() ?: return

        ldClient.registerFeatureFlagListener("announcementOffer") { showAnnouncement() }
        ldClient.registerFeatureFlagListener("earlyAccessDrop") { showEarlyAccess() }
        ldClient.registerFeatureFlagListener("memberPricing") { showProducts() }

        // This listener hears about every flag change. We use it for the
        // flag table and the log. The log starts from the values the flags
        // have now.
        lastValues.putAll(ldClient.allFlags())
        ldClient.registerAllFlagsListener { flagKeys ->
            showFlags()
            logChanges(flagKeys)
        }
    }

    // Tell LaunchDarkly we are now a different shopper. The SDK fetches the
    // flag values for the new context, then we show them.
    fun switchShopper(newShopper: Shopper) {
        val ldClient = client() ?: return
        shopper = newShopper

        // Lock the menu until this switch finishes. Two switches at the same
        // time could finish in the wrong order and show the wrong shopper.
        switching = true

        // identify() returns at once. The wait for it to finish is on
        // another thread, so the screen is not frozen during it.
        thread {
            try {
                ldClient.identify(buildContext(newShopper)).get(5, TimeUnit.SECONDS)
            } catch (e: Exception) {
                // If LaunchDarkly cannot be reached, identify() does not
                // finish. The flags then use their fallback values.
                Log.e(TAG, "LaunchDarkly could not switch shoppers. Using fallback values. ($e)")
            }
            // The values above belong to the screen, so they are set on the
            // main thread.
            Handler(Looper.getMainLooper()).post {
                switching = false
                showEverything()
            }
        }
    }

    fun showEverything() {
        showAnnouncement()
        showEarlyAccess()
        showProducts()
        showContext()
        showFlags()
    }

    // --- Flag: announcementOffer (string) ----------------------------------

    fun showAnnouncement() {
        // The second argument is the fallback value, used when the flag does
        // not exist or LaunchDarkly cannot be reached.
        announcementOffer = client()?.stringVariation("announcementOffer", "free-shipping") ?: "free-shipping"
    }

    // --- Flag: earlyAccessDrop (boolean) -----------------------------------

    fun showEarlyAccess() {
        earlyAccessDrop = client()?.boolVariation("earlyAccessDrop", false) ?: false
    }

    // --- Flag: memberPricing (boolean) -------------------------------------

    fun showProducts() {
        memberPricing = client()?.boolVariation("memberPricing", false) ?: false

        // Members pay 15% less.
        products = PRODUCTS.map { product ->
            product.copy(memberPrice = if (memberPricing) (product.price * 0.85).roundToInt() else null)
        }
    }

    // --- Custom event: add-to-cart -----------------------------------------

    // Sends a custom event to LaunchDarkly. Metrics count these events, so
    // you can measure what a flag change does to your shoppers.
    fun addToCart(product: Product) {
        val ldClient = client() ?: return

        // "add-to-cart" is the event key. A metric in LaunchDarkly listens
        // for this key. The data is optional and can be any JSON. The SDK
        // adds the current context to the event.
        ldClient.trackData("add-to-cart", LDValue.buildObject().put("product", product.name).build())

        val time = DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date())
        eventLog.add(0, "$time  add-to-cart: ${product.name}")
    }

    // --- "What LaunchDarkly sees" panel ------------------------------------

    fun showContext() {
        val json = JsonSerialization.serialize(buildContext(shopper))
        context = JSONObject(json).toString(2)
    }

    fun showFlags() {
        val ldClient = client() ?: return

        // stringVariation() and boolVariation() give only the value. The
        // detail calls also give the reason for the value, such as which
        // rule matched.
        val announcementOffer = ldClient.stringVariationDetail("announcementOffer", "free-shipping")
        val earlyAccessDrop = ldClient.boolVariationDetail("earlyAccessDrop", false)
        val memberPricing = ldClient.boolVariationDetail("memberPricing", false)

        flags = listOf(
            FlagRow("announcementOffer", announcementOffer.value, describeReason(announcementOffer.reason)),
            FlagRow("earlyAccessDrop", earlyAccessDrop.value.toString(), describeReason(earlyAccessDrop.reason)),
            FlagRow("memberPricing", memberPricing.value.toString(), describeReason(memberPricing.reason)),
        )
    }

    // `flagKeys` has the key of each flag that has a new value. The SDK
    // does not say what the value was before, so we remember the last value
    // of each flag ourselves.
    private fun logChanges(flagKeys: List<String>) {
        val ldClient = client() ?: return
        val values = ldClient.allFlags()
        val time = DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date())

        for (key in flagKeys.sorted()) {
            val value = values[key] ?: LDValue.ofNull()
            val previous = lastValues.put(key, value)

            // The first value of a flag is not a change, and a switch can
            // report a flag whose value is the same as before.
            if (previous == null || previous == value) {
                continue
            }
            changeLog.add(0, "$time  $key: ${describe(previous)} → ${describe(value)}")
        }
    }

    // LDClient.get() throws when the SDK has not been started: in the first
    // moments of the app, and when there is no mobile key.
    private fun client(): LDClient? {
        return try {
            LDClient.get()
        } catch (e: LaunchDarklyException) {
            null
        }
    }
}

// A reason has a kind, and a rule index or an error kind when they apply.
// The kinds you will see most are:
//   OFF          the flag is off
//   FALLTHROUGH  the flag is on, and no rule matched: the default rule
//   RULE_MATCH   a targeting rule matched
//   ERROR        the flag could not be evaluated, so you got the fallback
fun describeReason(reason: EvaluationReason?): String {
    return when (reason?.kind) {
        null -> ""
        EvaluationReason.Kind.RULE_MATCH -> "RULE_MATCH (rule ${reason.ruleIndex + 1})"
        EvaluationReason.Kind.ERROR -> "ERROR (${reason.errorKind})"
        else -> reason.kind.toString()
    }
}

// Flag values arrive as LDValue, which can hold any JSON type.
fun describe(value: LDValue): String {
    return if (value.isString) value.stringValue() else value.toJsonString()
}
