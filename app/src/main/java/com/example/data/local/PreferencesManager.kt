package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.data.model.GitHubUserProfile
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "buildbox_prefs")

class PreferencesManager(private val context: Context) {
    private object Keys {
        val ENCRYPTED_PAT = stringPreferencesKey("encrypted_pat")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val APP_GUIDE_DONE = booleanPreferencesKey("app_guide_done")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val IS_ARABIC_RTL = booleanPreferencesKey("is_arabic_rtl")
        val NOTIFY_FINISHED = booleanPreferencesKey("notify_finished")
        val NOTIFY_FAILED = booleanPreferencesKey("notify_failed")
        val USER_LOGIN = stringPreferencesKey("user_login")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_AVATAR = stringPreferencesKey("user_avatar")
        val OAUTH_CLIENT_ID = stringPreferencesKey("oauth_client_id")
        val OAUTH_SCOPES = stringPreferencesKey("oauth_scopes")
        val LAST_SEEN_VERSION = stringPreferencesKey("last_seen_version")
        val ENCRYPTED_DEFAULT_KS_PASS = stringPreferencesKey("encrypted_default_ks_pass")
    }

    val hasCompletedOnboarding: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.ONBOARDING_DONE] ?: false
    }

    val hasSeenAppGuide: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.APP_GUIDE_DONE] ?: false
    }

    val tokenFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[Keys.ENCRYPTED_PAT]?.let { TokenCryptoManager.decrypt(it) }
    }

    /**
     * Reflects whether a valid, successfully decrypted token is present.
     * Prevents false authenticated state if Android Keystore key is lost after restore.
     */
    val isAuthenticated: Flow<Boolean> = tokenFlow.map { token ->
        !token.isNullOrBlank()
    }

    /**
     * Emits true when an encrypted token blob exists in DataStore but cannot be decrypted
     * (e.g., after device restore when Android Keystore key is unavailable).
     */
    val hasCorruptedOrUnreadableSession: Flow<Boolean> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.ENCRYPTED_PAT]
        !raw.isNullOrBlank() && TokenCryptoManager.decrypt(raw).isNullOrBlank()
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    val isArabicRtl: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.IS_ARABIC_RTL] ?: true
    }

    val notifyBuildFinished: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.NOTIFY_FINISHED] ?: true
    }

    val notifyBuildFailed: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.NOTIFY_FAILED] ?: true
    }

    val oauthClientId: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.OAUTH_CLIENT_ID]?.takeIf { it.isNotBlank() } ?: BuildConfig.GITHUB_OAUTH_CLIENT_ID
    }

    val oauthScopes: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.OAUTH_SCOPES] ?: ""
    }

    val lastSeenVersion: Flow<String> = context.dataStore.data.map {
        it[Keys.LAST_SEEN_VERSION] ?: ""
    }

    val userProfile: Flow<GitHubUserProfile?> = context.dataStore.data.map { prefs ->
        val login = prefs[Keys.USER_LOGIN]
        if (login.isNullOrBlank()) {
            null
        } else {
            GitHubUserProfile(
                login = login,
                name = prefs[Keys.USER_NAME] ?: login,
                avatarUrl = prefs[Keys.USER_AVATAR] ?: "",
                isDemo = false
            )
        }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setLastSeenVersion(version: String) {
        context.dataStore.edit { it[Keys.LAST_SEEN_VERSION] = version.trim() }
    }

    suspend fun saveOAuthClientId(clientId: String) {
        context.dataStore.edit { it[Keys.OAUTH_CLIENT_ID] = clientId.trim() }
    }

    suspend fun getOrCreateDefaultKeystorePassword(generator: () -> String): String {
        var resolved: String? = null
        context.dataStore.edit { prefs ->
            val existing = prefs[Keys.ENCRYPTED_DEFAULT_KS_PASS]?.let { TokenCryptoManager.decrypt(it) }
            if (!existing.isNullOrBlank()) {
                resolved = existing
            } else {
                val created = generator()
                prefs[Keys.ENCRYPTED_DEFAULT_KS_PASS] = TokenCryptoManager.encrypt(created)
                resolved = created
            }
        }
        return resolved ?: generator()
    }

    suspend fun saveGitHubSession(
        token: String,
        profile: GitHubUserProfile,
        scopes: String = "repo, workflow, user"
    ) {
        val encrypted = TokenCryptoManager.encrypt(token)
        context.dataStore.edit { prefs ->
            prefs[Keys.ENCRYPTED_PAT] = encrypted
            prefs[Keys.USER_LOGIN] = profile.login
            prefs[Keys.USER_NAME] = profile.name
            prefs[Keys.USER_AVATAR] = profile.avatarUrl
            prefs[Keys.OAUTH_SCOPES] = scopes
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.ENCRYPTED_PAT)
            prefs.remove(Keys.USER_LOGIN)
            prefs.remove(Keys.USER_NAME)
            prefs.remove(Keys.USER_AVATAR)
            prefs.remove(Keys.OAUTH_SCOPES)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setArabicRtl(rtl: Boolean) {
        context.dataStore.edit { it[Keys.IS_ARABIC_RTL] = rtl }
    }

    suspend fun setNotifyFinished(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_FINISHED] = enabled }
    }

    suspend fun setNotifyFailed(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_FAILED] = enabled }
    }

    suspend fun setAppGuideSeen() {
        context.dataStore.edit { it[Keys.APP_GUIDE_DONE] = true }
    }
}
