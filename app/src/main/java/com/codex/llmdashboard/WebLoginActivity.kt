package com.codex.llmdashboard

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.ComponentActivity
import com.codex.llmdashboard.data.AccountProvider
import com.codex.llmdashboard.data.SiteEntity
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

class WebLoginActivity : ComponentActivity() {
    private var webView: WebView? = null
    private var statusView: TextView? = null
    private var progressBar: ProgressBar? = null
    private var urlField: EditText? = null
    private var loginProvider: AccountProvider = AccountProvider.NONE
    private var siteName: String = ""
    private var currentUrl: String = ""
    private var loadError: Boolean = false
    private var resultDelivered: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        window.statusBarColor = BACKGROUND_COLOR
        window.navigationBarColor = BACKGROUND_COLOR

        loginProvider = intent.getStringExtra(EXTRA_PROVIDER)
            ?.let { runCatching { AccountProvider.valueOf(it) }.getOrNull() }
            ?: AccountProvider.NONE
        siteName = intent.getStringExtra(EXTRA_SITE_NAME).orEmpty()

        if (loginProvider == AccountProvider.NONE) {
            finishCanceled()
            return
        }

        currentUrl = defaultLoginUrl(
            siteUrl = intent.getStringExtra(EXTRA_SITE_URL).orEmpty(),
            provider = loginProvider,
        )

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(BACKGROUND_COLOR)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }

        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            setBackgroundColor(BACKGROUND_COLOR)
        }

        val backButton = createIconButton(android.R.drawable.ic_media_previous, "返回")
        val goButton = createIconButton(android.R.drawable.ic_menu_send, "打开")
        val captureButton = createIconButton(android.R.drawable.ic_menu_save, "读取并保存")
        val closeButton = createIconButton(android.R.drawable.ic_menu_close_clear_cancel, "关闭")
        val fieldBackground = roundedDrawable(FIELD_BACKGROUND, 14)

        val input = EditText(this).apply {
            urlField = this
            setText(currentUrl)
            setTextColor(TEXT_COLOR)
            setHintTextColor(HINT_COLOR)
            background = fieldBackground
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setSingleLine()
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_GO
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(8)
                marginEnd = dp(8)
            }
        }

        val progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            progressBar = this
            visibility = View.GONE
            max = 100
            isIndeterminate = false
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(3),
            )
        }

        val status = TextView(this).apply {
            statusView = this
            visibility = View.GONE
            setTextColor(TEXT_COLOR)
            textSize = 13f
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = roundedDrawable(STATUS_BACKGROUND, 12)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                marginStart = dp(12)
                marginEnd = dp(12)
                topMargin = dp(4)
            }
        }

        val browser = WebView(this).apply {
            webView = this
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f,
            )
            setBackgroundColor(Color.WHITE)
        }

        toolbar.addView(backButton)
        toolbar.addView(input)
        toolbar.addView(goButton)
        toolbar.addView(captureButton)
        toolbar.addView(closeButton)

        root.addView(toolbar)
        root.addView(progress)
        root.addView(status)
        root.addView(browser)
        setContentView(root)

        configureWebView(browser)

        backButton.setOnClickListener {
            val view = webView
            if (view != null && view.canGoBack()) {
                view.goBack()
            } else {
                finishCanceled()
            }
        }
        goButton.setOnClickListener { loadFromField() }
        captureButton.setOnClickListener { captureCurrentLogin() }
        closeButton.setOnClickListener { finishCanceled() }
        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_GO) {
                loadFromField()
                true
            } else {
                false
            }
        }

        showStatus("正在打开 $siteName 登录页...")
        browser.loadUrl(currentUrl)
    }

    override fun onBackPressed() {
        val view = webView
        if (view != null && view.canGoBack()) {
            view.goBack()
        } else {
            finishCanceled()
        }
    }

    override fun onDestroy() {
        webView?.destroy()
        webView = null
        super.onDestroy()
    }

    private fun configureWebView(view: WebView) {
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(view, true)

        view.layoutDirection = View.LAYOUT_DIRECTION_LTR
        view.textDirection = View.TEXT_DIRECTION_LTR
        view.clearCache(true)
        view.clearHistory()

        view.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            javaScriptCanOpenWindowsAutomatically = true
            setSupportMultipleWindows(false)
            cacheMode = WebSettings.LOAD_NO_CACHE
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            builtInZoomControls = true
            displayZoomControls = false
            loadWithOverviewMode = false
            useWideViewPort = false
            textZoom = 100
            saveFormData = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                forceDark = WebSettings.FORCE_DARK_OFF
            }
        }
        view.isFocusable = true
        view.isFocusableInTouchMode = true

        view.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(webView: WebView, newProgress: Int) {
                progressBar?.apply {
                    progress = newProgress
                    visibility = if (newProgress in 0..99) View.VISIBLE else View.GONE
                }
            }
        }

        view.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                loadError = false
                currentUrl = url
                urlField?.setText(url)
                showStatus("正在加载页面...")
            }

            override fun onPageFinished(view: WebView, url: String) {
                currentUrl = url
                urlField?.setText(url)
                applyLeftToRightFix(view)
                if (!loadError) {
                    hideStatus()
                }
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError,
            ) {
                if (!request.isForMainFrame) return
                loadError = true
                showStatus("页面加载失败：${error.description}")
            }

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                return false
            }
        }
    }

    private fun loadFromField() {
        val target = resolveTargetUrl(urlField?.text?.toString())
        currentUrl = target
        webView?.loadUrl(target)
        showStatus("正在打开页面...")
    }

    private fun captureCurrentLogin() {
        val view = webView ?: return
        val targetUrl = view.url ?: currentUrl
        CookieManager.getInstance().flush()
        showStatus("正在读取登录信息...")

        val script = when (loginProvider) {
            AccountProvider.DEEPSEEK -> """
                (function() {
                  try {
                    var raw = localStorage.getItem('userToken');
                    if (!raw) {
                      return JSON.stringify({ success: false, error: 'userToken not found in localStorage' });
                    }
                    var tokenData = JSON.parse(raw);
                    if (tokenData && tokenData.value) {
                      return JSON.stringify({ success: true, token: tokenData.value });
                    }
                    return JSON.stringify({ success: false, error: 'userToken.value not found' });
                  } catch (e) {
                    return JSON.stringify({ success: false, error: e.message });
                  }
                })();
            """.trimIndent()

            AccountProvider.NEW_API -> """
                (function() {
                  return JSON.stringify({
                    token: localStorage.getItem('token') || localStorage.getItem('userToken') || '',
                    user: localStorage.getItem('user') || localStorage.getItem('user_info') || ''
                  });
                })();
            """.trimIndent()

            AccountProvider.NONE -> {
                finishCanceled()
                return
            }
        }

        view.evaluateJavascript(script) { rawResult ->
            val decoded = decodeJsResult(rawResult)
            val payload = runCatching { JSONObject(decoded) }.getOrNull()
            val error = payload?.optString("error").orEmpty()
            val token = payload?.optString("token").orEmpty().trim().takeIf { it.isNotBlank() }
            val cookie = CookieManager.getInstance().getCookie(targetUrl).orEmpty().trim()
                .takeIf { it.isNotBlank() }
            val userId = extractWebUserId(payload?.optString("user").orEmpty())

            when (loginProvider) {
                AccountProvider.DEEPSEEK -> {
                    if (token != null) {
                        finishWithResult(token, null, null)
                    } else {
                        showStatus(error.ifBlank { "未读取到 userToken，请先完成登录后再试" })
                    }
                }

                AccountProvider.NEW_API -> {
                    if (cookie != null && userId != null) {
                        finishWithResult(token, cookie, userId)
                    } else {
                        showStatus("未读取到完整登录态，请先完成登录后再试")
                    }
                }

                AccountProvider.NONE -> finishCanceled()
            }
        }
    }

    private fun finishWithResult(token: String?, cookie: String?, userId: String?) {
        if (resultDelivered) return
        resultDelivered = true
        setResult(
            Activity.RESULT_OK,
            Intent().apply {
                putExtra(EXTRA_TOKEN, token)
                putExtra(EXTRA_COOKIE, cookie)
                putExtra(EXTRA_USER_ID, userId)
            },
        )
        finish()
    }

    private fun finishCanceled() {
        if (resultDelivered) return
        resultDelivered = true
        setResult(Activity.RESULT_CANCELED)
        finish()
    }

    private fun showStatus(message: String) {
        statusView?.apply {
            text = message
            visibility = View.VISIBLE
        }
    }

    private fun hideStatus() {
        statusView?.visibility = View.GONE
    }

    private fun resolveTargetUrl(input: String?): String {
        val trimmed = input?.trim().orEmpty()
        val fallback = defaultLoginUrl(
            siteUrl = intent.getStringExtra(EXTRA_SITE_URL).orEmpty(),
            provider = loginProvider,
        )
        val url = if (trimmed.isBlank()) fallback else normalizeUrl(trimmed)
        return url
    }

    private fun applyLeftToRightFix(view: WebView) {
        val script = """
            (function() {
              var style = document.getElementById('codex-ltr-fix');
              if (!style) {
                style = document.createElement('style');
                style.id = 'codex-ltr-fix';
                style.textContent = 'html,body,input,textarea,[contenteditable="true"]{direction:ltr!important;unicode-bidi:isolate!important;text-align:left!important;} input[type="tel"],input[type="text"],input[type="password"],input[type="number"]{direction:ltr!important;unicode-bidi:isolate!important;text-align:left!important;}';
                document.head && document.head.appendChild(style);
              }
              document.documentElement.setAttribute('dir', 'ltr');
              if (document.body) {
                document.body.setAttribute('dir', 'ltr');
              }
              document.querySelectorAll('input, textarea, [contenteditable="true"]').forEach(function(el) {
                el.setAttribute('dir', 'ltr');
                el.style.setProperty('direction', 'ltr', 'important');
                el.style.setProperty('unicode-bidi', 'isolate', 'important');
                el.style.setProperty('text-align', 'left', 'important');
              });
            })();
        """.trimIndent()
        view.evaluateJavascript(script, null)
    }

    private fun createIconButton(iconRes: Int, description: String): ImageButton =
        ImageButton(this).apply {
            setImageResource(iconRes)
            contentDescription = description
            background = roundedDrawable(BUTTON_BACKGROUND, 12)
            imageTintList = android.content.res.ColorStateList.valueOf(TEXT_COLOR)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(8), dp(8), dp(8), dp(8))
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(40)).apply {
                marginStart = dp(6)
            }
        }

    private fun roundedDrawable(color: Int, radiusDp: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(color)
        }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).roundToInt()

    companion object {
        const val EXTRA_SITE_NAME = "web_login_site_name"
        const val EXTRA_SITE_URL = "web_login_site_url"
        const val EXTRA_PROVIDER = "web_login_provider"
        const val EXTRA_TOKEN = "web_login_token"
        const val EXTRA_COOKIE = "web_login_cookie"
        const val EXTRA_USER_ID = "web_login_user_id"
    }
}

