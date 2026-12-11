package com.daeguru.reader

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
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
import android.view.MotionEvent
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
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
 * 대구루 리더 — 크루 만화 · AI 뉴스 · 논문 데크 · 요구사항 · 허브 런처.
 *
 * 탭마다 WebView를 하나씩 미리 만들어 두고 보이기/숨기기만 하므로
 * 탭을 오가도 읽던 위치(스크롤·히스토리)가 유지된다.
 *
 * v1.5 변경 — 하단 탭 6칸의 한계를 허브 런처로 풀고, 게임은 풀스크린으로 연다:
 *  - **허브(더보기) 탭** — 6번째 탭이 카드 목록([HubLauncherView])이 된다. 게임 참고자료·학습만화
 *    (game-studio-infra/references), 게임 스튜디오 포털, Meta Muse, 대구루 만화, 논문 만화,
 *    폴리마켓 랩, CLE2 3D 프리비즈 카드와 게임 6종 바로 실행, 기본 탭 칩을 담았다.
 *    카드를 누르면 그 URL이 허브 탭의 WebView에 열리고, 뒤로가기·←로 카드 목록에 돌아온다.
 *  - **몰입(풀스크린) 모드** — 게임 URL([GameMode])로 들어가면 상단 바·하단 탭·피드백 버튼·상태 바를
 *    숨겨 9:16 세로 화면을 그대로 게임에 준다. 오른쪽 위 반투명 `✕ 복귀` 버튼이나 시스템 뒤로가기로
 *    빠져나오고, 같은 게임 화면에서는 다시 켜지지 않는다(다른 게임으로 가면 다시 켜진다).
 *  - **URL 자동 저장소 감지** — 피드백 시트가 지금 URL에서 저장소를 알아낸다([RepoResolver]).
 *    허브에서 폴리마켓 랩을 보다가 눌러도 `polymarket-lab`으로 이슈가 간다.
 *
 * v1.6 변경 — 상단 제목·주소를 누르면 그 화면의 전체 내용을 보고 주소를 복사한다:
 *  - 앱바의 **부제가 지금 화면의 실제 주소**가 된다. 탭 이름만 보여 주던 v1.5와 달리, 페이지 안을 눌러
 *    이동할 때마다 주소가 따라 바뀐다. 해시 라우팅(`#/requests`·`#/ep-3`)과 SPA(`history.pushState`)도
 *    [WebViewClient.doUpdateVisitedHistory]로 잡고, 문서 제목은 [WebChromeClient.onReceivedTitle]로 받는다.
 *  - 제목·주소 영역을 누르거나 ⓘ 버튼을 누르면 **화면 정보 시트**([ScreenInfo])가 열린다. 열 때마다
 *    캐시가 아니라 지금 WebView의 `url`·`title`을 새로 읽는다.
 *  - 시트에는 잘리지 않은 전체 제목, 쿼리·프래그먼트까지 그대로인 **전체 주소**(선택 가능), 연결 저장소,
 *    **주소 복사**(ClipboardManager), 외부 브라우저로 열기가 들어간다. 허브 카드 목록처럼 앱 안의 화면은
 *    복사할 주소가 없다고 알려 준다(카드를 고른 뒤에는 그 카드 주소를 보여 준다).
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

    private lateinit var appBar: View
    private lateinit var container: FrameLayout
    private lateinit var toolbar: MaterialToolbar
    private lateinit var topAddressBar: View
    private lateinit var topAddress: TextView
    private lateinit var topCopy: View
    private lateinit var bottomTabs: BottomTabBar
    private lateinit var fab: FloatingActionButton
    private lateinit var exitButton: MaterialButton
    private lateinit var fabDragger: FabDragger

    private val pages = ArrayList<Page>()
    private var current = 0
    private val io = Executors.newSingleThreadExecutor()

    /** 홈(탭 첫 화면)으로 이동한 직후, 로드가 끝나면 히스토리를 비워 "뒤로"가 이전 페이지로 가지 않게 한다. */
    private var pendingHistoryClear: WebView? = null

    /** HTML5 전체 화면(게임·영상) 중인 뷰. */
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null

    /** 지금 몰입(풀스크린) 모드인지 — 상단 바·하단 탭·피드백 버튼·상태 바가 숨겨진 상태. */
    private var immersive = false

    /** 사용자가 복귀 버튼이나 뒤로가기로 몰입 모드를 닫은 게임 id.
     *  같은 게임 화면에서는 페이지 이벤트가 와도 다시 켜지 않고, 다른 화면으로 가면 지워진다. */
    private var immersiveOptOutId: String? = null

    /** 지금(또는 마지막으로) 몰입 모드로 연 게임 id — 복귀 버튼이 이것을 기억한다. */
    private var immersiveGameId: String? = null

    /** 허브 탭에서 지금 열어 둔 카드(카드 목록으로 돌아갈 때 제목을 되돌리기 위해). */
    private var hubCard: HubCard? = null

    /** [WebChromeClient.onReceivedTitle]로 받은 문서 제목. `WebView.title`이 비어 있는 경우의 보조값. */
    private val pageTitles = HashMap<WebView, String>()

    private val prefs by lazy { getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    /** 시스템 뒤로가기 — 몰입 모드 → 히스토리 → 탭 첫 화면 → 앱 종료 순서. */
    private val backCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if (customView != null) {
                hideCustomView()
                return
            }
            // 게임 몰입 모드에서는 뒤로가기가 먼저 풀스크린을 벗어난다.
            if (immersive) {
                exitImmersive()
                return
            }
            val page = pages.getOrNull(current)
            if (page != null && page.hub != null) {
                // 허브 카드 목록이 보이는 중이면 앱을 닫고, 카드 화면이면 히스토리 → 카드 목록 순서.
                if (page.web.visibility != View.VISIBLE) {
                    finishFromBack()
                    return
                }
                if (goBackWithWatchdog()) return
                showHubHome()
                return
            }
            if (goBackWithWatchdog()) return
            if (page != null && !isAtHome(webUrl(page.web), page.tab.url)) {
                goHome()
                return
            }
            finishFromBack()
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

    private class Page(
        val tab: ReaderTab,
        val refresh: SwipeRefreshLayout,
        val stage: FrameLayout,
        var web: WebView,
        /** 허브 탭일 때 카드 목록(아니면 null). */
        val hub: HubLauncherView? = null
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        appBar = findViewById(R.id.app_bar)
        container = findViewById(R.id.web_container)
        toolbar = findViewById(R.id.toolbar)
        topAddressBar = findViewById(R.id.top_address_bar)
        topAddress = findViewById(R.id.text_top_address)
        topCopy = findViewById(R.id.btn_top_copy)
        bottomTabs = findViewById(R.id.bottom_tabs)
        fab = findViewById(R.id.fab_feedback)
        exitButton = findViewById(R.id.btn_exit_immersive)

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

        // v1.6 — 제목·주소 영역을 누르면 화면 정보 시트를 연다. XML의 foreground 리플이 터치 피드백을 준다.
        toolbar.setOnClickListener { showPageInfo() }
        topAddressBar.setOnClickListener { showPageInfo() }
        topCopy.setOnClickListener { copyCurrentAddress() }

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
                    val page = pages[current]
                    // 허브 카드 목록이 보이는 중에는 새로고침할 웹페이지가 없다.
                    if (page.web.visibility == View.VISIBLE) page.web.reload()
                    true
                }
                R.id.action_page_info -> {
                    showPageInfo()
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

        // 몰입 모드 복귀 — 같은 게임 화면에서 다시 켜지 않도록 opt-out을 남긴다.
        exitButton.setOnClickListener { exitImmersive() }

        onBackPressedDispatcher.addCallback(this, backCallback)

        selectTab(0)
    }

    override fun onDestroy() {
        hideCustomView()
        pageTitles.clear()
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
        val refresh = SwipeRefreshLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setColorSchemeColors(getColorCompat(R.color.brand_primary))
        }
        val stage = FrameLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        val hub = if (tab.isHub) {
            HubLauncherView(this).apply {
                id = R.id.hub_launcher
                isEnabled = true
            }
        } else {
            null
        }
        hub?.let { stage.addView(it, matchParent()) }

        val web = buildWebView(tab, tab.url.takeIf { it.isNotBlank() })
        if (hub != null) web.visibility = View.GONE
        stage.addView(web, matchParent())

        refresh.addView(stage, matchParent())
        container.addView(refresh)

        val page = Page(tab, refresh, stage, web, hub)
        refresh.setOnRefreshListener { page.web.reload() }
        refresh.setOnChildScrollUpCallback { _, _ ->
            page.web.scrollY > 0 || page.web.canScrollVertically(-1)
        }
        // 게임 화면에서는 아래로 끄는 제스처가 새로고침에 먹히지 않게 끈다(허브 카드 목록도 아님).
        refresh.isEnabled = hub == null && !GameMode.isGame(tab.url)

        hub?.listener = object : HubLauncherView.Listener {
            override fun onCardSelected(card: HubCard) {
                openHubCard(card)
            }

            override fun onGameSelected(card: HubCard) {
                openHubCard(card)
            }

            override fun onTabSelected(tabId: String) {
                val index = TABS.indexOfFirst { it.id == tabId }
                if (index >= 0) selectTab(index)
            }
        }
        return page
    }

    private fun matchParent() = FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT,
        FrameLayout.LayoutParams.MATCH_PARENT
    )

    @SuppressLint("SetJavaScriptEnabled")
    @Suppress("DEPRECATION")
    private fun buildWebView(tab: ReaderTab, startUrl: String?): WebView {
        val isGame = GameMode.isGame(startUrl ?: tab.url)
        val web = WebView(this)
        web.layoutParams = matchParent()
        web.setBackgroundColor(pageBackground(isGame))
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

            // v1.6 — 문서 제목을 받을 때마다 상단 제목을 갱신한다(SPA는 로드 없이 제목만 바꾸기도 한다).
            override fun onReceivedTitle(view: WebView, title: String?) {
                super.onReceivedTitle(view, title)
                if (title.isNullOrBlank()) pageTitles.remove(view) else pageTitles[view] = title
                refreshHeader(view)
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
                refreshHeader(view)
                refreshNavState(view)
            }

            // v1.6 — 해시 라우팅(#/requests)·SPA(history.pushState) 이동은 문서를 새로 열지 않아도
            // 여기로 온다. 주소창 대신 앱바 부제를 쓰는 앱이므로, 이 순간 상단 주소를 따라 바꿔 준다.
            override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                refreshHeader(view)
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
                refreshHeader(view)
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
        if (startUrl != null) web.loadUrl(startUrl)
        // v1.6 — 페이지 안을 누른 직후 잠깐 주소를 지켜본다.
        // 보통은 doUpdateVisitedHistory가 오지만, 일부 SPA는 방문 기록 콜백 없이 해시만 바꿉니다.
        // 손을 떼면 2초 동안 250ms마다 url을 비교해 상단 주소 줄을 맞춘다(터치 처리는 그대로 넘긴다).
        web.setOnTouchListener { view, event ->
            if (event.actionMasked == MotionEvent.ACTION_UP) watchUrlAfterTouch(view as WebView)
            false
        }
        return web
    }

    /** 탭(터치) 뒤 잠깐 동안 url 변화를 지켜보며 상단 제목·주소를 맞춘다. */
    private fun watchUrlAfterTouch(web: WebView) {
        var seen = webUrl(web)
        var steps = 0
        fun check() {
            if (pages.getOrNull(current)?.web !== web) return
            val now = webUrl(web)
            if (now != seen) {
                seen = now
                refreshHeader(web)
            }
            steps++
            if (steps < TOUCH_URL_WATCH_STEPS) web.postDelayed({ check() }, TOUCH_URL_WATCH_MS)
        }
        web.postDelayed({ check() }, TOUCH_URL_WATCH_MS)
    }

    /** 렌더 프로세스가 죽은 탭의 WebView를 새로 만든다. */
    private fun rebuildPage(page: Page) {
        val old = page.web
        val lastUrl = webUrl(old)
        val wasVisible = old.visibility == View.VISIBLE
        try {
            page.stage.removeView(old)
            old.stopLoading()
            old.destroy()
        } catch (e: Exception) {
            // 이미 정리된 경우는 무시한다.
        }
        // 허브 탭은 보던 카드 화면을 그대로 되살린다.
        val fresh = buildWebView(page.tab, if (page.hub != null && wasVisible) lastUrl else null)
        if (page.hub != null) fresh.visibility = if (wasVisible) View.VISIBLE else View.GONE
        page.stage.addView(fresh, matchParent())
        page.web = fresh
        updateNavState()
    }

    private fun selectTab(index: Int) {
        if (index !in TABS.indices) return
        current = index
        pages.forEachIndexed { i, page ->
            page.refresh.visibility = if (i == index) View.VISIBLE else View.GONE
        }
        bottomTabs.select(index)
        fab.contentDescription = feedbackDescription(TABS[index].title)
        // v1.6 — 탭 이름이 아니라 지금 그 탭의 WebView가 실제로 보여 주는 제목·주소를 상단에 올린다.
        // (허브 카드 화면이면 카드 제목, 아직 로드 전이면 탭 이름과 탭 첫 화면 주소.)
        refreshHeader()
        // 탭을 옮기면 몰입 모드 선택은 초기화한다(같은 게임 탭으로 돌아오면 다시 몰입).
        immersiveOptOutId = null
        syncImmersive()
        updateNavState()
    }

    // ---------------------------------------------------------------- 허브

    /** 허브 카드 목록으로 돌아간다(허브 탭의 "첫 화면"). */
    private fun showHubHome() {
        val page = pages.getOrNull(current) ?: return
        val hub = page.hub ?: return
        hubCard = null
        hub.visibility = View.VISIBLE
        page.web.visibility = View.GONE
        refreshHeader()
        immersiveOptOutId = null
        setImmersiveChrome(false)
        updateNavState()
    }

    /** 허브 카드를 연다 — 그 URL을 허브 탭의 WebView에 띄우고, 게임이면 몰입 모드로 들어간다. */
    private fun openHubCard(card: HubCard) {
        val page = pages.getOrNull(current) ?: return
        val hub = page.hub ?: return
        hubCard = card
        hub.visibility = View.GONE
        page.web.visibility = View.VISIBLE
        immersiveOptOutId = null

        // 카드 하나하나가 시작점이 되게 히스토리를 비운다 → ← 는 카드 목록으로 나간다.
        pendingHistoryClear = page.web
        page.web.loadUrl(card.url)

        // 누른 순간 바로 카드의 제목·주소를 올린다(로드가 끝나면 문서 제목으로 다시 갱신된다).
        refreshHeader()

        Snackbar.make(container, getString(R.string.hub_opened, card.title), Snackbar.LENGTH_SHORT).show()
        // 콜백을 기다리지 않고 바로 몰입 여부를 반영한다(게임이면 즉시 풀스크린).
        applyImmersiveForUrl(card.url)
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
     *
     * 허브 탭에서는 히스토리가 없을 때 카드 목록으로 나간다.
     */
    private fun navigateBackOrHome() {
        if (immersive) {
            exitImmersive()
            return
        }
        val page = pages.getOrNull(current)
        val tab = page?.tab
        val url = page?.let { webUrl(it.web) }
        if (page != null && page.hub != null) {
            if (page.web.visibility != View.VISIBLE) return
            if (!goBackWithWatchdog()) showHubHome()
            return
        }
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
     * 허브 탭의 첫 화면은 카드 목록이다.
     */
    private fun goHome() {
        val page = pages.getOrNull(current) ?: return
        if (page.hub != null) {
            showHubHome()
            return
        }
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
        if (url.isNullOrBlank() || home.isBlank()) return false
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

    private fun webUrl(web: WebView?): String? = try {
        web?.url
    } catch (e: Exception) {
        null
    }

    /** 상단 뒤로가기 버튼 설명을 현재 탭의 웹뷰 히스토리에 맞춘다. */
    private fun refreshNavState(web: WebView) {
        if (pages.getOrNull(current)?.web !== web) return
        refreshHeader(web)
        syncImmersive()
        updateNavState()
    }

    // ---------------------------------------------------------------- 상단 제목·주소 (v1.6)

    /**
     * 앱바 제목과 **주소 줄**을 지금 화면에 맞춘다.
     *
     * 주소 줄은 탭 설명이 아니라 **지금 보고 있는 페이지의 실제 주소**다(쿼리·프래그먼트까지).
     * 페이지 안을 눌러 이동할 때마다 — 해시 라우팅·SPA 이동도 — 이 함수가 불리므로 주소가 따라 바뀐다.
     * 값은 [currentScreenInfo] 한 곳에서 계산해 시트와 같은 내용을 보여 준다.
     *
     * @param web 이 이벤트를 보낸 WebView. 지금 탭의 것이 아니면 무시한다(백그라운드 탭 이벤트 방지).
     */
    private fun refreshHeader(web: WebView? = null) {
        if (web != null && pages.getOrNull(current)?.web !== web) return
        if (pages.isEmpty()) return

        val info = currentScreenInfo()
        toolbar.title = info.title

        val address = info.address
        if (address.isNullOrBlank()) {
            // 허브 카드 목록처럼 앱 안의 화면 — 주소 대신 그 사실을 보여 주고 복사 아이콘은 숨긴다.
            topAddress.text = getString(R.string.top_address_none)
            topAddress.alpha = 0.75f
            topCopy.visibility = View.GONE
        } else {
            topAddress.text = address
            topAddress.alpha = 1f
            topCopy.visibility = View.VISIBLE
        }
        topAddressBar.contentDescription =
            getString(R.string.top_address_open) + " · " + topAddress.text
    }

    /** 주소 줄의 복사 아이콘 — 시트를 열지 않고 바로 클립보드로 넣는다. */
    internal fun copyCurrentAddress() {
        val address = currentScreenInfo().address
        if (address.isNullOrBlank()) {
            Snackbar.make(container, R.string.top_address_none, Snackbar.LENGTH_SHORT).show()
            return
        }
        if (copyAddressToClipboard(address)) {
            Snackbar.make(container, R.string.page_info_copied_toast, Snackbar.LENGTH_SHORT).show()
        } else {
            Snackbar.make(container, R.string.page_info_copy_failed, Snackbar.LENGTH_LONG).show()
        }
    }

    /** 지금 문서 제목 — [WebChromeClient.onReceivedTitle]로 받은 값, 없으면 WebView.title. */
    private fun documentTitle(web: WebView?): String? {
        if (web == null) return null
        val fromCallback = pageTitles[web]?.trim().orEmpty()
        if (fromCallback.isNotEmpty()) return fromCallback.takeIf { !looksLikeUrl(it) }
        val fromView = try {
            web.title?.trim().orEmpty()
        } catch (e: Exception) {
            ""
        }
        // 제목 대신 주소를 돌려 주는 경우(하네스·제목이 없는 문서)는 제목으로 보지 않는다.
        return fromView.takeIf { it.isNotEmpty() && !looksLikeUrl(it) }
    }

    private fun looksLikeUrl(value: String): Boolean =
        value.startsWith("http://") || value.startsWith("https://") || value.startsWith("about:")

    private fun updateNavState() {
        val page = pages.getOrNull(current) ?: return
        val web = page.web
        // 허브 카드 목록이 보이는 중에는 ← 가 목록으로 돌아가는 것이 아니라 앱을 닫는다.
        if (page.hub != null && web.visibility != View.VISIBLE) {
            toolbar.navigationContentDescription = getString(R.string.action_back_hub)
            return
        }
        val url = webUrl(web)
        toolbar.navigationContentDescription = when {
            url != null && isInsideDetail(url, page.tab) -> getString(R.string.action_back_list)
            canGoBack(web) -> getString(R.string.action_back)
            page.hub != null -> getString(R.string.action_back_hub)
            else -> getString(R.string.action_back_home)
        }
    }

    // ---------------------------------------------------------------- 몰입(풀스크린) 모드

    /** 화면 이벤트가 올 때마다 지금 URL에 맞춰 몰입 모드를 켜고 끈다. */
    private fun syncImmersive() {
        val page = pages.getOrNull(current) ?: return
        if (page.web.visibility != View.VISIBLE) {
            setImmersiveChrome(false)
            return
        }
        applyImmersiveForUrl(webUrl(page.web))
    }

    /**
     * 이 URL로 몰입 모드에 들어가야 하는지 반영한다.
     * 사용자가 같은 게임에서 복귀 버튼을 눌렀다면([immersiveOptOutId]) 다시 켜지 않는다.
     */
    internal fun applyImmersiveForUrl(url: String?) {
        val gameId = GameMode.gameId(url)
        if (gameId == null) {
            immersiveOptOutId = null
            immersiveGameId = null
        }
        val enter = gameId != null && gameId != immersiveOptOutId
        if (enter) immersiveGameId = gameId
        setImmersiveChrome(enter)
    }

    /** 복귀 버튼 — 같은 게임 화면에서는 다시 몰입하지 않도록 기억하고 바로 나온다. */
    private fun exitImmersive() {
        immersiveOptOutId = immersiveGameId
        setImmersiveChrome(false)
        Snackbar.make(container, R.string.immersive_exited, Snackbar.LENGTH_SHORT).show()
    }

    private fun setImmersiveChrome(on: Boolean) {
        if (immersive == on) return
        immersive = on
        appBar.visibility = if (on) View.GONE else View.VISIBLE
        bottomTabs.visibility = if (on) View.GONE else View.VISIBLE
        fab.visibility = if (on) View.GONE else View.VISIBLE
        exitButton.visibility = if (on) View.VISIBLE else View.GONE
        pages.getOrNull(current)?.web?.let { web ->
            applyGameWebSettings(web, on)
        }
        hideStatusBar(on)
        if (on) {
            Snackbar.make(container, R.string.immersive_hint, Snackbar.LENGTH_SHORT).show()
        }
    }

    /** 게임 화면에서는 확대·축소 UI를 끄고(캔버스 제스처 보존), 나올 때 원래대로 돌린다. */
    @Suppress("DEPRECATION")
    private fun applyGameWebSettings(web: WebView, game: Boolean) {
        web.settings.apply {
            setSupportZoom(!game)
            builtInZoomControls = !game
            displayZoomControls = false
        }
        web.setBackgroundColor(pageBackground(game))
    }

    private fun pageBackground(game: Boolean): Int = when {
        game -> Color.parseColor("#101018")
        isNightMode() -> Color.parseColor("#121212")
        else -> Color.WHITE
    }

    /** 몰입 모드에서는 상태 바까지 숨긴다. 실패해도 앱 동작에는 영향이 없다. */
    private fun hideStatusBar(hide: Boolean) {
        try {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (hide) {
                controller.hide(WindowInsetsCompat.Type.statusBars())
            } else {
                controller.show(WindowInsetsCompat.Type.statusBars())
            }
        } catch (e: Exception) {
            // 상태 바 제어는 기기·테마에 따라 실패할 수 있다 — 앱 화면은 그대로 둔다.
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
        listOf(R.id.action_home, R.id.action_refresh, R.id.action_page_info, R.id.action_settings).forEach { id ->            val item = toolbar.menu.findItem(id) ?: return@forEach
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

    // ---------------------------------------------------------------- 화면 정보 · 주소 복사 (v1.6)

    /**
     * 지금 화면의 상세 값. 시트를 열 때마다 **지금 WebView의 url·title을 새로 읽는다**(캐시를 쓰지 않는다).
     * 그래서 페이지 안에서 해시·SPA로 이동한 직후에 열어도 최신 풀 경로가 나온다.
     */
    internal fun currentScreenInfo(): ScreenInfo {
        val page = pages.getOrNull(current)
        val tab = page?.tab ?: TABS[current]
        val webVisible = page != null && page.web.visibility == View.VISIBLE
        val card = hubCard?.takeIf { webVisible }
        return ScreenInfoResolver.resolve(
            ScreenSource(
                tabTitle = tab.title,
                tabUrl = tab.url,
                tabRepo = tab.repo,
                isHub = tab.isHub,
                // 허브 카드 목록이 보이는 중에는 WebView가 이전 카드 주소를 들고 있을 뿐이므로 넘기지 않는다.
                webUrl = if (webVisible) webUrl(page!!.web) else null,
                webTitle = if (webVisible) documentTitle(page!!.web) else null,
                hubCardTitle = card?.title,
                hubCardUrl = card?.url
            )
        )
    }

    /** 상단 제목·주소를 누르거나 ⓘ 를 누를 때 — 상세 시트를 연다. */
    internal fun showPageInfo() {
        if (pages.isEmpty()) return
        refreshHeader()
        showPageInfoSheet(currentScreenInfo())
    }

    private fun showPageInfoSheet(info: ScreenInfo) {
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.sheet_page_info, null)
        dialog.setContentView(view)

        val title = view.findViewById<TextView>(R.id.text_info_title)
        val sub = view.findViewById<TextView>(R.id.text_info_page_title)
        val meta = view.findViewById<TextView>(R.id.text_info_meta)
        val label = view.findViewById<TextView>(R.id.label_info_address)
        val addressCard = view.findViewById<View>(R.id.card_info_address)
        val address = view.findViewById<TextView>(R.id.text_info_address)
        val note = view.findViewById<TextView>(R.id.text_info_note)
        val copy = view.findViewById<MaterialButton>(R.id.btn_copy_address)
        val open = view.findViewById<MaterialButton>(R.id.btn_open_address)
        val copied = view.findViewById<TextView>(R.id.text_info_copied)

        // 전체 제목 — 잘리지 않도록 줄 수 제한 없이, 길게 눌러 선택할 수 있게(레이아웃에서 설정).
        title.text = info.title
        if (info.cardTitle != null) {
            sub.text = getString(R.string.page_info_card, info.cardTitle)
            sub.visibility = View.VISIBLE
        } else {
            sub.visibility = View.GONE
        }

        val source = if (info.repoFromUrl) {
            getString(R.string.page_info_repo_detected)
        } else {
            getString(R.string.page_info_repo_tab)
        }
        meta.text = getString(
            R.string.page_info_where,
            getString(R.string.page_info_tab, info.tabTitle),
            info.repo,
            source
        )

        val url = info.address
        if (url.isNullOrBlank()) {
            label.visibility = View.GONE
            addressCard.visibility = View.GONE
            open.visibility = View.GONE
            copy.isEnabled = false
            copy.alpha = 0.5f
        } else {
            // 전체 주소 — 쿼리·프래그먼트까지 생략 없이, 선택할 수 있게 그대로 넣는다.
            address.text = url
            label.visibility = View.VISIBLE
            addressCard.visibility = View.VISIBLE
            open.visibility = View.VISIBLE
            copy.isEnabled = true
            copy.alpha = 1f
        }
        val noteText = info.addressNote
        note.text = noteText.orEmpty()
        note.visibility = if (noteText.isNullOrBlank()) View.GONE else View.VISIBLE
        copied.visibility = View.GONE

        copy.setOnClickListener {
            val target = info.address ?: return@setOnClickListener
            if (copyAddressToClipboard(target)) {
                copied.visibility = View.VISIBLE
                // Android 13부터는 시스템이 클립보드 복사 알림을 직접 띄우므로 토스트는 그 전 버전에서만.
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    Toast.makeText(this, R.string.page_info_copied_toast, Toast.LENGTH_SHORT).show()
                }
            } else {
                copied.visibility = View.GONE
                Snackbar.make(container, R.string.page_info_copy_failed, Snackbar.LENGTH_LONG).show()
            }
        }
        open.setOnClickListener {
            info.address?.let { openExternal(Uri.parse(it)) }
        }
        dialog.show()
    }

    /** 전체 주소를 클립보드에 넣는다. */
    internal fun copyAddressToClipboard(url: String): Boolean {
        val manager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
        return try {
            manager.setPrimaryClip(
                ClipData.newPlainText(getString(R.string.page_info_clip_label), url)
            )
            true
        } catch (e: Exception) {
            false
        }
    }

    // ---------------------------------------------------------------- 피드백 시트

    /** 지금 URL에서 알아낸 저장소 — 못 찾으면 이 탭의 기본 저장소. */
    internal fun currentRepo(): String {
        val page = pages.getOrNull(current) ?: return ""
        val url = webUrl(page.web)?.takeIf { it.isNotBlank() && it != ABOUT_BLANK }
            ?: hubCard?.url
            ?: page.tab.url
        return RepoResolver.detect(url) ?: page.tab.repo
    }

    /** 테스트에서 지금 탭의 WebView·연 카드를 들여다보기 위한 통로. */
    internal fun currentWebView(): WebView? = pages.getOrNull(current)?.web

    internal fun showedHubCard(): HubCard? = hubCard

    internal fun showFeedbackSheet() {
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

        val pageUrl = webUrl(page.web) ?: tab.url.ifBlank { page.tab.subtitle }
        val pageTitle = page.web.title?.takeIf { it.isNotBlank() && it != pageUrl } ?: ""
        // 허브에서 연 화면이면 탭 이름("허브")보다 지금 카드 이름이 문맥을 잘 알려 준다.
        val where = hubCard?.title ?: tab.title
        // v1.5 — 탭이 아니라 URL로 저장소를 정한다. 허브에서 다른 저장소 화면을 봐도 그 저장소로 간다.
        val detected = RepoResolver.detect(pageUrl)
        val repo = detected ?: tab.repo
        val source = if (detected != null) {
            getString(R.string.sheet_repo_auto)
        } else {
            getString(R.string.sheet_repo_tab)
        }
        contextView.text = buildString {
            append("$where · $repo ($source)")
            if (pageTitle.isNotEmpty()) append("\n$pageTitle")
            append("\n$pageUrl")
        }

        btnBoard.setOnClickListener {
            dialog.dismiss()
            page.hub?.let { hub ->
                // 허브 카드 목록에서 게시판을 열면 카드 화면이 아니라 게시판이 이 탭의 화면이 된다.
                hub.visibility = View.GONE
                page.web.visibility = View.VISIBLE
                hubCard = null
                toolbar.title = "공개 게시판"
                toolbar.subtitle = "Daegu-Agent-Crew / public-board"
                pendingHistoryClear = page.web
            }
            page.web.loadUrl(GitHubIssues.PUBLIC_BOARD_URL)
            Snackbar.make(container, "공개 게시판을 열었습니다. 익명으로도 남길 수 있습니다.", Snackbar.LENGTH_SHORT).show()
        }

        btnIssue.setOnClickListener {
            val text = input.text?.toString()?.trim().orEmpty()
            if (text.isEmpty()) {
                input.error = getString(R.string.error_need_text)
                return@setOnClickListener
            }
            submitFeedback(dialog, tab, repo, text, pageTitle, pageUrl)
        }

        dialog.show()
    }

    private fun submitFeedback(
        dialog: BottomSheetDialog,
        tab: ReaderTab,
        repo: String,
        text: String,
        pageTitle: String,
        pageUrl: String
    ) {
        val title = buildIssueTitle(text)
        val body = buildIssueBody(tab, repo, text, pageTitle, pageUrl)
        val token = prefs.getString(KEY_TOKEN, null)?.trim().orEmpty()

        if (token.isEmpty()) {
            dialog.dismiss()
            openExternal(Uri.parse(GitHubIssues.newIssueUrl(repo, title, body)))
            Snackbar.make(container, "토큰이 없어 GitHub 이슈 작성 화면을 브라우저로 열었습니다.", Snackbar.LENGTH_LONG)
                .setAction("토큰 등록") { showSettingsDialog() }
                .show()
            return
        }

        dialog.dismiss()
        val pending = Snackbar.make(container, "이슈를 등록하는 중…", Snackbar.LENGTH_INDEFINITE)
        pending.show()

        io.execute {
            val result = GitHubIssues.createIssue(token, repo, title, body)
            runOnUiThread {
                pending.dismiss()
                if (result.number != null) {
                    val message = "#${result.number} 이슈가 등록되었습니다 · $repo"
                    val snackbar = Snackbar.make(container, message, Snackbar.LENGTH_LONG)
                    if (result.htmlUrl != null) {
                        snackbar.setAction("열기") { openExternal(Uri.parse(result.htmlUrl)) }
                    }
                    snackbar.show()
                } else {
                    val reason = result.error ?: "알 수 없는 오류"
                    Snackbar.make(container, "이슈 등록 실패: $reason", Snackbar.LENGTH_INDEFINITE)
                        .setAction("브라우저로 등록") {
                            openExternal(Uri.parse(GitHubIssues.newIssueUrl(repo, title, body)))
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
        repo: String,
        text: String,
        pageTitle: String,
        pageUrl: String
    ): String = buildString {
        appendLine(text)
        appendLine()
        appendLine("---")
        appendLine("- 탭: ${tab.title}")
        appendLine("- 이슈 저장소: `$repo` (현재 URL에서 자동 감지)")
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

    /** 앱을 닫는 뒤로가기 — 콜백을 끄고 시스템 기본 동작으로 넘긴다. */
    private fun finishFromBack() {
        backCallback.isEnabled = false
        onBackPressedDispatcher.onBackPressed()
    }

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
        private const val FALLBACK_VERSION = "1.6"
        private const val ABOUT_BLANK = "about:blank"

        /** 뒤로가기가 실제로 화면을 바꿨는지 확인하기까지 기다리는 시간. */
        private const val BACK_WATCHDOG_MS = 1400L

        /** 홈 이동 뒤 히스토리를 정리하기까지 기다리는 시간(같은 문서 이동은 로드 콜백이 없다). */
        private const val HISTORY_CLEAR_MS = 700L

        /** 터치 직후 url을 지켜보는 간격·횟수(250ms × 8 ≈ 2초). */
        private const val TOUCH_URL_WATCH_MS = 250L
        private const val TOUCH_URL_WATCH_STEPS = 8
    }
}
