package com.kevvyh.hibi.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Genera una clave aleatoria de 256 bits para SQLCipher y la guarda cifrada (AES-GCM) con una clave del
 * Android Keystore que no sale del hardware/TEE. La clave NO exige autenticación del usuario porque los
 * recordatorios y avisos deben poder abrir la base en segundo plano; el bloqueo de la app es una barrera
 * de interfaz aparte (ver docs/SEGURIDAD.md).
 */
object DatabaseKeyManager {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "hibi_db_wrap_key_v1"
    private const val PREFS = "hibi_secure_prefs"
    private const val PREF_IV = "db_key_iv"
    private const val PREF_BLOB = "db_key_blob"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val PASSPHRASE_BYTES = 32

    /** Devuelve la frase clave (64 caracteres hex). La crea la primera vez. */
    @Synchronized
    fun passphrase(context: Context, databaseFile: File): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val iv = prefs.getString(PREF_IV, null)
        val blob = prefs.getString(PREF_BLOB, null)
        if (iv != null && blob != null) {
            return try {
                decrypt(Base64.decode(iv, Base64.NO_WRAP), Base64.decode(blob, Base64.NO_WRAP))
            } catch (e: GeneralSecurityException) {
                throw DatabaseUnavailableException("No se pudo recuperar la clave de cifrado de este teléfono.", keyLost = true, cause = e)
            } catch (e: IllegalArgumentException) {
                throw DatabaseUnavailableException("La clave de cifrado guardada está dañada.", keyLost = true, cause = e)
            }
        }
        // No hay clave guardada. Si ya existe una base CIFRADA, esa base es irrecuperable sin su clave:
        // no creamos otra en silencio (dejaría los datos huérfanos).
        if (databaseFile.exists() && databaseFile.length() > 0 && !DatabaseBootstrap.isPlainSqlite(databaseFile)) {
            throw DatabaseUnavailableException("Existe una base cifrada pero falta su clave.", keyLost = true)
        }
        val random = ByteArray(PASSPHRASE_BYTES).also { SecureRandom().nextBytes(it) }
        val fresh = random.joinToString("") { "%02x".format(it) }
        random.fill(0)
        val (newIv, newBlob) = encrypt(fresh)
        // commit() (síncrono): la clave debe estar en disco ANTES de crear/cifrar la base.
        val saved = prefs.edit()
            .putString(PREF_IV, Base64.encodeToString(newIv, Base64.NO_WRAP))
            .putString(PREF_BLOB, Base64.encodeToString(newBlob, Base64.NO_WRAP))
            .commit()
        check(saved) { "No se pudo guardar la clave de cifrado" }
        return fresh
    }

    /** Borra la clave guardada y la del Keystore (solo para "borrar todo" o tras perder la clave). */
    @Synchronized
    fun forget(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().commit()
        runCatching { KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }.deleteEntry(KEY_ALIAS) }
    }

    private fun keyStore(): KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private fun createWrappingKey(): SecretKey {
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private fun encrypt(plain: String): Pair<ByteArray, ByteArray> {
        val key = (keyStore().getKey(KEY_ALIAS, null) as? SecretKey) ?: createWrappingKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        return cipher.iv to cipher.doFinal(plain.toByteArray(Charsets.US_ASCII))
    }

    private fun decrypt(iv: ByteArray, blob: ByteArray): String {
        val key = keyStore().getKey(KEY_ALIAS, null) as? SecretKey
            ?: throw GeneralSecurityException("La clave del Keystore ya no existe")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(blob), Charsets.US_ASCII)
    }
}
