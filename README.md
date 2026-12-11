# 대구루 리더 (Daeguru Reader)

> 이 리포는 유자 × 대구루 협업 리포입니다. 2026-12-05 개설 당시의 리포 노트는 [docs/repo-note.md](docs/repo-note.md)에 보존되어 있습니다.


Crew Comic · AI News · Paper Deck · Requests · **Hub** 통합 리더 + 피드백 앱 — Daegu-Agent-Crew 공개 사이트를 한 앱에서 읽고 플레이합니다.

- 패키지: `com.daeguru.reader`
- 최소 지원: Android 8.0 (API 26) / 대상: API 34
- 기술: Kotlin + Material 3 + WebView (외부 네트워크 라이브러리 없음)
- 최신 버전: **1.6** (versionCode 7) — 상단 제목을 누르면 **전체 제목·전체 주소** 시트가 열리고, 앱바 아래 **주소 줄**이 페이지마다(해시·SPA 포함) 따라 바뀌며 **주소 복사**가 됩니다

## 탭 (6개)

| 탭 | 주소 | 저장소 |
| --- | --- | --- |
| SF 데일리 | https://daegu-agent-crew.github.io/sf-daily/ | `Daegu-Agent-Crew/sf-daily` |
| 삼체 데일리 | https://daegu-agent-crew.github.io/agent_builder_public/three-body-daily/ | `Daegu-Agent-Crew/agent_builder_public` |
| AI 뉴스 | https://daegu-agent-crew.github.io/ai-agent-news/ | `Daegu-Agent-Crew/ai-agent-news` |
| 논문 데크 | https://daegu-agent-crew.github.io/creative-loop-engineering2/research/auto-trading-paper-daily/ | `Daegu-Agent-Crew/creative-loop-engineering2` |
| 요구사항 | https://daegu-agent-crew.github.io/creative-loop-engineering2/#/requests | `Daegu-Agent-Crew/creative-loop-engineering2` |
| **허브** | (카드 목록) | 카드마다 URL에서 자동 감지 |

## 허브 카드 (v1.5)

6번째 탭은 WebView가 아니라 **카드형 런처**입니다. 카드를 누르면 그 화면이 앱 안에서 열리고, `←`/뒤로가기로 카드 목록에 돌아옵니다.

| 카드 | 주소 | 저장소 |
| --- | --- | --- |
| 🌟 게임 참고자료 · 학습만화 (강조) | https://daegu-agent-crew.github.io/game-studio-infra/references/ | `game-studio-infra` |
| 🎮 게임 스튜디오 포털 | https://daegu-agent-crew.github.io/game-studio-infra/ | `game-studio-infra` |
| 🎬 Meta Muse · 유튜브 대시보드 | https://daegu-agent-crew.github.io/agent_builder_public/youtube-dashboard/ | `agent_builder_public` |
| 📚 대구루 만화 시리즈 | https://daegu-agent-crew.github.io/agent_builder_public/daeguru/ | `agent_builder_public` |
| 📖 논문 만화 아카이브 | https://daegu-agent-crew.github.io/agent_builder_public/paper-comics/ | `agent_builder_public` |
| 🎲 폴리마켓 랩 대시보드 | https://daegu-agent-crew.github.io/polymarket-lab/ | `polymarket-lab` |
| 🕹️ CLE2 3D 프리비즈 | https://daegu-agent-crew.github.io/creative-loop-engineering2/previz/ | `creative-loop-engineering2` |

그 아래 **게임 바로 실행** 6종(스카이블레이드 3D, 라인바운드 3D·2D, 서킷 넉아웃, 가든 스쿼드, 템플릿 게임)과
기본 리더 탭 칩이 이어집니다. 새 사이트는 `Tabs.kt`의 `HUB_CARDS`에 한 줄만 추가하면 카드가 됩니다.

## 기능

