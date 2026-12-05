package dev.galaxy.browser

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Message
import android.provider.Settings
import android.view.View
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.FrameLayout
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : AppCompatActivity() {
    private lateinit var root: FrameLayout
    private lateinit var shell: WebView
    private val tabs = HashMap<String, WebView>()
    private val cfgs = HashMap<String, String>()
    private val dls = HashMap<Long, String>()
    private var rect = intArrayOf(0, 0, 0, 0)
    private var activeId = ""
    private var startUrl: String? = null
    private var customView: View? = null
    private var customCb: WebChromeClient.CustomViewCallback? = null
    private var chooser: ValueCallback<Array<Uri>>? = null
    private var fsUser = false
    private val dens by lazy { resources.displayMetrics.density }
    private val docStart by lazy { WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT) }
    private val script by lazy {
        listOf("ui/galaxy.js", "ui/inject.js").joinToString("\n") { p -> assets.open(p).bufferedReader().use { it.readText() } }
    }
    private val pick = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        chooser?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(r.resultCode, r.data))
        chooser = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = FrameLayout(this)
        root.setBackgroundColor(Color.BLACK)
        setContentView(root)
        shell = WebView(this)
        setup(shell)
        shell.addJavascriptInterface(Bridge(), "AndroidBridge")
        shell.webChromeClient = Chrome()
        root.addView(shell, FrameLayout.LayoutParams(-1, -1))
        shell.loadUrl("file:///android_asset/ui/index.html")
        startUrl = intent?.data?.toString()
        ContextCompat.registerReceiver(this, dlDone, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE), ContextCompat.RECEIVER_EXPORTED)
        addOnNewIntentListener { i -> i.data?.toString()?.let { emit("cmd", JSONObject.quote("open?u=" + Uri.encode(it))) } }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { back() }
        })
    }

    override fun onDestroy() {
        unregisterReceiver(dlDone)
        tabs.values.forEach { it.destroy() }
        shell.destroy()
        super.onDestroy()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setup(wv: WebView, incog: Boolean = false, page: Boolean = false) {
        val s = wv.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.mediaPlaybackRequiresUserGesture = false
        s.useWideViewPort = true
        s.loadWithOverviewMode = false
        s.textZoom = 100
        wv.setBackgroundColor(Color.BLACK)
        if (page) {
            s.setSupportZoom(true)
            s.builtInZoomControls = true
            s.displayZoomControls = false
            s.setSupportMultipleWindows(true)
            s.javaScriptCanOpenWindowsAutomatically = false
            s.cacheMode = if (incog) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
            CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true)
        }
    }

    private fun emit(name: String, json: String) {
        shell.post { shell.evaluateJavascript("window.__native&&window.__native.emit(" + JSONObject.quote(name) + "," + json + ")", null) }
    }

    private fun cmd(c: String) {
        if (c == "fs") { fsUser = !fsUser; setFs(fsUser) } else emit("cmd", JSONObject.quote(c))
    }

    private fun setFs(on: Boolean) {
        val c = WindowCompat.getInsetsController(window, window.decorView)
        if (on) {
            c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            c.hide(WindowInsetsCompat.Type.systemBars())
        } else c.show(WindowInsetsCompat.Type.systemBars())
    }

    private fun applyRect(wv: WebView) {
        val lp = if (rect[2] <= 0 || rect[3] <= 0) FrameLayout.LayoutParams(-1, -1) else FrameLayout.LayoutParams(rect[2], rect[3])
        lp.leftMargin = rect[0]
        lp.topMargin = rect[1]
        wv.layoutParams = lp
    }

    private fun openTab(id: String, url: String, cfg: String, incog: Boolean) {
        val wv = WebView(this)
        cfgs[id] = cfg
        setup(wv, incog, true)
        wv.webViewClient = pageClient(id)
        wv.webChromeClient = Chrome()
        wv.setDownloadListener { u, ua, cd, mime, _ -> download(u, ua, cd, mime) }
        if (docStart) {
            try { WebViewCompat.addDocumentStartJavaScript(wv, "window.__G=" + cfg + ";" + script, setOf("*")) } catch (_: Throwable) {}
        }
        tabs[id] = wv
        applyRect(wv)
        root.addView(wv)
        wv.loadUrl(url)
    }

    private fun inject(v: WebView?, id: String) {
        v?.evaluateJavascript("if(!window.__gxi){window.__gxi=1;window.__G=" + (cfgs[id] ?: "{}") + ";" + script + "}", null)
    }

    private fun pageClient(id: String) = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(v: WebView?, r: WebResourceRequest?): Boolean {
            val u = r?.url ?: return false
            if (u.host == "galaxy-cmd.invalid") {
                cmd((u.path ?: "").trim('/') + (u.encodedQuery?.let { "?$it" } ?: ""))
                return true
            }
            val sch = u.scheme ?: ""
            if (sch != "http" && sch != "https" && sch != "about" && sch != "data" && sch != "blob" && sch != "file") {
                try { startActivity(Intent(Intent.ACTION_VIEW, u).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
                return true
            }
            return false
        }
        override fun doUpdateVisitedHistory(v: WebView?, url: String?, isReload: Boolean) {
            if (url != null) emit("nav", JSONArray().put(id).put(url).toString())
        }
        override fun onPageCommitVisible(v: WebView?, url: String?) { if (!docStart) inject(v, id) }
        override fun onPageFinished(v: WebView?, url: String?) { if (!docStart) inject(v, id) }
    }

    private fun download(url: String, ua: String?, cd: String?, mime: String?) {
        try {
            val name = URLUtil.guessFileName(url, cd, mime)
            val r = DownloadManager.Request(Uri.parse(url))
                .setMimeType(mime)
                .setTitle(name)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
            CookieManager.getInstance().getCookie(url)?.let { r.addRequestHeader("cookie", it) }
            ua?.let { r.addRequestHeader("User-Agent", it) }
            val id = (getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(r)
            dls[id] = url
            emit("dl", JSONArray().put(url).put(name).put("start").put("").toString())
        } catch (e: Exception) {
            emit("dl", JSONArray().put(url).put("").put("fail").put("").toString())
        }
    }

    private val dlDone = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) {
            val id = i?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) ?: return
            val url = dls.remove(id) ?: return
            val mgr = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            mgr.query(DownloadManager.Query().setFilterById(id)).use { q ->
                if (q.moveToFirst()) {
                    val ok = q.getInt(q.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) == DownloadManager.STATUS_SUCCESSFUL
                    val size = q.getLong(q.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                    val title = q.getString(q.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE)) ?: ""
                    emit("dl", JSONArray().put(url).put(title).put(if (ok) "ok" else "fail").put(size.toString()).toString())
                }
            }
        }
    }

    private fun back() {
        if (customView != null) { hideCustom(); return }
        shell.evaluateJavascript("window.__back&&window.__back()") { r ->
            if (r != "true") {
                val wv = tabs[activeId]
                if (wv != null && wv.visibility == View.VISIBLE && wv.canGoBack()) wv.goBack() else moveTaskToBack(true)
            }
        }
    }

    private fun hideCustom() {
        customView?.let { root.removeView(it) }
        customView = null
        customCb?.onCustomViewHidden()
        customCb = null
        setFs(fsUser)
    }

    private fun exec(cmd: String, a: JSONObject) {
        when (cmd) {
            "set_rect" -> {
                rect = intArrayOf((a.optDouble("x") * dens).toInt(), (a.optDouble("y") * dens).toInt(), (a.optDouble("w") * dens).toInt(), (a.optDouble("h") * dens).toInt())
                tabs.values.forEach { applyRect(it) }
            }
            "open_tab" -> openTab(a.getString("id"), a.getString("url"), a.optString("cfg", "{}"), a.optBoolean("incog"))
            "show_tab" -> {
                activeId = a.optString("id")
                tabs.forEach { (k, v) -> v.visibility = if (k == activeId) View.VISIBLE else View.GONE }
            }
            "close_tab" -> tabs.remove(a.optString("id"))?.let { root.removeView(it); it.destroy() }
            "tab_eval" -> tabs[a.optString("id")]?.evaluateJavascript(a.optString("js"), null)
            "fullscreen" -> { fsUser = !fsUser; setFs(fsUser) }
            "show_file" -> startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            "default_apps" -> startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
        }
    }

    private inner class Bridge {
        @JavascriptInterface
        fun invoke(cmd: String, args: String): String? {
            if (cmd == "startup_url") {
                val u = startUrl
                startUrl = null
                return u?.let { JSONObject.quote(it) }
            }
            val a = JSONObject(args)
            runOnUiThread { exec(cmd, a) }
            return null
        }
    }

    private inner class Chrome : WebChromeClient() {
        override fun onCreateWindow(view: WebView?, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message?): Boolean {
            val msg = resultMsg ?: return false
            val tmp = WebView(this@MainActivity)
            tmp.webViewClient = object : WebViewClient() {
                private var done = false
                private fun go(u: String?) {
                    if (!done && !u.isNullOrBlank() && u != "about:blank") {
                        done = true
                        emit("cmd", JSONObject.quote("open?u=" + Uri.encode(u)))
                        tmp.post { tmp.destroy() }
                    }
                }
                override fun shouldOverrideUrlLoading(v: WebView?, r: WebResourceRequest?): Boolean { go(r?.url?.toString()); return true }
                override fun onPageStarted(v: WebView?, u: String?, f: Bitmap?) { go(u) }
            }
            (msg.obj as WebView.WebViewTransport).webView = tmp
            msg.sendToTarget()
            return true
        }

        override fun onShowCustomView(v: View?, cb: CustomViewCallback?) {
            if (v == null || customView != null) { cb?.onCustomViewHidden(); return }
            customView = v
            customCb = cb
            root.addView(v, FrameLayout.LayoutParams(-1, -1))
            setFs(true)
        }

        override fun onHideCustomView() { hideCustom() }

        override fun onShowFileChooser(w: WebView?, cb: ValueCallback<Array<Uri>>?, p: FileChooserParams?): Boolean {
            chooser?.onReceiveValue(null)
            chooser = cb
            return try { pick.launch(p!!.createIntent()); true } catch (e: Exception) { chooser = null; false }
        }

        override fun onJsAlert(v: WebView?, url: String?, message: String?, r: JsResult?): Boolean {
            AlertDialog.Builder(this@MainActivity).setMessage(message).setPositiveButton("OK") { _, _ -> r?.confirm() }.setOnCancelListener { r?.cancel() }.show()
            return true
        }

        override fun onJsConfirm(v: WebView?, url: String?, message: String?, r: JsResult?): Boolean {
            AlertDialog.Builder(this@MainActivity).setMessage(message)
                .setPositiveButton("OK") { _, _ -> r?.confirm() }
                .setNegativeButton("Отмена") { _, _ -> r?.cancel() }
                .setOnCancelListener { r?.cancel() }.show()
            return true
        }

        override fun onJsPrompt(v: WebView?, url: String?, message: String?, def: String?, r: JsPromptResult?): Boolean {
            val et = EditText(this@MainActivity)
            et.setText(def ?: "")
            AlertDialog.Builder(this@MainActivity).setMessage(message).setView(et)
                .setPositiveButton("OK") { _, _ -> r?.confirm(et.text.toString()) }
                .setNegativeButton("Отмена") { _, _ -> r?.cancel() }
                .setOnCancelListener { r?.cancel() }.show()
            return true
        }
    }
}
