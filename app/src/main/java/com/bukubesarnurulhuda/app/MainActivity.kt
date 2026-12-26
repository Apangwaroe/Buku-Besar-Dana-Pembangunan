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

        // 1. HILANGKAN BAR HITAM DI AREA KAMERA / PONI HP (NOTCH)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        // Wadah utama layar penuh
        val container = FrameLayout(this)
        container.setBackgroundColor(Color.parseColor("#022C22"))

        webView = WebView(this)

        // 2. TUTUPI BANNER GOOGLE APPS SCRIPT (2 BARIS = ~64dp)
        // Jika masih kelihatan sedikit, naikkan angka 64 menjadi 70 atau 74.
        // Jika tulisan Bismillah terpotong, turunkan angka 64 menjadi 56 atau 58.
        val bannerHeightPx = dpToPx(64)
        val params = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        params.topMargin = -bannerHeightPx
        container.addView(webView, params)

        setContentView(container)

        // Mode layar penuh (sembunyikan bar sinyal, jam, baterai)
        hideSystemUI()

        // Mesin suara Android (Text-to-Speech Bahasa Indonesia)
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
                val hideJs = """
                    (function() {
                        var style = document.createElement('style');
                        style.innerHTML = '
                            .docs-butterbar-container, #warning-bar, [id*="warning"],
                            a[href*="report_abuse"], a[href*="support.google.com"] {
                                display: none !important;
                            }
                        ';
                        document.head.appendChild(style);
                    })();
                """.trimIndent()
                view?.evaluateJavascript(hideJs, null)
            }
        }

        webView.webChromeClient = WebChromeClient()

        // Jembatan suara untuk fungsi playVoice() di HTML
        webView.addJavascriptInterface(WebAppInterface(), "AndroidVoice")

        // GANTI dengan URL Web App Google Apps Script Anda
        webView.loadUrl("https://script.google.com/macros/s/AKfycby7BxWA2zxiddvMMvJMAONPheyTVBl8DMqmCEdEKog6NAiycB-YeXK7L5-lGetjwUkUhQ/exec")
    }

    // FITUR KONFIRMASI KELUAR APLIKASI
    private fun showExitDialog() {
        val dialog = AlertDialog.Builder(this).create()

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
        }

        val headerTitle = TextView(this).apply {
            text = "Keluar Aplikasi"
            setTextColor(Color.WHITE)
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setBackgroundColor(Color.parseColor("#065F46"))
            setPadding(dpToPx(24), dpToPx(20), dpToPx(24), dpToPx(20))
        }
        rootLayout.addView(headerTitle)

        val messageText = TextView(this).apply {
            text = "Apakah Anda yakin ingin keluar dari aplikasi Buku Besar Masjid Jami' Nurul Huda?"
            setTextColor(Color.parseColor("#1E293B"))
            textSize = 16f
            setLineSpacing(dpToPx(4).toFloat(), 1f)
            setPadding(dpToPx(24), dpToPx(28), dpToPx(24), dpToPx(24))
        }
        rootLayout.addView(messageText)

        val buttonRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(dpToPx(16), dpToPx(0), dpToPx(16), dpToPx(16))
        }

        val btnBatal = Button(this).apply {
            text = "BATAL"
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
            isAllCaps = true
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#065F46"))
                cornerRadius = dpToPx(6).toFloat()
            }
            setPadding(dpToPx(20), dpToPx(10), dpToPx(20), dpToPx(10))
            setOnClickListener { dialog.dismiss() }
        }
        val batalParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            marginEnd = dpToPx(8)
        }

        val btnKeluar = Button(this).apply {
            text = "YA, KELUAR"
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
            isAllCaps = true
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#DC2626"))
                cornerRadius = dpToPx(6).toFloat()
            }
            setPadding(dpToPx(20), dpToPx(10), dpToPx(20), dpToPx(10))
            setOnClickListener {
                dialog.dismiss()
                finishAffinity()
            }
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

    @Deprecated("Deprecated in Java")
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
