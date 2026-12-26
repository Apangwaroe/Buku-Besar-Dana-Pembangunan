 package com.bukubesarnurulhuda.app

import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var webView: WebView
    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Hilangkan bar hitam di area kamera / poni HP (notch)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        val container = FrameLayout(this)
        container.setBackgroundColor(Color.parseColor("#022C22"))

        webView = WebView(this)

        // 2. Tutupi banner Google Apps Script (2 baris = ~64dp)
        val bannerHeightPx = dpToPx(98)
        val params = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        params.topMargin = -bannerHeightPx
        container.addView(webView, params)

        setContentView(container)

        hideSystemUI()

        // Inisialisasi suara Android (Text-to-Speech)
        tts = TextToSpeech(this, this)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            allowFileAccess = true
            loadWithOverviewMode = true
            useWideViewPort = true
        }

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                val hideJs = "(function(){var s=document.createElement('style');s.innerHTML='.docs-butterbar-container,#warning-bar,a[href*=\"report_abuse\"],a[href*=\"support.google.com\"]{display:none!important;}';document.head.appendChild(s);})();"
                view?.evaluateJavascript(hideJs, null)
            }
        }

        webView.webChromeClient = WebChromeClient()
        webView.addJavascriptInterface(WebAppInterface(), "AndroidVoice")

        // GANTI dengan URL Web App Google Apps Script Anda
        webView.loadUrl("https://script.google.com/macros/s/AKfycby7BxWA2zxiddvMMvJMAONPheyTVBl8DMqmCEdEKog6NAiycB-YeXK7L5-lGetjwUkUhQ/exec")
    }

    private fun showExitDialog() {
        val dialog = AlertDialog.Builder(this).create()

        val rootLayout = LinearLayout(this)
        rootLayout.orientation = LinearLayout.VERTICAL
        rootLayout.setBackgroundColor(Color.WHITE)

        val headerTitle = TextView(this)
        headerTitle.text = "Keluar Aplikasi"
        headerTitle.setTextColor(Color.WHITE)
        headerTitle.textSize = 20f
        headerTitle.setTypeface(null, Typeface.BOLD)
        headerTitle.setBackgroundColor(Color.parseColor("#065F46"))
        headerTitle.setPadding(dpToPx(24), dpToPx(20), dpToPx(24), dpToPx(20))
        rootLayout.addView(headerTitle)

        val messageText = TextView(this)
        messageText.text = "Apakah Anda yakin ingin keluar dari aplikasi Buku Besar Masjid Jami' Nurul Huda?"
        messageText.setTextColor(Color.parseColor("#1E293B"))
        messageText.textSize = 16f
        messageText.setLineSpacing(dpToPx(4).toFloat(), 1f)
        messageText.setPadding(dpToPx(24), dpToPx(28), dpToPx(24), dpToPx(24))
        rootLayout.addView(messageText)

        val buttonRow = LinearLayout(this)
        buttonRow.orientation = LinearLayout.HORIZONTAL
        buttonRow.gravity = Gravity.END
        buttonRow.setPadding(dpToPx(16), 0, dpToPx(16), dpToPx(16))

        val batalBg = GradientDrawable()
        batalBg.setColor(Color.parseColor("#065F46"))
        batalBg.cornerRadius = dpToPx(6).toFloat()

        val btnBatal = Button(this)
        btnBatal.text = "BATAL"
        btnBatal.setTextColor(Color.WHITE)
        btnBatal.setTypeface(null, Typeface.BOLD)
        btnBatal.isAllCaps = true
        btnBatal.background = batalBg
        btnBatal.setPadding(dpToPx(20), dpToPx(10), dpToPx(20), dpToPx(10))
        btnBatal.setOnClickListener { dialog.dismiss() }

        val batalParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        batalParams.marginEnd = dpToPx(8)

        val keluarBg = GradientDrawable()
        keluarBg.setColor(Color.parseColor("#DC2626"))
        keluarBg.cornerRadius = dpToPx(6).toFloat()

        val btnKeluar = Button(this)
        btnKeluar.text = "YA, KELUAR"
        btnKeluar.setTextColor(Color.WHITE)
        btnKeluar.setTypeface(null, Typeface.BOLD)
        btnKeluar.isAllCaps = true
        btnKeluar.background = keluarBg
        btnKeluar.setPadding(dpToPx(20), dpToPx(10), dpToPx(20), dpToPx(10))
        btnKeluar.setOnClickListener {
            dialog.dismiss()
            finishAffinity()
        }

        val keluarParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        buttonRow.addView(btnBatal, batalParams)
        buttonRow.addView(btnKeluar, keluarParams)
        rootLayout.addView(buttonRow)

        dialog.setView(rootLayout)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("id", "ID"))
            isTtsReady = (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED)
        }
    }

    inner class WebAppInterface {
        @JavascriptInterface
        fun speak(text: String) {
            runOnUiThread {
                if (isTtsReady && text.isNotBlank()) {
                    tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "VOICE_ID")
                }
            }
        }
    }

    private fun dpToPx(dp: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    private fun hideSystemUI() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let { controller ->
                controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                )
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemUI()
        }
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            showExitDialog()
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
