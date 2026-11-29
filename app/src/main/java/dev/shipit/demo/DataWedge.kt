package dev.shipit.demo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.core.content.ContextCompat

data class ScanIntent(
    val data: String,
    val labelType: String,
)

object DataWedge {
    const val PACKAGE = "com.symbol.datawedge"
    const val SCAN_ACTION = "dev.shipit.datawedgevsmlkit.SCAN"
    const val EXTRA_DATA = "com.symbol.datawedge.data_string"
    const val EXTRA_LABEL_TYPE = "com.symbol.datawedge.label_type"

    private const val API_ACTION = "com.symbol.datawedge.api.ACTION"
    private const val EXTRA_SOFT_SCAN =
        "com.symbol.datawedge.api.SOFT_SCAN_TRIGGER"
    private const val EXTRA_SET_CONFIG =
        "com.symbol.datawedge.api.SET_CONFIG"
    private const val DELIVERY_BROADCAST = 2

    fun isInstalled(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo(PACKAGE, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun register(
        context: Context,
        onScan: (ScanIntent) -> Unit,
    ): BroadcastReceiver {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                onScan(intent.toScanIntent())
            }
        }
        val filter = IntentFilter(SCAN_ACTION)
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            Variant.RECEIVER_FLAGS,
        )
        return receiver
    }

    fun startSoftScan(context: Context) {
        val trigger = Intent(API_ACTION)
            .putExtra(EXTRA_SOFT_SCAN, "START_SCANNING")
        context.sendBroadcast(trigger)
    }

    fun createProfile(context: Context) {
        val profileName = "ShipItScanBench-${Variant.LABEL}"
        val plugins = arrayListOf(
            barcodePlugin(),
            intentPlugin(),
            keystrokePlugin(),
        )
        val profile = Bundle()
        profile.putString("PROFILE_NAME", profileName)
        profile.putString("PROFILE_ENABLED", "true")
        profile.putString("CONFIG_MODE", "CREATE_IF_NOT_EXIST")
        profile.putParcelableArrayList("PLUGIN_CONFIG", plugins)
        profile.putParcelableArray(
            "APP_LIST",
            arrayOf(appEntry(context.packageName)),
        )
        val request = Intent(API_ACTION)
            .putExtra(EXTRA_SET_CONFIG, profile)
        context.sendBroadcast(request)
    }

    private fun barcodePlugin(): Bundle {
        val params = Bundle()
        params.putString("scanner_input_enabled", "true")
        params.putString("scanner_selection", "auto")
        return plugin("BARCODE", params)
    }

    private fun intentPlugin(): Bundle {
        val params = Bundle()
        params.putString("intent_output_enabled", "true")
        params.putString("intent_action", SCAN_ACTION)
        params.putInt("intent_delivery", DELIVERY_BROADCAST)
        return plugin("INTENT", params)
    }

    private fun keystrokePlugin(): Bundle {
        val params = Bundle()
        params.putString("keystroke_output_enabled", "false")
        return plugin("KEYSTROKE", params)
    }

    private fun plugin(name: String, params: Bundle): Bundle {
        val plugin = Bundle()
        plugin.putString("PLUGIN_NAME", name)
        plugin.putString("RESET_CONFIG", "true")
        plugin.putBundle("PARAM_LIST", params)
        return plugin
    }

    private fun appEntry(packageName: String): Bundle {
        val app = Bundle()
        app.putString("PACKAGE_NAME", packageName)
        app.putStringArray("ACTIVITY_LIST", arrayOf("*"))
        return app
    }

    private fun Intent.toScanIntent(): ScanIntent {
        return ScanIntent(
            data = getStringExtra(EXTRA_DATA).orEmpty(),
            labelType = getStringExtra(EXTRA_LABEL_TYPE).orEmpty(),
        )
    }
}
