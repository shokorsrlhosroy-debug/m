package com.example.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AiEngine
import com.example.data.model.ApiProvider
import com.example.data.model.AppThemeStyle
import com.example.data.model.BuildMode
import com.example.data.model.BuildVariant
import com.example.data.model.GradleConfig
import com.example.data.model.SdkConfig
import com.example.data.model.SigningConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.droidForgeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "droidforge_secure_prefs"
)

class SecureKeyManager(private val context: Context) {

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "droidforge_aes_gcm_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val IV_SIZE_BYTES = 12

        private val KEY_GITHUB_ENC = stringPreferencesKey("enc_github_pat")
        private val KEY_GEMINI_ENC = stringPreferencesKey("enc_gemini_key")
        private val KEY_GROQ_ENC = stringPreferencesKey("enc_groq_key")
        private val KEY_SIGN_STORE_PWD_ENC = stringPreferencesKey("enc_sign_store_pwd")
        private val KEY_SIGN_KEY_PWD_ENC = stringPreferencesKey("enc_sign_key_pwd")

        private val KEY_GITHUB_META = stringPreferencesKey("meta_github_user")
        private val KEY_GEMINI_META = stringPreferencesKey("meta_gemini_model")
        private val KEY_GROQ_META = stringPreferencesKey("meta_groq_model")

        private val KEY_SELECTED_ENGINE = stringPreferencesKey("selected_ai_engine")
        private val KEY_THEME_STYLE = stringPreferencesKey("app_theme_style")

        // SDK, Gradle, Build & Signing Configuration
        private val KEY_SDK_PATH = stringPreferencesKey("cfg_sdk_path")
        private val KEY_JDK_PATH = stringPreferencesKey("cfg_jdk_path")
        private val KEY_GRADLE_HOME = stringPreferencesKey("cfg_gradle_home")
        private val KEY_BUILD_TOOLS_VER = stringPreferencesKey("cfg_build_tools_ver")
        private val KEY_COMPILE_SDK = intPreferencesKey("cfg_compile_sdk")
        private val KEY_MIN_SDK = intPreferencesKey("cfg_min_sdk")

        private val KEY_GRADLE_VER = stringPreferencesKey("cfg_gradle_ver")
        private val KEY_GRADLE_HEAP = intPreferencesKey("cfg_gradle_heap")
        private val KEY_GRADLE_AUTOTUNE = booleanPreferencesKey("cfg_gradle_autotune")
        private val KEY_GRADLE_OFFLINE = booleanPreferencesKey("cfg_gradle_offline")
        private val KEY_GRADLE_PARALLEL = booleanPreferencesKey("cfg_gradle_parallel")
        private val KEY_GRADLE_DAEMON = booleanPreferencesKey("cfg_gradle_daemon")

        private val KEY_BUILD_MODE = stringPreferencesKey("cfg_build_mode")
        private val KEY_BUILD_VARIANT = stringPreferencesKey("cfg_build_variant")
        private val KEY_AUTO_SAVE = booleanPreferencesKey("cfg_auto_save")

