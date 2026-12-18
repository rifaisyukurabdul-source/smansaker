package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import org.json.JSONObject

data class SavedCredentials(
  val username: String,
  val password: String,
  val autoLoginEnabled: Boolean,
)

class SecureCredentialManager(context: Context) {

  private val prefs =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun saveCredentials(
    username: String,
    password: String,
    autoLoginEnabled: Boolean,
  ) {
    val payload =
      JSONObject()
        .put("u", username)
        .put("p", password)
        .toString()
        .toByteArray(Charsets.UTF_8)

    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
    val iv = cipher.iv
    val encrypted = cipher.doFinal(payload)

    prefs
      .edit()
      .putString(KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
      .putString(KEY_DATA, Base64.encodeToString(encrypted, Base64.NO_WRAP))
      .putBoolean(KEY_AUTO_LOGIN, autoLoginEnabled)
      .apply()
  }

  fun getCredentials(): SavedCredentials? {
    val ivB64 = prefs.getString(KEY_IV, null) ?: return null
    val dataB64 = prefs.getString(KEY_DATA, null) ?: return null
    val autoLogin = prefs.getBoolean(KEY_AUTO_LOGIN, true)

    return try {
      val iv = Base64.decode(ivB64, Base64.NO_WRAP)
      val encrypted = Base64.decode(dataB64, Base64.NO_WRAP)
      val key = getOrCreateSecretKey()
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH, iv))
      val decrypted = cipher.doFinal(encrypted).toString(Charsets.UTF_8)
      val json = JSONObject(decrypted)
      val username = json.optString("u", "")
      val password = json.optString("p", "")
      if (username.isBlank() || password.isEmpty()) {
        null
      } else {
        SavedCredentials(
          username = username,
          password = password,
          autoLoginEnabled = autoLogin,
        )
      }
    } catch (_: Exception) {
      null
    }
  }

  fun clearCredentials() {
    prefs.edit().clear().apply()
  }

  private fun getOrCreateSecretKey(): SecretKey {
    val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    if (existing != null) return existing

    val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
    val spec =
      KeyGenParameterSpec.Builder(
          KEY_ALIAS,
          KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build()
    keyGenerator.init(spec)
    return keyGenerator.generateKey()
  }

  private companion object {
    const val ANDROID_KEYSTORE = "AndroidKeyStore"
    const val KEY_ALIAS = "smansaker_login_key_v1"
    const val TRANSFORMATION = "AES/GCM/NoPadding"
    const val GCM_TAG_LENGTH = 128
    const val PREFS_NAME = "smansaker_secure_creds"
    const val KEY_IV = "iv"
    const val KEY_DATA = "data"
    const val KEY_AUTO_LOGIN = "auto_login"
  }
}
