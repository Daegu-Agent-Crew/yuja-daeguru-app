# 대구루 리더 (Daeguru Reader)

> 이 리포는 유자 × 대구루 협업 리포입니다. 2026-12-05 개설 당시의 리포 노트는 [docs/repo-note.md](docs/repo-note.md)에 보존되어 있습니다.


Crew Comic · AI News · Paper Deck **통합 리더 + 피드백 앱** — Daegu-Agent-Crew 공개 사이트를 한 앱에서 읽습니다.

- 패키지: `com.daeguru.reader`
- 최소 지원: Android 8.0 (API 26) / 대상: API 34
- 기술: Kotlin + Material 3 + WebView (외부 네트워크 라이브러리 없음)
- 최신 버전: **1.1** (versionCode 2) — 상단 뒤로·홈 버튼과 탭 재선택으로 첫 화면 복귀 추가

## 탭

| 탭 | 주소 | 저장소 |
| --- | --- | --- |
| SF 데일리 | https://daegu-agent-crew.github.io/sf-daily/ | `Daegu-Agent-Crew/sf-daily` |
| 삼체 데일리 | https://daegu-agent-crew.github.io/agent_builder_public/three-body-daily/ | `Daegu-Agent-Crew/agent_builder_public` |
| AI 뉴스 | https://daegu-agent-crew.github.io/ai-agent-news/ | `Daegu-Agent-Crew/ai-agent-news` |
| 논문 데크 | https://daegu-agent-crew.github.io/creative-loop-engineering2/ | `Daegu-Agent-Crew/creative-loop-engineering2` |

## 기능

- **탭 상태 유지** — 탭마다 WebView를 따로 두고 보이기만 바꿔, 탭을 오가도 읽던 위치와 히스토리가 그대로 남습니다.
- **읽기 편의** — 핀치 줌(확대 컨트롤 숨김), 아래로 당겨 새로고침, 다크 모드(앱 테마 DayNight + 웹뷰 force dark).
- **상단 바** — 현재 탭 제목·저장소, **탭 처음으로(⌂)**, 새로고침, 토큰 설정.
- **뒤로 가기(`←`)** — 웹뷰 히스토리가 있을 때 상단 왼쪽에 화살표가 나타나고, 누르면 이전 페이지로 돌아갑니다. 하드웨어 뒤로가기도 같은 순서로 동작하고, 첫 페이지에서 앱을 종료합니다.
- **탭 처음으로(⌂)** — 상단 홈 아이콘을 누르거나, 이미 선택된 하단 탭을 한 번 더 누르면 그 탭의 첫 화면으로 바로 돌아갑니다. 이때 히스토리를 비워 두므로 "뒤로"를 눌러 읽던 곳으로 끌려가지 않습니다.
  - (v1.1) 이전에는 삼체 데일리에서 블로그(`agent_builder_public`)로 이동한 뒤 앱 안에서 돌아갈 방법이 눈에 띄지 않았습니다 ([이슈 #29](https://github.com/Daegu-Agent-Crew/agent_builder_public/issues/29)).
- **피드백 · 지시** — 우하단 버튼으로 시트를 열면 현재 탭의 저장소와 보고 있는 페이지 제목·URL이 자동으로 채워집니다.
  - **GitHub 이슈로 등록** — 설정에 Personal Access Token이 저장되어 있으면 `POST /repos/Daegu-Agent-Crew/{repo}/issues` 로 바로 등록하고 이슈 번호와 링크를 보여 줍니다. 토큰이 없으면 GitHub 이슈 작성 화면을 브라우저로 엽니다.
  - **공개 게시판 열기** — https://daegu-agent-crew.github.io/public-board/ 를 열어 익명으로도 남길 수 있습니다.

## APK 받기

- 최신 빌드: [Releases · latest-debug](https://github.com/Daegu-Agent-Crew/yuja-daeguru-app/releases/tag/latest-debug)
- 직접 내려받기: https://github.com/Daegu-Agent-Crew/yuja-daeguru-app/releases/download/latest-debug/app-debug.apk

현재 `latest-debug` Release의 APK는 JDK 17 + Android SDK 34 + Gradle 8.7로 로컬 빌드한 것입니다
(`./gradlew assembleDebug` → BUILD SUCCESSFUL).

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
./gradlew assembleDebug
# app/build/outputs/apk/debug/app-debug.apk
```

요구 사항: JDK 17, Android SDK 34 (compileSdk 34). SDK 경로는 `local.properties`의 `sdk.dir` 또는 `ANDROID_HOME`으로 지정합니다.

## 구조

```
app/src/main/java/com/daeguru/reader/
  MainActivity.kt        탭·웹뷰·피드백 시트·설정 다이얼로그
  Tabs.kt                탭 정의(제목·URL·저장소)
  GitHubIssues.kt        이슈 생성 API 호출(HttpURLConnection) 및 이슈 작성 URL
.github/workflows/build-apk.yml   APK 빌드 + latest-debug Release
```
