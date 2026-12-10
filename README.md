# 대구루 리더 (Daeguru Reader)

> 이 리포는 유자 × 대구루 협업 리포입니다. 2026-12-05 개설 당시의 리포 노트는 [docs/repo-note.md](docs/repo-note.md)에 보존되어 있습니다.


Crew Comic · AI News · Paper Deck · Requests · **Game** 통합 리더 + 피드백 앱 — Daegu-Agent-Crew 공개 사이트를 한 앱에서 읽고 플레이합니다.

- 패키지: `com.daeguru.reader`
- 최소 지원: Android 8.0 (API 26) / 대상: API 34
- 기술: Kotlin + Material 3 + WebView (외부 네트워크 라이브러리 없음)
- 최신 버전: **1.4** (versionCode 5) — 피드백 버튼을 끌어 옮기기(위치 기억), 논문 데크·요구사항 분리, 하단 탭 6개

## 탭 (6개)

| 탭 | 주소 | 저장소 |
| --- | --- | --- |
| SF 데일리 | https://daegu-agent-crew.github.io/sf-daily/ | `Daegu-Agent-Crew/sf-daily` |
| 삼체 데일리 | https://daegu-agent-crew.github.io/agent_builder_public/three-body-daily/ | `Daegu-Agent-Crew/agent_builder_public` |
| AI 뉴스 | https://daegu-agent-crew.github.io/ai-agent-news/ | `Daegu-Agent-Crew/ai-agent-news` |
| 논문 데크 | https://daegu-agent-crew.github.io/creative-loop-engineering2/research/auto-trading-paper-daily/ | `Daegu-Agent-Crew/creative-loop-engineering2` |
| 요구사항 | https://daegu-agent-crew.github.io/creative-loop-engineering2/#/requests | `Daegu-Agent-Crew/creative-loop-engineering2` |
| 게임 | https://daegu-agent-crew.github.io/game-studio-infra/ | `Daegu-Agent-Crew/game-studio-infra` |

## 기능

