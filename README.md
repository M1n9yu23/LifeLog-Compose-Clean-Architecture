# LifeLog Android App

[![Build & Test](https://github.com/M1n9yu23/LifeLog-Compose-Clean-Architecture/actions/workflows/Build.yml/badge.svg)](https://github.com/M1n9yu23/LifeLog-Compose-Clean-Architecture/actions/workflows/Build.yml)

하루의 메모, 기분, 사진을 날짜별로 기록하는 Android 앱입니다. 기록은 기기에 먼저 저장되고, Google 계정으로 로그인하면 Firebase Firestore를 거쳐 다른 기기와 동기화됩니다.

캘린더에서 날짜별 기록을 보고, 기분 통계와 사진 갤러리로 모아 볼 수 있습니다. 검색에는 한국어·영어 혼합 검색을 위해 직접 만든 [hanfts](https://github.com/M1n9yu23/hanfts)를 씁니다. 설정에서는 테마(라이트/다크/시스템), 언어(한국어/영어), 매일 아침 기록 알림(기본 꺼짐)을 바꿉니다. 사진 파일은 Firebase Storage 유료 정책 때문에 동기화하지 않습니다.

## 화면

<table>
  <tr>
    <td align="center" width="25%"><img src="assets/screenshots/01-home.png" width="200" alt="홈" /><br/><sub>홈</sub></td>
    <td align="center" width="25%"><img src="assets/screenshots/02-search.png" width="200" alt="검색" /><br/><sub>검색</sub></td>
    <td align="center" width="25%"><img src="assets/screenshots/03-calendar.png" width="200" alt="캘린더" /><br/><sub>캘린더</sub></td>
    <td align="center" width="25%"><img src="assets/screenshots/04-mood.png" width="200" alt="기분 통계" /><br/><sub>기분 통계</sub></td>
  </tr>
  <tr>
    <td align="center" width="25%"><img src="assets/screenshots/05-mood-filter.png" width="200" alt="기분별 기록" /><br/><sub>기분별 기록</sub></td>
    <td align="center" width="25%"><img src="assets/screenshots/06-gallery.png" width="200" alt="사진" /><br/><sub>사진</sub></td>
    <td align="center" width="25%"><img src="assets/screenshots/07-editor.png" width="200" alt="기록 수정" /><br/><sub>기록 수정</sub></td>
    <td align="center" width="25%"><img src="assets/screenshots/08-mood-sheet.png" width="200" alt="기분 선택" /><br/><sub>기분 선택</sub></td>
  </tr>
  <tr>
    <td align="center" width="25%"><img src="assets/screenshots/09-date-dialog.png" width="200" alt="날짜 선택" /><br/><sub>날짜 선택</sub></td>
    <td align="center" width="25%"><img src="assets/screenshots/10-camera.png" width="200" alt="카메라" /><br/><sub>카메라</sub></td>
    <td align="center" width="25%"><img src="assets/screenshots/11-settings.png" width="200" alt="설정" /><br/><sub>설정</sub></td>
    <td width="25%"></td>
  </tr>
  <tr>
    <td align="center" width="25%"><img src="assets/screenshots/12-home-dark.png" width="200" alt="홈 (다크 테마)" /><br/><sub>홈 (다크 테마)</sub></td>
    <td align="center" width="25%"><img src="assets/screenshots/13-editor-dark.png" width="200" alt="기록 수정 (다크 테마)" /><br/><sub>기록 수정 (다크 테마)</sub></td>
    <td width="25%"></td>
    <td width="25%"></td>
  </tr>
</table>

## 모듈 구조

```text
:app
:core:domain          Outcome, DataError, 코루틴 한정자
:core:presentation    UiText, 런타임 권한 요청
:core:designsystem    테마, 아이콘, 공용 컴포넌트
:core:camera          CameraX 래퍼(CameraSession)
:feature:auth         api, impl:data
:feature:journal      api, impl:domain, impl:data, impl:presentation
:feature:settings     api, impl:domain, impl:data, impl:presentation
:feature:reminder     api, impl:data
```

기능마다 `api`와 `impl:*` 모듈로 나눕니다. `api`에는 다른 기능이 써도 되는 것(라우트, 계약 인터페이스, 그 시그니처에 나오는 타입)만 두고 구현은 `impl:domain`, `impl:data`, `impl:presentation`에 둡니다. 필요 없는 레이어는 만들지 않아서 auth와 reminder에는 `impl:data`만 있습니다.

다른 기능의 `impl`은 어디서도 의존하지 않습니다. 기능 사이의 의존은 journal 동기화가 세션을 확인하려고 `auth:api`를 보는 것과, settings가 `auth:api`, `journal:api`, `reminder:api`를 보는 것뿐입니다. 모든 `impl`을 아는 모듈은 `:app` 하나이고, 여기서 Hilt 그래프를 닫고 NavHost를 조립합니다.

core에는 기능을 모르는 인프라만 둡니다. 두 기능이 같이 쓰는 코드는 core로 올리지 않고 그 개념을 가진 기능의 `api`에 둡니다. 세션은 auth, 동기화 명령은 journal, 알림 켜기/끄기는 reminder에 있습니다. 무드 아이콘과 색도 디자인 시스템이 아니라 journal의 `MoodPresentation.kt`에 있습니다. Firestore를 쓰는 곳이 journal뿐이고 DB와 DataStore 파일도 기능마다 따로 있어서 `core:network`, `core:database`, `core:datastore`는 만들지 않았습니다.

아래 그래프는 `:app`을 뺀 프로젝트 의존성입니다. `:app`은 두 `impl:domain`을 뺀 모든 모듈을 의존하고, `impl:presentation`의 core 의존은 컨벤션 플러그인이 추가합니다.

```mermaid
graph TB
  subgraph core [core]
    coreDomain["domain"]
    corePresentation["presentation"]
    coreDesignsystem["designsystem"]
    coreCamera["camera"]
  end

  subgraph auth [feature:auth]
    authApi["api"]
    authData["impl:data"]
  end

  subgraph journal [feature:journal]
    journalApi["api"]
    journalDomain["impl:domain"]
    journalData["impl:data"]
    journalPresentation["impl:presentation"]
  end

  subgraph settings [feature:settings]
    settingsApi["api"]
    settingsDomain["impl:domain"]
    settingsData["impl:data"]
    settingsPresentation["impl:presentation"]
  end

  subgraph reminder [feature:reminder]
    reminderApi["api"]
    reminderData["impl:data"]
  end

  corePresentation --> coreDomain
  coreCamera --> coreDomain

  authApi --> coreDomain
  authData --> authApi
  authData --> coreDomain

  journalApi --> coreDomain
  journalDomain --> coreDomain
  journalData --> journalApi
  journalData --> journalDomain
  journalData --> authApi
  journalData --> coreDomain
  journalPresentation --> journalApi
  journalPresentation --> journalDomain
  journalPresentation --> coreCamera
  journalPresentation --> corePresentation
  journalPresentation --> coreDesignsystem

  settingsDomain --> settingsApi
  settingsDomain --> authApi
  settingsDomain --> journalApi
  settingsDomain --> coreDomain
  settingsData --> settingsApi
  settingsData --> settingsDomain
  settingsData --> coreDomain
  settingsPresentation --> settingsApi
  settingsPresentation --> settingsDomain
  settingsPresentation --> authApi
  settingsPresentation --> journalApi
  settingsPresentation --> reminderApi
  settingsPresentation --> corePresentation
  settingsPresentation --> coreDesignsystem

  reminderData --> reminderApi
  reminderData --> coreDomain

  classDef api fill:#CDB4DB,stroke:#333,color:#000
  classDef impl fill:#FFDDA6,stroke:#333,color:#000
  classDef coreModule fill:#A6E3E9,stroke:#333,color:#000
  class authApi,journalApi,settingsApi,reminderApi api
  class authData,journalDomain,journalData,journalPresentation,settingsDomain,settingsData,settingsPresentation,reminderData impl
  class coreDomain,corePresentation,coreDesignsystem,coreCamera coreModule
```

빌드 설정은 `build-logic`의 컨벤션 플러그인에 모아 뒀습니다. [build-logic/README.md](build-logic/README.md)

## 설계

### 에러 처리

예상할 수 있는 실패는 예외 대신 `Outcome<D, E : RootError>`로 돌려줍니다. `kotlin.Result`와 헷갈리지 않게 이름을 `Outcome`으로 했습니다. 에러는 실제로 나오는 경우만 담은 enum이고(`DataError.Network`, `DataError.Local`, `AuthError`, `CameraError` 등), 예외는 그 API를 감싼 레이어에서 잡아 바꿉니다. suspend 코드에서 `Exception`을 넓게 잡을 때는 먼저 `currentCoroutineContext().ensureActive()`를 불러 코루틴 취소를 삼키지 않게 합니다.

화면은 에러를 `UiText` 문자열 리소스로 바꿔 보여 줍니다. 예외 메시지나 서버 메시지는 화면에도 로그에도 내보내지 않습니다. ([ADR 0002](docs/decisions/0002-typed-errors-with-outcome.ko.md))

### 화면 상태와 단발성 이벤트

화면마다 `State`, `Action`, `ViewModel`, Root와 Screen 컴포저블을 둡니다. Root는 ViewModel을 받아 내비게이션, 권한 요청, 스낵바처럼 Activity나 NavController가 필요한 일을 하고, Screen은 상태만 그립니다.

스낵바 메시지나 저장 후 에디터 닫기 같은 단발성 동작도 `Channel` 이벤트로 보내지 않고 State 필드(`userMessage`, `finishMessage`, `isCameraRequested` 등)로 둡니다. Root가 처리한 뒤 `OnMessageShown` 같은 Action으로 필드를 비우기 때문에 화면을 회전해도 메시지가 사라지지 않습니다. ([ADR 0003](docs/decisions/0003-one-off-ui-events-as-state.ko.md))

에디터에서 쓰던 초안(제목, 내용, 무드, 날짜, 사진)은 `SavedStateHandle`에 저장해서 프로세스가 종료돼도 남습니다.

### 오프라인 우선 동기화

기록은 Room(`journal.db`)에 먼저 저장하고, 화면은 Room만 봅니다. Firestore는 로그인한 사용자의 클라우드 사본입니다. 저장하거나 삭제한 행은 미동기화(`isSynced = false`)로 표시합니다. 삭제는 바로 지우지 않고 툼스톤(`isDeleted = true`)으로 남겼다가 클라우드에 반영된 뒤 지웁니다.

`JournalSyncEngine.syncNow()`는 삭제, 변경 순으로 push한 뒤 pull합니다. pull은 사용자별 워터마크가 없으면 전체를 받고, 있으면 워터마크 60초 전 이후에 바뀐 것만 받습니다. 동기화, 로그아웃 전 업로드, 로컬 데이터 삭제는 엔진의 `Mutex` 하나를 잡기 때문에 서로 끼어들지 않습니다.

충돌 규칙은 v1.0과 같습니다. 아직 올리지 않은 로컬 수정은 덮어쓰지 않고, 그 밖에는 클라우드가 이깁니다. 기록 저장은 엔진의 락을 잡지 않으므로 이 규칙은 DB 쪽에서 지킵니다.

- pull한 행은 `JournalEntryDao.upsertPulled`(`@Transaction`)가 같은 트랜잭션에서 dirty 여부를 확인하고, dirty가 아닌 행만 씁니다.
- 다른 기기에서 지운 행은 `hardDeleteSynced`가 아직 synced인 행만 지웁니다.
- push가 끝나면 `markSyncedIfUnchanged`가 `updatedAt`이 그대로인 행만 synced로 바꿉니다. push 중에 다시 고친 행은 dirty로 남아 다음 동기화 때 올라갑니다.

주기 동기화는 WorkManager unique periodic work(`journal-periodic-sync`)로 3시간마다, 비종량제 네트워크에서 돕니다. 워커는 `NO_INTERNET`, `REQUEST_TIMEOUT`일 때만 최대 3번 재시도합니다. 사진 파일은 동기화하지 않으므로 pull한 기록은 이 기기에 있던 사진 URI를 그대로 씁니다. `journal.db`는 기기 백업에서 빼서, 워터마크만 복원돼 증분 pull이 데이터를 건너뛰는 일이 없게 했습니다. Firestore 경로와 필드 이름, 무드 저장 값은 v1.0과 같습니다.

### 로그인과 로그아웃

두 절차는 settings의 `SignInWithGoogle`, `SignOut` 유스케이스가 `@ApplicationScope`에서 실행합니다. 설정 화면을 닫아도 끝까지 진행되고, 호출한 ViewModel은 결과만 기다립니다.

로그인은 Firebase 로그인, 전체 pull, 주기 동기화 예약 순입니다. pull이 실패해도 로그인은 유지하고 `RESTORE_FAILED`를 알린 뒤, 기록은 주기 동기화가 나중에 가져옵니다. Google 계정 선택 창은 Activity가 필요해서 설정 화면의 Root가 Credential Manager로 띄우고, 받은 ID 토큰은 `toString()`을 가린 `GoogleIdToken`으로 넘깁니다. ([ADR 0006](docs/decisions/0006-google-id-token-type-in-auth-api.ko.md))

로그아웃은 올리지 않은 수정부터 push합니다. 10초 안에 끝나지 않거나 실패하면 로그인 상태 그대로 멈춥니다. 그래야 클라우드에 올라가지 않은 기록이 지워지지 않습니다. push가 성공하면 주기 동기화를 취소하고 로그아웃한 다음, 로컬 기록과 워터마크, 검색 인덱스를 지우고 사진 읽기 권한을 풉니다.

## 빌드와 실행

Firebase 프로젝트에서 받은 `google-services.json`을 `app/`에 넣어야 빌드됩니다(저장소에는 없습니다). Google 로그인 웹 클라이언트 ID도 이 파일에서 읽기 때문에(`R.string.default_web_client_id`), Firebase Authentication에서 Google 로그인을 켠 뒤 받은 파일이어야 로그인이 됩니다. `local.properties`에 따로 넣을 키는 없습니다.

Gradle은 JDK 17 이상으로 실행합니다(CI는 JDK 25). minSdk는 26입니다.

```bash
./gradlew assembleDebug     # 디버그 APK
./gradlew installDebug      # 연결된 기기에 설치
./gradlew spotlessApply     # ktlint 포맷, 라이선스 헤더
./gradlew spotlessCheck lintDebug test assembleDebug assembleDebugAndroidTest   # CI 검사
```

CI(`.github/workflows/Build.yml`)는 PR과 `main` push마다 위 마지막 줄의 검사를 돌리고, `google-services.json`은 저장소 secret에서 만듭니다.

## 테스트

단위 테스트는 JUnit 6, AssertK, Turbine, kotlinx-coroutines-test로 작성하고, 컨벤션 플러그인이 모든 모듈에 넣어 줍니다. 목 라이브러리는 쓰지 않고 페이크만 씁니다. 여러 모듈이 쓰는 `auth:api`, `journal:api` 계약의 페이크는 `java-test-fixtures`로 공유합니다. ViewModel, 동기화 엔진(충돌, 툼스톤, 워터마크, 락), 로그인·로그아웃 유스케이스, 저장소, 매퍼가 대상입니다.

기기 테스트는 in-memory Room으로 DAO와 저장소 트랜잭션을, `WorkManagerTestInitHelper`로 동기화 예약을, Compose 테스트로 에디터에서 카메라를 거쳐 돌아오는 흐름을 확인합니다.

```bash
./gradlew test                              # 단위 테스트 전체
./gradlew :feature:journal:impl:data:test   # 모듈 하나만
./gradlew connectedDebugAndroidTest         # 기기 테스트 (에뮬레이터나 기기 필요)
```

## 기술 스택

Kotlin, Jetpack Compose(Material 3), Navigation Compose, Hilt, Room, DataStore, WorkManager, Firebase Auth·Firestore, Credential Manager, CameraX, Coil, kotlinx.serialization, Timber, hanfts를 씁니다. 빌드는 Gradle 컨벤션 플러그인과 버전 카탈로그로, 코드 스타일은 Spotless와 ktlint로 관리합니다. 버전은 [`gradle/libs.versions.toml`](gradle/libs.versions.toml)에 있습니다.

## v1.0에서 바뀐 점

v1.0 코드는 [`v1.0-legacy`](https://github.com/M1n9yu23/LifeLog-Compose-Clean-Architecture/tree/v1.0-legacy) 태그에 있습니다. 레이어 단위 공유 모듈(`core:data`, `core:domain`, `core:model` 등)과 화면별 feature 모듈 여섯 개로 나뉘어 있던 구조를 지금의 기능 단위 구조로 바꾸면서 아래 문제를 고쳤습니다.

- 같은 테이블을 읽는 home, calendar, mood, photo, memo 모듈에 무드 표시 코드가 여섯 군데 복사돼 있었습니다. 지금은 `feature:journal` 하나에 화면별 패키지로 모았습니다. ([ADR 0004](docs/decisions/0004-journal-as-a-single-feature.ko.md))
- `runCatching`이 코루틴 취소까지 잡았고, 화면에 `localizedMessage`가 그대로 나왔습니다.
- 설정 ViewModel이 로그인·로그아웃 절차를 직접 갖고 있었고, Activity를 붙잡는 싱글톤 `ActivityProvider`를 썼습니다.
- push 도중 고친 행이 synced로 표시돼 수정이 올라가지 않았고, pull 도중 저장한 수정은 클라우드 사본으로 덮어써졌습니다.
- 로그아웃 상태에서도 주기 동기화가 예약됐습니다. 지금은 로그인할 때 예약하고 로그아웃할 때 취소합니다.
- 백업을 복원하면 워터마크만 살아남아 증분 pull이 데이터를 놓쳤습니다.
- API 26–28에서 저장소 권한 없이 MediaStore에 사진을 쓰다가 실패했습니다. 지금은 앱 전용 외부 저장소에 저장합니다.
- 알림 권한을 앱 시작 때 요청했고, 거부하면 실행할 때마다 설정 이동 다이얼로그가 떴습니다. 지금은 설정에서 기록 알림을 켤 때 요청합니다.
- 테스트는 JUnit 4와 mockk에서 JUnit 6와 페이크로 옮겼습니다.

## 설계 결정 기록

되돌리기 어려운 결정은 `docs/decisions/`에 [MADR](https://adr.github.io/madr/) 형식으로 남깁니다. 한국어와 영어로 하나씩 있습니다.

- [0001 기능 단위 모듈 분리와 인프라 전용 core](docs/decisions/0001-feature-based-modules-with-infrastructure-only-core.ko.md)
- [0002 예상 가능한 실패는 `Outcome`으로 반환](docs/decisions/0002-typed-errors-with-outcome.ko.md)
- [0003 단발성 UI 이벤트를 State로 처리](docs/decisions/0003-one-off-ui-events-as-state.ko.md)
- [0004 기록 화면 다섯 개를 `journal` 기능 하나로 유지](docs/decisions/0004-journal-as-a-single-feature.ko.md)
- [0005 Navigation 2를 유지하고 기능별 그래프 함수로 등록](docs/decisions/0005-keep-navigation-2.ko.md)
- [0006 Google ID 토큰은 `toString`을 가린 value class로 전달](docs/decisions/0006-google-id-token-type-in-auth-api.ko.md)

전체 목록: [index.ko.md](docs/decisions/index.ko.md), [index.md](docs/decisions/index.md)

## 라이선스

```
Copyright 2026 MinGyu

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```
