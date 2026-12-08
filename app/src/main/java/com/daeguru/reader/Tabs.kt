package com.daeguru.reader

/**
 * 대구루 리더가 읽는 5개 탭. 각 탭은 Daegu-Agent-Crew의 GitHub Pages 사이트 하나와 대응한다.
 */
data class ReaderTab(
    val id: String,
    val title: String,
    val url: String,
    val repo: String,
    val menuId: Int
)

val TABS: List<ReaderTab> = listOf(
    ReaderTab(
        id = "sf",
        title = "SF 데일리",
        url = "https://daegu-agent-crew.github.io/sf-daily/",
        repo = "sf-daily",
        menuId = R.id.nav_sf
    ),
    ReaderTab(
        id = "three_body",
        title = "삼체 데일리",
        url = "https://daegu-agent-crew.github.io/agent_builder_public/three-body-daily/",
        repo = "agent_builder_public",
        menuId = R.id.nav_three_body
    ),
    ReaderTab(
        id = "news",
        title = "AI 뉴스",
        url = "https://daegu-agent-crew.github.io/ai-agent-news/",
        repo = "ai-agent-news",
        menuId = R.id.nav_news
    ),
    ReaderTab(
        id = "paper",
        title = "논문 데크",
        url = "https://daegu-agent-crew.github.io/creative-loop-engineering2/",
        repo = "creative-loop-engineering2",
        menuId = R.id.nav_paper
    ),
    ReaderTab(
        id = "game",
        title = "게임",
        // 게임 스튜디오 인프라의 아케이드 허브(라인바운드 3D·2D·서킷 넉아웃 …)로 들어간다.
        url = "https://daegu-agent-crew.github.io/game-studio-infra/",
        repo = "game-studio-infra",
        menuId = R.id.nav_game
    )
)
