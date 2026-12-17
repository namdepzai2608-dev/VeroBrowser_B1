package com.vero.browser

import android.Manifest
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.app.Activity
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.*
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject

class Tab(val web: WebView, val incognito: Boolean) { var title = "" }

data class ThemeColors(
    val name: String,
    val bg: String,
    val surface: String,
    val accent: String,
    val text: String,
    val subText: String
)

data class MenuAction(
    val icon: String,
    val label: String,
    val active: Boolean = false,
    val onClick: () -> Unit
)

class MainActivity : Activity() {
    private val tabs = ArrayList<Tab>()
    private var cur = 0
    private lateinit var prefs: SharedPreferences
    private lateinit var rootFrame: FrameLayout
    private lateinit var mainCol: LinearLayout
    private lateinit var topBar: LinearLayout
    private lateinit var bottomBar: LinearLayout
    private lateinit var container: FrameLayout
    private lateinit var urlBar: EditText
    private lateinit var progress: ProgressBar
    private lateinit var findBar: LinearLayout
    private lateinit var findInput: EditText
    private lateinit var tabCountTv: TextView
    private lateinit var menuOverlay: FrameLayout
    private lateinit var menuSheet: LinearLayout
    private var customView: View? = null
    private var customCb: WebChromeClient.CustomViewCallback? = null
    private var fileCb: ValueCallback<Array<Uri>>? = null
    private var isMenuOpen = false

    private val themes = listOf(
        ThemeColors("Navy Tối", "#0F172A", "#1E293B", "#38BDF8", "#F8FAFC", "#94A3B8"),
        ThemeColors("AMOLED Đen", "#000000", "#141414", "#22D3EE", "#FFFFFF", "#8E8E93"),
        ThemeColors("Tím Đêm", "#120A24", "#21143F", "#C084FC", "#F5F3FF", "#A78BFA"),
        ThemeColors("Xanh Biển", "#082032", "#11324D", "#34D399", "#F0FDFA", "#7DD3FC"),
        ThemeColors("Sáng Gọn", "#F1F5F9", "#FFFFFF", "#2563EB", "#0F172A", "#64748B"),
        ThemeColors("Tết Đỏ Vàng", "#2B0A0D", "#451218", "#FBBF24", "#FFFBEB", "#FCA5A5")
    )

    private val engines = listOf(
        "Google" to "https://www.google.com/search",
        "DuckDuckGo" to "https://duckduckgo.com/",
        "Bing" to "https://www.bing.com/search",
        "Brave" to "https://search.brave.com/search"
    )

    private val deskUa = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
    private val readerJs = """(function(){var a=document.querySelector('article,main')||document.body,d=document.createElement('div');a.querySelectorAll('h1,h2,h3,p,li,blockquote,pre,img').forEach(function(e){var n;if(e.tagName=='IMG'){if(!e.src)return;n=document.createElement('img');n.src=e.src}else{var tx=(e.innerText||'').trim();if(!tx)return;n=document.createElement(e.tagName);n.textContent=tx}d.appendChild(n)});document.head.innerHTML='<meta name=viewport content="width=device-width,initial-scale=1"><style>body{max-width:680px;margin:auto;padding:18px;font:18px/1.75 Georgia,serif;background:#faf6ee;color:#1e293b}img{max-width:100%;height:auto;border-radius:10px;margin:12px 0}</style>';document.body.innerHTML='';document.body.removeAttribute('style');document.body.appendChild(d)})()"""

    private fun theme() = themes[prefs.getInt("theme", 0).coerceIn(0, themes.lastIndex)]
    private fun col(hex: String) = Color.parseColor(hex)
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    private fun curWeb() = tabs[cur].web
    private fun curWebOrNull(): WebView? = tabs.getOrNull(cur)?.web
    private fun isWebUrl(u: String?) = u != null && (u.startsWith("http://") || u.startsWith("https://")) && !u.startsWith("https://home.local")

