package app.glassline.core.data

import java.security.MessageDigest
import java.security.SecureRandom

object PinHasher {
    private val random = SecureRandom()

    fun hashPin(pin: String): String {
        val salt = ByteArray(16).also(random::nextBytes)
        val saltHex = salt.joinToString("") { "%02x".format(it) }
        val digestHex = sha256Hex(saltHex + pin)
        return "v1:$saltHex:$digestHex"
    }

    fun verifyPin(pin: String, storedHash: String?): Boolean {
        if (storedHash.isNullOrBlank()) return false
        val parts = storedHash.split(':')
        if (parts.size != 3 || parts[0] != "v1") return false
        val expected = sha256Hex(parts[1] + pin)
        return MessageDigest.isEqual(
            expected.toByteArray(Charsets.UTF_8),
            parts[2].toByteArray(Charsets.UTF_8),
        )
    }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
