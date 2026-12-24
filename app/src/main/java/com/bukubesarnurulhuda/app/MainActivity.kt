package com.bukubesarnurulhuda.app

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.io.FileOutputStream
import android.graphics.Color
import android.graphics.Typeface
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private var filePathCallback: ValueCallback<Array<Uri>>? = null

    // GANTI dengan URL /exec Web App Google Apps Script Buku Besar Anda
    private val APP_URL = "https://script.google.com/macros/s/AKfycby7BxWA2zxiddvMMvJMAONPheyTVBl8DMqmCEdEKog6NAiycB-YeXK7L5-lGetjwUkUhQ/exec"

    // Menangani upload foto Nota, TTD Elektronik, dan Stempel dari HP
    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (filePathCallback == null) return@registerForActivityResult
        val results: Array<Uri>? = if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { arrayOf(it) }
                ?: result.data?.clipData?.let { clipData ->
                    Array(clipData.itemCount) { i -> clipData.getItemAt(i).uri }
                }
        } else {
            null
        }
        filePathCallback?.onReceiveValue(results)
        filePathCallback = null
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this)
        setContentView(webView)

        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.setSupportZoom(false)
        settings.allowFileAccess = true
        settings.allowContentAccess = true
        settings.setSupportMultipleWindows(false)
        settings.javaScriptCanOpenWindowsAutomatically = true

        // Bridge untuk Cetak PDF & Simpan PDF
        webView.addJavascriptInterface(WebAppInterface(this), "AndroidPrint")

        // Menangani download file (PDF / Blob / Base64)
        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            if (url.startsWith("blob:")) {
                val js = """
                    fetch('$url').then(r => r.blob()).then(b => {
                        var reader = new FileReader();
                        reader.readAsDataURL(b);
                        reader.onloadend = function() {
                            window.AndroidPrint.saveBase64Pdf(reader.result, 'Buku_Besar_Nurul_Huda.pdf');
                        }
                    });
                """.trimIndent()
                webView.evaluateJavascript(js, null)
            } else if (url.startsWith("data:")) {
                WebAppInterface(this).saveBase64Pdf(url, "Buku_Besar_Nurul_Huda.pdf")
            } else {
                try {
                    val request = DownloadManager.Request(Uri.parse(url))
                    request.setMimeType(mimeType)
                    val cookies = CookieManager.getInstance().getCookie(url)
                    request.addRequestHeader("cookie", cookies)
                    request.addRequestHeader("User-Agent", userAgent)
                    request.setDescription("Mengunduh file...")
                    val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                    request.setTitle(fileName)
                    request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                    val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                    dm.enqueue(request)
                    Toast.makeText(this, "Mengunduh $fileName...", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(this, "Gagal mengunduh: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView?,
                callback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                filePathCallback?.onReceiveValue(null)
                filePathCallback = callback
                return try {
                    val intent = fileChooserParams?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                        type = "*/*"
                    }
                    fileChooserLauncher.launch(intent)
                    true
                } catch (e: Exception) {
                    filePathCallback = null
                    Toast.makeText(this@MainActivity, "Gagal membuka pemilih file", Toast.LENGTH_SHORT).show()
                    false
                }
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val url = request?.url?.toString() ?: return false
                // Buka link WhatsApp di aplikasi WhatsApp HP
                if (url.startsWith("https://api.whatsapp.com") || url.startsWith("whatsapp://")) {
                    return try {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        true
                    } catch (e: Exception) {
                        false
                    }
                }
                return false
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                val injectJs = """
                    (function() {
                        // 1. Alihkan window.print() ke PrintManager Android
                        window.print = function() {
                            if (window.AndroidPrint) {
                                window.AndroidPrint.printPage();
                            }
                        };

                        // 2. Sembunyikan banner peringatan Google Apps Script
                        function hideWarning() {
                            var selectors = [
                                '#warning-bar',
                                '.warning-bar',
                                '.script-application-auth-banner',
                                'div[role="alert"]',
                                '#sandboxFrame + div'
                            ];
                            selectors.forEach(function(sel) {
                                var el = document.querySelector(sel);
                                if (el) el.style.display = 'none';
                            });
                            var allDivs = document.querySelectorAll('div, table');
                            for (var i = 0; i < allDivs.length; i++) {
                                var txt = allDivs[i].innerText || '';
                                if (txt.includes('This application was created by a Google Apps Script user') ||
                                    txt.includes('Aplikasi ini dibuat oleh pengguna Google Apps Script')) {
                                    allDivs[i].style.display = 'none';
                                    allDivs[i].style.height = '0px';
                                }
                            }
                            document.body.style.marginTop = '0px';
                            document.body.style.paddingTop = '0px';
                        }
                        hideWarning();
                        setInterval(hideWarning, 500);
                    })();
                """.trimIndent()
                view?.evaluateJavascript(injectJs, null)
            }
        }

        webView.loadUrl(APP_URL)

        // Konfirmasi otomatis saat tombol Kembali (Back) di HP ditekan
            private fun showExitConfirmationDialog() {
        val titleView = TextView(this).apply {
            text = "Keluar Aplikasi"
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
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
            // Latar belakang dialog putih bersih agar teks sangat kontras
            dialog.window?.setBackgroundDrawableResource(android.R.color.white)

            // Teks pesan hitam pekat
            val messageView = dialog.findViewById<TextView>(android.R.id.message)
            messageView?.apply {
                setTextColor(Color.parseColor("#0F172A"))
                textSize = 16f
                setPadding(48, 40, 48, 28)
            }

            // Tombol "YA, KELUAR" — Merah terang tegas, teks putih tebal
            val positiveBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            positiveBtn.apply {
                setBackgroundColor(Color.parseColor("#DC2626"))
                setTextColor(Color.WHITE)
                setTypeface(null, Typeface.BOLD)
                textSize = 14f
                setPadding(44, 24, 44, 24)
                isAllCaps = false
            }

            // Tombol "BATAL" — Hijau zamrud tegas, teks putih tebal
            val negativeBtn = dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
            negativeBtn.apply {
                setBackgroundColor(Color.parseColor("#065F46"))
                setTextColor(Color.WHITE)
                setTypeface(null, Typeface.BOLD)
                textSize = 14f
                setPadding(44, 24, 44, 24)
                isAllCaps = false
            }

            // Jarak antar tombol supaya tidak menempel
            val params = negativeBtn.layoutParams as? ViewGroup.MarginLayoutParams
            params?.setMargins(0, 0, 28, 0)
            negativeBtn.layoutParams = params
        }

        dialog.show()
    }

    inner class WebAppInterface(private val context: Context) {
        @JavascriptInterface
        fun printPage() {
            runOnUiThread {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
                val jobName = "Buku_Besar_Nurul_Huda"
                val printAdapter = webView.createPrintDocumentAdapter(jobName)
                printManager.print(
                    jobName,
                    printAdapter,
                    PrintAttributes.Builder().build()
                )
            }
        }

        @JavascriptInterface
        fun saveBase64Pdf(base64Data: String, fileName: String) {
            runOnUiThread {
                try {
                    val cleanBase64 = base64Data.substringAfter(",")
                    val pdfBytes = Base64.decode(cleanBase64, Base64.DEFAULT)
                    val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                    if (!downloadsDir.exists()) downloadsDir.mkdirs()
                    val file = File(downloadsDir, fileName)
                    FileOutputStream(file).use { it.write(pdfBytes) }
                    Toast.makeText(context, "PDF tersimpan di folder Download: $fileName", Toast.LENGTH_LONG).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Gagal menyimpan PDF: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
