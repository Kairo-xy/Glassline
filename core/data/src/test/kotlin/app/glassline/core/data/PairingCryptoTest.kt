package app.glassline.core.data

import app.glassline.core.model.GlassThemeMode
import app.glassline.core.model.LauncherSettings
import app.glassline.core.model.PairingBundle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.AEADBadTagException

class PairingCryptoTest {

    @Test
    fun encryptAndDecryptWithMatchingPinSucceeds() {
        val pin = PairingCrypto.generatePairingPin()
        assertEquals(6, pin.length)

        val bundle = PairingBundle(
            exportedAtEpochMs = 1_764_300_000_000L,
            deviceName = "Pixel 9",
            settings = LauncherSettings(
                themeMode = GlassThemeMode.DARK,
                glassIntensity = 0.77f,
            ),
        )

        val qrPayload = PairingCrypto.encryptBundle(bundle, pin)
        assertTrue(PairingCrypto.isValidPairingPayload(qrPayload))

        val decrypted = PairingCrypto.decryptBundle(qrPayload, pin)
        assertEquals(bundle, decrypted)
    }

    @Test(expected = AEADBadTagException::class)
    fun decryptWithWrongPinFailsAuthentication() {
        val bundle = PairingBundle(
            exportedAtEpochMs = 1_764_300_000_000L,
            deviceName = "Pixel 9",
            settings = LauncherSettings(),
        )
        val qrPayload = PairingCrypto.encryptBundle(bundle, "123456")
        PairingCrypto.decryptBundle(qrPayload, "654321")
    }
}