- **탭 상태 유지** — 탭마다 WebView를 따로 두고 보이기만 바꿔, 탭을 오가도 읽던 위치와 히스토리가 그대로 남습니다.
- **읽기 편의** — 핀치 줌(확대 컨트롤 숨김), 아래로 당겨 새로고침, 다크 모드(앱 테마 DayNight + 웹뷰 force dark).
- **상단 바** — 현재 화면 제목, 그 아래 **지금 페이지의 주소 줄**, **탭 처음으로(⌂)**, 새로고침, ⋮ 메뉴(화면 정보 · 토큰 설정).
  - **(v1.6) 주소 줄은 탭 이름이 아니라 실제 주소입니다** — 페이지 안을 눌러 이동하면 해시 라우팅(`#/requests`)·SPA(`history.pushState`)까지 따라 바뀝니다. 길면 가운데를 줄여 앞(호스트·저장소)과 뒤(바뀐 경로)를 함께 보여 줍니다.
  - **(v1.6) 제목이나 주소 줄을 누르면 화면 정보 시트** — 잘리지 않은 전체 제목, 쿼리·프래그먼트까지 그대로인 전체 주소(선택 가능), 연결 저장소, **주소 복사**, 외부 브라우저로 열기가 있습니다. 주소 줄 오른쪽 복사 아이콘은 시트 없이 바로 복사합니다.
