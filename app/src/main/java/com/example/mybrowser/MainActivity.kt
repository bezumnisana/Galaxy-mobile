package com.example.mybrowser

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.*
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private val ENGINES = listOf(
    Triple("Яндекс", "https://yandex.ru/search/?text=%s", "Я"),
    Triple("Google", "https://www.google.com/search?q=%s", "G"),
    Triple("DuckDuckGo", "https://duckduckgo.com/?q=%s", "D")
)
private const val DESKTOP_UA = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
private const val AD_HOSTS = "doubleclick.net googlesyndication.com adservice.google.com"

// Анимированный фон по умолчанию: чёрная дыра с диском и звёздами
private class GalaxyView(c: Context, lite: Boolean) : View(c) {
    private val rnd = Random(42)
    private val starN = if (lite) 120 else 280
    private val sx = FloatArray(starN) { rnd.nextFloat() }
    private val sy = FloatArray(starN) { rnd.nextFloat() }
    private val sp = FloatArray(starN) { rnd.nextFloat() * 6.28f }
    private val ss = FloatArray(starN) { 0.5f + rnd.nextFloat() * 1.5f }
    private val pN = if (lite) 240 else 1000
    private val pf = FloatArray(pN) { val x = rnd.nextFloat(); 0.25f + 0.7f * x * x }
    private val pa = FloatArray(pN) { rnd.nextFloat() * 6.28f }
    private val pb = FloatArray(pN) { rnd.nextFloat() }
    private val pc = FloatArray(pN) {
        if (rnd.nextFloat() < 0.8f) 25f + rnd.nextFloat() * 25f else 200f + rnd.nextFloat() * 50f
    }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hsv = FloatArray(3)
    private val delay = if (lite) 50L else 16L
    private var t = 0f

    private val tick = object : Runnable {
        override fun run() {
            t += 1f
            invalidate()
            postDelayed(this, delay)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        post(tick)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(tick)
        super.onDetachedFromWindow()
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val u = min(w, h) * 0.5f
        val cx = w / 2f
        val cy = h * 0.42f
        c.drawColor(Color.BLACK)
        paint.shader = null
        paint.style = Paint.Style.FILL
        for (i in 0 until starN) {
            val a = 0.3f + 0.7f * (0.5f + 0.5f * sin(t * 0.03f + sp[i]))
            paint.color = Color.argb((a * 255).toInt(), 255, 255, 255)
            c.drawCircle(sx[i] * w, sy[i] * h, ss[i], paint)
        }
        c.save()
        c.translate(cx, cy)
        c.scale(1f, 0.32f)
        for (i in 0 until pN) {
            val f = pf[i]
            val ang = pa[i] + t * 0.006f / f
            val a = ((0.35f + 0.65f * pb[i]) * (1.1f - f * 0.6f)).coerceIn(0f, 1f)
            hsv[0] = pc[i]
            hsv[1] = 0.7f
            hsv[2] = 1f
            paint.color = Color.HSVToColor((a * 255).toInt(), hsv)
            c.drawCircle(cos(ang) * u * f, sin(ang) * u * f, u * 0.012f * (1.25f - f), paint)
        }
        c.restore()
        paint.shader = RadialGradient(
            cx, cy, u * 0.5f,
            intArrayOf(0x00FFA040, 0xCCFFA040.toInt(), 0x00FFA040),
            floatArrayOf(0.4f, 0.46f, 1f), Shader.TileMode.CLAMP
        )
        c.drawCircle(cx, cy, u * 0.5f, paint)
        paint.shader = null
        paint.color = Color.BLACK
        c.drawCircle(cx, cy, u * 0.2f, paint)
    }
}

class MainActivity : Activity() {

    private data class H(val t: String, val u: String)

    private inner class Tab {
        val holder = FrameLayout(this@MainActivity)
        var home: View = buildHome()
        var web: WebView? = null
        var title = "Главная"
        var url = ""
        var homeOn = true
    }

    private val tabs = mutableListOf<Tab>()
    private var curIdx = 0
    private val cur: Tab get() = tabs[curIdx]

