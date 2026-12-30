package com.chibipet

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSafetyPolicyTest {
    @Test
    fun blocksKnownIndonesianBankAndPaymentPackages() {
        listOf(
            "com.bca", "com.bni.mobile", "id.co.bri.brimo",
            "id.dana", "com.gojek.app", "com.shopee.id",
            "com.grabtaxi.passenger", "com.kredivo"
        ).forEach { packageName ->
            assertTrue("$packageName must be blocked", AppSafetyPolicy.isFinancialOrSensitivePackage(packageName))
        }
    }

    @Test
    fun allowsOrdinaryNonFinancialApps() {
        listOf(
            "com.google.android.youtube", "com.whatsapp",
            "org.mozilla.firefox", "com.spotify.music"
        ).forEach { packageName ->
            assertFalse("$packageName should remain available", AppSafetyPolicy.isFinancialOrSensitivePackage(packageName))
        }
    }

    @Test
    fun blocksUnknownOrMissingForegroundPackageByDefault() {
        assertTrue(AppSafetyPolicy.isFinancialOrSensitivePackage(null))
        assertTrue(AppSafetyPolicy.isFinancialOrSensitivePackage(""))
        assertTrue(AppSafetyPolicy.isFinancialOrSensitivePackage("   "))
    }
}
