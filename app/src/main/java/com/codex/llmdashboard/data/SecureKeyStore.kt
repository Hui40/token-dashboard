package com.codex.llmdashboard.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecureKeyStore(context: Context) {
    private val prefs = EncryptedSharedPreferences.create(
        context.applicationContext,
        "llm_api_keys",
        MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    fun saveApiKey(siteId: String, apiKey: String) {
        prefs.edit().putString(keyFor(siteId), apiKey).apply()
    }

    fun getApiKey(siteId: String): String = prefs.getString(keyFor(siteId), "").orEmpty()

    fun deleteApiKey(siteId: String) {
        prefs.edit().remove(keyFor(siteId)).apply()
    }

    fun saveAccountToken(siteId: String, token: String) {
        prefs.edit().putString(accountTokenKey(siteId), token).apply()
    }

    fun getAccountToken(siteId: String): String =
        prefs.getString(accountTokenKey(siteId), "").orEmpty()

    fun saveAccountCookie(siteId: String, cookie: String) {
        prefs.edit().putString(accountCookieKey(siteId), cookie).apply()
    }

    fun getAccountCookie(siteId: String): String =
        prefs.getString(accountCookieKey(siteId), "").orEmpty()

    fun saveAccountUserId(siteId: String, userId: String) {
        prefs.edit().putString(accountUserIdKey(siteId), userId).apply()
    }

    fun getAccountUserId(siteId: String): String =
        prefs.getString(accountUserIdKey(siteId), "").orEmpty()

    fun deleteAccountLogin(siteId: String) {
        prefs.edit()
            .remove(accountTokenKey(siteId))
            .remove(accountCookieKey(siteId))
            .remove(accountUserIdKey(siteId))
            .apply()
    }

    private fun keyFor(siteId: String): String = "api_key_$siteId"

    private fun accountTokenKey(siteId: String): String = "account_token_$siteId"

    private fun accountCookieKey(siteId: String): String = "account_cookie_$siteId"

    private fun accountUserIdKey(siteId: String): String = "account_user_id_$siteId"
}