    private lateinit var p: SharedPreferences
    private lateinit var root: FrameLayout
    private lateinit var bgLayer: FrameLayout
    private lateinit var dimView: View
    private lateinit var sheetHolder: FrameLayout
    private lateinit var tabStrip: LinearLayout
    private lateinit var addr: EditText
    private lateinit var addrBox: LinearLayout
    private lateinit var contentHolder: FrameLayout
    private lateinit var prog: ProgressBar
    private lateinit var bottomBar: LinearLayout

    // ---------- хелперы ----------
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun str(k: String, d: String = "") = p.getString(k, null) ?: d
    private fun num(k: String, d: Int) = p.getString(k, null)?.toIntOrNull() ?: d
    private fun flag(k: String, d: Boolean = false) = p.getString(k, null)?.let { it == "1" } ?: d
    private fun eng() = num("eng", 0).coerceIn(0, ENGINES.size - 1)
    private fun lp(w: Int, h: Int, wt: Float = 0f) = LinearLayout.LayoutParams(w, h, wt)

    // стекло: полупрозрачная белая заливка с лёгким бликом и тонкой обводкой
    private fun glass(r: Float = dp(num("radius", 24)).toFloat(), a: Int = num("glass", 16)) = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(
            Color.argb((a * 255 / 100 + 30).coerceAtMost(255), 255, 255, 255),
            Color.argb(a * 255 / 100, 255, 255, 255)
        )
    ).apply {
        cornerRadius = r
        setStroke(dp(1), 0x55FFFFFF)
    }

