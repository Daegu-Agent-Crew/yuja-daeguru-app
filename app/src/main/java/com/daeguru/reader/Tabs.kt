package com.daeguru.reader

/**
 * 허브 카드 하나. 앱을 다시 빌드하지 않고도 크루의 새 사이트를 카드로 추가할 수 있게 데이터로 정의한다.
 *
 * - [emoji] 카드 앞에 크게 보이는 표식(그림 대신).
 * - [subtitle] 카드에서 한 줄로 읽히는 설명.
 * - [repo] 카드 화면에서 피드백 이슈를 남길 저장소(URL 자동 감지가 실패했을 때의 기본값).
 * - [featured] 강조 카드 — 사용자가 특히 강조한 참고자료 카드에 브랜드 테두리를 준다.
 */
data class HubCard(
    val id: String,
    val emoji: String,
    val title: String,
    val subtitle: String,
    val url: String,
    val repo: String,
    val badge: String? = null,
    val featured: Boolean = false
)

/**
 * 대구루 리더가 읽는 탭. 각 탭은 Daegu-Agent-Crew의 GitHub Pages 화면 하나와 대응한다.
 *
 * v1.5 — 하단 탭 6칸의 한계를 없애기 위해 6번째 탭을 **허브(더보기)** 런처로 바꿨다.
 *  - 기존 주요 탭 5개(SF 데일리·삼체 데일리·AI 뉴스·논문 데크·요구사항 관리)는 그대로 하단에 남는다.
 *  - 허브 탭은 WebView 대신 카드 목록([hubCards])을 보여 주고, 카드를 누르면 그 화면이 열린다.
 *  - 카드는 크루 사이트·게임을 데이터로 담아 두므로, 새 사이트는 [HUB_CARDS]에 한 줄 추가하면 된다.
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
    /** 탭 첫 화면 URL. 허브 탭은 카드 목록이 첫 화면이므로 빈 문자열이다. */
    val url: String,
    /** 피드백 이슈를 남길 저장소(기본값). */
    val repo: String,
    val iconRes: Int,
    /**
     * 이 경로 아래의 상세 화면에서는 앱의 ← 가 브라우저 히스토리 대신 탭 첫 화면으로 나간다.
     * (논문 덱: 덱 안의 슬라이드 이동은 덱 자체의 ←/→ 버튼이 하므로, 앱의 ← 는 목록으로 나간다.)
     */
    val detailPathPrefix: String? = null,
    /** 비어 있지 않으면 이 탭은 카드형 허브 런처다. */
    val hubCards: List<HubCard> = emptyList()
) {
    val isHub: Boolean get() = hubCards.isNotEmpty()
}

/**
 * 허브(더보기) 탭의 카드 목록.
 *
 * 사용자가 v1.5에서 특히 강조한 **게임 참고자료·학습만화**(콤므의 게임연구소 21편 아카이브)를 맨 위
 * 강조 카드로 두고, 나머지 크루 사이트를 이어 붙였다.
 */