        private val KEY_SIGN_CUSTOM = booleanPreferencesKey("cfg_sign_custom")
        private val KEY_SIGN_KEYSTORE_PATH = stringPreferencesKey("cfg_sign_keystore_path")
        private val KEY_SIGN_KEY_ALIAS = stringPreferencesKey("cfg_sign_key_alias")
    }

    val selectedEngineFlow: Flow<AiEngine> = context.droidForgeDataStore.data.map { prefs ->
        when (prefs[KEY_SELECTED_ENGINE]) {
            AiEngine.GROQ.name -> AiEngine.GROQ
            else -> AiEngine.GEMINI
        }
    }

    val themeStyleFlow: Flow<AppThemeStyle> = context.droidForgeDataStore.data.map { prefs ->
        when (prefs[KEY_THEME_STYLE]) {
            AppThemeStyle.AMOLED_DARK.name -> AppThemeStyle.AMOLED_DARK
            AppThemeStyle.CYBER_BLUE.name -> AppThemeStyle.CYBER_BLUE
            else -> AppThemeStyle.DEEP_NAVY
        }
    }

    val buildModeFlow: Flow<BuildMode> = context.droidForgeDataStore.data.map { prefs ->
        when (prefs[KEY_BUILD_MODE]) {
            BuildMode.CLOUD.name -> BuildMode.CLOUD
            else -> BuildMode.LOCAL
        }
    }

    val buildVariantFlow: Flow<BuildVariant> = context.droidForgeDataStore.data.map { prefs ->
        when (prefs[KEY_BUILD_VARIANT]) {
            BuildVariant.RELEASE.name -> BuildVariant.RELEASE
            else -> BuildVariant.DEBUG
        }
    }

    val autoSaveFlow: Flow<Boolean> = context.droidForgeDataStore.data.map { prefs ->
        prefs[KEY_AUTO_SAVE] ?: true
    }

    val sdkConfigFlow: Flow<SdkConfig> = context.droidForgeDataStore.data.map { prefs ->
        SdkConfig(
            sdkPath = prefs[KEY_SDK_PATH].orEmpty(),
            jdkPath = prefs[KEY_JDK_PATH].orEmpty(),
            gradleHome = prefs[KEY_GRADLE_HOME].orEmpty(),
            buildToolsVersion = prefs[KEY_BUILD_TOOLS_VER] ?: "35.0.0",
            compileSdk = prefs[KEY_COMPILE_SDK] ?: 35,
            minSdk = prefs[KEY_MIN_SDK] ?: 24
        )
    }

    val gradleConfigFlow: Flow<GradleConfig> = context.droidForgeDataStore.data.map { prefs ->
        GradleConfig(
            gradleVersion = prefs[KEY_GRADLE_VER] ?: "8.10.2",
            maxHeapMb = prefs[KEY_GRADLE_HEAP] ?: 1536,
            autoTuneResources = prefs[KEY_GRADLE_AUTOTUNE] ?: true,
            offlineMode = prefs[KEY_GRADLE_OFFLINE] ?: false,
            parallelBuild = prefs[KEY_GRADLE_PARALLEL] ?: true,
            daemonEnabled = prefs[KEY_GRADLE_DAEMON] ?: false
        )
    }

    val signingConfigFlow: Flow<SigningConfig> = context.droidForgeDataStore.data.map { prefs ->
        SigningConfig(
            useCustomReleaseKeystore = prefs[KEY_SIGN_CUSTOM] ?: false,
            keystorePath = prefs[KEY_SIGN_KEYSTORE_PATH].orEmpty(),
            keyAlias = prefs[KEY_SIGN_KEY_ALIAS] ?: "release",
            hasSavedPasswords = !prefs[KEY_SIGN_STORE_PWD_ENC].isNullOrBlank() &&
                !prefs[KEY_SIGN_KEY_PWD_ENC].isNullOrBlank()
        )
    }

    fun isAndroidKeyStoreAvailable(): Boolean = runCatching {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER)
        ks.load(null)
        true
    }.getOrDefault(false)

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            KEYSTORE_PROVIDER
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        val secretKey = getOrCreateSecretKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        val combined = ByteArray(iv.size + encrypted.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String? = runCatching {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        if (combined.size <= IV_SIZE_BYTES) return null
        val iv = combined.copyOfRange(0, IV_SIZE_BYTES)
        val cipherText = combined.copyOfRange(IV_SIZE_BYTES, combined.size)
        val secretKey = getOrCreateSecretKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        String(cipher.doFinal(cipherText), StandardCharsets.UTF_8)
    }.getOrNull()

    private fun prefKeyFor(provider: ApiProvider): Preferences.Key<String> = when (provider) {
        ApiProvider.GITHUB -> KEY_GITHUB_ENC
        ApiProvider.GEMINI -> KEY_GEMINI_ENC
        ApiProvider.GROQ -> KEY_GROQ_ENC
    }

    private fun metaKeyFor(provider: ApiProvider): Preferences.Key<String> = when (provider) {
        ApiProvider.GITHUB -> KEY_GITHUB_META
        ApiProvider.GEMINI -> KEY_GEMINI_META
        ApiProvider.GROQ -> KEY_GROQ_META
    }

    suspend fun saveApiKey(provider: ApiProvider, rawKey: String) {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) return
        val encryptedBlob = encrypt(trimmed)
        context.droidForgeDataStore.edit { prefs ->
            prefs[prefKeyFor(provider)] = encryptedBlob
        }
    }

    suspend fun getApiKey(provider: ApiProvider): String? {
        val prefs = context.droidForgeDataStore.data.first()
        val blob = prefs[prefKeyFor(provider)] ?: return null
        return decrypt(blob)
    }

    suspend fun getAllActiveSecrets(): List<String> = buildList {
        getApiKey(ApiProvider.GITHUB)?.let(::add)
        getApiKey(ApiProvider.GEMINI)?.let(::add)
        getApiKey(ApiProvider.GROQ)?.let(::add)
        getSigningPasswords()?.let { (store, key) ->
            if (store.isNotBlank()) add(store)
            if (key.isNotBlank()) add(key)
        }
    }

    suspend fun saveProviderMeta(provider: ApiProvider, meta: String?) {
        context.droidForgeDataStore.edit { prefs ->
            if (meta.isNullOrBlank()) {
                prefs.remove(metaKeyFor(provider))
            } else {
                prefs[metaKeyFor(provider)] = meta
            }
        }
    }

    suspend fun getProviderMeta(provider: ApiProvider): String? {
        val prefs = context.droidForgeDataStore.data.first()
        return prefs[metaKeyFor(provider)]
    }

    suspend fun deleteApiKey(provider: ApiProvider) {
        context.droidForgeDataStore.edit { prefs ->
            prefs.remove(prefKeyFor(provider))
            prefs.remove(metaKeyFor(provider))
        }
    }

    suspend fun wipeAllKeys() {
        context.droidForgeDataStore.edit { prefs ->
            prefs.remove(KEY_GITHUB_ENC)
            prefs.remove(KEY_GEMINI_ENC)
            prefs.remove(KEY_GROQ_ENC)
            prefs.remove(KEY_SIGN_STORE_PWD_ENC)
            prefs.remove(KEY_SIGN_KEY_PWD_ENC)
            prefs.remove(KEY_GITHUB_META)
            prefs.remove(KEY_GEMINI_META)
            prefs.remove(KEY_GROQ_META)
        }
    }

    suspend fun setSelectedEngine(engine: AiEngine) {
        context.droidForgeDataStore.edit { prefs ->
            prefs[KEY_SELECTED_ENGINE] = engine.name
        }
    }

    suspend fun setThemeStyle(style: AppThemeStyle) {
        context.droidForgeDataStore.edit { prefs ->
            prefs[KEY_THEME_STYLE] = style.name
        }
    }

    suspend fun setBuildMode(mode: BuildMode) {
        context.droidForgeDataStore.edit { prefs ->
            prefs[KEY_BUILD_MODE] = mode.name
        }
    }

    suspend fun setBuildVariant(variant: BuildVariant) {
        context.droidForgeDataStore.edit { prefs ->
            prefs[KEY_BUILD_VARIANT] = variant.name
        }
    }

    suspend fun setAutoSaveEnabled(enabled: Boolean) {
        context.droidForgeDataStore.edit { prefs ->
            prefs[KEY_AUTO_SAVE] = enabled
        }
    }

    suspend fun saveSdkConfig(config: SdkConfig) {
        context.droidForgeDataStore.edit { prefs ->
            prefs[KEY_SDK_PATH] = config.sdkPath.trim()
            prefs[KEY_JDK_PATH] = config.jdkPath.trim()
            prefs[KEY_GRADLE_HOME] = config.gradleHome.trim()
            prefs[KEY_BUILD_TOOLS_VER] = config.buildToolsVersion.trim().ifBlank { "35.0.0" }
            prefs[KEY_COMPILE_SDK] = config.compileSdk.coerceIn(24, 36)
            prefs[KEY_MIN_SDK] = config.minSdk.coerceIn(21, config.compileSdk)
        }
    }

    suspend fun saveGradleConfig(config: GradleConfig) {
        context.droidForgeDataStore.edit { prefs ->
            prefs[KEY_GRADLE_VER] = config.gradleVersion.trim().ifBlank { "8.10.2" }
            prefs[KEY_GRADLE_HEAP] = config.maxHeapMb.coerceIn(256, 8192)
            prefs[KEY_GRADLE_AUTOTUNE] = config.autoTuneResources
            prefs[KEY_GRADLE_OFFLINE] = config.offlineMode
            prefs[KEY_GRADLE_PARALLEL] = config.parallelBuild
            prefs[KEY_GRADLE_DAEMON] = config.daemonEnabled
        }
    }

    suspend fun saveSigningConfig(
        useCustomRelease: Boolean,
        keystorePath: String,
        keyAlias: String,
        storePassword: String?,
        keyPassword: String?
    ) {
        val encStore = storePassword?.trim()?.takeIf { it.isNotEmpty() }?.let { encrypt(it) }
        val encKey = keyPassword?.trim()?.takeIf { it.isNotEmpty() }?.let { encrypt(it) }
        context.droidForgeDataStore.edit { prefs ->
            prefs[KEY_SIGN_CUSTOM] = useCustomRelease
            prefs[KEY_SIGN_KEYSTORE_PATH] = keystorePath.trim()
            prefs[KEY_SIGN_KEY_ALIAS] = keyAlias.trim().ifBlank { "release" }
            if (encStore != null) prefs[KEY_SIGN_STORE_PWD_ENC] = encStore
            if (encKey != null) prefs[KEY_SIGN_KEY_PWD_ENC] = encKey
        }
    }

    suspend fun clearSigningPasswords() {
        context.droidForgeDataStore.edit { prefs ->
            prefs.remove(KEY_SIGN_STORE_PWD_ENC)
            prefs.remove(KEY_SIGN_KEY_PWD_ENC)
            prefs[KEY_SIGN_CUSTOM] = false
        }
    }

    suspend fun getSigningPasswords(): Pair<String, String>? {
        val prefs = context.droidForgeDataStore.data.first()
        val encStore = prefs[KEY_SIGN_STORE_PWD_ENC] ?: return null
        val encKey = prefs[KEY_SIGN_KEY_PWD_ENC] ?: return null
        val store = decrypt(encStore) ?: return null
        val key = decrypt(encKey) ?: return null
        return store to key
    }
}
