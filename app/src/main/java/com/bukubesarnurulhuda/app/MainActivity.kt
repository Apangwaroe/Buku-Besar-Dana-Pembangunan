package com.nurulhuda.bukubesar // Pastikan sama dengan namespace di app/build.gradle.kts

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private var webView: WebView? = null
    private var progressBar: ProgressBar? = null
    private var fileUploadCallback: ValueCallback<Array<Uri>>? = null

    // GANTI DENGAN URL /exec GOOGLE APPS SCRIPT ANDA
    private val webAppUrl = "https://script.google.com/macros/s/AKfycby7BxWA2zxiddvMMvJMAONPheyTVBl8DMqmCEdEKog6NAiycB-YeXK7L5-lGetjwUkUhQ/exec"

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (fileUploadCallback != null) {
            val results = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
            fileUploadCallback?.onReceiveValue(results)
            fileUploadCallback = null
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val rootLayout = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.WHITE)
        }

        val wv = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        webView = wv

        val pb = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                8
            ).apply { gravity = Gravity.TOP }
            max = 100
            visibility = View.VISIBLE
        }
        progressBar = pb

        rootLayout.addView(wv)
        rootLayout.addView(pb)
        setContentView(rootLayout)

        val webSettings: WebSettings = wv.settings
        webSettings.javaScriptEnabled = true
        webSettings.domStorageEnabled = true
        webSettings.databaseEnabled = true
        webSettings.allowFileAccess = true
        webSettings.allowContentAccess = true
        webSettings.useWideViewPort = true
        webSettings.loadWithOverviewMode = true
        webSettings.builtInZoomControls = true
        webSettings.displayZoomControls = false
        webSettings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW

        // Hubungkan tombol Cetak PDF di Index.html dengan Android PrintManager (Multi-Halaman)
        wv.addJavascriptInterface(WebAppInterface(this, wv), "AndroidPrint")

        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val url = request?.url?.toString() ?: return false
                if (url.startsWith("whatsapp://") ||
                    url.startsWith("https://api.whatsapp.com") ||
                    url.startsWith("https://wa.me") ||
                    url.startsWith("tel:") ||
                    url.startsWith("mailto:")
                ) {
                    return try {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        true
                    } catch (e: Exception) {
                        Toast.makeText(this@MainActivity, "Aplikasi tidak ditemukan", Toast.LENGTH_SHORT).show()
                        true
                    }
                }
                return false
            }
        }

        wv.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                super.onProgressChanged(view, newProgress)
                pb.progress = newProgress
                pb.visibility = if (newProgress < 100) View.VISIBLE else View.GONE
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                fileUploadCallback?.onReceiveValue(null)
                fileUploadCallback = filePathCallback

                val intent = fileChooserParams?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                }
                return try {
                    fileChooserLauncher.launch(intent)
                    true
                } catch (e: Exception) {
                    fileUploadCallback = null
                    false
                }
            }
        }

        // Menangani tombol Back HP dengan dialog konfirmasi keluar berwarna jelas & kontras
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (wv.canGoBack()) {
                    wv.goBack()
                } else {
                    showExitConfirmationDialog()
                }
            }
        })

        wv.loadUrl(webAppUrl)
    }

    /**
     * Dialog Konfirmasi Keluar Aplikasi dengan warna tombol tegas & kontras tinggi
     */
    private fun showExitConfirmationDialog() {
        val titleView = TextView(this).apply {
            text = "Keluar Aplikasi"
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#FFFFFF"))
            setBackgroundColor(Color.parseColor("#064E3B")) // Hijau zamrud tua
            setPadding(48, 36, 48, 36)
        }

        val dialog = AlertDialog.Builder(this)
            .setCustomTitle(titleView)
            .setMessage("Apakah Anda yakin ingin keluar dari aplikasi Buku Besar Masjid Jami' Nurul Huda?")
            .setPositiveButton("YA, KELUAR") { _, _ ->
                finishAffinity()
            }
            .setNegativeButton("BATAL") { d, _ ->
                d.dismiss()
            }
            .create()

        dialog.setOnShowListener {
            // Atur latar dialog putih bersih
            dialog.window?.setBackgroundDrawableResource(android.R.color.white)

            // Teks pesan hitam pekat agar sangat jelas
            val messageView = dialog.findViewById<TextView>(android.R.id.message)
            messageView?.apply {
                setTextColor(Color.parseColor("#0F172A"))
                textSize = 15f
                setPadding(48, 36, 48, 24)
            }

            // Tombol "YA, KELUAR" — Merah tegas, teks putih tebal
            val positiveBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            positiveBtn.apply {
                setBackgroundColor(Color.parseColor("#DC2626"))
                setTextColor(Color.WHITE)
                setTypeface(null, Typeface.BOLD)
                setPadding(40, 20, 40, 20)
                isAllCaps = false
            }

            // Tombol "BATAL" — Hijau zamrud tegas, teks putih tebal
            val negativeBtn = dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
            negativeBtn.apply {
                setBackgroundColor(Color.parseColor("#065F46"))
                setTextColor(Color.WHITE)
                setTypeface(null, Typeface.BOLD)
                setPadding(40, 20, 40, 20)
                isAllCaps = false
            }

            // Beri jarak antar kedua tombol agar tidak menempel
            val params = negativeBtn.layoutParams as? ViewGroup.MarginLayoutParams
            params?.setMargins(0, 0, 24, 0)
            negativeBtn.layoutParams = params
        }

        dialog.show()
    }

    class WebAppInterface(private val context: Context, private val webView: WebView) {
        @JavascriptInterface
        fun printPage() {
            webView.post {
                try {
                    val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
                    val jobName = "Laporan_Buku_Besar_Nurul_Huda"
                    val printAdapter = webView.createPrintDocumentAdapter(jobName)

                    val printAttributes = PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                        .setResolution(PrintAttributes.Resolution("pdf", "pdf", 300, 300))
                        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                        .build()

                    printManager.print(jobName, printAdapter, printAttributes)
                } catch (e: Exception) {
                    Toast.makeText(context, "Gagal mencetak: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
