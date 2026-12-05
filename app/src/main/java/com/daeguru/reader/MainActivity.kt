package com.daeguru.reader

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.drawable.DrawableCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.navigation.NavigationBarView
import com.google.android.material.snackbar.Snackbar
import java.util.concurrent.Executors

/**
 * 대구루 리더 — 크루 만화 · AI 뉴스 · 논문 데크 통합 리더.
 *
 * 탭마다 WebView를 하나씩 미리 만들어 두고 보이기/숨기기만 하므로
 * 탭을 오가도 읽던 위치(스크롤·히스토리)가 유지된다.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var container: FrameLayout
    private lateinit var toolbar: MaterialToolbar
    private lateinit var bottomNav: NavigationBarView
    private lateinit var fab: FloatingActionButton

    private val pages = ArrayList<Page>()
    private var current = 0
    private val io = Executors.newSingleThreadExecutor()

    /** 홈(탭 첫 화면)으로 이동한 직후, 로드가 끝나면 히스토리를 비워 "뒤로"가 이전 페이지로 가지 않게 한다. */
    private var pendingHistoryClear: WebView? = null

    private val prefs by lazy { getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    private val versionName: String by lazy {
        try {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.1"
        } catch (e: Exception) {
            "1.1"
        }
    }

    private class Page(val tab: ReaderTab, val refresh: SwipeRefreshLayout, val web: WebView)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        container = findViewById(R.id.web_container)
        toolbar = findViewById(R.id.toolbar)
        bottomNav = findViewById(R.id.bottom_nav)
        fab = findViewById(R.id.fab_feedback)

        TABS.forEach { tab -> pages.add(createPage(tab)) }

        bottomNav.setOnItemSelectedListener { item ->
            val index = TABS.indexOfFirst { it.menuId == item.itemId }
            if (index >= 0) {
                selectTab(index)
                true
            } else {
                false
            }
        }

        // 이미 선택된 탭을 다시 누르면 그 탭의 첫 화면(홈)으로 바로 이동한다.
        bottomNav.setOnItemReselectedListener { item ->
            val index = TABS.indexOfFirst { it.menuId == item.itemId }
            if (index >= 0) {
                if (index != current) selectTab(index)
                goHome()
            }
        }

        // 상단 아이콘은 라이트·다크 테마 모두에서 보이도록 테마 색으로 직접 입힌다.
        tintToolbarIcons()

        // 상단 뒤로가기: 웹뷰 히스토리가 있을 때만 보인다.
        toolbar.setNavigationOnClickListener {
            val web = pages[current].web
            if (web.canGoBack()) {
                web.goBack()
                updateNavState()
            }
        }

        toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_home -> {
                    goHome()
                    true
                }
                R.id.action_refresh -> {
                    pages[current].web.reload()
                    true
                }
                R.id.action_settings -> {
                    showSettingsDialog()
                    true
                }
                else -> false
            }
        }

        fab.setOnClickListener { showFeedbackSheet() }
        fab.contentDescription = getString(R.string.feedback) + " · " + TABS[current].title

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val web = pages[current].web
                if (web.canGoBack()) {
                    web.goBack()
                    updateNavState()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        selectTab(0)
    }

    override fun onDestroy() {
        io.shutdown()
        pages.forEach { it.web.destroy() }
        pages.clear()
        super.onDestroy()
    }

    // ---------------------------------------------------------------- 탭 / 리더

    private fun createPage(tab: ReaderTab): Page {
        val web = buildWebView(tab)
        val refresh = SwipeRefreshLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            addView(
                web,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
            setColorSchemeColors(getColorCompat(R.color.brand_primary))
            setOnRefreshListener { web.reload() }
            setOnChildScrollUpCallback { _, _ -> web.scrollY > 0 || web.canScrollVertically(-1) }
        }
        container.addView(refresh)
        return Page(tab, refresh, web)
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Suppress("DEPRECATION")
    private fun buildWebView(tab: ReaderTab): WebView {
        val web = WebView(this)
        web.layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        web.setBackgroundColor(if (isNightMode()) Color.parseColor("#121212") else Color.WHITE)
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = false
            cacheMode = WebSettings.LOAD_DEFAULT
            mediaPlaybackRequiresUserGesture = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                forceDark = if (isNightMode()) WebSettings.FORCE_DARK_ON else WebSettings.FORCE_DARK_OFF
            }
        }
        web.webChromeClient = WebChromeClient()
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                val uri = request.url
                val host = uri.host?.lowercase()
                val inApp = host != null && (
                    host == "daegu-agent-crew.github.io" ||
                        host == "github.com" ||
                        host.endsWith(".github.com") ||
                        host == "githubusercontent.com" ||
                        host.endsWith(".githubusercontent.com")
                    )
                return if (inApp) {
                    false
                } else {
                    openExternal(uri)
                    true
                }
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                super.onPageStarted(view, url, favicon)
                refreshNavState(view)
            }

            override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                refreshNavState(view)
            }

            override fun onPageFinished(view: WebView, url: String?) {
                val page = pages.firstOrNull { it.web === view }
                if (page != null) page.refresh.isRefreshing = false
                // 홈으로 이동한 로드라면, 이전 히스토리를 버리고 이 화면을 시작점으로 만든다.
                if (pendingHistoryClear === view) {
                    pendingHistoryClear = null
                    view.clearHistory()
                }
                refreshNavState(view)
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError
            ) {
                if (request.isForMainFrame) {
                    if (pendingHistoryClear === view) pendingHistoryClear = null
                    val page = pages.firstOrNull { it.web === view }
                    if (page != null) page.refresh.isRefreshing = false
                    Snackbar.make(container, "페이지를 불러오지 못했습니다. 네트워크를 확인해 주세요.", Snackbar.LENGTH_LONG)
                        .setAction("다시 시도") { view.reload() }
                        .show()
                }
            }
        }
        web.loadUrl(tab.url)
        return web
    }

    private fun selectTab(index: Int) {
        current = index
        pages.forEachIndexed { i, page ->
            page.refresh.visibility = if (i == index) View.VISIBLE else View.GONE
        }
        val tab = TABS[index]
        toolbar.title = tab.title
        toolbar.subtitle = "Daegu-Agent-Crew / ${tab.repo}"
        bottomNav.menu.findItem(tab.menuId)?.isChecked = true
        fab.contentDescription = getString(R.string.feedback) + " · " + tab.title
        updateNavState()
    }

    /**
     * 현재 탭의 첫 화면(홈)으로 바로 이동한다.
     * 이미 첫 화면이면 새로고침하고, 다른 화면에서 왔다면 그 화면으로 되돌아가지 않도록
     * 히스토리를 비워 홈을 새 시작점으로 만든다.
     */
    private fun goHome() {
        val page = pages.getOrNull(current) ?: return
        val web = page.web
        if (isSamePage(web.url, page.tab.url)) {
            web.reload()
            return
        }
        pendingHistoryClear = web
        web.loadUrl(page.tab.url)
        updateNavState()
        Snackbar.make(container, getString(R.string.home_hint, page.tab.title), Snackbar.LENGTH_SHORT).show()
    }

    private fun isSamePage(url: String?, home: String): Boolean {
        val a = url?.let { Uri.parse(it) } ?: return false
        val b = Uri.parse(home)
        fun normalize(path: String?) = (path ?: "").trimEnd('/')
        return a.scheme == b.scheme &&
            a.host.equals(b.host, ignoreCase = true) &&
            normalize(a.path) == normalize(b.path)
    }

    /** 상단 뒤로가기 버튼을 현재 탭의 웹뷰 히스토리에 맞춰 보이거나 숨긴다. */
    private fun refreshNavState(web: WebView) {
        if (pages.getOrNull(current)?.web !== web) return
        updateNavState()
    }

    private fun updateNavState() {
        val web = pages.getOrNull(current)?.web ?: return
        if (web.canGoBack()) {
            toolbar.navigationIcon = tintedIcon(R.drawable.ic_arrow_back)
            toolbar.navigationContentDescription = getString(R.string.action_back)
        } else {
            toolbar.navigationIcon = null
        }
    }

    private fun tintToolbarIcons() {
        listOf(R.id.action_home, R.id.action_refresh, R.id.action_settings).forEach { id ->
            val item = toolbar.menu.findItem(id) ?: return@forEach
            val icon = item.icon?.mutate() ?: return@forEach
            DrawableCompat.setTintList(icon, iconTint())
            item.icon = icon
        }
    }

    private fun tintedIcon(resId: Int): Drawable? {
        val icon = AppCompatResources.getDrawable(this, resId)?.mutate() ?: return null
        DrawableCompat.setTintList(icon, iconTint())
        return icon
    }

    private fun iconTint(): ColorStateList = ColorStateList.valueOf(
        MaterialColors.getColor(toolbar, com.google.android.material.R.attr.colorOnSurface)
    )

    // ---------------------------------------------------------------- 피드백 시트

    private fun showFeedbackSheet() {
        if (pages.isEmpty()) return
        val page = pages[current]
        val tab = page.tab

        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.sheet_feedback, null)
        dialog.setContentView(view)

        val contextView = view.findViewById<TextView>(R.id.text_context)
        val input = view.findViewById<EditText>(R.id.input_feedback)
        val btnIssue = view.findViewById<MaterialButton>(R.id.btn_issue)
        val btnBoard = view.findViewById<MaterialButton>(R.id.btn_board)

        val pageUrl = page.web.url ?: tab.url
        val pageTitle = page.web.title?.takeIf { it.isNotBlank() } ?: tab.title
        contextView.text = "${tab.title} · ${tab.repo}\n$pageTitle\n$pageUrl"

        btnBoard.setOnClickListener {
            dialog.dismiss()
            page.web.loadUrl(GitHubIssues.PUBLIC_BOARD_URL)
            Snackbar.make(container, "공개 게시판을 열었습니다. 익명으로도 남길 수 있습니다.", Snackbar.LENGTH_SHORT).show()
        }

        btnIssue.setOnClickListener {
            val text = input.text?.toString()?.trim().orEmpty()
            if (text.isEmpty()) {
                input.error = getString(R.string.error_need_text)
                return@setOnClickListener
            }
            submitFeedback(dialog, tab, text, pageTitle, pageUrl)
        }

        dialog.show()
    }

    private fun submitFeedback(
        dialog: BottomSheetDialog,
        tab: ReaderTab,
        text: String,
        pageTitle: String,
        pageUrl: String
    ) {
        val title = buildIssueTitle(text)
        val body = buildIssueBody(tab, text, pageTitle, pageUrl)
        val token = prefs.getString(KEY_TOKEN, null)?.trim().orEmpty()

        if (token.isEmpty()) {
            dialog.dismiss()
            openExternal(Uri.parse(GitHubIssues.newIssueUrl(tab.repo, title, body)))
            Snackbar.make(container, "토큰이 없어 GitHub 이슈 작성 화면을 브라우저로 열었습니다.", Snackbar.LENGTH_LONG)
                .setAction("토큰 등록") { showSettingsDialog() }
                .show()
            return
        }

        dialog.dismiss()
        val pending = Snackbar.make(container, "이슈를 등록하는 중…", Snackbar.LENGTH_INDEFINITE)
        pending.show()

        io.execute {
            val result = GitHubIssues.createIssue(token, tab.repo, title, body)
            runOnUiThread {
                pending.dismiss()
                if (result.number != null) {
                    val message = "#${result.number} 이슈가 등록되었습니다 · ${tab.repo}"
                    val snackbar = Snackbar.make(container, message, Snackbar.LENGTH_LONG)
                    if (result.htmlUrl != null) {
                        snackbar.setAction("열기") { openExternal(Uri.parse(result.htmlUrl)) }
                    }
                    snackbar.show()
                } else {
                    val reason = result.error ?: "알 수 없는 오류"
                    Snackbar.make(container, "이슈 등록 실패: $reason", Snackbar.LENGTH_INDEFINITE)
                        .setAction("브라우저로 등록") {
                            openExternal(Uri.parse(GitHubIssues.newIssueUrl(tab.repo, title, body)))
                        }
                        .show()
                }
            }
        }
    }

    private fun buildIssueTitle(text: String): String {
        val firstLine = text.lineSequence().firstOrNull()?.trim().orEmpty()
        val short = if (firstLine.length > 60) firstLine.take(60) + "…" else firstLine
        return "[리더 피드백] $short"
    }

    private fun buildIssueBody(
        tab: ReaderTab,
        text: String,
        pageTitle: String,
        pageUrl: String
    ): String = buildString {
        appendLine(text)
        appendLine()
        appendLine("---")
        appendLine("- 탭: ${tab.title} (`${tab.repo}`)")
        appendLine("- 화면: $pageTitle")
        appendLine("- URL: $pageUrl")
        append("- 앱: 대구루 리더 v$versionName (Android)")
    }

    // ---------------------------------------------------------------- 설정 (토큰)

    private fun showSettingsDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_settings, null)
        val status = view.findViewById<TextView>(R.id.text_token_status)
        val input = view.findViewById<EditText>(R.id.input_token)
        val link = view.findViewById<TextView>(R.id.link_tokens)

        val saved = prefs.getString(KEY_TOKEN, null).orEmpty()
        status.text = if (saved.isEmpty()) {
            getString(R.string.settings_token_status_empty)
        } else {
            getString(R.string.settings_token_status_saved, saved.takeLast(4))
        }
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        input.hint = getString(R.string.settings_token_hint)

        link.setOnClickListener {
            openExternal(Uri.parse(GitHubIssues.TOKEN_PAGE_URL))
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.settings_title)
            .setView(view)
            .setPositiveButton(R.string.settings_save) { _, _ ->
                val value = input.text?.toString()?.trim().orEmpty()
                if (value.isEmpty()) {
                    Snackbar.make(container, "토큰을 입력해 주세요.", Snackbar.LENGTH_SHORT).show()
                } else {
                    prefs.edit().putString(KEY_TOKEN, value).apply()
                    Snackbar.make(container, R.string.settings_saved, Snackbar.LENGTH_SHORT).show()
                }
            }
            .setNeutralButton(R.string.settings_delete) { _, _ ->
                prefs.edit().remove(KEY_TOKEN).apply()
                Snackbar.make(container, R.string.settings_deleted, Snackbar.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.settings_close, null)
            .show()
    }

    // ---------------------------------------------------------------- 도우미

    private fun openExternal(uri: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (e: Exception) {
            Snackbar.make(container, "링크를 열 수 없습니다: $uri", Snackbar.LENGTH_LONG).show()
        }
    }

    private fun isNightMode(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    private fun getColorCompat(id: Int): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) getColor(id)
        else resources.getColor(id, theme)

    companion object {
        private const val PREFS_NAME = "daeguru_reader"
        private const val KEY_TOKEN = "github_token"
    }
}
