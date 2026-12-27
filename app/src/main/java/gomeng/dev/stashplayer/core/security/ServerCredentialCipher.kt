package gomeng.dev.stashplayer.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.ProviderException
import java.security.UnrecoverableKeyException
import java.util.Base64
import java.util.concurrent.CancellationException
import javax.crypto.BadPaddingException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val ANDROID_KEYSTORE = "AndroidKeyStore"
private const val KEY_ALIAS = "gomeng.dev.stashplayer.server.v1"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val IV_BYTES = 12
private const val TAG_BITS = 128

/** Key generation must never race a second writer or run while opening an existing record. */
internal class AndroidCredentialKey(private val alias: String = KEY_ALIAS) {
    fun load(create: Boolean): SecretKey? = synchronized(lock) {
        val store = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val key = store.getKey(alias, null)
        if (key != null) return@synchronized key as? SecretKey ?: throw GeneralSecurityException()
        if (!create) return@synchronized null
        if (store.containsAlias(alias)) throw GeneralSecurityException()
        generate()
    }

    private fun generate(): SecretKey {
        val purpose = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        val spec = KeyGenParameterSpec.Builder(alias, purpose)
            .setKeySize(256)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE).run {
            init(spec)
            generateKey()
        }
    }

    private companion object {
        val lock = Any()
    }
}

/** A missing key or an unauthenticated record requires explicit login. Never return the input. */
internal class CredentialsLost : IOException("Server login required")

internal class ServerCredentialCipher(
    private val loadKey: (create: Boolean) -> SecretKey? = AndroidCredentialKey()::load,
) {
    fun seal(plaintext: ByteArray, binding: ByteArray): String = protect {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val key = loadKey(true) ?: throw GeneralSecurityException()
        cipher.init(Cipher.ENCRYPT_MODE, key)
        cipher.updateAAD(binding)
        val iv = cipher.iv
        if (iv.size != IV_BYTES) throw GeneralSecurityException()
        Base64.getEncoder().encodeToString(iv + cipher.doFinal(plaintext))
    }

    fun open(record: String, binding: ByteArray): ByteArray = protect {
        val data = try {
            Base64.getDecoder().decode(record)
        } catch (_: IllegalArgumentException) {
            throw CredentialsLost()
        }
        if (data.size < IV_BYTES + TAG_BITS / 8) throw CredentialsLost()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val key = loadKey(false) ?: throw CredentialsLost()
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, data, 0, IV_BYTES))
        cipher.updateAAD(binding)
        cipher.doFinal(data, IV_BYTES, data.size - IV_BYTES)
    }

    private inline fun <T> protect(operation: () -> T): T = try {
        operation()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (lost: CredentialsLost) {
        throw lost
    } catch (_: BadPaddingException) {
        throw CredentialsLost()
    } catch (_: KeyPermanentlyInvalidatedException) {
        throw CredentialsLost()
    } catch (_: UnrecoverableKeyException) {
        throw CredentialsLost()
    } catch (error: Exception) {
        // Keep provider diagnostics and credential material out of UI and logs.
        when (error) {
            is GeneralSecurityException, is ProviderException, is SecurityException, is IOException,
            is IllegalStateException, is IllegalArgumentException -> throw IOException("Credential storage unavailable")
            else -> throw error
        }
    }
}