fun WebLoginActivity.Companion.createIntent(
    context: Context,
    site: SiteEntity,
    provider: AccountProvider,
): Intent =
    Intent(context, WebLoginActivity::class.java).apply {
        putExtra(WebLoginActivity.EXTRA_SITE_NAME, site.name)
        putExtra(WebLoginActivity.EXTRA_SITE_URL, site.apiUrl)
        putExtra(WebLoginActivity.EXTRA_PROVIDER, provider.name)
    }

private fun defaultLoginUrl(siteUrl: String, provider: AccountProvider): String =
    when (provider) {
        AccountProvider.DEEPSEEK -> "https://platform.deepseek.com"
        AccountProvider.NEW_API -> baseUrlForUi(siteUrl)
        AccountProvider.NONE -> normalizeUrl(siteUrl)
    }

private fun baseUrlForUi(apiUrl: String): String {
    val trimmed = normalizeUrl(apiUrl).removeSuffix("/")
    val schemeEnd = trimmed.indexOf("://")
    if (schemeEnd < 0) return trimmed
    val pathStart = trimmed.indexOf('/', startIndex = schemeEnd + 3)
    return if (pathStart < 0) trimmed else trimmed.substring(0, pathStart)
}

private fun normalizeUrl(url: String): String {
    val trimmed = url.trim()
    if (trimmed.isBlank()) return "https://"
    return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
}

