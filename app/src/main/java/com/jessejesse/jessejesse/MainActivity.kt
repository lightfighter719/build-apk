package com.jessejesse.jessejesse

import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        applyBannerColor()

        val webView: WebView = findViewById(R.id.webView)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.webViewClient = WebViewClient()

        val url = BuildConfig.APP_URL
        webView.loadUrl(url)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    private fun applyBannerColor() {
        val bannerColor = ContextCompat.getColor(this, R.color.app_banner_color)
        val isLightBanner = ColorUtils.calculateLuminance(bannerColor) > 0.5
        val titleColor = if (isLightBanner) Color.BLACK else Color.WHITE

        supportActionBar?.apply {
            setBackgroundDrawable(ColorDrawable(bannerColor))
            val titleText = title ?: getString(R.string.app_name)
            title = SpannableString(titleText).apply {
                setSpan(
                    ForegroundColorSpan(titleColor),
                    0,
                    length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }

        @Suppress("DEPRECATION")
        window.statusBarColor = bannerColor
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = isLightBanner
    }
}