- **뒤로 가기(`←`)** — 항상 상단 왼쪽에 보입니다. 웹뷰 히스토리가 있으면 이전 화면으로, 없으면 그 탭의 첫 화면(허브는 카드 목록)으로 나갑니다. 하드웨어·제스처 뒤로가기도 같은 순서이고, 탭 첫 화면에서는 앱을 닫습니다.
- **탭 처음으로(⌂)** — 상단 홈 아이콘을 누르거나, 이미 선택된 하단 탭을 한 번 더 누르면 그 탭의 첫 화면으로 바로 돌아갑니다. 이때 히스토리를 비워 두므로 "뒤로"를 눌러 읽던 곳으로 끌려가지 않습니다.
  - (v1.1) 이전에는 삼체 데일리에서 블로그(`agent_builder_public`)로 이동한 뒤 앱 안에서 돌아갈 방법이 눈에 띄지 않았습니다 ([이슈 #29](https://github.com/Daegu-Agent-Crew/agent_builder_public/issues/29)).
- **피드백 · 지시** — 우하단 버튼을 누르면 시트가 열리고, 현재 페이지 제목·URL과 **URL에서 알아낸 저장소**가 채워집니다.
  - **(v1.4) 버튼을 끌어 옮길 수 있습니다** — 화면을 가릴 때 버튼을 잡고 원하는 자리로 끌면 됩니다. 옮긴 자리는 탭을 오가거나 화면을 돌리거나 앱을 다시 켜도 그대로 남습니다(상단 바 아래 ~ 하단 탭 바 위 안에서만 움직입니다).
  - **(v1.5) 저장소를 URL로 자동 감지합니다** — `daegu-agent-crew.github.io/<repo>/…` 또는 `github.com/Daegu-Agent-Crew/<repo>/…`에서 `<repo>`를 읽어, 허브에서 폴리마켓 랩을 보다가 눌러도 `polymarket-lab`으로 이슈가 갑니다.
  - **GitHub 이슈로 등록** — 설정에 Personal Access Token이 저장되어 있으면 `POST /repos/Daegu-Agent-Crew/{repo}/issues` 로 바로 등록하고 이슈 번호와 링크를 보여 줍니다. 토큰이 없으면 GitHub 이슈 작성 화면을 브라우저로 엽니다.
  - **공개 게시판 열기** — https://daegu-agent-crew.github.io/public-board/ 를 열어 익명으로도 남길 수 있습니다.

## v1.6에서 바꾼 것 — 상단 제목·주소 상세와 주소 복사

읽던 화면의 **전체 주소**를 확인하거나 복사할 방법이 없었습니다(상단은 탭 이름만 보여 줬습니다).

### 1. 앱바 아래에 실제 주소 줄

- `https://daegu-agent-crew.github.io/creative-loop-engineering2/#/requests/req-42?tab=log` 처럼
  **쿼리·프래그먼트까지 그대로** 담습니다. 한 줄이라 길면 가운데를 줄여(`…`) 앞뒤를 함께 보여 줍니다.
- 이 줄은 `onPageStarted`·`doUpdateVisitedHistory`·`onReceivedTitle`·`onPageFinished`마다 갱신됩니다.
  해시 라우팅·SPA 내부 이동처럼 문서를 새로 열지 않는 클릭도 `doUpdateVisitedHistory`로 잡고,
  방문 기록 콜백을 보내지 않는 SPA를 위해 **손을 뗀 뒤 2초 동안 250ms마다 주소를 한 번 더 비교**합니다.
- 허브 카드 목록처럼 앱 안의 화면이면 `앱 안의 화면 · 복사할 주소가 없습니다`라고 알려 주고 복사 아이콘을 숨깁니다.

### 2. 제목·주소를 누르면 화면 정보 시트

- **전체 제목** — 앱바에서 한 줄로 잘린 제목을 줄 수 제한 없이, 길게 눌러 선택할 수 있게 보여 줍니다.
- **전체 주소** — 스킴·경로·쿼리·프래그먼트를 생략 없이, 역시 선택 가능한 텍스트로 보여 줍니다.
- **연결 저장소** — `RepoResolver`가 URL에서 알아낸 저장소(`URL에서 감지`) 또는 탭 기본값.
- **주소 복사** — `ClipboardManager`로 전체 주소를 복사하고 시트 안에 `✓ 복사했습니다`를 표시합니다
  (Android 13 이전에는 토스트도 함께). **외부 브라우저로 열기** 버튼도 함께 둡니다.
- 시트는 열 때마다 캐시가 아니라 **지금 WebView의 `url`·`title`을 새로 읽습니다.** 그래서 페이지 안에서
  이동한 직후에 열어도 최신 풀 경로가 나옵니다.
- 상단 제목이 길게 보이도록 `화면 정보`·`토큰 설정`은 ⋮ 메뉴로 내렸습니다(홈·새로고침은 그대로 상단).

### 검증

- JUnit + Robolectric **61개 테스트 통과**, `lintDebug` 통과(오류 0).
- 렌더 PNG: `yuja-daeguru-v16-pageinfo.png`(360dp)·`-hub.png`(허브 카드 목록)·`-320dp.png`·`-appbar.png`(주소가 바뀐 상단 바)
- v1.5 기능(허브 런처 7장, 게임 몰입 모드, URL 자동 저장소 감지, 피드백 버튼 드래그)은 그대로 동작합니다.

## v1.5에서 바꾼 것 — 허브 런처 · 게임 몰입 모드 · URL 자동 감지

### 1. 고정 6탭의 한계를 허브(더보기)로 풀었다

하단 탭은 6칸이 한계입니다(라벨이 8~10sp로 줄어들어 더 늘리면 읽기 어렵습니다). 그래서 6번째 탭을
**카드 목록**으로 바꿨습니다(`HubLauncherView`).

- 게임 참고자료·학습만화(`game-studio-infra/references`, 콤므의 게임연구소 21편)를 맨 위 강조 카드로 두고,
  크루 사이트 6곳과 게임 6종, 기본 탭 칩을 한 화면에 담았습니다.
- 카드는 `Tabs.kt`의 데이터(`HUB_CARDS`·`HUB_GAMES`)로 만들어, 새 사이트는 앱 코드 수정 없이 데이터 한 줄로 추가됩니다.
- 카드를 누르면 허브 탭의 WebView가 그 URL을 열고(카드마다 히스토리를 새로 시작), 뒤로가기·`←`로 카드 목록에 돌아옵니다.
  카드 이름이 상단 제목·피드백 시트에 그대로 쓰입니다.

### 2. 게임은 풀스크린(몰입) 모드로

게임 URL(`game-studio-infra/<게임>/`, 예: `skyblade-3d`·`lanebound-3d`·`lanebound-2d`·`circuit-knockout`·`garden-squad`·`template-game`)로
들어가면 자동으로:

- 상단 바·하단 탭·피드백 버튼·상태 바를 숨겨 9:16 세로 화면을 게임에 그대로 줍니다(웹뷰 배경도 어둡게, 확대·축소 UI 끔).
- 오른쪽 위에 반투명 `✕ 복귀` 버튼을 띄웁니다. 시스템 뒤로가기도 **먼저 몰입 모드만** 벗어납니다(앱을 닫지 않음).
- 복귀 버튼을 누른 뒤 같은 게임에서 페이지가 바뀌어도 다시 켜지지 않고, 다른 게임으로 가거나 탭을 옮기면 다시 켜집니다.
- HTML5 전체 화면 요청은 예전처럼 앱 화면 위에 띄웁니다.

게임 판정은 `GameMode`(순수 Kotlin)가 합니다 — 참고자료·문서 폴더는 제외하고, 새 `-3d`/`-2d` 폴더는 자동으로 게임으로 봅니다.

### 3. 피드백 저장소 URL 자동 감지

v1.4까지는 **탭의 저장소**로만 이슈를 보낼 수 있었습니다. 허브는 한 탭에서 여러 저장소를 오가므로
`RepoResolver`가 지금 URL에서 저장소를 읽습니다.

- `https://daegu-agent-crew.github.io/<repo>/…` → `<repo>` (Pages는 저장소 이름이 첫 경로)
- `https://github.com/Daegu-Agent-Crew/<repo>/…` → `<repo>`
- 그 밖의 호스트(유튜 등) → 탭 기본값. 시트에 `URL 자동 감지` / `탭 기본값`이라고 표시합니다.

## v1.4에서 바꾼 것 — 피드백 버튼 끌어 옮기기

버튼이 한 자리에 고정돼 있어 읽는 화면을 가린다는 피드백으로, **끌어서 옮길 수 있게** 했습니다(`FabDragger`).

- **탭과 드래그 구분** — `ViewConfiguration.scaledTouchSlop` 넘게 움직이면 드래그로 봅니다. 끌고 난 뒤 손을 떼면
  피드백 시트가 엉뚱하게 열리지 않고, slop 안에서 손을 떼면 그대로 탭(시트 열기)입니다.
- **콘텐츠 영역 안으로 제한** — 버튼은 레이아웃이 놓아 준 기본 위치에서 `translation`으로만 움직이므로
  상단 앱바·하단 탭 바를 가리거나 화면 밖으로 사라지지 않습니다(사방 20dp 여백 유지).
- **위치 기억** — 옮긴 거리를 "옮길 수 있는 거리 대비 비율"로 `SharedPreferences`(`daeguru_reader` /
  `fab_position_x`·`fab_position_y`)에 저장합니다. 화면 크기가 달라져도 같은 비율 자리를 지키고,
  저장된 값이 없을 때만 기본(오른쪽 아래)에 그대로 둡니다.

## v1.3에서 바꾼 것 — 논문 데크 / 요구사항 관리 분리

v1.2까지 "논문 데크" 탭이 실제로는 `creative-loop-engineering2` 루트(**요구사항 관리 SPA**)를 열고 있어서,
덱을 보려는 탭과 요구사항을 보는 탭이 같은 화면이었습니다. v1.3은 둘을 나눕니다.

- **논문 데크** → `…/creative-loop-engineering2/research/auto-trading-paper-daily/`
  매일 07:30 KST 갱신되는 논문 발표 **아카이브 목록**(11장 덱 + 6컷 만화). 덱을 고르면 그 덱이 열리고,
  덱 안 슬라이드 이동은 덱 자체의 `←`/`→` 버튼이 맡습니다. 그래서 앱의 `←`는 덱 안에서 **한 번에 목록으로** 나갑니다.
- **요구사항** → `…/creative-loop-engineering2/#/requests`
  CLE2 요구사항 관리 SPA의 요구사항 목록. 해시 라우팅이라 v1.2의 프래그먼트 비교·홈 복귀 로직이 그대로 필요합니다.
- **하단 탭 바 교체** — `BottomNavigationView`는 메뉴가 5개를 넘으면 `IllegalArgumentException`을 던집니다.
  `BottomTabBar`(가로 LinearLayout, 데이터로 생성)로 바꿔 6개를 같은 모양(아이콘 + 짧은 라벨 + 선택 알약)으로 넣었습니다.

## v1.2에서 고친 것 — "요구사항 관리 갔다가 못 돌아옴"

논문 데크 탭(`creative-loop-engineering2`)은 지금 **해시 라우팅 SPA**(`#/requests`, `#/tasks/…`)입니다.
문서는 하나뿐이고 화면 전환은 전부 `#` 뒤에서 일어납니다.

- **홈 비교가 프래그먼트를 무시했습니다.** v1.1의 `isSamePage()`는 스킴·호스트·경로만 비교해서,
  `…/creative-loop-engineering2/#/requests`에 있을 때도 "이미 첫 화면"으로 판단해 `reload()`만 했습니다.
  → 이제 프래그먼트까지 비교하고, 홈으로 갈 때 홈 URL을 실제로 로드한 뒤 히스토리를 비웁니다.
- **뒤로가기 아이콘이 조건부였습니다.** → `←`를 **항상** 보이게 하고, 히스토리가 없으면 첫 화면으로 나갑니다.
- **막힌 뒤로가기 감지.** 뒤로가기를 눌렀는데 1.4초 뒤에도 URL이 그대로면 히스토리를 버리고 탭 첫 화면으로 탈출합니다.
- **렌더 프로세스가 죽은 화면에서 탈출.** `onRenderProcessGone`에서 그 탭의 WebView를 새로 만듭니다(허브는 보던 카드로 복귀).

## APK 받기

- 최신 빌드: [Releases · latest-debug](https://github.com/Daegu-Agent-Crew/yuja-daeguru-app/releases/tag/latest-debug)
- 버전별: [Releases · v1.6](https://github.com/Daegu-Agent-Crew/yuja-daeguru-app/releases/tag/v1.6)
- 직접 내려받기: https://github.com/Daegu-Agent-Crew/yuja-daeguru-app/releases/download/latest-debug/app-debug.apk

APK는 JDK 17 + Android SDK 34 + Gradle 8.7로 빌드합니다(`./gradlew assembleDebug`).
v1.0부터 모든 버전이 **같은 디버그 서명 키**라서 덮어 설치됩니다
(인증서 SHA-256 `11eb9c6cfbcf2188ea3c6ec060639cb0bed8e15f0c6523fcaa004952410323a9`).

자동 빌드는 `.github/workflows/build-apk.yml`이 리포에 추가되면 켜집니다. 워크플로 파일은
GitHub 연결 토큰에 `workflows` 권한이 없어 자동 푸시하지 못했고, 원본은 `ci/build-apk.yml`에도
같은 내용으로 두었습니다.

## GitHub 토큰 설정 (선택)

앱 상단 ⋮ 메뉴 → 설정(토큰) → 토큰 입력 → 저장. 토큰은 기기 안 `SharedPreferences`에만 저장되고 서버로 보내지 않습니다.

- Fine-grained token: Repository access → `Daegu-Agent-Crew`, Permissions → **Issues: Read and write**
- Classic token: `repo` 범위
- 발급: https://github.com/settings/tokens

## 로컬 빌드 · 테스트

```bash
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # JUnit + Robolectric (허브·몰입 모드·URL 감지·화면 정보·주소 복사)
./gradlew lintDebug            # 린트(오류 0 유지)
```

렌더 확인용 스크린샷(허브 카드·몰입 모드·피드백 시트·화면 정보 시트)을 남기려면:

```bash
DAEGURU_SHOTS=/tmp/shots ./gradlew testDebugUnitTest --tests '*RenderTest'
```

요구 사항: JDK 17, Android SDK 34 (compileSdk 34). SDK 경로는 `local.properties`의 `sdk.dir` 또는 `ANDROID_HOME`으로 지정합니다.

## 구조

```
app/src/main/java/com/daeguru/reader/
  MainActivity.kt        탭·웹뷰·뒤로/홈·허브 카드 열기·몰입 모드·피드백 시트·설정
  HubLauncherView.kt     허브 카드형 런처(카드·게임·탭 칩, 데이터로 생성)
  Tabs.kt                탭·허브 카드 정의(제목·URL·저장소)
  RepoResolver.kt        URL → 피드백 저장소 자동 감지(순수 Kotlin)
  ScreenInfo.kt          지금 화면의 전체 제목·전체 주소·연결 저장소 계산(순수 Kotlin, v1.6)
  GameMode.kt            게임 URL 판정(몰입 모드 진입 조건, 순수 Kotlin)
  BottomTabBar.kt        6칸 하단 탭 바
  FabDragger.kt          피드백 버튼 끌어 옮기기(탭/드래그 판별, 경계 제한, 위치 저장·복원)
  FabDrag.kt             드래그 위치 계산(순수 함수)
  GitHubIssues.kt        이슈 생성 API 호출(HttpURLConnection) 및 이슈 작성 URL
app/src/test/java/com/daeguru/reader/
  HubLauncherTest.kt     허브 카드 7장·카드 열기·카드별 저장소·게임 카드 몰입
  ImmersiveModeTest.kt   몰입 모드 진입/복귀 버튼/뒤로가기/탭 전환
  RepoResolverTest.kt    URL별 저장소 감지
  ScreenInfoTest.kt      전체 주소(쿼리·프래그먼트)·허브 카드 목록·로드 전 화면 처리
  PageInfoSheetTest.kt   제목·주소 줄 클릭 → 시트, 주소 복사·외부 열기, 헤더가 페이지 이동을 따라가는지
  PageInfoRenderTest.kt  화면 정보 시트·상단 주소 바 렌더 PNG
  GameModeTest.kt        게임/비게임 판정
  HubRenderTest.kt       화면 렌더 PNG 생성(허브·320dp·몰입·피드백 시트)
  FabDragTest.kt         드래그 위치 계산
ci/build-apk.yml         APK 빌드 + latest-debug Release (워크플로 권한 후 .github/workflows/로 이동)
```
