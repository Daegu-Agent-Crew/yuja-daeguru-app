package com.daeguru.reader

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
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
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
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
import com.google.android.material.snackbar.Snackbar
import java.util.concurrent.Executors

/**
 * 대구루 리더 — 크루 만화 · AI 뉴스 · 논문 데크 · 요구사항 · 게임 통합 리더.
 *
 * 탭마다 WebView를 하나씩 미리 만들어 두고 보이기/숨기기만 하므로
 * 탭을 오가도 읽던 위치(스크롤·히스토리)가 유지된다.
 *
 * v1.4 변경 — 화면을 가리던 피드백 버튼을 끌어 옮길 수 있게 했다([FabDragger]):
 *  - slop 기준으로 탭과 드래그를 나눠, 끌고 난 뒤에는 피드백 시트가 열리지 않는다.
 *  - 버튼은 콘텐츠 영역(상단 바 아래 ~ 하단 탭 바 위) 안에서만 움직이고,
 *    옮긴 자리는 비율로 저장해 탭 전환·화면 회전·앱 재시작 뒤에도 그대로 남는다.
 *
 * v1.3 변경 — 목적지 6개로 확장하고 “논문 데크”와 “요구사항 관리”를 분리:
 *  - `BottomNavigationView`는 항목이 5개를 넘으면 예외를 던지므로, 데이터로 만드는
 *    6칸 하단 탭 바([BottomTabBar])로 교체했다. 아이콘 + 짧은 라벨 + 선택 알약, 재탭하면 첫 화면.
 *  - 논문 데크는 `research/auto-trading-paper-daily/`(매일 올라오는 발표 덱 목록),
 *    요구사항 관리는 `creative-loop-engineering2/#/requests`(요구사항 SPA)로 나뉜다.
 *  - 논문 덱 상세에서는 앱의 ← 가 덱 목록으로 나간다(슬라이드 이동은 덱 자체의 ←/→).
 *
 * v1.2 변경 — "갔다가 못 돌아오는" 문제 해결:
 *  - 탭 첫 화면 비교에 URL 프래그먼트(#/...)까지 포함한다. 논문 데크(creative-loop-engineering2)는
 *    해시 라우팅 SPA라서, 경로만 비교하던 v1.1에서는 ⌂ 홈·탭 재선택이 reload()만 하고
 *    보던 화면(예: #/requests)에 그대로 머물렀다.
 *  - 상단 뒤로가기(←)를 항상 보이게 하고, 돌아갈 히스토리가 없으면 탭 첫 화면으로 나간다.
 *  - 뒤로가기를 눌렀는데 화면(URL)이 그대로면 막힌 것으로 보고 히스토리를 버리고 첫 화면으로 탈출한다.
 *  - 렌더 프로세스가 죽어 흰 화면에 갇히면(WebGL 게임 탭에서 흔함) 그 탭의 WebView를 새로 만든다.
 *  - 전체 화면(HTML5 fullscreen) 요청과 target="_blank"/window.open 링크를 앱 안에서 처리한다.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var container: FrameLayout
    private lateinit var toolbar: MaterialToolbar
    private lateinit var bottomTabs: BottomTabBar
    private lateinit var fab: FloatingActionButton
    private lateinit var fabDragger: FabDragger

    private val pages = ArrayList<Page>()
    private var current = 0
    private val io = Executors.newSingleThreadExecutor()

    /** 홈(탭 첫 화면)으로 이동한 직후, 로드가 끝나면 히스토리를 비워 "뒤로"가 이전 페이지로 가지 않게 한다. */
    private var pendingHistoryClear: WebView? = null

    /** HTML5 전체 화면(게임·영상) 중인 뷰. */
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null

    private val prefs by lazy { getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    /** 시스템 뒤로가기 — 히스토리 → 탭 첫 화면 → 앱 종료 순서. */
    private val backCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if (customView != null) {
                hideCustomView()
                return
            }
            if (goBackWithWatchdog()) return
            val page = pages.getOrNull(current)
            if (page != null && !isAtHome(webUrl(page.web), page.tab.url)) {
                goHome()
                return
            }
            // 탭 첫 화면에서는 앱을 닫는다(안드로이드 기본 동작).
            isEnabled = false
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private val versionName: String by lazy {
        try {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0).versionName ?: FALLBACK_VERSION
        } catch (e: Exception) {
            FALLBACK_VERSION
        }
    }

    private class Page(val tab: ReaderTab, val refresh: SwipeRefreshLayout, var web: WebView)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        container = findViewById(R.id.web_container)
        toolbar = findViewById(R.id.toolbar)
        bottomTabs = findViewById(R.id.bottom_tabs)
        fab = findViewById(R.id.fab_feedback)

        TABS.forEach { tab -> pages.add(createPage(tab)) }

        bottomTabs.setTabs(TABS)
        bottomTabs.listener = object : BottomTabBar.Listener {
            override fun onTabSelected(index: Int) {
                selectTab(index)
            }

            // 이미 선택된 탭을 다시 누르면 그 탭의 첫 화면(홈)으로 바로 이동한다.
            override fun onTabReselected(index: Int) {
                if (index != current) selectTab(index)
                goHome()
            }
        }

        // 상단 아이콘은 라이트·다크 테마 모두에서 보이도록 테마 색으로 직접 입힌다.
        tintToolbarIcons()

        // 상단 뒤로가기: 히스토리가 있으면 되돌아가고, 없으면 탭 첫 화면으로 나간다.
        toolbar.navigationIcon = tintedIcon(R.drawable.ic_arrow_back)
        toolbar.navigationContentDescription = getString(R.string.action_back_home)
        toolbar.setNavigationOnClickListener { navigateBackOrHome() }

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
        fab.contentDescription = feedbackDescription(TABS[current].title)
        // 버튼을 끌어 옮길 수 있게 한다. 끌기와 탭은 slop으로 구분한다([FabDragger]).
        fabDragger = FabDragger(fab, prefs, ViewConfiguration.get(this).scaledTouchSlop)
        fabDragger.install()

        onBackPressedDispatcher.addCallback(this, backCallback)

        selectTab(0)
    }

    override fun onDestroy() {
        hideCustomView()
        io.shutdown()
        pages.forEach { it.web.destroy() }
        pages.clear()
        super.onDestroy()
    }

    override fun onPause() {
        pages.getOrNull(current)?.web?.onPause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        pages.getOrNull(current)?.web?.onResume()
    }

    // ---------------------------------------------------------------- 탭 / 리더

    private fun createPage(tab: ReaderTab): Page {
        val web = buildWebView(tab)
        val isGame = tab.id == ID_GAME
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
            // 게임 화면에서는 아래로 끄는 제스처가 새로고침에 먹히지 않게 끈다.
            isEnabled = !isGame
        }
        container.addView(refresh)
        return Page(tab, refresh, web)
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Suppress("DEPRECATION")
    private fun buildWebView(tab: ReaderTab): WebView {
        val isGame = tab.id == ID_GAME
        val web = WebView(this)
        web.layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        web.setBackgroundColor(
            if (isGame) Color.parseColor("#101018")
            else if (isNightMode()) Color.parseColor("#121212") else Color.WHITE
        )
        web.isVerticalScrollBarEnabled = !isGame
        web.isHorizontalScrollBarEnabled = false
        web.overScrollMode = if (isGame) View.OVER_SCROLL_NEVER else View.OVER_SCROLL_IF_CONTENT_SCROLLS
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            // 게임(Three.js/WebGL)은 캔버스 제스처를 그대로 받아야 해서 확대·축소 UI를 끈다.
            setSupportZoom(!isGame)
            builtInZoomControls = !isGame
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = false
            cacheMode = WebSettings.LOAD_DEFAULT
            // target="_blank" 링크는 같은 WebView에서 열어 히스토리(뒤로)를 유지한다.
            setSupportMultipleWindows(false)
            allowFileAccess = false
            allowContentAccess = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                forceDark = if (isNightMode() && !isGame) WebSettings.FORCE_DARK_ON else WebSettings.FORCE_DARK_OFF
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                showCustomView(view, callback)
            }

            override fun onHideCustomView() {
                hideCustomView()
            }
        }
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

            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                // 렌더러가 죽으면 그 WebView는 아무것도 하지 못한다(흰 화면에 갇힘).
                // 그 탭만 새 WebView로 다시 만들어 준다.
                val page = pages.firstOrNull { it.web === view } ?: return true
                rebuildPage(page)
                Snackbar.make(container, "화면이 다시 시작되었습니다.", Snackbar.LENGTH_LONG)
                    .setAction("새로고침") { page.web.reload() }
                    .show()
                return true
            }
        }
        web.loadUrl(tab.url)
        return web
    }

    /** 렌더 프로세스가 죽은 탭의 WebView를 새로 만든다. */
    private fun rebuildPage(page: Page) {
        val old = page.web
        try {
            page.refresh.removeView(old)
            old.stopLoading()
            old.destroy()
        } catch (e: Exception) {
            // 이미 정리된 경우는 무시한다.
        }
        val fresh = buildWebView(page.tab)
        page.refresh.addView(
            fresh,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        page.web = fresh
        updateNavState()
    }

    private fun selectTab(index: Int) {
        current = index
        pages.forEachIndexed { i, page ->
            page.refresh.visibility = if (i == index) View.VISIBLE else View.GONE
        }
        val tab = TABS[index]
        toolbar.title = tab.title
        toolbar.subtitle = tab.subtitle
        bottomTabs.select(index)
        fab.contentDescription = feedbackDescription(tab.title)
        updateNavState()
    }

    // ---------------------------------------------------------------- 뒤로 / 홈

    /**
     * 뒤로가기 한 번. 히스토리가 없으면 탭 첫 화면으로 나가고,
     * 히스토리가 있는데도 화면이 바뀌지 않으면(해시 라우팅 함정 등) 히스토리를 버리고 첫 화면으로 탈출한다.
     *
     * 단, 논문 덱처럼 상세 화면 안에서 슬라이드를 넘기는 사이트는 상세 경로에 있는 동안
     * 앱의 ← 가 곧장 목록([ReaderTab.detailPathPrefix]의 탭 첫 화면)으로 나간다. 슬라이드 이동은
     * 그 사이트 자체의 ←/→ 버튼이 맡는다(그래서 슬라이드 11장에서 목록으로 나가려고 11번 누를 필요가 없다).
     */
    private fun navigateBackOrHome() {
        val page = pages.getOrNull(current)
        val tab = page?.tab
        val url = page?.let { webUrl(it.web) }
        if (tab != null && url != null && isInsideDetail(url, tab)) {
            goHome()
            return
        }
        if (!goBackWithWatchdog()) goHome()
    }

    /** 지금 화면이 탭 첫 화면이 아니라 `detailPathPrefix` 아래의 상세 화면인지. */
    private fun isInsideDetail(url: String, tab: ReaderTab): Boolean {
        val prefix = tab.detailPathPrefix ?: return false
        if (isAtHome(url, tab.url)) return false
        val path = Uri.parse(url).path ?: return false
        val base = Uri.parse(prefix).path ?: return false
        val normalized = if (base.endsWith("/")) base else "$base/"
        return path.startsWith(normalized) && path != base
    }

    /** 히스토리가 있으면 뒤로 간다. 실제로 이동을 시도했으면 true. */
    private fun goBackWithWatchdog(): Boolean {
        val page = pages.getOrNull(current) ?: return false
        val web = page.web
        val before = webUrl(web)
        if (before.isNullOrBlank() || before == ABOUT_BLANK || !canGoBack(web)) return false
        try {
            web.goBack()
        } catch (e: Exception) {
            return false
        }
        updateNavState()
        // 같은 문서 안의 해시 이동은 로드 콜백이 오지 않으므로, 조금 기다려 실제로 움직였는지 본다.
        web.postDelayed({
            if (pages.getOrNull(current)?.web !== web) return@postDelayed
            val now = webUrl(web)
            when {
                now.isNullOrBlank() || now == ABOUT_BLANK -> goHome()
                now == before && webProgress(web) >= 100 -> {
                    // 눌렀는데도 화면이 그대로다 → 히스토리를 버리고 빠져나온다.
                    Snackbar.make(container, R.string.back_fallback, Snackbar.LENGTH_SHORT).show()
                    goHome()
                }
            }
        }, BACK_WATCHDOG_MS)
        return true
    }

    private fun webProgress(web: WebView): Int = try {
        web.progress
    } catch (e: Exception) {
        0
    }

    /**
     * 현재 탭의 첫 화면(홈)으로 돌아간다.
     *
     * 첫 화면 비교에 프래그먼트(#/...)까지 넣었으므로, 해시 라우팅 SPA에서도 홈이 실제로 동작한다.
     * 홈으로 간 뒤에는 히스토리를 비워 "뒤로"가 보던 화면으로 끌려가지 않게 한다.
     */
    private fun goHome() {
        val page = pages.getOrNull(current) ?: return
        val web = page.web
        val home = page.tab.url

        if (isAtHome(webUrl(web), home)) {
            // 이미 첫 화면 — 새로고침하고, 남아 있는 히스토리도 정리한다.
            web.reload()
            web.postDelayed({
                if (pages.getOrNull(current)?.web === web && isAtHome(webUrl(web), home)) {
                    pendingHistoryClear = null
                    web.clearHistory()
                    updateNavState()
                }
            }, HISTORY_CLEAR_MS)
            return
        }

        Snackbar.make(container, getString(R.string.home_hint, page.tab.title), Snackbar.LENGTH_SHORT).show()
        pendingHistoryClear = web
        web.loadUrl(home)
        // 해시 라우팅 SPA처럼 문서가 다시 로드되지 않는 경우엔 onPageFinished가 오지 않는다.
        // 그때는 잠시 뒤에 직접 히스토리를 정리한다.
        web.postDelayed({
            if (pages.getOrNull(current)?.web !== web) return@postDelayed
            if (isAtHome(webUrl(web), home)) {
                pendingHistoryClear = null
                web.clearHistory()
                updateNavState()
            }
        }, HISTORY_CLEAR_MS)
        updateNavState()
    }

    /**
     * 지금 보고 있는 화면이 그 탭의 첫 화면인지.
     * v1.1은 경로만 비교해서 `#/requests` 같은 해시 라우팅 화면도 "첫 화면"으로 착각했다(그래서 홈이 안 먹혔다).
     */
    private fun isAtHome(url: String?, home: String): Boolean {
        if (url.isNullOrBlank()) return false
        if (url == home) return true
        val a = Uri.parse(url)
        val b = Uri.parse(home)
        fun path(p: String?) = (p ?: "/").trimEnd('/')
        fun fragment(f: String?) = (f ?: "").trimEnd('/')
        return a.scheme == b.scheme &&
            a.host.equals(b.host, ignoreCase = true) &&
            path(a.path) == path(b.path) &&
            fragment(a.fragment) == fragment(b.fragment)
    }

    private fun canGoBack(web: WebView): Boolean = try {
        web.canGoBack()
    } catch (e: Exception) {
        false
    }

    private fun webUrl(web: WebView): String? = try {
        web.url
    } catch (e: Exception) {
        null
    }

    /** 상단 뒤로가기 버튼 설명을 현재 탭의 웹뷰 히스토리에 맞춘다. */
    private fun refreshNavState(web: WebView) {
        if (pages.getOrNull(current)?.web !== web) return
        updateNavState()
    }

    private fun updateNavState() {
        val page = pages.getOrNull(current) ?: return
        val web = page.web
        val url = webUrl(web)
        toolbar.navigationContentDescription = when {
            url != null && isInsideDetail(url, page.tab) -> getString(R.string.action_back_list)
            canGoBack(web) -> getString(R.string.action_back)
            else -> getString(R.string.action_back_home)
        }
    }

    // ---------------------------------------------------------------- 전체 화면

    private fun showCustomView(view: View, callback: WebChromeClient.CustomViewCallback) {
        if (customView != null) {
            callback.onCustomViewHidden()
            return
        }
        customView = view
        customViewCallback = callback
        (window.decorView as ViewGroup).addView(
            view,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
    }

    private fun hideCustomView() {
        val view = customView ?: return
        try {
            (window.decorView as ViewGroup).removeView(view)
        } catch (e: Exception) {
            // 이미 붙어 있지 않으면 무시한다.
        }
        customView = null
        try {
            customViewCallback?.onCustomViewHidden()
        } catch (e: Exception) {
            // 이미 닫힌 전체 화면이면 무시한다.
        }
        customViewCallback = null
    }

    // ---------------------------------------------------------------- 아이콘 색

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

    /** 피드백 버튼 설명 — 지금 탭과, 버튼을 끌어 옮길 수 있다는 것까지 읽어 준다. */
    private fun feedbackDescription(tabTitle: String): String =
        getString(R.string.feedback) + " · " + tabTitle + " · " + getString(R.string.feedback_drag_hint)

    private fun openExternal(uri: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
            return
        } catch (e: ActivityNotFoundException) {
            // 아래에서 intent:// 형식을 한 번 더 시도한다.
        } catch (e: Exception) {
            // 아래에서 intent:// 형식을 한 번 더 시도한다.
        }
        try {
            val intent = Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
            startActivity(intent)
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
        private const val FALLBACK_VERSION = "1.4"
        private const val ABOUT_BLANK = "about:blank"

        /** 게임 탭 id — 이 탭만 확대/새로고침 제스처를 끄고 WebGL 화면에 맞춘다. */
        private const val ID_GAME = "game"

        /** 뒤로가기가 실제로 화면을 바꿨는지 확인하기까지 기다리는 시간. */
        private const val BACK_WATCHDOG_MS = 1400L

        /** 홈 이동 뒤 히스토리를 정리하기까지 기다리는 시간(같은 문서 이동은 로드 콜백이 없다). */
        private const val HISTORY_CLEAR_MS = 700L
    }
}
