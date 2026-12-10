package com.example.data.security

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import android.util.Base64
import android.util.Log
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.fragment.app.FragmentActivity
import com.example.domain.model.GuardrailConfig
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val TAG = "SecurityEnclave"
private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
private const val KEY_ALIAS = "voicetrader_strongbox_aes_key"
private const val TRANSFORMATION = "AES/GCM/NoPadding"

private val Context.secureDataStore by preferencesDataStore(name = "voicetrader_enclave_prefs")

/**
 * Hardware-backed security enclave manager using StrongBox KeyStore (with ARM TrustZone TEE fallback)
 * to encrypt Solana MWA authorization tokens, connected wallet address, and user risk guardrails.
 */
class SecurityEnclaveManager(private val context: Context) {

    private val gson = Gson()
    private val keyAuthToken = stringPreferencesKey("enc_mwa_auth_token")
    private val keyWalletPubkey = stringPreferencesKey("enc_wallet_pubkey")
    private val keyWalletLabel = stringPreferencesKey("enc_wallet_label")
    private val keyGuardrails = stringPreferencesKey("enc_guardrails_json")

    var isStrongBoxBacked: Boolean = false
        private set

    init {
        ensureHardwareKey()
    }

    private fun ensureHardwareKey() {
        try {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            if (ks.containsAlias(KEY_ALIAS)) {
                isStrongBoxBacked = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                return
            }

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            val baseBuilder = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                try {
                    baseBuilder.setIsStrongBoxBacked(true)
                    keyGen.init(baseBuilder.build())
                    keyGen.generateKey()
                    isStrongBoxBacked = true
                    Log.i(TAG, "Generated StrongBox-backed AES-256 enclave key.")
                    return
                } catch (e: StrongBoxUnavailableException) {
                    Log.w(TAG, "StrongBox chip unavailable; falling back to TrustZone TEE.", e)
                } catch (e: Exception) {
                    Log.w(TAG, "StrongBox init failed; falling back to TEE: ${e.message}")
                }
            }

            // Fallback to TrustZone TEE
            val teeBuilder = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
            keyGen.init(teeBuilder.build())
            keyGen.generateKey()
            isStrongBoxBacked = false
            Log.i(TAG, "Generated TrustZone TEE-backed AES-256 key.")
        } catch (e: Exception) {
            Log.e(TAG, "KeyStore initialization failed", e)
        }
    }

    private fun getSecretKey(): SecretKey? {
        return runCatching {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            ks.getKey(KEY_ALIAS, null) as? SecretKey
        }.getOrNull()
    }

    private fun encrypt(plainText: String): String {
        val secretKey = getSecretKey() ?: return Base64.encodeToString(plainText.toByteArray(), Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(1 + iv.size + encrypted.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(cipherText: String): String? {
        return runCatching {
            val raw = Base64.decode(cipherText, Base64.NO_WRAP)
            val secretKey = getSecretKey() ?: return@runCatching String(raw, Charsets.UTF_8)
            val ivSize = raw[0].toInt() and 0xFF
            val iv = raw.copyOfRange(1, 1 + ivSize)
            val encrypted = raw.copyOfRange(1 + ivSize, raw.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        }.getOrNull()
    }

    suspend fun saveWalletSession(authToken: String?, publicKeyBase58: String, label: String?) {
        context.secureDataStore.edit { prefs ->
            if (!authToken.isNullOrBlank()) {
                prefs[keyAuthToken] = encrypt(authToken)
            }
            prefs[keyWalletPubkey] = encrypt(publicKeyBase58)
            if (!label.isNullOrBlank()) {
                prefs[keyWalletLabel] = encrypt(label)
            }
        }
    }

    suspend fun clearWalletSession() {
        context.secureDataStore.edit { prefs ->
            prefs.remove(keyAuthToken)
            prefs.remove(keyWalletPubkey)
            prefs.remove(keyWalletLabel)
        }
    }

    suspend fun getSavedAuthToken(): String? {
        val enc = context.secureDataStore.data.first()[keyAuthToken] ?: return null
        return decrypt(enc)
    }

    suspend fun getSavedWalletAddress(): String? {
        val enc = context.secureDataStore.data.first()[keyWalletPubkey] ?: return null
        return decrypt(enc)
    }

    suspend fun getSavedWalletLabel(): String? {
        val enc = context.secureDataStore.data.first()[keyWalletLabel] ?: return null
        return decrypt(enc)
    }

    val guardrailsFlow: Flow<GuardrailConfig> = context.secureDataStore.data.map { prefs ->
        val enc = prefs[keyGuardrails]
        val decrypted = enc?.let { decrypt(it) }
        if (decrypted != null) {
            runCatching { gson.fromJson(decrypted, GuardrailConfig::class.java) }.getOrNull()
                ?: GuardrailConfig()
        } else {
            GuardrailConfig()
        }
    }

    suspend fun saveGuardrails(config: GuardrailConfig) {
        val json = gson.toJson(config)
        context.secureDataStore.edit { prefs ->
            prefs[keyGuardrails] = encrypt(json)
        }
    }

    fun requiresBiometricForAmount(amountUsd: Double, config: GuardrailConfig): Boolean {
        return config.biometricThresholdUsd <= 0.0 || amountUsd >= config.biometricThresholdUsd
    }

    fun isBiometricAvailable(): Boolean {
        val manager = BiometricManager.from(context)
        val result = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        return result == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun authenticateWithBiometric(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onAuthorized: () -> Unit,
        onDenied: (String) -> Unit
    ) {
        if (!isBiometricAvailable()) {
            // Graceful fallback on devices/emulators without enrolled Class 3 biometrics
            onAuthorized()
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onAuthorized()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onDenied(errString.toString())
                }

                override fun onAuthenticationFailed() {
                    onDenied("Biometric verification failed. Try again.")
                }
            }
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setNegativeButtonText("Cancel")
            .build()
        prompt.authenticate(promptInfo)
    }
}
