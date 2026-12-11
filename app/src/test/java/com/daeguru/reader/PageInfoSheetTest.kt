package com.daeguru.reader

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.TextView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

/**
 * v1.6 — 상단 제목·주소를 누르면 화면 정보 시트가 열리고, 전체 주소를 복사할 수 있다.
 *
 * 함께 지키는 것:
 *  - 앱바 아래 주소 줄이 페이지 이동·해시 라우팅·SPA 이동마다 실제 주소로 바뀐다.
 *  - 시트는 열 때마다 WebView의 지금 url·title을 새로 읽는다(캐시 금지).
 *  - v1.5 기능(허브 런처·게임 몰입 모드)은 그대로다.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PageInfoSheetTest {

    private val requestsUrl =
        "https://daegu-agent-crew.github.io/creative-loop-engineering2/#/requests"

    private fun launch(): MainActivity =
        Robolectric.buildActivity(MainActivity::class.java).setup().get()

    private fun MainActivity.toolbar(): MaterialToolbar = findViewById(R.id.toolbar)

    /** 앱바 아래 주소 줄에 지금 적힌 전체 주소. */
    private fun MainActivity.topAddress(): String =
        findViewById<TextView>(R.id.text_top_address).text.toString()

    private fun MainActivity.selectTab(index: Int) {
        findViewById<BottomTabBar>(R.id.bottom_tabs).getChildAt(index).performClick()
    }

    private fun clipboardOf(activity: MainActivity): ClipboardManager =
        activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

    private fun latestSheet(): View {
        val dialog = ShadowDialog.getLatestDialog()
        assertNotNull("시트가 열려 있어야 한다", dialog)
        return dialog.findViewById(android.R.id.content)
    }

    @Test
    fun tappingAppBarOpensPageInfo() {
        val activity = launch()
        activity.toolbar().performClick()

        val sheet = latestSheet()
        assertEquals("화면 정보", sheet.findViewById<TextView>(R.id.text_info_kicker).text.toString())
        assertNotNull(sheet.findViewById<TextView>(R.id.text_info_address))
    }

    @Test
    fun tappingAddressRowOpensPageInfo() {
        val activity = launch()
        activity.selectTab(4)
        activity.findViewById<View>(R.id.top_address_bar).performClick()

        assertEquals(
            requestsUrl,
            latestSheet().findViewById<TextView>(R.id.text_info_address).text.toString()
        )
    }

    @Test
    fun infoMenuOpensPageInfo() {
        val activity = launch()
        assertTrue(
            "메뉴에 화면 정보 항목이 있다",
            activity.toolbar().menu.performIdentifierAction(R.id.action_page_info, 0)
        )
        latestSheet()
    }

    @Test
    fun sheetShowsWholeTitleAndFullAddress() {
        val activity = launch()
        activity.selectTab(4) // 요구사항 관리 — 해시 라우팅 화면
        activity.showPageInfo()

        val sheet = latestSheet()
        val title = sheet.findViewById<TextView>(R.id.text_info_title)
        val address = sheet.findViewById<TextView>(R.id.text_info_address)

        assertEquals("요구사항 관리", title.text.toString())
        assertTrue("제목은 줄 수 제한 없이 전체를 보여 준다", title.maxLines == Int.MAX_VALUE)
        assertTrue("제목은 길게 눌러 선택할 수 있다", title.isTextSelectable)

        assertEquals("프래그먼트까지 그대로", requestsUrl, address.text.toString())
        assertTrue("주소도 선택할 수 있다", address.isTextSelectable)
        assertTrue("주소도 줄 수 제한 없이 전체를 보여 준다", address.maxLines == Int.MAX_VALUE)
    }

    @Test
    fun copyPutsFullAddressOnClipboard() {
        val activity = launch()
        activity.selectTab(4)
        activity.showPageInfo()

        val sheet = latestSheet()
        val copy = sheet.findViewById<MaterialButton>(R.id.btn_copy_address)
        assertEquals("주소 복사", copy.text.toString())
        assertTrue(copy.isEnabled)
        copy.performClick()

        assertEquals(
            "쿼리·프래그먼트까지 같은 전체 주소가 복사된다",
            requestsUrl,
            clipboardOf(activity).primaryClip?.getItemAt(0)?.text?.toString()
        )
        assertEquals(
            View.VISIBLE,
            sheet.findViewById<TextView>(R.id.text_info_copied).visibility
        )
    }

    @Test
    fun addressRowCopyIconCopiesWithoutOpeningSheet() {
        val activity = launch()
        activity.selectTab(4)
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.btn_top_copy).visibility)

        activity.findViewById<View>(R.id.btn_top_copy).performClick()

        assertEquals(
            requestsUrl,
            clipboardOf(activity).primaryClip?.getItemAt(0)?.text?.toString()
        )
    }

    @Test
    fun openInBrowserUsesTheSameFullAddress() {
        val activity = launch()
        activity.selectTab(4)
        activity.showPageInfo()

        latestSheet().findViewById<MaterialButton>(R.id.btn_open_address).performClick()
        val intent = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, intent?.action)
        assertEquals(requestsUrl, intent?.data?.toString())
    }

    @Test
    fun hubHomeExplainsThereIsNoAddressToCopy() {
        val activity = launch()
        activity.selectTab(TABS.lastIndex) // 허브 카드 목록
        activity.showPageInfo()

        val sheet = latestSheet()
        assertEquals(
            View.GONE,
            sheet.findViewById<View>(R.id.card_info_address).visibility
        )
        assertTrue(
            sheet.findViewById<MaterialButton>(R.id.btn_copy_address).isEnabled.not()
        )
        val note = sheet.findViewById<TextView>(R.id.text_info_note)
        assertEquals(View.VISIBLE, note.visibility)
        assertTrue(note.text.toString().contains("허브 카드 목록"))
        assertEquals("허브", sheet.findViewById<TextView>(R.id.text_info_title).text.toString())

        // 주소 줄에도 그 사실이 나오고 복사 아이콘은 숨는다.
        assertEquals("앱 안의 화면 · 복사할 주소가 없습니다", activity.topAddress())
        assertEquals(View.GONE, activity.findViewById<View>(R.id.btn_top_copy).visibility)
    }

    @Test
    fun hubCardSheetShowsCardAddressAndDetectedRepo() {
        val activity = launch()
        activity.selectTab(TABS.lastIndex)
        activity.findViewById<HubLauncherView>(R.id.hub_launcher).cardView("polymarket")!!.performClick()
        activity.showPageInfo()

        val sheet = latestSheet()
        assertEquals(
            "https://daegu-agent-crew.github.io/polymarket-lab/",
            sheet.findViewById<TextView>(R.id.text_info_address).text.toString()
        )
        val meta = sheet.findViewById<TextView>(R.id.text_info_meta).text.toString()
        assertTrue(meta.contains("polymarket-lab"))
        assertTrue(meta.contains("URL에서 감지"))
        assertEquals(
            "폴리마켓 랩 대시보드",
            sheet.findViewById<TextView>(R.id.text_info_title).text.toString()
        )
    }

    @Test
    fun addressRowFollowsPageNavigationsIncludingHashRouting() {
        val activity = launch()
        activity.selectTab(4)
        assertEquals(
            "탭을 열면 그 탭의 실제 주소가 상단 주소 줄에 온다",
            requestsUrl,
            activity.topAddress()
        )

        // 페이지 안에서 해시·SPA로 이동하면 문서를 새로 열지 않아도 주소가 따라 바뀐다.
        val web = activity.currentWebView()!!
        val deepUrl = "https://daegu-agent-crew.github.io/creative-loop-engineering2/#/requests/req-42?tab=log"
        web.loadUrl(deepUrl)
        shadowOf(web).webViewClient.doUpdateVisitedHistory(web, deepUrl, false)

        assertEquals(
            "해시 라우팅 이동도 그대로 반영된다",
            deepUrl,
            activity.topAddress()
        )
        // 시트도 캐시가 아니라 지금 주소를 읽는다.
        activity.showPageInfo()
        assertEquals(
            deepUrl,
            latestSheet().findViewById<TextView>(R.id.text_info_address).text.toString()
        )
    }

    @Test
    fun addressRowFollowsInPageTapEvenWithoutHistoryCallback() {
        val activity = launch()
        activity.selectTab(2) // AI 뉴스
        val web = activity.currentWebView()!!
        val inner = "https://daegu-agent-crew.github.io/ai-agent-news/#/post/2026-12-11"

        // 최악의 경우 — SPA가 해시만 바꾸고 onPageStarted·doUpdateVisitedHistory 를 보내지 않는다.
        val down = android.view.MotionEvent.obtain(0, 0, android.view.MotionEvent.ACTION_DOWN, 10f, 10f, 0)
        val up = android.view.MotionEvent.obtain(0, 0, android.view.MotionEvent.ACTION_UP, 10f, 10f, 0)
        web.dispatchTouchEvent(down)
        web.dispatchTouchEvent(up)
        web.loadUrl(inner)

        shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(400))
        assertEquals("손을 뗀 뒤 주소가 바뀌면 상단 주소 줄도 따라온다", inner, activity.topAddress())
        down.recycle()
        up.recycle()
    }

    @Test
    fun headerTitleFollowsDocumentTitle() {
        val activity = launch()
        val web = activity.currentWebView()!!
        shadowOf(web).webChromeClient.onReceivedTitle(web, "자동매매 논문 데일리 · 2026-12-11")

        assertEquals("자동매매 논문 데일리 · 2026-12-11", activity.toolbar().title.toString())
        activity.showPageInfo()
        assertEquals(
            "자동매매 논문 데일리 · 2026-12-11",
            latestSheet().findViewById<TextView>(R.id.text_info_title).text.toString()
        )
    }

    @Test
    fun pageLoadCallbacksRefreshHeaderAndKeepLiveUrl() {
        val activity = launch()
        activity.selectTab(2) // AI 뉴스
        val web = activity.currentWebView()!!
        val inner = "https://daegu-agent-crew.github.io/ai-agent-news/#/post/2026-12-11"
        web.loadUrl(inner)
        // 실제 WebView가 하는 순서 그대로 콜백을 불러 본다(시작 → 방문 기록 → 완료).
        val client = shadowOf(web).webViewClient
        client.onPageStarted(web, inner, null)
        client.doUpdateVisitedHistory(web, inner, false)
        client.onPageFinished(web, inner)

        assertEquals(inner, activity.topAddress())
    }

    @Test
    fun hubHomeHeaderKeepsTabTitle() {
        val activity = launch()
        activity.selectTab(TABS.lastIndex)
        assertEquals("허브", activity.toolbar().title.toString())

        // 카드를 열면 카드 제목·주소로 바뀌고, 뒤로 가면 허브로 돌아온다.
        activity.findViewById<HubLauncherView>(R.id.hub_launcher).cardView("references")!!.performClick()
        assertEquals("게임 참고자료 · 학습만화", activity.toolbar().title.toString())
        assertEquals(
            "https://daegu-agent-crew.github.io/game-studio-infra/references/",
            activity.topAddress()
        )
        activity.onBackPressedDispatcher.onBackPressed()
        assertEquals("허브", activity.toolbar().title.toString())
        assertEquals("앱 안의 화면 · 복사할 주소가 없습니다", activity.topAddress())
    }

    @Test
    fun v15FeaturesStillWork() {
        val activity = launch()
        activity.selectTab(TABS.lastIndex)
        val hub = activity.findViewById<HubLauncherView>(R.id.hub_launcher)
        assertEquals("허브 카드 7장", 7, hub.cardCount)

        hub.gameView("lanebound-3d")!!.performClick()
        assertEquals(View.GONE, activity.findViewById<View>(R.id.app_bar).visibility)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.bottom_tabs).visibility)
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.btn_exit_immersive).visibility)
    }
}