- **탭 상태 유지** — 탭마다 WebView를 따로 두고 보이기만 바꿔, 탭을 오가도 읽던 위치와 히스토리가 그대로 남습니다.
- **읽기 편의** — 핀치 줌(확대 컨트롤 숨김), 아래로 당겨 새로고침, 다크 모드(앱 테마 DayNight + 웹뷰 force dark).
- **상단 바** — 현재 탭 제목·저장소, **탭 처음으로(⌂)**, 새로고침, 토큰 설정.
- **뒤로 가기(`←`)** — 항상 상단 왼쪽에 보입니다. 웹뷰 히스토리가 있으면 이전 화면으로, 없으면 그 탭의 첫 화면으로 나갑니다. 하드웨어·제스처 뒤로가기도 히스토리 → 탭 첫 화면 순서로 동작하고, 탭 첫 화면에서는 앱을 닫습니다.
- **탭 처음으로(⌂)** — 상단 홈 아이콘을 누르거나, 이미 선택된 하단 탭을 한 번 더 누르면 그 탭의 첫 화면으로 바로 돌아갑니다. 이때 히스토리를 비워 두므로 "뒤로"를 눌러 읽던 곳으로 끌려가지 않습니다.
  - (v1.1) 이전에는 삼체 데일리에서 블로그(`agent_builder_public`)로 이동한 뒤 앱 안에서 돌아갈 방법이 눈에 띄지 않았습니다 ([이슈 #29](https://github.com/Daegu-Agent-Crew/agent_builder_public/issues/29)).
- **피드백 · 지시** — 우하단 버튼을 누르면 시트가 열리고, 현재 탭의 저장소와 보고 있는 페이지 제목·URL이 자동으로 채워집니다.
  - **(v1.4) 버튼을 끌어 옮길 수 있습니다** — 화면을 가릴 때 버튼을 잡고 원하는 자리로 끌면 됩니다. 옮긴 자리는 탭을 오가거나 화면을 돌리거나 앱을 다시 켜도 그대로 남습니다(상단 바 아래 ~ 하단 탭 바 위 안에서만 움직입니다).
  - **GitHub 이슈로 등록** — 설정에 Personal Access Token이 저장되어 있으면 `POST /repos/Daegu-Agent-Crew/{repo}/issues` 로 바로 등록하고 이슈 번호와 링크를 보여 줍니다. 토큰이 없으면 GitHub 이슈 작성 화면을 브라우저로 엽니다.
  - **공개 게시판 열기** — https://daegu-agent-crew.github.io/public-board/ 를 열어 익명으로도 남길 수 있습니다.

## v1.4에서 바꾼 것 — 피드백 버튼 끌어 옮기기

버튼이 한 자리에 고정돼 있어 읽는 화면을 가린다는 피드백으로, **끌어서 옮길 수 있게** 했습니다(`FabDragger`).

- **탭과 드래그 구분** — `ViewConfiguration.scaledTouchSlop` 넘게 움직이면 드래그로 봅니다. 끌고 난 뒤 손을 떼면
  피드백 시트가 엉뚱하게 열리지 않고, slop 안에서 손을 떼면 그대로 탭(시트 열기)입니다.
  (MOVE 이벤트를 놓친 빠른 끌기도 손을 뗄 때의 이동 거리로 판정합니다.)
- **콘텐츠 영역 안으로 제한** — 버튼은 레이아웃이 놓아 준 기본 위치에서 `translation`으로만 움직이므로
  상단 앱바·하단 탭 바를 가리거나 화면 밖으로 사라지지 않습니다(사방 20dp 여백 유지).
- **위치 기억** — 옮긴 거리를 "옮길 수 있는 거리 대비 비율"로 `SharedPreferences`(`daeguru_reader` /
  `fab_position_x`·`fab_position_y`)에 저장합니다. 화면 크기가 달라져도 같은 비율 자리를 지키고,
  저장된 값이 없을 때만 기본(오른쪽 아래)에 그대로 둡니다.
- **끌 때 표시** — 끌기 시작하면 살짝 커지고(1.08배) 투명해지며(0.85), 놓으면 되돌아옵니다.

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
  라벨은 10sp(자동 축소 8sp)라 320dp 폭에서도 잘리지 않고, 야간 모드에서는 선택 색을 밝혀 읽히게 했습니다.
  재탭 = 그 탭 첫 화면 복귀는 그대로입니다.

## v1.2에서 고친 것 — "요구사항 관리 갔다가 못 돌아옴"

논문 데크 탭(`creative-loop-engineering2`)은 지금 **해시 라우팅 SPA**(`#/requests`, `#/tasks/…`)입니다.
문서는 하나뿐이고 화면 전환은 전부 `#` 뒤에서 일어납니다.

- **홈 비교가 프래그먼트를 무시했습니다.** v1.1의 `isSamePage()`는 스킴·호스트·경로만 비교해서,
  `…/creative-loop-engineering2/#/requests`에 있을 때도 "이미 첫 화면"으로 판단해 `reload()`만 했습니다.
  그래서 ⌂ 홈과 하단 탭 재선택이 **아무 일도 하지 않았습니다**(화면은 요구사항 관리에 그대로).
  → 이제 프래그먼트까지 비교하고, 홈으로 갈 때 홈 URL을 실제로 로드한 뒤 히스토리를 비웁니다.
- **뒤로가기 아이콘이 조건부였습니다.** `onPageStarted`/`onPageFinished`는 해시 이동에서 오지 않으므로
  아이콘 표시가 흔들렸습니다. → `←`를 **항상** 보이게 하고, 히스토리가 없으면 첫 화면으로 나갑니다.
- **막힌 뒤로가기 감지.** 뒤로가기를 눌렀는데 0.8초 뒤에도 URL이 그대로면(해시 히스토리에 갇힘)
  히스토리를 버리고 탭 첫 화면으로 탈출하고 안내를 띄웁니다.
- **렌더 프로세스가 죽은 화면에서 탈출.** WebGL 게임 탭처럼 무거운 페이지에서 렌더러가 죽으면
  WebView가 흰 화면에 갇힙니다. `onRenderProcessGone`에서 그 탭의 WebView를 새로 만듭니다.
- **새 창 링크·전체 화면.** `target="_blank"`는 같은 WebView에서(뒤로가기 유지), HTML5 전체 화면 요청은
  앱 화면 위에 띄우고 뒤로가기로 닫습니다.

## 게임 탭 (v1.2)

`game-studio-infra` GitHub Pages의 **아케이드 허브**로 들어갑니다 — 라인바운드 2D/3D, 서킷 넉아웃, 템플릿 게임.

- Three.js/WebGL을 위해 하드웨어 가속(`android:hardwareAccelerated="true"`), `domStorageEnabled`,
  `mediaPlaybackRequiresUserGesture=false` 유지.
- 게임 탭에서만 확대·축소 UI와 당겨서 새로고침을 꺼서 캔버스 드래그·탭을 가로채지 않게 했습니다.
- HTML5 전체 화면 요청은 앱 위에 표시하고, 뒤로가기로 닫힙니다.

## APK 받기

- 최신 빌드: [Releases · latest-debug](https://github.com/Daegu-Agent-Crew/yuja-daeguru-app/releases/tag/latest-debug)
- 직접 내려받기: https://github.com/Daegu-Agent-Crew/yuja-daeguru-app/releases/download/latest-debug/app-debug.apk

현재 `latest-debug` Release의 APK는 JDK 17 + Android SDK 34 + Gradle 8.7로 로컬 빌드한 것입니다
(`./gradlew assembleDebug` → BUILD SUCCESSFUL). v1.0·v1.1과 **같은 디버그 서명 키**라서 덮어 설치됩니다
(인증서 SHA-256 `11eb9c6cfbcf2188ea3c6ec060639cb0bed8e15f0c6523fcaa004952410323a9`).

자동 빌드는 `.github/workflows/build-apk.yml`이 리포에 추가되면 켜집니다. 워크플로 파일은
GitHub 연결 토큰에 `workflows` 권한이 없어 자동 푸시하지 못했고, 원본은 `ci/build-apk.yml`에도
같은 내용으로 두었습니다. 파일이 추가되면 `main` 푸시·수동 실행마다 APK를 빌드해
`latest-debug` Release 자산을 갱신합니다.

## GitHub 토큰 설정 (선택)

앱 상단의 열쇠(토큰) 아이콘 → 토큰 입력 → 저장. 토큰은 기기 안 `SharedPreferences`에만 저장되고 서버로 보내지 않습니다.

- Fine-grained token: Repository access → `Daegu-Agent-Crew`, Permissions → **Issues: Read and write**
- Classic token: `repo` 범위
- 발급: https://github.com/settings/tokens

## 로컬 빌드

```bash
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # 드래그 위치 계산 단위 테스트(FabDragTest)
```

요구 사항: JDK 17, Android SDK 34 (compileSdk 34). SDK 경로는 `local.properties`의 `sdk.dir` 또는 `ANDROID_HOME`으로 지정합니다.

## 구조

```
app/src/main/java/com/daeguru/reader/
  MainActivity.kt        탭·웹뷰·뒤로/홈 처리·피드백 시트·설정 다이얼로그
  FabDragger.kt          피드백 버튼 끌어 옮기기(탭/드래그 판별, 경계 제한, 위치 저장·복원)
  FabDrag.kt             드래그 위치 계산(순수 함수 — 단위 테스트 대상)
  Tabs.kt                탭 정의(제목·URL·저장소)
  GitHubIssues.kt        이슈 생성 API 호출(HttpURLConnection) 및 이슈 작성 URL
ci/build-apk.yml         APK 빌드 + latest-debug Release (워크플로 권한 후 .github/workflows/로 이동)
```
