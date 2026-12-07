package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BuildBoxAssets
import com.example.data.model.GitHubUserProfile
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "buildbox_prefs")

class PreferencesManager(private val context: Context) {
    private object Keys {
        val ENCRYPTED_PAT = stringPreferencesKey("encrypted_pat")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val IS_DEMO_MODE = booleanPreferencesKey("is_demo_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val IS_ARABIC_RTL = booleanPreferencesKey("is_arabic_rtl")
        val NOTIFY_FINISHED = booleanPreferencesKey("notify_finished")
        val NOTIFY_FAILED = booleanPreferencesKey("notify_failed")
        val USER_LOGIN = stringPreferencesKey("user_login")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_AVATAR = stringPreferencesKey("user_avatar")
    }

    val hasCompletedOnboarding: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.ONBOARDING_DONE] ?: false
    }

    val isDemoMode: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.IS_DEMO_MODE] ?: false
    }

    val tokenFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[Keys.ENCRYPTED_PAT]?.let { TokenCryptoManager.decrypt(it) }
    }

    val isAuthenticated: Flow<Boolean> = context.dataStore.data.map { prefs ->
        !prefs[Keys.ENCRYPTED_PAT].isNullOrBlank() || (prefs[Keys.IS_DEMO_MODE] == true)
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    val isArabicRtl: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.IS_ARABIC_RTL] ?: false
    }

    val notifyBuildFinished: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.NOTIFY_FINISHED] ?: true
    }

    val notifyBuildFailed: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.NOTIFY_FAILED] ?: true
    }

    val userProfile: Flow<GitHubUserProfile?> = context.dataStore.data.map { prefs ->
        val isDemo = prefs[Keys.IS_DEMO_MODE] ?: false
        val login = prefs[Keys.USER_LOGIN]
        if (!isDemo && login.isNullOrBlank()) {
            null
        } else {
            GitHubUserProfile(
                login = login ?: "tariq-dev",
                name = prefs[Keys.USER_NAME] ?: "Tariq Al-Mansoor",
                avatarUrl = prefs[Keys.USER_AVATAR] ?: BuildBoxAssets.AVATAR_DEV,
                isDemo = isDemo
            )
        }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun saveGitHubSession(token: String, profile: GitHubUserProfile) {
        val encrypted = TokenCryptoManager.encrypt(token)
        context.dataStore.edit { prefs ->
            prefs[Keys.ENCRYPTED_PAT] = encrypted
            prefs[Keys.IS_DEMO_MODE] = false
            prefs[Keys.USER_LOGIN] = profile.login
            prefs[Keys.USER_NAME] = profile.name
            prefs[Keys.USER_AVATAR] = profile.avatarUrl
        }
    }

    suspend fun enableDemoSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.ENCRYPTED_PAT)
            prefs[Keys.IS_DEMO_MODE] = true
            prefs[Keys.USER_LOGIN] = "tariq-dev"
            prefs[Keys.USER_NAME] = "Tariq Al-Mansoor"
            prefs[Keys.USER_AVATAR] = BuildBoxAssets.AVATAR_DEV
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.ENCRYPTED_PAT)
            prefs[Keys.IS_DEMO_MODE] = false
            prefs.remove(Keys.USER_LOGIN)
            prefs.remove(Keys.USER_NAME)
            prefs.remove(Keys.USER_AVATAR)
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
}