    private fun roundRect(fillHex: String, radiusDp: Int, strokeHex: String? = null, strokeDp: Int = 1) =
        GradientDrawable().apply {
            setColor(col(fillHex))
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeHex != null) setStroke(dp(strokeDp), col(strokeHex))
        }

    private fun animateTap(v: View, action: () -> Unit) {
        v.animate().scaleX(0.88f).scaleY(0.88f).setDuration(65).withEndAction {
            v.animate().scaleX(1f).scaleY(1f).setDuration(140).setInterpolator(OvershootInterpolator(2f)).start()
            action()
        }.start()
    }

    private fun iconBtn(icon: String, tint: Int, sizeDp: Int = 22, onClick: () -> Unit): FrameLayout {
        val box = FrameLayout(this)
        box.addView(IconView(this, icon, tint), FrameLayout.LayoutParams(dp(sizeDp), dp(sizeDp), Gravity.CENTER))
        box.setOnClickListener { animateTap(box, onClick) }
        return box
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        prefs = getSharedPreferences("vero_prefs", 0)
        if (Build.VERSION.SDK_INT <= 28) {
            requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), 0)
        }

        rootFrame = FrameLayout(this)
        mainCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        urlBar = EditText(this).apply {
            hint = "Tìm kiếm hoặc nhập địa chỉ"
            setPadding(dp(16), 0, dp(16), 0)
            textSize = 14.5f
            setSingleLine()
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            imeOptions = EditorInfo.IME_ACTION_GO
            setSelectAllOnFocus(true)
            setOnEditorActionListener { v, _, _ -> go(v.text.toString()); clearFocus(); hideKb(); true }
        }
        topBar = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(6), dp(10), dp(6))
            addView(urlBar, LinearLayout.LayoutParams(0, dp(42), 1f))
        }
        mainCol.addView(topBar)

        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            visibility = View.GONE
        }
        mainCol.addView(progress, LinearLayout.LayoutParams(-1, dp(3)))

        container = FrameLayout(this)
        mainCol.addView(container, LinearLayout.LayoutParams(-1, 0, 1f))

        findInput = EditText(this).apply {
            hint = "Tìm trong trang..."
            setSingleLine()
            textSize = 14.5f
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setOnEditorActionListener { v, _, _ -> curWeb().findAllAsync(v.text.toString()); hideKb(); true }
        }
        findBar = LinearLayout(this).apply {
            visibility = View.GONE
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(4), dp(10), dp(4))
            addView(findInput, LinearLayout.LayoutParams(0, dp(42), 1f))
            addView(miniBtn("▲") { curWeb().findNext(false) }, LinearLayout.LayoutParams(dp(40), dp(40)))
            addView(miniBtn("▼") { curWeb().findNext(true) }, LinearLayout.LayoutParams(dp(40), dp(40)))
            addView(miniBtn("✕") { closeFind() }, LinearLayout.LayoutParams(dp(40), dp(40)))
        }
        mainCol.addView(findBar)

        tabCountTv = TextView(this).apply {
            text = "1"
            textSize = 12f
            gravity = Gravity.CENTER
        }
        bottomBar = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        mainCol.addView(bottomBar, LinearLayout.LayoutParams(-1, dp(52)))

        rootFrame.addView(mainCol, FrameLayout.LayoutParams(-1, -1))

        menuOverlay = FrameLayout(this).apply {
            visibility = View.GONE
            setBackgroundColor(Color.parseColor("#88000000"))
            alpha = 0f
            setOnClickListener { closeMenu() }
        }
        menuSheet = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            setPadding(dp(12), dp(10), dp(12), dp(18))
        }
        menuOverlay.addView(
            menuSheet,
            FrameLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM)
        )
        rootFrame.addView(menuOverlay, FrameLayout.LayoutParams(-1, -1))

        setContentView(rootFrame)
        applyTheme()

        val d = intent?.dataString
        if (d != null) newTab(d) else newTab(null)
    }

    private fun miniBtn(t: String, onClick: () -> Unit) = TextView(this).apply {
        text = t
        textSize = 16f
        gravity = Gravity.CENTER
        setTextColor(col(theme().text))
        setOnClickListener { animateTap(this, onClick) }
    }

    private fun applyTheme() {
        val th = theme()
        window.statusBarColor = col(th.bg)
        window.navigationBarColor = col(th.bg)
        mainCol.setBackgroundColor(col(th.bg))
        topBar.setBackgroundColor(col(th.bg))
        urlBar.setTextColor(col(th.text))
        urlBar.setHintTextColor(col(th.subText))
        urlBar.background = roundRect(if (tabs.getOrNull(cur)?.incognito == true) "#3B0764" else th.surface, 22)

        findBar.setBackgroundColor(col(th.surface))
        findInput.setTextColor(col(th.text))
        findInput.setHintTextColor(col(th.subText))

        bottomBar.setBackgroundColor(col(th.surface))
        bottomBar.removeAllViews()
        val ic = col(th.text)
        val tabBox = FrameLayout(this).apply {
            val box = View(this@MainActivity).apply { background = roundRect(th.surface, 6, th.text, 2) }
            addView(box, FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER))
            tabCountTv.setTextColor(col(th.text))
            tabCountTv.text = tabs.size.coerceAtLeast(1).toString()
            addView(tabCountTv, FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER))
            setOnClickListener { animateTap(this) { showTabs() } }
        }
        listOf(
            iconBtn("back", ic) { if (curWeb().canGoBack()) curWeb().goBack() },
            iconBtn("forward", ic) { if (curWeb().canGoForward()) curWeb().goForward() },
            iconBtn("home", ic) { home() },
            iconBtn("reload", ic) { curWeb().reload() },
            tabBox,
            iconBtn("menu", col(th.accent), 24) { openMenu() }
        ).forEach {
            bottomBar.addView(it, LinearLayout.LayoutParams(0, dp(52), 1f))
        }

        if (curWebOrNull()?.url?.startsWith("https://home.local") == true) home()
    }

    override fun onNewIntent(i: Intent) {
        super.onNewIntent(i)
        i.dataString?.let { newTab(it) }
    }

    private fun newTab(url: String?, inc: Boolean = false) {
        val w = WebView(this)
        w.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        setup(w, inc)
        tabs.add(Tab(w, inc))
        switchTo(tabs.size - 1)
        if (url == null) home() else w.loadUrl(url)
    }

    private fun switchTo(i: Int) {
        cur = i
        container.removeAllViews()
        val t = tabs[i]
        t.web.alpha = 0f
        container.addView(t.web, ViewGroup.LayoutParams(-1, -1))
        t.web.animate().alpha(1f).setDuration(180).setInterpolator(DecelerateInterpolator()).start()
        setUrlText(t.web.url)
        tabCountTv.text = tabs.size.toString()
        progress.visibility = View.GONE
        urlBar.background = roundRect(if (t.incognito) "#3B0764" else theme().surface, 22)
        urlBar.hint = if (t.incognito) "Tab ẩn danh" else "Tìm kiếm hoặc nhập địa chỉ"
    }

    private fun closeTab(i: Int) {
        val t = tabs.removeAt(i)
        container.removeView(t.web)
        if (t.incognito) {
            t.web.clearCache(true)
            t.web.clearHistory()
            t.web.clearFormData()
        }
        t.web.destroy()
        if (tabs.isEmpty()) newTab(null) else switchTo(minOf(i, tabs.size - 1))
    }

    private fun showTabs() {
        val names = tabs.mapIndexed { i, t ->
            (if (i == cur) "● " else "○ ") + (if (t.incognito) "[Ẩn danh] " else "") + t.title.ifEmpty { "Trang chủ" }
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Danh sách tab (${tabs.size})")
            .setItems(names) { _, i -> switchTo(i) }
            .setPositiveButton("+ Tab mới") { _, _ -> newTab(null) }
            .setNeutralButton("Ẩn danh") { _, _ -> newTab(null, true) }
            .setNegativeButton("Đóng tab") { _, _ -> closeTab(cur) }
            .show()
    }

    @Suppress("DEPRECATION")
    private fun applyMode(s: WebSettings) {
        s.userAgentString = if (prefs.getBoolean("desk", false)) deskUa else WebSettings.getDefaultUserAgent(this)
        val d = prefs.getBoolean("dark", false)
        if (Build.VERSION.SDK_INT >= 33) s.isAlgorithmicDarkeningAllowed = d
        else if (Build.VERSION.SDK_INT >= 29) s.forceDark = if (d) WebSettings.FORCE_DARK_ON else WebSettings.FORCE_DARK_OFF
    }

    @Suppress("DEPRECATION")
    private fun setup(w: WebView, inc: Boolean) {
        w.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            builtInZoomControls = true
            displayZoomControls = false
            setSupportZoom(true)
            loadWithOverviewMode = true
            useWideViewPort = true
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            if (inc) { cacheMode = WebSettings.LOAD_NO_CACHE; saveFormData = false }
            setRenderPriority(WebSettings.RenderPriority.HIGH)
            applyMode(this)
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(w, !inc)

        w.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
                val u = r.url.toString()
                if (u.startsWith("http://") || u.startsWith("https://") || u.startsWith("about:") || u.startsWith("data:") || u.startsWith("file:")) return false
                try {
                    if (u.startsWith("intent://")) {
                        val intent = Intent.parseUri(u, Intent.URI_INTENT_SCHEME)
                        if (intent.resolveActivity(packageManager) != null) startActivity(intent)
                        else intent.getStringExtra("browser_fallback_url")?.let { v.loadUrl(it) }
                    } else startActivity(Intent(Intent.ACTION_VIEW, r.url))
                } catch (e: Exception) { }
                return true
            }

            override fun onPageStarted(v: WebView, url: String?, f: Bitmap?) {
                if (v === curWebOrNull()) setUrlText(url)
            }

            override fun onPageFinished(v: WebView, url: String?) {
                if (v === curWebOrNull()) setUrlText(url)
                if (!inc && url != null && isWebUrl(url)) addItem("hist", v.title ?: url, url, 300)
            }
        }

        w.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(v: WebView, p: Int) {
                if (v === curWebOrNull()) {
                    if (p < 100) {
                        progress.visibility = View.VISIBLE
                        progress.alpha = 1f
                        progress.progress = p
                    } else {
                        progress.progress = 100
                        progress.animate().alpha(0f).setDuration(240)
                            .setListener(object : AnimatorListenerAdapter() {
                                override fun onAnimationEnd(animation: Animator) { progress.visibility = View.GONE }
                            }).start()
                    }
                }
            }

            override fun onReceivedTitle(v: WebView, t: String?) {
                tabs.find { it.web === v }?.title = t ?: ""
            }

            override fun onShowCustomView(view: View, cb: WebChromeClient.CustomViewCallback) {
                customView = view; customCb = cb
                (window.decorView as ViewGroup).addView(view, ViewGroup.LayoutParams(-1, -1))
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility =
                    View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            }

            override fun onHideCustomView() { hideCustom() }

            override fun onShowFileChooser(v: WebView, cb: ValueCallback<Array<Uri>>, p: WebChromeClient.FileChooserParams): Boolean {
                fileCb?.onReceiveValue(null); fileCb = cb
                return try { startActivityForResult(p.createIntent(), 1); true } catch (e: Exception) { fileCb = null; false }
            }
        }

        w.setDownloadListener { url, ua, cd, mime, _ ->
            try {
                val r = DownloadManager.Request(Uri.parse(url))
                r.setMimeType(mime); r.addRequestHeader("User-Agent", ua)
                CookieManager.getInstance().getCookie(url)?.let { r.addRequestHeader("Cookie", it) }
                val fn = URLUtil.guessFileName(url, cd, mime)
                r.setTitle(fn)
                r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fn)
                (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(r)
                toast("Đang tải: $fn")
            } catch (e: Exception) { toast("Không tải được file") }
        }

        w.setOnLongClickListener {
            val h = w.hitTestResult
            val u = h.extra
            if (u != null && h.type == WebView.HitTestResult.SRC_ANCHOR_TYPE) {
                AlertDialog.Builder(this).setItems(arrayOf("Mở trong tab mới", "Mở trong tab ẩn danh", "Sao chép liên kết")) { _, i ->
                    when (i) {
                        0 -> newTab(u)
                        1 -> newTab(u, true)
                        else -> (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("url", u))
                    }
                }.show(); true
            } else false
        }
    }

    private fun hideCustom() {
        customView?.let { (window.decorView as ViewGroup).removeView(it) }
        customCb?.onCustomViewHidden(); customView = null; customCb = null
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = 0
    }

    override fun onActivityResult(rq: Int, rs: Int, d: Intent?) {
        if (rq == 1) { fileCb?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(rs, d)); fileCb = null }
    }

    // ---------- Menu icon 2 hàng ngang ----------
    private fun openMenu() {
        if (isMenuOpen) { closeMenu(); return }
        val th = theme()
        menuSheet.background = GradientDrawable().apply {
            setColor(col(th.surface))
            cornerRadii = floatArrayOf(dp(22).toFloat(), dp(22).toFloat(), dp(22).toFloat(), dp(22).toFloat(), 0f, 0f, 0f, 0f)
        }
        menuSheet.removeAllViews()

        val handle = View(this).apply { background = roundRect(th.subText, 3) }
        menuSheet.addView(handle, LinearLayout.LayoutParams(dp(40), dp(4)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            bottomMargin = dp(12)
        })

        val engName = engines[prefs.getInt("eng", 0)].first
        val row1 = listOf(
            MenuAction("ytmusic", "YT Music") { closeMenu(); curWeb().loadUrl("https://music.youtube.com/") },
            MenuAction("newtab", "Tab mới") { closeMenu(); newTab(null) },
            MenuAction("incognito", "Ẩn danh") { closeMenu(); newTab(null, true) },
            MenuAction("bookmark", "Dấu trang") { closeMenu(); showList("bm", "Dấu trang") },
            MenuAction("history", "Lịch sử") { closeMenu(); showList("hist", "Lịch sử") },
            MenuAction("dark", "Chế độ tối", prefs.getBoolean("dark", false)) { toggle("dark", false, "Chế độ tối") }
        )
        val row2 = listOf(
            MenuAction("desktop", "Máy tính", prefs.getBoolean("desk", false)) { toggle("desk", false, "Chế độ máy tính") },
            MenuAction("reader", "Đọc bài") { closeMenu(); curWeb().evaluateJavascript(readerJs, null) },
            MenuAction("find", "Tìm trang") { closeMenu(); findBar.visibility = View.VISIBLE; findInput.requestFocus() },
            MenuAction("translate", "Dịch VI") {
                closeMenu()
                val u = curWeb().url
                if (u != null && isWebUrl(u)) curWeb().loadUrl("https://translate.google.com/translate?sl=auto&tl=vi&u=" + Uri.encode(u))
            },
            MenuAction("theme", "Giao diện") { closeMenu(); showThemePicker() },
            MenuAction("engine", engName) {
                val nxt = (prefs.getInt("eng", 0) + 1) % engines.size
                prefs.edit().putInt("eng", nxt).apply()
                toast("Công cụ: ${engines[nxt].first}")
                if (curWebOrNull()?.url?.startsWith("https://home.local") == true) home()
                isMenuOpen = false; openMenu()
            },
            MenuAction("share", "Chia sẻ") {
                closeMenu()
                curWeb().url?.let {
                    startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, it), null))
                }
            },
            MenuAction("clear", "Xóa DL") {
                closeMenu()
                CookieManager.getInstance().removeAllCookies(null)
                WebStorage.getInstance().deleteAllData()
                tabs.forEach { it.web.clearCache(true); it.web.clearHistory() }
                prefs.edit().remove("hist").apply()
                toast("Đã xóa dữ liệu")
            }
        )

        val hScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val rowsWrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        rowsWrap.addView(buildIconRow(row1, th))
        rowsWrap.addView(buildIconRow(row2, th).apply {
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(8) }
        })
        hScroll.addView(rowsWrap)
        menuSheet.addView(hScroll)

        menuSheet.addView(TextView(this).apply {
            text = "VeroBrowser • Bước 1 (Nền & Giao diện)"
            textSize = 11.5f
            setTextColor(col(th.subText))
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, 0)
        })

        isMenuOpen = true
        menuOverlay.visibility = View.VISIBLE
        menuSheet.translationY = dp(240).toFloat()
        menuOverlay.animate().alpha(1f).setDuration(180).start()
        menuSheet.animate().translationY(0f).setDuration(230).setInterpolator(DecelerateInterpolator(1.6f)).start()
    }

    private fun buildIconRow(actions: List<MenuAction>, th: ThemeColors): LinearLayout {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val itemW = dp(74)
        for (a in actions) {
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(4), dp(4), dp(4), dp(4))
            }
            val iconBg = FrameLayout(this).apply {
                background = if (a.active) roundRect(th.bg, 16, th.accent, 2) else roundRect(th.bg, 16)
                addView(IconView(this@MainActivity, a.icon, if (a.active) col(th.accent) else col(th.text)),
                    FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER))
            }
            val lbl = TextView(this).apply {
                text = a.label
                textSize = 11f
                setTextColor(if (a.active) col(th.accent) else col(th.text))
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setPadding(0, dp(5), 0, 0)
            }
            cell.addView(iconBg, LinearLayout.LayoutParams(dp(48), dp(48)))
            cell.addView(lbl, LinearLayout.LayoutParams(itemW - dp(6), ViewGroup.LayoutParams.WRAP_CONTENT))
            cell.setOnClickListener { animateTap(iconBg) { a.onClick() } }
            row.addView(cell, LinearLayout.LayoutParams(itemW, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        return row
    }

    private fun closeMenu() {
        if (!isMenuOpen) return
        isMenuOpen = false
        menuOverlay.animate().alpha(0f).setDuration(150).start()
        menuSheet.animate().translationY(dp(240).toFloat()).setDuration(180)
            .withEndAction { menuOverlay.visibility = View.GONE }.start()
    }

    private fun toggle(k: String, d: Boolean, name: String) {
        val next = !prefs.getBoolean(k, d)
        prefs.edit().putBoolean(k, next).apply()
        toast("$name: ${if (next) "BẬT" else "TẮT"}")
        tabs.forEach { applyMode(it.web.settings) }
        curWebOrNull()?.reload()
        isMenuOpen = false; openMenu()
    }

    private fun showThemePicker() {
        val names = themes.mapIndexed { i, t -> (if (i == prefs.getInt("theme", 0)) "● " else "○ ") + t.name }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Chọn giao diện")
            .setItems(names) { _, i ->
                prefs.edit().putInt("theme", i).apply()
                applyTheme()
                toast("Đã đổi sang: ${themes[i].name}")
            }
            .show()
    }

    private fun go(s0: String) {
        val s = s0.trim()
        if (s.isEmpty()) return
        val u = when {
            s.startsWith("http://") || s.startsWith("https://") || s.startsWith("file://") || s.startsWith("about:") -> s
            s.startsWith("localhost") -> "http://$s"
            s.contains(".") && !s.contains(" ") -> "https://$s"
            else -> engines[prefs.getInt("eng", 0)].second + "?q=" + Uri.encode(s)
        }
        curWeb().loadUrl(u)
    }

    private fun setUrlText(u: String?) {
        if (urlBar.hasFocus()) return
        urlBar.setText(if (u == null || u.contains("home.local") || u.startsWith("data:")) "" else u)
    }

    private fun hideKb() {
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(urlBar.windowToken, 0)
    }

    private fun home() {
        curWeb().loadDataWithBaseURL("https://home.local/", homeHtml(), "text/html", "utf-8", null)
    }

    private fun homeHtml(): String {
        val th = theme()
        val e = engines[prefs.getInt("eng", 0)]
        val shortcuts = listOf(
            "YouTube" to "https://m.youtube.com",
            "YT Music" to "https://music.youtube.com",
            "Google" to "https://www.google.com",
            "VnExpress" to "https://vnexpress.net",
            "Tuổi Trẻ" to "https://tuoitre.vn",
            "Dân Trí" to "https://dantri.com.vn"
        ).joinToString("") { (n, u) -> "<a class='chip' href='$u'>$n</a>" }
        return """
        <html><head><meta name=viewport content="width=device-width,initial-scale=1">
        <style>
          body{margin:0;background:${th.bg};color:${th.text};font-family:sans-serif;text-align:center;padding:12vh 16px}
          .brand{display:flex;align-items:center;justify-content:center;gap:10px;margin:0 0 18px}
          .logo{width:38px;height:38px;border-radius:11px;background:${th.surface};border:2px solid ${th.accent};display:flex;align-items:center;justify-content:center;font-weight:900;font-size:21px;color:${th.accent}}
          h1{font-size:28px;margin:0;color:${th.text}}
          h1 span{color:${th.accent}}
          input{width:100%;max-width:460px;box-sizing:border-box;padding:14px 18px;border-radius:26px;border:1px solid ${th.accent}55;background:${th.surface};color:${th.text};font-size:15px;outline:none}
          .grid{display:flex;flex-wrap:wrap;gap:10px;justify-content:center;margin-top:22px}
          .chip{padding:10px 15px;background:${th.surface};color:${th.text};border-radius:14px;text-decoration:none;font-size:13.5px;font-weight:600}
        </style></head>
        <body>
          <div class='brand'><div class='logo'>V</div><h1>Vero<span>Browser</span></h1></div>
          <form action="${e.second}"><input name=q placeholder="Tìm kiếm với ${e.first}..."></form>
          <div class='grid'>$shortcuts</div>
        </body></html>
        """.trimIndent()
    }

    private fun closeFind() { curWeb().clearMatches(); findBar.visibility = View.GONE; hideKb() }

    override fun onBackPressed() {
        when {
            isMenuOpen -> closeMenu()
            customView != null -> hideCustom()
            findBar.visibility == View.VISIBLE -> closeFind()
            curWeb().canGoBack() -> curWeb().goBack()
            tabs.size > 1 -> closeTab(cur)
            else -> super.onBackPressed()
        }
    }

    private fun list(k: String): JSONArray = try { JSONArray(prefs.getString(k, "[]")) } catch (e: Exception) { JSONArray() }

    private fun addItem(k: String, t: String, u: String, max: Int) {
        val old = list(k); val n = JSONArray()
        n.put(JSONObject().put("t", t).put("u", u))
        for (i in 0 until old.length()) {
            val o = old.getJSONObject(i)
            if (o.getString("u") != u && n.length() < max) n.put(o)
        }
        prefs.edit().putString(k, n.toString()).apply()
    }

    private fun showList(k: String, title: String) {
        val a = list(k)
        if (a.length() == 0) { toast("Danh sách trống"); return }
        val names = Array(a.length()) { a.getJSONObject(it).getString("t") }
        AlertDialog.Builder(this).setTitle(title)
            .setItems(names) { _, i -> curWeb().loadUrl(a.getJSONObject(i).getString("u")) }
            .setPositiveButton(if (k == "bm") "+ Lưu trang này" else "Đóng") { _, _ ->
                if (k == "bm") {
                    val u = curWeb().url
                    if (u != null && isWebUrl(u)) { addItem("bm", curWeb().title ?: u, u, 200); toast("Đã lưu dấu trang") }
                    else toast("Không thể lưu trang này")
                }
            }
            .setNeutralButton("Xóa hết") { _, _ -> prefs.edit().remove(k).apply(); toast("Đã xóa") }.show()
    }
}