private fun decodeJsResult(raw: String?): String {
    val value = raw?.trim().orEmpty()
    if (value.isBlank() || value == "null") return "{}"
    return runCatching { JSONArray("[$value]").optString(0) }.getOrDefault(value)
}

private fun extractWebUserId(rawUser: String): String? {
    if (rawUser.isBlank()) return null
    rawUser.toLongOrNull()?.let { return it.toString() }
    return runCatching {
        val obj = JSONObject(rawUser)
        listOf("id", "user_id", "userId").firstNotNullOfOrNull { key ->
            obj.optString(key).takeIf { it.isNotBlank() }
        } ?: obj.optJSONObject("data")?.let { data ->
            listOf("id", "user_id", "userId").firstNotNullOfOrNull { key ->
                data.optString(key).takeIf { it.isNotBlank() }
            }
        }
    }.getOrNull()
}

private const val BACKGROUND_COLOR = 0xFF111418.toInt()
private const val FIELD_BACKGROUND = 0xFF1F2630.toInt()
private const val BUTTON_BACKGROUND = 0xFF242B33.toInt()
private const val STATUS_BACKGROUND = 0xFF202733.toInt()
private const val TEXT_COLOR = 0xFFE4E8EE.toInt()
private const val HINT_COLOR = 0xFF9BA7B3.toInt()
