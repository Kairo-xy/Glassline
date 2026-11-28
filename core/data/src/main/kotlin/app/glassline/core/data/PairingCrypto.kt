package app.glassline.core.data

import app.glassline.core.model.PairingBundle
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object PairingCrypto {
    private const val PREFIX = "GL1:"
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val PBKDF2_ITERATIONS = 65_536
    private const val KEY_BITS = 256

    private val secureRandom = SecureRandom()
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun generatePairingPin(): String {
        val code = 100_000 + secureRandom.nextInt(900_000)
        return code.toString()
    }

    fun encryptBundle(bundle: PairingBundle, pin: String): String {
        require(pin.length == 6 && pin.all { it.isDigit() }) {
            "Pairing PIN must be 6 digits"
        }
        val jsonBytes = json.encodeToString(bundle).toByteArray(Charsets.UTF_8)
        val compressed = gzip(jsonBytes)

        val salt = ByteArray(SALT_BYTES).also(secureRandom::nextBytes)
        val iv = ByteArray(IV_BYTES).also(secureRandom::nextBytes)
        val key = deriveKey(pin, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(PREFIX.toByteArray(Charsets.UTF_8))
        val ciphertext = cipher.doFinal(compressed)

        val packet = ByteArray(SALT_BYTES + IV_BYTES + ciphertext.size)
        System.arraycopy(salt, 0, packet, 0, SALT_BYTES)
        System.arraycopy(iv, 0, packet, SALT_BYTES, IV_BYTES)
        System.arraycopy(ciphertext, 0, packet, SALT_BYTES + IV_BYTES, ciphertext.size)

        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(packet)
    }

    fun isValidPairingPayload(qrContent: String): Boolean =
        qrContent.startsWith(PREFIX) && qrContent.length > PREFIX.length + 32

    fun decryptBundle(qrContent: String, pin: String): PairingBundle {
        require(qrContent.startsWith(PREFIX)) { "Unsupported Glassline pairing format" }
        require(pin.length == 6 && pin.all { it.isDigit() }) { "Pairing PIN must be 6 digits" }

        val encoded = qrContent.removePrefix(PREFIX)
        val packet = Base64.getUrlDecoder().decode(encoded)
        require(packet.size > SALT_BYTES + IV_BYTES + 16) { "Corrupted pairing packet" }

        val salt = packet.copyOfRange(0, SALT_BYTES)
        val iv = packet.copyOfRange(SALT_BYTES, SALT_BYTES + IV_BYTES)
        val ciphertext = packet.copyOfRange(SALT_BYTES + IV_BYTES, packet.size)

        val key = deriveKey(pin, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(PREFIX.toByteArray(Charsets.UTF_8))
        val compressed = cipher.doFinal(ciphertext)

        val jsonText = gunzip(compressed).toString(Charsets.UTF_8)
        return json.decodeFromString<PairingBundle>(jsonText)
    }

    private fun deriveKey(pin: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val derived = factory.generateSecret(spec).encoded
        return SecretKeySpec(derived, "AES")
    }

    private fun gzip(input: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(input) }
        return out.toByteArray()
    }

    private fun gunzip(input: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPInputStream(ByteArrayInputStream(input)).use { it.copyTo(out) }
        return out.toByteArray()
    }
}
