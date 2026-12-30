package com.chibipet

import java.util.Locale

/**
 * Conservative package-name gate for apps Chibi Pet must not launch or navigate.
 * This is a best-effort guard, not a complete financial-app classifier.
 */
object AppSafetyPolicy {
    private val blockedPackageFragments = listOf(
        "bank", "bca", "bni", "bri", "mandiri", "btn", "bsi", "cimb",
        "danamon", "permata", "jago", "blu", "seabank", "neo", "btpn",
        "ocbc", "hsbc", "maybank", "panin", "uob", "dbs", "citibank",
        "standardchartered", "superbank", "allobank", "bankraya", "motionbank",
        "gopay", "gojek", "dana", "ovo", "shopee", "linkaja", "grab",
        "tokopedia", "mwallet", "paylater", "wallet", "payment", "finance",
        "fintech", "investment", "bibit", "bareksa", "ajaib", "stockbit",
        "kredivo", "akulaku", "modalku", "indodax", "pintu", "pluang"
    )

    fun isFinancialOrSensitivePackage(packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return true
        val normalized = packageName.lowercase(Locale.ROOT)
        return blockedPackageFragments.any(normalized::contains)
    }
}
