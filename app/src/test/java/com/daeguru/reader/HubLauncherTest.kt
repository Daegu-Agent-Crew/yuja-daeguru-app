package com.daeguru.reader

import android.view.View
import com.google.android.material.appbar.MaterialToolbar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** v1.5 1번 기능 — 6번째 탭이 카드형 허브 런처가 되고, 카드가 앱 안에서 열린다. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class HubLauncherTest {

    private fun launch(): MainActivity =
        Robolectric.buildActivity(MainActivity::class.java).setup().get()

    private fun openHub(activity: MainActivity): HubLauncherView {
        val bar = activity.findViewById<BottomTabBar>(R.id.bottom_tabs)
        bar.getChildAt(TABS.lastIndex).performClick()
        return activity.findViewById(R.id.hub_launcher)
    }

    @Test
    fun hubReplacesSixthTabAndKeepsExistingTabs() {
        val activity = launch()
        val bar = activity.findViewById<BottomTabBar>(R.id.bottom_tabs)
        assertEquals("탭은 6개", 6, TABS.size)
        assertEquals(6, bar.childCount)
        assertEquals("hub", TABS.last().id)
        assertEquals("허브", TABS.last().shortTitle)
        assertEquals(
            listOf("SF", "삼체", "AI뉴스", "논문", "요구사항", "허브"),
            TABS.map { it.shortTitle }
        )
        // 기존 5개 탭의 주소·저장소는 그대로다.
        assertEquals("https://daegu-agent-crew.github.io/sf-daily/", TABS[0].url)
        assertEquals("sf-daily", TABS[0].repo)
        assertEquals(
            "https://daegu-agent-crew.github.io/creative-loop-engineering2/#/requests",
            TABS[4].url
        )
        assertTrue(TABS.last().isHub)
    }

    @Test
    fun hubListsAllRequestedCardsWithReferencesFirst() {
        val activity = launch()
        val hub = openHub(activity)
        assertNotNull(hub)
        assertEquals("요청 카드 7장", 7, hub.cardCount)
        val ids = listOf(
            "references", "game_portal", "meta_muse", "daeguru", "paper_comics", "polymarket", "previz"
        )
        ids.forEach { id -> assertNotNull("카드 $id", hub.cardView(id)) }

        // 사용자가 특히 강조한 참고자료·학습만화가 맨 위 강조 카드다.
        assertEquals("references", HUB_CARDS.first().id)
        assertTrue(HUB_CARDS.first().featured)
        assertEquals(
            "https://daegu-agent-crew.github.io/game-studio-infra/references/",
            HUB_CARDS.first().url
        )
        // 나머지 카드 URL도 요청 그대로.
        assertEquals(
            "https://daegu-agent-crew.github.io/agent_builder_public/youtube-dashboard/",
            HUB_CARDS.first { it.id == "meta_muse" }.url
        )
        assertEquals(
            "https://daegu-agent-crew.github.io/agent_builder_public/daeguru/",
            HUB_CARDS.first { it.id == "daeguru" }.url
        )
        assertEquals(
            "https://daegu-agent-crew.github.io/agent_builder_public/paper-comics/",
            HUB_CARDS.first { it.id == "paper_comics" }.url
        )
        assertEquals(
            "https://daegu-agent-crew.github.io/polymarket-lab/",
            HUB_CARDS.first { it.id == "polymarket" }.url
        )
        assertEquals(
            "https://daegu-agent-crew.github.io/creative-loop-engineering2/previz/",
            HUB_CARDS.first { it.id == "previz" }.url
        )
        assertEquals("게임 바로 실행 6종", 6, HUB_GAMES.size)
    }

    @Test
    fun cardOpensInHubWebViewAndBackReturnsToCards() {
        val activity = launch()
        val hub = openHub(activity)
        val card = HUB_CARDS.first { it.id == "polymarket" }
        hub.cardView(card.id)!!.performClick()

        val toolbar = activity.findViewById<MaterialToolbar>(R.id.toolbar)
        assertEquals(card.title, toolbar.title)
        assertEquals(card.id, activity.showedHubCard()?.id)

        val web = activity.currentWebView()!!
        assertEquals(card.url, shadowOf(web).lastLoadedUrl)
        assertEquals(View.VISIBLE, web.visibility)
        assertEquals(View.GONE, hub.visibility)

        // v1.5 3번 기능 — 탭이 아니라 지금 URL의 저장소로 피드백이 간다.
        assertEquals("polymarket-lab", activity.currentRepo())

        // 뒤로가기 → 카드 목록(허브 첫 화면)
        activity.onBackPressedDispatcher.onBackPressed()
        assertEquals(View.VISIBLE, hub.visibility)
        assertEquals(View.GONE, web.visibility)
        assertEquals("허브", toolbar.title)
    }

    @Test
    fun eachCardResolvesItsOwnRepo() {
        val activity = launch()
        val hub = openHub(activity)
        val expected = mapOf(
            "references" to "game-studio-infra",
            "meta_muse" to "agent_builder_public",
            "polymarket" to "polymarket-lab",
            "previz" to "creative-loop-engineering2"
        )
        expected.forEach { (id, repo) ->
            if (hub.visibility != View.VISIBLE) activity.onBackPressedDispatcher.onBackPressed()
            hub.cardView(id)!!.performClick()
            assertEquals("카드 $id", repo, activity.currentRepo())
        }
    }

    @Test
    fun gameCardStartsImmersiveMode() {
        val activity = launch()
        val hub = openHub(activity)
        val game = HUB_GAMES.first { it.id == "lanebound-3d" }
        hub.gameView(game.id)!!.performClick()

        assertEquals(View.GONE, activity.findViewById<View>(R.id.app_bar).visibility)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.bottom_tabs).visibility)
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.btn_exit_immersive).visibility)
        assertEquals(game.url, shadowOf(activity.currentWebView()!!).lastLoadedUrl)
    }

    @Test
    fun tabChipJumpsToReaderTab() {
        val activity = launch()
        val hub = openHub(activity)
        hub.tabChip("paper")!!.performClick()

        assertEquals("논문 데크", activity.findViewById<MaterialToolbar>(R.id.toolbar).title)
        assertEquals(3, activity.findViewById<BottomTabBar>(R.id.bottom_tabs).selectedIndex)
    }
}
