package com.chibipet

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.view.accessibility.AccessibilityEvent

/**
 * Provides only global navigation actions. It never retrieves window content,
 * node trees, typed text, passwords, or screen contents.
 */
class ChibiAccessibilityService : AccessibilityService() {
    private var foregroundPackage: String? = null

    private val commandReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (isFinancialOrSensitiveApp(foregroundPackage)) return
            when (intent?.action) {
                ACTION_GO_HOME -> performGlobalAction(GLOBAL_ACTION_HOME)
                ACTION_GO_BACK -> performGlobalAction(GLOBAL_ACTION_BACK)
                ACTION_OPEN_RECENTS -> performGlobalAction(GLOBAL_ACTION_RECENTS)
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        val filter = IntentFilter().apply {
            addAction(ACTION_GO_HOME)
            addAction(ACTION_GO_BACK)
            addAction(ACTION_OPEN_RECENTS)
        }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(commandReceiver, filter, RECEIVER_NOT_EXPORTED)
        else registerReceiver(commandReceiver, filter)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Package identity only; do not inspect event text or window content.
        foregroundPackage = event?.packageName?.toString()
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        try { unregisterReceiver(commandReceiver) } catch (_: Exception) { }
        super.onDestroy()
    }

    private fun isFinancialOrSensitiveApp(packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return true
        val p = packageName.lowercase()
        val blockedFragments = listOf(
            "bank", "bca", "bni", "bri", "mandiri", "btn", "bsi", "cimb",
            "danamon", "permata", "jago", "blu", "seabank", "neo",
            "gopay", "gojek", "dana", "ovo", "shopee", "linkaja", "grab", "tokopedia", "paylater",
            "wallet", "payment", "finance", "fintech", "investment",
            "bibit", "bareksa", "ajaib", "stockbit", "kredivo", "akulaku", "modalku", "indodax", "pintu", "pluang"
        )
        return blockedFragments.any { p.contains(it) }
    }

    companion object {
        const val ACTION_GO_HOME = "com.chibipet.action.GO_HOME"
        const val ACTION_GO_BACK = "com.chibipet.action.GO_BACK"
        const val ACTION_OPEN_RECENTS = "com.chibipet.action.OPEN_RECENTS"
    }
}