val HUB_CARDS: List<HubCard> = listOf(
    HubCard(
        id = "references",
        emoji = "🌟",
        title = "게임 참고자료 · 학습만화",
        subtitle = "콤므의 게임연구소 21편 · 조작감·레벨·시스템 설계 학습만화",
        url = "https://daegu-agent-crew.github.io/game-studio-infra/references/",
        repo = "game-studio-infra",
        badge = "게임 디자인 학습",
        featured = true
    ),
    HubCard(
        id = "game_portal",
        emoji = "🎮",
        title = "게임 스튜디오 포털",
        subtitle = "아케이드 · 플레이 가능한 게임 6종 · 빌드/QA 콘솔",
        url = "https://daegu-agent-crew.github.io/game-studio-infra/",
        repo = "game-studio-infra",
        badge = "게임"
    ),
    HubCard(
        id = "meta_muse",
        emoji = "🎬",
        title = "Meta Muse · 유튜브 대시보드",
        subtitle = "영상 지표·기획 대시보드",
        url = "https://daegu-agent-crew.github.io/agent_builder_public/youtube-dashboard/",
        repo = "agent_builder_public"
    ),
    HubCard(
        id = "daeguru",
        emoji = "📚",
        title = "대구루 만화 시리즈",
        subtitle = "크루 일상·에이전트 만화 아카이브",
        url = "https://daegu-agent-crew.github.io/agent_builder_public/daeguru/",
        repo = "agent_builder_public"
    ),
    HubCard(
        id = "paper_comics",
        emoji = "📖",
        title = "논문 만화 아카이브",
        subtitle = "논문을 6컷 만화로 읽는 아카이브",
        url = "https://daegu-agent-crew.github.io/agent_builder_public/paper-comics/",
        repo = "agent_builder_public"
    ),
    HubCard(
        id = "polymarket",
        emoji = "🎲",
        title = "폴리마켓 랩 대시보드",
        subtitle = "예측 시장 실험 · 마켓 모니터",
        url = "https://daegu-agent-crew.github.io/polymarket-lab/",
        repo = "polymarket-lab"
    ),
    HubCard(
        id = "previz",
        emoji = "🕹️",
        title = "CLE2 3D 프리비즈",
        subtitle = "크리에이티브 루프 엔지니어링 3D 프리비즈",
        url = "https://daegu-agent-crew.github.io/creative-loop-engineering2/previz/",
        repo = "creative-loop-engineering2"
    )
)

/**
 * 허브에서 한 번에 켜는 게임들 — 게임 스튜디오 포털(`game-studio-infra`)의 실제 플레이 화면.
 *
 * 이 URL로 들어가면 앱이 자동으로 몰입(풀스크린) 모드로 바뀐다([GameMode]).
 */
val HUB_GAMES: List<HubCard> = listOf(
    HubCard(
        id = "skyblade-3d",
        emoji = "⚔️",
        title = "스카이블레이드 3D",
        subtitle = "한 손가락 이동 · 차지 회전 베기 · 보스전",
        url = "https://daegu-agent-crew.github.io/game-studio-infra/skyblade-3d/",
        repo = "game-studio-infra",
        badge = "3D 액션"
    ),
    HubCard(
        id = "lanebound-3d",
        emoji = "🛡️",
        title = "라인바운드 3D",
        subtitle = "HD-2D 타워 디펜스 · Three.js",
        url = "https://daegu-agent-crew.github.io/game-studio-infra/lanebound-3d/",
        repo = "game-studio-infra",
        badge = "3D"
    ),
    HubCard(
        id = "lanebound-2d",
        emoji = "🃏",
        title = "라인바운드 2D",
        subtitle = "2레인 로그라이트 카드 덱 아레나",
        url = "https://daegu-agent-crew.github.io/game-studio-infra/lanebound-2d/",
        repo = "game-studio-infra",
        badge = "2D 완성판"
    ),
    HubCard(
        id = "circuit-knockout",
        emoji = "⚡",
        title = "서킷 넉아웃",
        subtitle = "4구석 링아웃 · 턴제 카드 배틀",
        url = "https://daegu-agent-crew.github.io/game-studio-infra/circuit-knockout/",
        repo = "game-studio-infra",
        badge = "플레이어블"
    ),
    HubCard(
        id = "garden-squad",
        emoji = "🌱",
        title = "가든 스쿼드 디펜스",
        subtitle = "부대 투척 · 수비 요정 배치 5웨이브",
        url = "https://daegu-agent-crew.github.io/game-studio-infra/garden-squad/",
        repo = "game-studio-infra",
        badge = "HD-2D"
    ),
    HubCard(
        id = "template-game",
        emoji = "🧪",
        title = "템플릿 게임",
        subtitle = "game-studio-infra L0 스타터",
        url = "https://daegu-agent-crew.github.io/game-studio-infra/template-game/",
        repo = "game-studio-infra",
        badge = "L0"
    )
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
        id = "hub",
        shortTitle = "허브",
        title = "허브",
        subtitle = "사이트 7곳 · 게임 6종",
        // 카드 목록이 첫 화면이라 URL이 없다. 카드를 누르면 그 화면이 이 탭의 WebView에 열린다.
        url = "",
        repo = "yuja-daeguru-app",
        iconRes = R.drawable.ic_tab_hub,
        hubCards = HUB_CARDS
    )
)
