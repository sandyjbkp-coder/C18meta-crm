package com.example.metaads.auth

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.metaads.data.MetaConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * Handles the Meta OAuth 2.0 authorization-code flow on mobile.
 *
 *  1. WebView opens Facebook's OAuth dialog.
 *  2. The redirect URI carries the short-lived authorization code.
 *  3. The code is exchanged for a short-lived user token.
 *  4. That token is exchanged for a long-lived token (~60 days).
 *  5. The long-lived token is persisted in DataStore and read by the API layer.
 */
class AuthManager(context: Context) {

    private val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(
        produceFile = { context.preferencesDataStoreFile(PREF_NAME) }
    )

    private val http = OkHttpClient()

    /** Intent that launches the login WebView. */
    fun createLoginIntent(): Intent =
        Intent(context, OAuthWebViewActivity::class.java).apply {
            putExtra(EXTRA_AUTH_URL, buildAuthUrl())
            putExtra(EXTRA_REDIRECT_URI, MetaConfig.REDIRECT_URI)
        }

    private fun buildAuthUrl(): String {
        val params = listOf(
            "client_id" to MetaConfig.APP_ID,
            "redirect_uri" to MetaConfig.REDIRECT_URI,
            "scope" to MetaConfig.OAUTH_SCOPE,
            "response_type" to "code",
            "display" to "touch"
        )
        return MetaConfig.AUTH_BASE_URL + MetaConfig.API_VERSION + "/dialog/oauth?" +
            params.joinToString("&") { (k, v) -> "$k=${Uri.encode(v)}" }
    }

    /** Emits the stored token, or null when the user has not logged in. */
    fun tokenFlow(): Flow<String?> = dataStore.data.map { it[KEY_ACCESS_TOKEN] }

    /** Blocking read of the stored token; null when absent. */
    suspend fun getStoredToken(): String? = dataStore.data.first()[KEY_ACCESS_TOKEN]

    suspend fun isLoggedIn(): Boolean = getStoredToken() != null

    /** Clears the persisted token. */
    suspend fun logout() {
        dataStore.edit { it.remove(KEY_ACCESS_TOKEN) }
    }

    /**
     * Full exchange: authorization code -> short-lived token -> long-lived token.
     * Returns the long-lived token, which is also persisted.
     */
    suspend fun exchangeCodeForToken(authCode: String): String {
        val shortLived = getJson(
            MetaConfig.BASE_URL + MetaConfig.API_VERSION + "/oauth/access_token",
            mapOf(
                "client_id" to MetaConfig.APP_ID,
                "client_secret" to MetaConfig.APP_SECRET,
                "redirect_uri" to MetaConfig.REDIRECT_URI,
                "code" to authCode
            )
        ).getLongLived()

        val longLived = getJson(
            MetaConfig.BASE_URL + MetaConfig.API_VERSION + "/oauth/access_token",
            mapOf(
                "grant_type" to "fb_exchange_token",
                "client_id" to MetaConfig.APP_ID,
                "client_secret" to MetaConfig.APP_SECRET,
                "fb_exchange_token" to shortLived
            )
        ).getLongLived()

        dataStore.edit { prefs ->
            prefs[KEY_ACCESS_TOKEN] = longLived
        }
        return longLived
    }

    private fun JSONObject.getLongLived(): String {
        val token = optString("access_token")
        if (token.isNullOrEmpty()) {
            throw AuthException(optJSONObject("error")?.optString("message") ?: "No access_token in response")
        }
        return token
    }

    private fun getJson(base: String, params: Map<String, String>): JSONObject {
        val url = base + "?" + params.entries.joinToString("&") { (k, v) -> "$k=${Uri.encode(v)}" }
        val request = Request.Builder().url(url).build()
        http.newCall(request).execute().use { response ->
            val body = response.body?.string()
                ?: throw AuthException("Empty response (HTTP ${response.code})")
            val json = runCatching { JSONObject(body) }.getOrElse {
                throw AuthException("Malformed response: ${body.take(200)}")
            }
            if (!response.isSuccessful) {
                throw AuthException(
                    json.optJSONObject("error")?.optString("message")
                        ?: "HTTP ${response.code}"
                )
            }
            return json
        }
    }

    class AuthException(message: String) : Exception(message)

    companion object {
        const val EXTRA_AUTH_URL = "auth_url"
        const val EXTRA_REDIRECT_URI = "redirect_uri"
        const val EXTRA_AUTH_CODE = "auth_code"
        const val EXTRA_ERROR = "error"

        private const val PREF_NAME = "meta_auth"
        private val KEY_ACCESS_TOKEN = stringPreferencesKey("access_token")
    }
}

/**
 * Displays the Facebook OAuth dialog and intercepts the redirect to the app's
 * custom scheme, returning the authorization code (or an error) as a result.
 */
class OAuthWebViewActivity : android.app.Activity() {

    private var webView: WebView? = null

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)

        val authUrl = intent.getStringExtra(AuthManager.EXTRA_AUTH_URL)
        val redirectUri = intent.getStringExtra(AuthManager.EXTRA_REDIRECT_URI).orEmpty()
        if (authUrl.isNullOrEmpty() || redirectUri.isEmpty()) {
            finishWith(RESULT_CANCELED, error = "Missing OAuth configuration")
            return
        }

        val view = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
        }
        webView = view
        setContentView(view)

        view.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView, url: String): Boolean {
                if (!url.startsWith(redirectUri)) return false

                val uri = Uri.parse(url)
                val code = uri.getQueryParameter("code")
                val error = uri.getQueryParameter("error")
                    ?: uri.getQueryParameter("error_description")

                when {
                    !code.isNullOrEmpty() -> finishWith(RESULT_OK, authCode = code)
                    !error.isNullOrEmpty() -> finishWith(RESULT_CANCELED, error = error)
                    else -> finishWith(RESULT_CANCELED, error = "Missing authorization code")
                }
                return true
            }
        }

        view.loadUrl(authUrl)
    }

    private fun finishWith(resultCode: Int, authCode: String? = null, error: String? = null) {
        val data = Intent().apply {
            authCode?.let { putExtra(AuthManager.EXTRA_AUTH_CODE, it) }
            error?.let { putExtra(AuthManager.EXTRA_ERROR, it) }
        }
        setResult(resultCode, data)
        finish()
    }

    override fun onDestroy() {
        webView?.destroy()
        webView = null
        super.onDestroy()
    }
}
