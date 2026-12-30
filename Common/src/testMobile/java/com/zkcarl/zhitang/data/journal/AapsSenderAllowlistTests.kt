package com.zkcarl.zhitang.data.journal

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AapsSenderAllowlistTests {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun acceptsOfficialAapsPackagesExactly() {
        assertTrue(AapsSenderAllowlist.isAllowedPackage("info.nightscout.androidaps"))
        assertTrue(AapsSenderAllowlist.isAllowedPackage("info.nightscout.client"))
        assertTrue(AapsSenderAllowlist.isAllowedPackage("info.nightscout.androidaps.nsclient"))
        assertTrue(AapsSenderAllowlist.isAllowedPackage("info.nightscout.androidaps.pumpcontrol"))
        assertTrue(AapsSenderAllowlist.isAllowedPackage("info.nightscout.aaps"))
        assertTrue(AapsSenderAllowlist.isAllowedPackage("org.nightscout.insulin"))
    }

    @Test
    fun rejectsPrefixedForksAndUnrelatedPackages() {
        assertFalse(AapsSenderAllowlist.isAllowedPackage("info.nightscout.androidaps.fork"))
        assertFalse(AapsSenderAllowlist.isAllowedPackage("org.nightscout.custom"))
        assertFalse(AapsSenderAllowlist.isAllowedPackage("info.nightscout.malware"))
        assertFalse(AapsSenderAllowlist.isAllowedPackage(null))
        assertFalse(AapsSenderAllowlist.isAllowedPackage(""))
        assertFalse(AapsSenderAllowlist.isAllowedPackage("com.malware.fakeaaps"))
        assertFalse(AapsSenderAllowlist.isAllowedPackage("com.zkcarl.zhitang"))
    }

    @Test
    fun exactPackagesSetHasNoPrefixes() {
        for (pkg in AapsSenderAllowlist.exactPackages) {
            assertFalse(pkg.endsWith("."))
            assertTrue(pkg.contains('.'))
        }
    }

    @Test
    fun certDigestRequiredEvenForExactPackage() {
        assertFalse(
            AapsSenderAllowlist.isTrustedPackageAndCert(
                context,
                "info.nightscout.androidaps",
                emptyList()
            )
        )
        val fakeCert = "a".repeat(64)
        assertFalse(
            AapsSenderAllowlist.isTrustedPackageAndCert(
                context,
                "info.nightscout.androidaps",
                listOf(fakeCert)
            )
        )
    }

    @Test
    fun userPinnedCertIsTrusted() {
        val pkg = "info.nightscout.androidaps"
        val cert = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
        AapsSenderAllowlist.removeUserTrusted(context, pkg)
        assertTrue(AapsSenderAllowlist.addUserTrusted(context, pkg, cert))
        assertTrue(
            AapsSenderAllowlist.isTrustedPackageAndCert(context, pkg, listOf(cert.uppercase()))
        )
        AapsSenderAllowlist.removeUserTrusted(context, pkg, cert)
        assertFalse(
            AapsSenderAllowlist.isTrustedPackageAndCert(context, pkg, listOf(cert))
        )
    }

    @Test
    fun userCanPinNonBuiltinPackageExplicitly() {
        val pkg = "info.nightscout.androidaps.fork"
        val cert = "fedcba9876543210fedcba9876543210fedcba9876543210fedcba9876543210"
        assertFalse(AapsSenderAllowlist.isAllowedPackage(pkg))
        AapsSenderAllowlist.removeUserTrusted(context, pkg)
        assertTrue(AapsSenderAllowlist.addUserTrusted(context, pkg, cert))
        assertTrue(
            AapsSenderAllowlist.isTrustedPackageAndCert(context, pkg, listOf(cert))
        )
        AapsSenderAllowlist.removeUserTrusted(context, pkg)
    }
}