    private fun onText(f: (String) -> Unit): TextWatcher = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = f(s?.toString().orEmpty())
        override fun afterTextChanged(s: Editable?) {}
    }

    private fun hideKb() {
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(root.windowToken, 0)
    }

    private fun iconBtn(t: String, act: () -> Unit) = TextView(this).apply {
        text = t
        textSize = 22f
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        background = glass(dp(21).toFloat(), num("glass", 16) + 6)
        setOnClickListener { act() }
    }

    private fun navBtn(t: String, act: () -> Unit) = TextView(this).apply {
        text = t
        textSize = 20f
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        setOnClickListener { act() }
    }

    // ---------- история ----------
    private fun hist(): List<H> = try {
        val a = JSONArray(str("hist", "[]"))
        List(a.length()) { i -> a.getJSONObject(i).let { H(it.optString("t"), it.optString("u")) } }
    } catch (e: Exception) {
        emptyList()
    }

    private fun addHistory(t: String, u: String) {
        if (!u.startsWith("http")) return
        val list = (listOf(H(t, u)) + hist().filter { it.u != u }).take(300)
        val a = JSONArray()
        list.forEach { a.put(JSONObject().put("t", it.t).put("u", it.u)) }
        p.edit().putString("hist", a.toString()).apply()
    }

    private fun suggestBox() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = glass(dp(16).toFloat(), num("glass", 16) + 8)
        setPadding(dp(4), dp(4), dp(4), dp(4))
        visibility = View.GONE
    }

    private fun refreshSuggest(box: LinearLayout, q: String) {
        box.removeAllViews()
        val items = hist().filter { q.isBlank() || it.t.contains(q, true) || it.u.contains(q, true) }.take(5)
        box.visibility = if (items.isEmpty()) View.GONE else View.VISIBLE
        items.forEach { h ->
            box.addView(TextView(this).apply {
                text = h.t.ifBlank { h.u }.take(60)
                setTextColor(Color.WHITE)
                textSize = 14f
                maxLines = 1
                setPadding(dp(12), dp(10), dp(12), dp(10))
                setOnClickListener { go(cur, h.u) }
            })
        }
    }

    // ---------- главный экран (каждая вкладка) ----------
    private fun buildHome(): View {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), 0, dp(24), dp(56))
        }
        col.addView(TextView(this).apply {
            text = "Galaxy"
            textSize = 52f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-thin", Typeface.NORMAL)
            letterSpacing = 0.12f
            setShadowLayer(dp(14).toFloat(), 0f, 0f, 0xAA8FB8FF.toInt())
        }, lp(WRAP_CONTENT, WRAP_CONTENT).apply { bottomMargin = dp(26) })

        val box = suggestBox()
        val q = EditText(this).apply {
            hint = "Поиск в ${ENGINES[eng()].first}"
            setHintTextColor(0xB3FFFFFF.toInt())
            setTextColor(Color.WHITE)
            textSize = 17f
            setSingleLine(true)
            gravity = Gravity.CENTER
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            imeOptions = EditorInfo.IME_ACTION_GO
            setPadding(dp(22), dp(16), dp(22), dp(16))
            background = glass(dp(28).toFloat(), num("glass", 16) + 6)
            setOnEditorActionListener { _, _, _ -> go(cur, text.toString()); true }
            addTextChangedListener(onText { if (hasFocus()) refreshSuggest(box, it) })
            setOnFocusChangeListener { _, f ->
                if (f) {
                    refreshSuggest(box, text.toString())
                } else {
                    box.visibility = View.GONE
                }
            }
        }
        col.addView(q, lp(MATCH_PARENT, WRAP_CONTENT))
        col.addView(box, lp(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(8) })

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        ENGINES.forEachIndexed { idx, e ->
            row.addView(TextView(this).apply {
                text = e.third
                textSize = 22f
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                background = glass(dp(28).toFloat(), if (idx == eng()) 34 else 12)
                setOnClickListener {
                    val typed = q.text.toString()
                    p.edit().putString("eng", idx.toString()).apply()
                    rebuildHomes()
                    if (typed.isNotBlank()) go(cur, typed)
                }
            }, lp(dp(56), dp(56)).apply { setMargins(dp(10), 0, dp(10), 0) })
        }
        col.addView(row, lp(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = dp(26) })
        return col
    }

    private fun rebuildHomes() {
        for (t in tabs) {
            t.holder.removeView(t.home)
            t.home = buildHome()
            t.holder.addView(t.home, 0, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            t.home.visibility = if (t.homeOn) View.VISIBLE else View.GONE
        }
    }

    // ---------- вкладки и навигация ----------
    private fun newTab(open: String? = null) {
        val t = Tab()
        tabs.add(t)
        contentHolder.addView(t.holder, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        t.holder.addView(t.home, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        selectTab(tabs.size - 1)
        if (open != null) go(t, open)
    }

    private fun selectTab(i: Int) {
        curIdx = i
        tabs.forEachIndexed { k, t -> t.holder.visibility = if (k == i) View.VISIBLE else View.GONE }
        showHome(cur, cur.homeOn)
    }

    private fun closeTab(i: Int) {
        val t = tabs.removeAt(i)
        contentHolder.removeView(t.holder)
        t.web?.destroy()
        if (i < curIdx) curIdx--
        curIdx = curIdx.coerceIn(0, tabs.size - 1)
        selectTab(curIdx)
    }

    private fun showHome(t: Tab, on: Boolean) {
        t.homeOn = on
        t.home.visibility = if (on) View.VISIBLE else View.GONE
        t.web?.visibility = if (on) View.GONE else View.VISIBLE
        if (on) {
            t.title = "Главная"
            t.url = ""
        }
        if (t === cur) {
            prog.visibility = View.GONE
            addr.setText(if (on) "" else t.url)
        }
        renderTabs()
    }

    private fun renderTabs() {
        tabStrip.removeAllViews()
        tabs.forEachIndexed { i, t ->
            val sel = i == curIdx
            val chip = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = glass(dp(16).toFloat(), if (sel) num("glass", 16) * 2 + 6 else num("glass", 16))
                setPadding(dp(12), dp(6), dp(6), dp(6))
                setOnClickListener { selectTab(i) }
                addView(TextView(this@MainActivity).apply {
                    text = t.title.take(18).ifBlank { "Главная" }
                    setTextColor(Color.WHITE)
                    textSize = 13f
                })
                if (tabs.size > 1) {
                    addView(TextView(this@MainActivity).apply {
                        text = " ✕"
                        setTextColor(Color.WHITE)
                        textSize = 13f
                        setPadding(dp(8), 0, dp(4), 0)
                        setOnClickListener { closeTab(i) }
                    })
                }
            }
            tabStrip.addView(chip, lp(WRAP_CONTENT, WRAP_CONTENT).apply { setMargins(0, 0, dp(6), 0) })
        }
    }

    private fun go(t: Tab, q: String) {
        val s = q.trim()
        if (s.isEmpty()) return
        val url = when {
            s.startsWith("http://") || s.startsWith("https://") -> s
            s.contains(' ') || !s.contains('.') -> ENGINES[eng()].second.replace("%s", Uri.encode(s))
            else -> "https://$s"
        }
        addHistory(s, url)
        t.url = url
        ensureWeb(t).loadUrl(url)
        showHome(t, false)
        addrBox.visibility = View.GONE
        hideKb()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configure(w: WebView) {
        w.settings.apply {
            javaScriptEnabled = flag("js", true)
            loadsImagesAutomatically = flag("imgs", true)
            textZoom = num("zoom", 100).coerceAtLeast(50)
            val desk = flag("desktop")
            useWideViewPort = desk
            loadWithOverviewMode = desk
            userAgentString = if (desk) DESKTOP_UA else WebSettings.getDefaultUserAgent(this@MainActivity)
            if (Build.VERSION.SDK_INT >= 33) {
                isAlgorithmicDarkeningAllowed = flag("dark")
            } else {
                forceDark = if (flag("dark")) WebSettings.FORCE_DARK_ON else WebSettings.FORCE_DARK_OFF
            }
        }
    }

    private fun ensureWeb(t: Tab): WebView {
        t.web?.let { return it }
        val w = WebView(this)
        w.setBackgroundColor(Color.TRANSPARENT)
        w.settings.domStorageEnabled = true
        w.settings.builtInZoomControls = true
        w.settings.displayZoomControls = false
        configure(w)
        w.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(v: WebView, x: Int) {
                if (t === cur) prog.progress = x
            }
        }
        w.webViewClient = object : WebViewClient() {
            val hosts = AD_HOSTS.split(" ")

            override fun shouldInterceptRequest(v: WebView, r: WebResourceRequest): WebResourceResponse? {
                if (!flag("ads", true)) return null
                val h = r.url.host ?: return null
                val blocked = hosts.any { h == it || h.endsWith(".$it") }
                return if (blocked) WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0))) else null
            }

            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
                if (r.url.scheme == "http" || r.url.scheme == "https") return false
                try { startActivity(Intent(Intent.ACTION_VIEW, r.url)) } catch (e: Exception) {}
                return true
            }

            override fun onPageStarted(v: WebView, u: String, f: Bitmap?) {
                t.url = u
                if (t === cur) {
                    prog.visibility = View.VISIBLE
                    if (!addr.hasFocus()) addr.setText(u)
                }
            }

            override fun onPageFinished(v: WebView, u: String) {
                t.title = v.title ?: u
                if (t === cur) prog.visibility = View.GONE
                addHistory(t.title, u)
                style(v)
                if (str("jsc").isNotBlank()) v.evaluateJavascript(str("jsc"), null)
                renderTabs()
            }
        }
        w.setDownloadListener { u, ua, cd, mime, _ ->
            val rq = DownloadManager.Request(Uri.parse(u)).setMimeType(mime)
                .addRequestHeader("User-Agent", ua)
                .addRequestHeader("Cookie", CookieManager.getInstance().getCookie(u) ?: "")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, URLUtil.guessFileName(u, cd, mime))
            (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(rq)
        }
        t.holder.addView(w, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        w.visibility = View.GONE
        t.web = w
        return w
    }

    // прозрачный фон для сайтов + свой CSS
    private fun style(v: WebView) {
        val css = (if (flag("see", true)) "html,body{background:transparent!important}" else "") + str("css")
        if (css.isBlank()) return
        v.evaluateJavascript(
            "(function(){var s=document.getElementById('_u');if(!s){s=document.createElement('style');" +
                "s.id='_u';document.documentElement.appendChild(s)}s.textContent=${JSONObject.quote(css)}})()",
            null
        )
    }

    // ---------- фон ----------
    private fun rebuildBg() {
        bgLayer.removeAllViews()
        val u = str("bg").takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
        if (u == null) {
            bgLayer.addView(GalaxyView(this, flag("lite")), MATCH_PARENT, MATCH_PARENT)
            return
        }
        try {
            val type = contentResolver.getType(u) ?: ""
            if (type.startsWith("video")) {
                val vv = VideoView(this)
                vv.setAudioFocusRequest(AudioManager.AUDIOFOCUS_NONE)
                vv.setOnPreparedListener { m ->
                    m.isLooping = true
                    m.setVolume(0f, 0f)
                    val dm = resources.displayMetrics
                    val k = maxOf(dm.widthPixels / m.videoWidth.toFloat(), dm.heightPixels / m.videoHeight.toFloat())
                    vv.layoutParams = FrameLayout.LayoutParams(
                        (m.videoWidth * k).toInt(), (m.videoHeight * k).toInt(), Gravity.CENTER
                    )
                    vv.start()
                }
                bgLayer.addView(vv, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT, Gravity.CENTER))
                vv.setVideoURI(u)
            } else {
                val iv = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
                val d = ImageDecoder.decodeDrawable(ImageDecoder.createSource(contentResolver, u)) { dec, info, _ ->
                    val k = maxOf(info.size.width, info.size.height) / 1920
                    if (k > 1) dec.setTargetSampleSize(k)
                }
                iv.setImageDrawable(d)
                (d as? AnimatedImageDrawable)?.apply {
                    repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                    start()
                }
                bgLayer.addView(iv, MATCH_PARENT, MATCH_PARENT)
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Не удалось загрузить фон", Toast.LENGTH_SHORT).show()
            bgLayer.addView(GalaxyView(this, flag("lite")), MATCH_PARENT, MATCH_PARENT)
        }
    }

    private fun pick() {
        startActivityForResult(
            Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE)
                .putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/*"))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),
            1
        )
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(rc: Int, res: Int, d: Intent?) {
        super.onActivityResult(rc, res, d)
        val u = d?.data ?: return
        if (rc == 1 && res == RESULT_OK) {
            try { contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (e: Exception) {}
            p.edit().putString("bg", u.toString()).apply()
            applyPrefs()
        }
    }

    // применяет все настройки сразу, без перезапуска
    private fun applyPrefs() {
        dimView.setBackgroundColor(Color.argb(num("dim", 30).coerceIn(0, 90) * 255 / 100, 0, 0, 0))
        rebuildBg()
        if (Build.VERSION.SDK_INT >= 31) {
            val b = num("blur", 0)
            bgLayer.setRenderEffect(
                if (b > 0) RenderEffect.createBlurEffect(b.toFloat(), b.toFloat(), Shader.TileMode.CLAMP) else null
            )
        }
        val g = num("glass", 16)
        addr.background = glass(dp(18).toFloat(), g + 6)
        bottomBar.background = glass(dp(22).toFloat(), g + 6)
        addrBox.background = glass(dp(16).toFloat(), g + 8)
        for (t in tabs) t.web?.let { configure(it) }
        rebuildHomes()
        renderTabs()
    }

    // ---------- шторки: настройки и история ----------
    private fun showSheet(title: String, fill: LinearLayout.() -> Unit) {
        sheetHolder.removeAllViews()
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(24))
            addView(TextView(context).apply {
                text = title
                textSize = 20f
                setTextColor(Color.WHITE)
            })
            fill()
        }
        val card = ScrollView(this).apply {
            background = glass(dp(24).toFloat(), num("glass", 16) + 14)
            addView(col)
        }
        sheetHolder.addView(
            View(this).apply {
                setBackgroundColor(0x88000000.toInt())
                setOnClickListener { hideSheet() }
            },
            MATCH_PARENT, MATCH_PARENT
        )
        sheetHolder.addView(
            card,
            FrameLayout.LayoutParams(MATCH_PARENT, (resources.displayMetrics.heightPixels * 0.85f).toInt(), Gravity.BOTTOM)
                .apply { setMargins(dp(10), 0, dp(10), dp(10)) }
        )
        sheetHolder.visibility = View.VISIBLE
    }

    private fun hideSheet() {
        sheetHolder.visibility = View.GONE
        sheetHolder.removeAllViews()
    }

    private fun LinearLayout.txt(t: String) {
        addView(TextView(context).apply {
            text = t
            textSize = 13f
            setTextColor(0xCCFFFFFF.toInt())
            setPadding(0, dp(16), 0, dp(2))
        })
    }

    private fun LinearLayout.btn(t: String, act: () -> Unit) {
        addView(TextView(context).apply {
            text = t
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = glass(dp(14).toFloat(), 14)
            setOnClickListener { act() }
        }, lp(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(8) })
    }

    private fun LinearLayout.swt(title: String, key: String, def: Boolean, after: () -> Unit) {
        addView(Switch(context).apply {
            text = title
            textSize = 14f
            setTextColor(Color.WHITE)
            isChecked = flag(key, def)
            setOnCheckedChangeListener { _, c ->
                p.edit().putString(key, if (c) "1" else "0").apply()
                after()
            }
        }, lp(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(10) })
    }

    private fun LinearLayout.seek(title: String, key: String, max: Int, def: Int, after: () -> Unit) {
        val lbl = TextView(context).apply {
            textSize = 13f
            setTextColor(0xCCFFFFFF.toInt())
            setPadding(0, dp(14), 0, 0)
        }
        addView(lbl)
        val sb = SeekBar(context)
        sb.max = max
        sb.progress = num(key, def)
        lbl.text = "$title: ${sb.progress}"
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, v: Int, u: Boolean) {
                lbl.text = "$title: $v"
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {
                p.edit().putString(key, (s?.progress ?: 0).toString()).apply()
                after()
            }
        })
        addView(sb)
    }

    private fun openSettings() {
        showSheet("Настройки") {
            txt("Поисковик")
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            ENGINES.forEachIndexed { i, e ->
                row.addView(TextView(context).apply {
                    text = e.first
                    gravity = Gravity.CENTER
                    textSize = 14f
                    setTextColor(Color.WHITE)
                    setPadding(0, dp(12), 0, dp(12))
                    background = glass(dp(14).toFloat(), if (i == eng()) 34 else 12)
                    setOnClickListener {
                        p.edit().putString("eng", i.toString()).apply()
                        rebuildHomes()
                        openSettings()
                    }
                }, lp(0, WRAP_CONTENT, 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
            }
            addView(row)

            txt("Фон")
            btn("Галактика (по умолчанию)") {
                p.edit().remove("bg").apply()
                applyPrefs()
            }
            btn("Свой фон: картинка, GIF или видео") { pick() }
            seek("Затемнение, %", "dim", 90, 30) { applyPrefs() }
            seek("Размытие фона (Android 12+)", "blur", 25, 0) { applyPrefs() }
            seek("Прозрачность стекла, %", "glass", 40, 16) { applyPrefs() }
            seek("Скругление, dp", "radius", 40, 24) { applyPrefs() }

            txt("Браузер")
            swt("Экономия: реже анимация, меньше звёзд", "lite", false) { applyPrefs() }
            swt("Фон просвечивает сквозь сайты", "see", true) { applyPrefs() }
            swt("Блокировать рекламу", "ads", true) { applyPrefs() }
            swt("Тёмная тема сайтов", "dark", false) { applyPrefs() }
            swt("JavaScript", "js", true) { applyPrefs() }
            swt("Картинки на сайтах", "imgs", true) { applyPrefs() }
            swt("Версия для ПК", "desktop", false) { applyPrefs() }
            seek("Масштаб текста, %", "zoom", 200, 100) { applyPrefs() }

            txt("Свой CSS и JS для всех сайтов")
            val cssE = EditText(context).apply {
                setText(str("css"))
                hint = "CSS"
                minLines = 2
                setTextColor(Color.WHITE)
                setHintTextColor(0x99FFFFFF.toInt())
                background = glass(dp(12).toFloat(), 12)
                setPadding(dp(10), dp(10), dp(10), dp(10))
            }
            addView(cssE, lp(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(6) })
            val jsE = EditText(context).apply {
                setText(str("jsc"))
                hint = "JavaScript"
                minLines = 2
                setTextColor(Color.WHITE)
                setHintTextColor(0x99FFFFFF.toInt())
                background = glass(dp(12).toFloat(), 12)
                setPadding(dp(10), dp(10), dp(10), dp(10))
            }
            addView(jsE, lp(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(6) })
            btn("Сохранить CSS и JS") {
                p.edit().putString("css", cssE.text.toString()).putString("jsc", jsE.text.toString()).apply()
                applyPrefs()
            }

            txt("Данные")
            btn("История") { openHistory() }
            btn("Очистить историю") {
                p.edit().remove("hist").apply()
                openSettings()
            }
            btn("Сбросить все настройки") {
                p.edit().clear().apply()
                recreate()
            }
            btn("Закрыть") { hideSheet() }
        }
    }

    private fun openHistory() {
        showSheet("История") {
            val list = hist()
            if (list.isEmpty()) txt("Пока пусто")
            list.forEach { h ->
                btn(h.t.ifBlank { h.u }.take(70) + "\n" + h.u.take(70)) {
                    hideSheet()
                    go(cur, h.u)
                }
            }
        }
    }

    // ---------- нижняя панель ----------
    private fun buildBottomBar() {
        bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(4), dp(4), dp(4))
            addView(navBtn("←") { cur.web?.takeIf { it.canGoBack() }?.goBack() }, lp(0, dp(46), 1f))
            addView(navBtn("→") { cur.web?.takeIf { it.canGoForward() }?.goForward() }, lp(0, dp(46), 1f))
            addView(navBtn("↻") { cur.web?.reload() }, lp(0, dp(46), 1f))
            addView(navBtn("⌂") { showHome(cur, true) }, lp(0, dp(46), 1f))
            addView(navBtn("☰") { openHistory() }, lp(0, dp(46), 1f))
            addView(navBtn("⚙") { openSettings() }, lp(0, dp(46), 1f))
        }
    }

    // ---------- жизненный цикл ----------
    override fun onCreate(saved: Bundle?) {
        super.onCreate(saved)
        p = getSharedPreferences("s", MODE_PRIVATE)
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
        } else {
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        }
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        window.isNavigationBarContrastEnforced = false

        root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        bgLayer = FrameLayout(this)
        dimView = View(this)
        sheetHolder = FrameLayout(this).apply { visibility = View.GONE }
        addrBox = suggestBox()

        addr = EditText(this).apply {
            hint = "Поиск или адрес"
            setHintTextColor(0xB3FFFFFF.toInt())
            setTextColor(Color.WHITE)
            textSize = 15f
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_GO
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            setPadding(dp(16), dp(10), dp(16), dp(10))
            setOnEditorActionListener { _, _, _ -> go(cur, text.toString()); true }
            addTextChangedListener(onText { if (hasFocus()) refreshSuggest(addrBox, it) })
            setOnFocusChangeListener { _, f ->
                if (f) {
                    post { selectAll() }
                    refreshSuggest(addrBox, text.toString())
                } else {
                    addrBox.visibility = View.GONE
                }
            }
        }

        prog = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            progressTintList = ColorStateList.valueOf(Color.WHITE)
            visibility = View.GONE
        }
        tabStrip = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val tabScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(tabStrip)
        }
        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(tabScroll, lp(0, WRAP_CONTENT, 1f))
            addView(iconBtn("+") { newTab() }, lp(dp(42), dp(42)).apply { leftMargin = dp(6) })
        }
        contentHolder = FrameLayout(this)
        buildBottomBar()

        val ui = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        ui.addView(topRow, lp(MATCH_PARENT, WRAP_CONTENT))
        ui.addView(addr, lp(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(6) })
        ui.addView(addrBox, lp(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(6) })
        ui.addView(prog, lp(MATCH_PARENT, dp(3)))
        ui.addView(contentHolder, lp(MATCH_PARENT, 0, 1f))
        ui.addView(bottomBar, lp(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(8) })

        root.addView(bgLayer, MATCH_PARENT, MATCH_PARENT)
        root.addView(dimView, MATCH_PARENT, MATCH_PARENT)
        root.addView(ui, MATCH_PARENT, MATCH_PARENT)
        root.addView(sheetHolder, MATCH_PARENT, MATCH_PARENT)
        root.setOnApplyWindowInsetsListener { _, i ->
            ui.setPadding(
                dp(10) + i.systemWindowInsetLeft,
                dp(8) + i.systemWindowInsetTop,
                dp(10) + i.systemWindowInsetRight,
                dp(10) + i.systemWindowInsetBottom
            )
            i
        }
        setContentView(root)

        applyPrefs()
        newTab(intent?.data?.toString())
    }

    override fun onPause() {
        tabs.forEach { it.web?.onPause() }
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        tabs.forEach { it.web?.onResume() }
    }

    override fun onDestroy() {
        tabs.forEach { it.web?.destroy() }
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when {
            sheetHolder.visibility == View.VISIBLE -> hideSheet()
            addrBox.visibility == View.VISIBLE -> addrBox.visibility = View.GONE
            !cur.homeOn && cur.web?.canGoBack() == true -> cur.web?.goBack()
            !cur.homeOn -> showHome(cur, true)
            tabs.size > 1 -> closeTab(curIdx)
            else -> super.onBackPressed()
        }
    }
}
