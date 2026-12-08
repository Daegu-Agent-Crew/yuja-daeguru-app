package com.daeguru.reader

/**
 * 대구루 리더가 읽는 6개 탭. 각 탭은 Daegu-Agent-Crew의 GitHub Pages 화면 하나와 대응한다.
 *
 * v1.3 — "논문 데크"와 "요구사항 관리"를 서로 다른 목적지로 분리했다.
 *  - 논문 데크: `creative-loop-engineering2/research/auto-trading-paper-daily/` — 매일 올라오는
 *    자동매매 논문 발표(11장 덱 + 6컷 만화)의 아카이브 목록. 덱을 고르면 그 덱으로 들어간다.
 *  - 요구사항 관리: `creative-loop-engineering2/#/requests` — CLE2 요구사항 관리 SPA의 요구사항 목록.
 *  두 화면은 같은 저장소(같은 호스트)에 있지만 서로 다른 URL·다른 WebView 히스토리를 가진다.
 */
data class ReaderTab(
    val id: String,
    /** 하단 탭에 들어가는 짧은 이름(6개가 한 줄에 들어가야 한다). */
    val shortTitle: String,
    /** 상단 제목에 쓰는 전체 이름. */
    val title: String,
    /** 상단 부제(어느 저장소·어느 화면인지). */
    val subtitle: String,
    val url: String,
    /** 피드백 이슈를 남길 저장소. */
    val repo: String,
    val iconRes: Int,
    /**
     * 이 경로 아래의 상세 화면에서는 앱의 ← 가 브라우저 히스토리 대신 탭 첫 화면으로 나간다.
     * (논문 덱: 덱 안의 슬라이드 이동은 덱 자체의 ←/→ 버튼이 하므로, 앱의 ← 는 목록으로 나간다.)
     */
    val detailPathPrefix: String? = null
)

val TABS: List<ReaderTab> = listOf(
    ReaderTab(
        id = "sf",
        shortTitle = "SF",
        title = "SF 데일리",
        subtitle = "Daegu-Agent-Crew / sf-daily",
        url = "https://daegu-agent-crew.github.io/sf-daily/",
        repo = "sf-daily",
        iconRes = R.drawable.ic_tab_sf
    ),
    ReaderTab(
        id = "three_body",
        shortTitle = "삼체",
        title = "삼체 데일리",
        subtitle = "Daegu-Agent-Crew / agent_builder_public",
        url = "https://daegu-agent-crew.github.io/agent_builder_public/three-body-daily/",
        repo = "agent_builder_public",
        iconRes = R.drawable.ic_tab_three_body
    ),
    ReaderTab(
        id = "news",
        shortTitle = "AI뉴스",
        title = "AI 뉴스",
        subtitle = "Daegu-Agent-Crew / ai-agent-news",
        url = "https://daegu-agent-crew.github.io/ai-agent-news/",
        repo = "ai-agent-news",
        iconRes = R.drawable.ic_tab_news
    ),
    ReaderTab(
        id = "paper",
        shortTitle = "논문",
        title = "논문 데크",
        subtitle = "creative-loop-engineering2 · 덱 아카이브",
        // 매일 07:30 KST 갱신되는 논문 발표 덱 목록(11장 발표 + 6컷 만화).
        // 목록에서 덱을 고르면 그 덱으로 들어가고, ← 로 목록에 돌아온다.
        url = "https://daegu-agent-crew.github.io/creative-loop-engineering2/research/auto-trading-paper-daily/",
        repo = "creative-loop-engineering2",
        iconRes = R.drawable.ic_tab_paper,
        detailPathPrefix = "/creative-loop-engineering2/research/auto-trading-paper-daily/"
    ),
    ReaderTab(
        id = "requests",
        shortTitle = "요구사항",
        title = "요구사항 관리",
        subtitle = "creative-loop-engineering2 · 요구사항",
        // CLE2 요구사항 관리 SPA의 요구사항 목록(해시 라우팅). 탭 첫 화면이 곧 #/requests 다.
        url = "https://daegu-agent-crew.github.io/creative-loop-engineering2/#/requests",
        repo = "creative-loop-engineering2",
        iconRes = R.drawable.ic_tab_requests
    ),
    ReaderTab(
        id = "game",
        shortTitle = "게임",
        title = "게임",
        subtitle = "Daegu-Agent-Crew / game-studio-infra",
        // 게임 스튜디오 인프라의 아케이드 허브(라인바운드 3D·2D·서킷 넉아웃 …)로 들어간다.
        url = "https://daegu-agent-crew.github.io/game-studio-infra/",
        repo = "game-studio-infra",
        iconRes = R.drawable.ic_tab_game
    )
)
