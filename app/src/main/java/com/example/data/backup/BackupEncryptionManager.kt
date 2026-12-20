package com.example.data.backup

import android.util.Base64
import com.example.domain.backup.BackupEncryptionHeader
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Authenticated encryption & integrity hashing using standard JDK/Android JCA only.
 * Uses AES-256-GCM (128-bit auth tag, random 12-byte IV) with PBKDF2 key derivation.
 * Never logs passwords, derived keys, or plaintext contents.
 */
@Singleton
class BackupEncryptionManager @Inject constructor() {

    private val secureRandom = SecureRandom()

    data class EncryptedBlob(
        val ciphertext: ByteArray,
        val header: BackupEncryptionHeader
    )

    fun encrypt(plaintext: ByteArray, password: String): EncryptedBlob {
        require(password.isNotEmpty()) { "Password must not be empty." }
        val salt = ByteArray(SALT_LENGTH_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(IV_LENGTH_BYTES).also { secureRandom.nextBytes(it) }
        val (kdfAlgorithm, keyBytes) = deriveKey(password, salt, DEFAULT_ITERATIONS, preferredAlgorithm = KDF_SHA256)
        try {
            val secretKey = SecretKeySpec(keyBytes, "AES")
            val cipher = Cipher.getInstance(CIPHER_TRANSFORM)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(TAG_LENGTH_BITS, iv))
            val ciphertext = cipher.doFinal(plaintext)
            val header = BackupEncryptionHeader(
                algorithm = CIPHER_TRANSFORM,
                kdfAlgorithm = kdfAlgorithm,
                kdfIterations = DEFAULT_ITERATIONS,
                saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
                ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP),
                tagLengthBits = TAG_LENGTH_BITS
            )
            return EncryptedBlob(ciphertext = ciphertext, header = header)
        } finally {
            keyBytes.fill(0)
        }
    }

    /**
     * Verifies GCM authentication tag before returning plaintext.
     * Throws [SecurityException] on wrong password or tampered payload.
     */
    fun decrypt(ciphertext: ByteArray, password: String, header: BackupEncryptionHeader): ByteArray {
        if (header.algorithm != CIPHER_TRANSFORM) {
            throw SecurityException("Unsupported encryption algorithm.")
        }
        if (header.kdfAlgorithm != KDF_SHA256 && header.kdfAlgorithm != KDF_SHA1) {
            throw SecurityException("Unsupported key derivation algorithm.")
        }
        if (header.kdfIterations !in MIN_ITERATIONS..MAX_ITERATIONS) {
            throw SecurityException("Invalid key derivation iteration count.")
        }
        val salt = try {
            Base64.decode(header.saltBase64, Base64.NO_WRAP)
        } catch (e: IllegalArgumentException) {
            throw SecurityException("Malformed encryption salt.")
        }
        val iv = try {
            Base64.decode(header.ivBase64, Base64.NO_WRAP)
        } catch (e: IllegalArgumentException) {
            throw SecurityException("Malformed encryption IV.")
        }
        if (salt.size != SALT_LENGTH_BYTES || iv.size != IV_LENGTH_BYTES) {
            throw SecurityException("Invalid encryption parameter lengths.")
        }

        val (_, keyBytes) = deriveKey(password, salt, header.kdfIterations, preferredAlgorithm = header.kdfAlgorithm)
        return try {
            val secretKey = SecretKeySpec(keyBytes, "AES")
            val cipher = Cipher.getInstance(CIPHER_TRANSFORM)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(header.tagLengthBits, iv))
            cipher.doFinal(ciphertext)
        } catch (_: AEADBadTagException) {
            throw SecurityException("Incorrect backup password or tampered encrypted payload.")
        } catch (_: GeneralSecurityException) {
            throw SecurityException("Unable to decrypt backup payload.")
        } finally {
            keyBytes.fill(0)
        }
    }

    fun computeSha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val hex = CharArray(digest.size * 2)
        val digits = "0123456789abcdef"
        for (i in digest.indices) {
            val v = digest[i].toInt() and 0xFF
            hex[i * 2] = digits[v ushr 4]
            hex[i * 2 + 1] = digits[v and 0x0F]
        }
        return String(hex)
    }

    private fun deriveKey(
        password: String,
        salt: ByteArray,
        iterations: Int,
        preferredAlgorithm: String
    ): Pair<String, ByteArray> {
        val chars = password.toCharArray()
        return try {
            val factory = try {
                SecretKeyFactory.getInstance(preferredAlgorithm) to preferredAlgorithm
            } catch (_: NoSuchAlgorithmException) {
                SecretKeyFactory.getInstance(KDF_SHA1) to KDF_SHA1
            }
            val spec = PBEKeySpec(chars, salt, iterations, KEY_LENGTH_BITS)
            try {
                factory.second to factory.first.generateSecret(spec).encoded
            } finally {
                spec.clearPassword()
            }
        } finally {
            chars.fill('\u0000')
        }
    }

    companion object {
        const val CIPHER_TRANSFORM = "AES/GCM/NoPadding"
        const val KDF_SHA256 = "PBKDF2WithHmacSHA256"
        const val KDF_SHA1 = "PBKDF2WithHmacSHA1"
        private const val DEFAULT_ITERATIONS = 120_000
        private const val MIN_ITERATIONS = 10_000
        private const val MAX_ITERATIONS = 1_000_000
        private const val KEY_LENGTH_BITS = 256
        private const val SALT_LENGTH_BYTES = 16
        private const val IV_LENGTH_BYTES = 12
        private const val TAG_LENGTH_BITS = 128
    }
}
