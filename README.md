# LifeLog Android App

[![Build & Test](https://github.com/M1n9yu23/LifeLog-Compose-Clean-Architecture/actions/workflows/Build.yml/badge.svg)](https://github.com/M1n9yu23/LifeLog-Compose-Clean-Architecture/actions/workflows/Build.yml)

하루의 메모, 감정, 사진을 한 곳에서 기록하는 **Android 일상 기록 앱**입니다.
캘린더로 날짜별 기록을 한눈에 보고, 감정 변화를 추적하며, 사진 일기와 텍스트 메모를 자유롭게 남길 수 있습니다.

- **오프라인 우선 동기화** — 기록은 기기의 Room DB에 먼저 저장되고, Google 계정으로 로그인하면 Firebase Firestore로 기기 간 동기화됩니다. 이미지 파일은 Firebase Storage 유료 정책 때문에 동기화하지 않습니다.
- **한국어 검색** — 직접 개발한 오픈소스 라이브러리 **[hanfts](https://github.com/M1n9yu23/hanfts)** 로 한국어·영어 혼합 전문 검색을 합니다.
- **매일 기록 알림** — 설정에서 켜면 매일 아침 기록을 알려 줍니다(기본 꺼짐).
- **테마·언어** — 라이트/다크/시스템 테마와 한국어/영어를 앱 안에서 바꿀 수 있습니다.

> 이 저장소는 기존 앱을 기능 기반 모듈 구조로 전면 재작성한 결과입니다. 재작성 전 코드는 태그
> [`v1.0-legacy`](https://github.com/M1n9yu23/LifeLog-Compose-Clean-Architecture/tree/v1.0-legacy)에 있고,
> 무엇이 바뀌었는지는 [수정 전/후 비교](#수정-전후-비교)에 정리했습니다.

## 목차

- [화면](#화면)
- [모듈 구조](#모듈-구조)
- [모듈 규칙](#모듈-규칙)
- [타입 설계와 저수준 API 래퍼](#타입-설계와-저수준-api-래퍼)
- [에러 모델](#에러-모델)
- [프레젠테이션 (MVI)](#프레젠테이션-mvi)
- [동기화 설계](#동기화-설계)
- [테스트 전략](#테스트-전략)
- [빌드와 실행](#빌드와-실행)
- [수정 전/후 비교](#수정-전후-비교)
- [기술 스택](#기술-스택)
- [설계 결정 기록 (ADR)](#설계-결정-기록-adr)
- [라이선스](#라이선스)

## 화면

스크린샷은 v1.0 시점에 촬영했습니다.

<table>
  <tr>
    <td align="center" width="33%"><img src="assets/1.png" width="220" alt="스플래시" /><br/><sub><b>스플래시</b></sub></td>
    <td align="center" width="33%"><img src="assets/2.png" width="220" alt="홈" /><br/><sub><b>홈 · 기록 목록</b></sub></td>
    <td align="center" width="33%"><img src="assets/11.png" width="220" alt="검색" /><br/><sub><b>검색</b></sub></td>
  </tr>
  <tr>
    <td align="center" width="33%"><img src="assets/4.png" width="220" alt="캘린더" /><br/><sub><b>캘린더</b></sub></td>
    <td align="center" width="33%"><img src="assets/5.png" width="220" alt="기분 통계" /><br/><sub><b>기분 · 감정 통계</b></sub></td>
    <td align="center" width="33%"><img src="assets/6.png" width="220" alt="사진 갤러리" /><br/><sub><b>사진 갤러리</b></sub></td>
  </tr>
  <tr>
    <td align="center" width="33%"><img src="assets/7.png" width="220" alt="기록 작성" /><br/><sub><b>기록 작성</b></sub></td>
    <td align="center" width="33%"><img src="assets/8.png" width="220" alt="기분 선택" /><br/><sub><b>기분 선택</b></sub></td>
    <td align="center" width="33%"><img src="assets/9.png" width="220" alt="카메라" /><br/><sub><b>카메라 · CameraX</b></sub></td>
  </tr>
  <tr>
    <td align="center" width="33%"><img src="assets/10.png" width="220" alt="기록 상세" /><br/><sub><b>기록 상세</b></sub></td>
    <td align="center" width="33%"><img src="assets/3.png" width="220" alt="설정" /><br/><sub><b>설정 · 테마/언어/계정</b></sub></td>
    <td align="center" width="33%"></td>
  </tr>
</table>

## 모듈 구조

```text
:app
:core:domain          Outcome, DataError, 코루틴 한정자          (JVM)
:core:presentation    UiText, 런타임 권한 요청                   (Android, Compose)
:core:designsystem    테마, 토큰, 아이콘, 공용 컴포넌트           (Android, Compose)
:core:camera          CameraSession (CameraX 래퍼)              (Android)
:feature:auth         api · impl:data
:feature:journal      api · impl:domain · impl:data · impl:presentation
:feature:settings     api · impl:domain · impl:data · impl:presentation
:feature:reminder     api · impl:data
```

아래 그래프는 각 모듈의 `build.gradle.kts`에 선언된 프로젝트 의존성입니다(`impl:presentation`의 `core:presentation`·`core:designsystem`은 컨벤션 플러그인이 추가). 그래프를 읽기 쉽게 하려고 `:app`은 뺐습니다. `:app`은 두 `impl:domain`을 제외한 모든 모듈을 직접 의존해 Hilt 그래프를 닫습니다.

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

| 모듈 | 담당 |
|---|---|
| `:app` | `LifeLogApplication`(Hilt, WorkManager `Configuration.Provider`, 디버그 전용 Timber), `MainActivity`(스플래시, edge-to-edge), `AppViewModel`(저장된 테마), 하단 내비게이션·FAB·앱 스낵바(`LifeLogApp`), `LifeLogNavHost`, 디스패처·`Clock` 바인딩 |
| `:core:domain` | `Outcome`/`RootError`/`DataError`, `@ApplicationScope`·`@IoDispatcher`·`@DefaultDispatcher` 한정자 |
| `:core:presentation` | `UiText`, `DataError.toUiText()`, `Permission`·`PermissionState`·`rememberPermissionRequester` |
| `:core:designsystem` | `LifeLogTheme`(라이트/다크 색, Pretendard 타이포그래피, 모양, 간격·톤 토큰), `LifeLogIcons`, `LifeLogCard`·`LifeLogScaffold`·`LifeLogSearchField`·`ConfirmDialog` 등 |
| `:core:camera` | `CameraSession` / `CameraXSession`, `CameraError` |
| `:feature:auth` | api: `Session`, `SessionObserver`, `SessionCommands`, `AuthError`, `GoogleIdToken` · impl:data: FirebaseAuth 기반 `FirebaseSession` |
| `:feature:journal` | 홈·캘린더·무드·갤러리·에디터·카메라 화면, Room 저장소, hanfts 검색 인덱스, Firestore 동기화 엔진과 워커. api: 라우트, `JournalCommands`, `JournalSyncScheduler` |
| `:feature:settings` | 테마·언어·계정·동기화·알림 설정. impl:domain의 `SignInWithGoogle`/`SignOut`이 로그인·로그아웃 절차를 조율. api: `SettingsRoute`, `ThemePreference`, `AppearanceObserver` |
| `:feature:reminder` | 매일 아침 알림. api: `ReminderSettings` · impl:data: AlarmManager 예약, 리시버, 알림 채널 |

빌드 설정은 `build-logic`의 컨벤션 플러그인이 맡습니다 → [build-logic/README.md](build-logic/README.md)

## 모듈 규칙

- **기능 단위로 나눈다.** 기능은 `api`와 `impl:*`로 나뉩니다. `api`에는 다른 기능이 써도 되는 것(라우트, 계약 인터페이스, 그 시그니처에 나오는 타입)만 두고, 구현은 `impl:domain` / `impl:data` / `impl:presentation`에 둡니다. 필요 없는 레이어는 만들지 않습니다(auth와 reminder에는 data만 있습니다).
- **다른 기능의 `impl`은 의존하지 않는다.** 기능 간 의존은 `api`를 통해서만 합니다. 실제 엣지는 `journal:impl:data → auth:api`(동기화가 세션을 확인), `settings:impl:* → auth:api, journal:api, reminder:api` 뿐입니다.
- **`api`는 `core:domain`과 다른 기능의 `api`만** 의존하는 순수 JVM 모듈입니다. Activity나 Context를 받을 수 없습니다.
- **core는 인프라만.** core 모듈은 기능을 모르고 비즈니스 지식이 없습니다. 무드의 아이콘·라벨·색 매핑은 디자인 시스템이 아니라 journal(`MoodPresentation.kt`)에 있습니다.
- **소유 기반 공유.** 두 기능이 쓰는 코드는 core로 "승격"하지 않고 그 개념을 소유한 기능의 `api`에 둡니다. 세션은 auth가, 동기화 명령은 journal이, 알림 켜기/끄기는 reminder가 소유합니다. DB·DataStore 파일도 소유 기능의 `impl:data`가 각자 가집니다(`journal.db`, `settings`, `reminder`).
- **만들지 않은 core 모듈.** Firestore를 쓰는 곳이 journal 하나뿐이라 `core:network`가 없고, DB와 DataStore는 각 기능이 소유하므로 `core:database`/`core:datastore`도 없습니다. Navigation 2에서는 그래프를 각 기능이 등록하므로 `core:navigation`도 필요 없습니다.
- **의존성 scope는 시그니처 기준.** 공개 시그니처에 타입이 나오면 `api`, 아니면 `implementation`입니다(예: `journal:api`는 `@Serializable` 라우트 때문에 `kotlinx-serialization-core`를 `api`로 노출).
- **`:app`만 모든 기능을 안다.** `:app`이 각 기능의 `impl`을 의존해 Hilt 그래프를 닫고, 기능 그래프 함수로 NavHost를 조립합니다.

## 타입 설계와 저수준 API 래퍼

최상위 타입은 역할에 맞게 고르고, 필요 없는 추상화는 만들지 않습니다.

| 형태 | 쓰는 곳 | 예 |
|---|---|---|
| 마커 interface | 에러 계층의 공통 상한 하나뿐 | `RootError` (`Outcome<D, E : RootError>`의 bound) |
| sealed interface | 닫힌 합 타입 | `Outcome`, `DataError`, `UiText`, `Session`, `JournalRoute`, 화면별 `*Action`, `GoogleSignInResult` |
| enum (`RootError` 구현) | 닫힌 에러 — 실제로 방출되는 케이스만 | `DataError.Network`/`Local`, `AuthError`, `CameraError`, `SignInError`, `SignOutError` |
| enum (값) | 닫힌 상수 | `Mood`(14개, `tone` 보유), `MoodTone`, `ThemePreference`, `AppLanguage`, `PermissionState` |
| interface (계약) | 기능 경계와 저장소 | `SessionObserver`/`SessionCommands`, `JournalCommands`, `JournalSyncScheduler`, `AppearanceObserver`, `ReminderSettings`, `JournalEntryRepository`, `AppearanceRepository` |
| interface (래퍼) | JVM 테스트에서 돌릴 수 없는 저수준 API | 아래 표 |
| value class | 원시 타입으로 두면 위험한 값 | `GoogleIdToken` — `toString()`을 마스킹해 이를 담은 data class(Action, 결과)의 `toString`으로 토큰이 새지 않게 함 |
| abstract class | 하위 타입이 상태를 공유하거나 프레임워크가 요구할 때만 | 직접 만든 베이스 클래스는 없음. 프레임워크가 요구하는 `JournalDatabase`(Room)와 `@Binds` 모듈(Hilt)만 abstract이고, 상속은 `RoomDatabase`·`CoroutineWorker`·`BroadcastReceiver` 같은 프레임워크 타입뿐 |

만들지 않은 것: `FlowUseCase`/`SuspendUseCase` 같은 베이스 클래스, `Mapper<A, B>` 인터페이스, 저장소에 위임만 하는 UseCase. 매퍼는 `mapper/`의 확장 함수이고, UseCase는 실제 절차가 있는 `SignInWithGoogle`과 `SignOut` 두 개뿐입니다.

저수준 API는 테스트나 격리에 이득이 있을 때만 감쌉니다.

| 저수준 API | 우리 타입 | 위치 | 이유 |
|---|---|---|---|
| CameraX + 사진 저장 | `CameraSession` / `CameraXSession` | `core:camera` | ViewModel이 CameraX를 모름, 바인딩을 화면 생명주기에 묶음, 페이크 하나로 VM 테스트. 촬영본은 임시 파일 → `keep`/`discard`, API 29+는 MediaStore `Pictures/LifeLog`, 26–28은 앱 전용 외부 저장소 |
| hanfts `SearchEngine` (JNI) | `JournalSearchIndex` / `HanFtsJournalSearchIndex` | `journal:impl:data` | 하나의 `Mutex`로 인덱스 빌드·쓰기·검색 직렬화, 저장소 테스트용 페이크 |
| Firestore | `RemoteJournalDataSource` / `FirestoreJournalDataSource` | `journal:impl:data` | 예외 → `DataError.Network`, 필드명을 고정한 명시적 Map 직렬화, 배치당 500회 쓰기 제한 준수, 동기화 엔진 테스트용 페이크 |
| WorkManager | `JournalSyncScheduler` / `WorkManagerJournalSyncScheduler` | `journal:api` / `impl:data` | settings가 WorkManager를 모름 |
| ContentResolver 영구 권한 | `ImageUriAccess` / `ContentResolverImageUriAccess` | `journal:impl:data` | 사진 URI 읽기 권한 유지·해제를 저장소와 동기화 엔진에서 테스트 가능하게 |
| FirebaseAuth | `FirebaseSession` (두 계약의 구현체) | `auth:impl:data` | Firebase 예외 → `AuthError`, `callbackFlow`로 세션 관찰 |
| Credential Manager | `rememberGoogleSignInRequester` | `settings:impl:presentation` | Activity가 필요한 계정 선택을 Root에서 처리하고 VM은 `GoogleSignInResult`만 받음 |
| AppCompatDelegate 로케일 | `DataStoreAppearanceRepository` 내부 | `settings:impl:data` | 저장소가 이미 테스트 경계라 별도 인터페이스를 만들지 않음 |
| AlarmManager | `AlarmManagerReminderScheduler` + 순수 함수 `nextReminderTriggerAt` | `reminder:impl:data` | 다음 알림 시각 계산은 단위 테스트, 예약은 exact 허용 시 exact, 아니면 inexact |
| 런타임 권한 | `rememberPermissionRequester` + `PermissionState` 4-상태 | `core:presentation` | 처음 요청 전/거부/영구 거부/허용을 구분, 결과를 VM State에 두어 회전에도 유지 |
| 시간 | `java.time.Clock` 주입 | `:app` `TimeModule` | 표준 타입이라 래퍼 없음. `LocalDate.now()`·`System.currentTimeMillis()`를 직접 부르지 않아 테스트에서 시각 고정 |

## 에러 모델

- 예상 가능한 실패는 `Outcome<D, E : RootError>`(`Success` / `Failure`)로 반환합니다. `kotlin.Result`와 이름이 겹치지 않게 `Outcome`이라 했고, `map`·`flatMap`·`mapError`·`fold`·`getOrNull`·`onSuccess`·`onFailure`·`asEmptyOutcome` 헬퍼가 있습니다.
- 예외는 그 API를 소유한 레이어가 잡아 닫힌 enum으로 바꿉니다: Room → `DataError.Local`, Firestore → `DataError.Network`, FirebaseAuth → `AuthError`, CameraX → `CameraError`. 가능한 한 구체적인 예외 타입만 잡고, suspend 코드에서 `Exception`을 넓게 잡을 때는 먼저 `currentCoroutineContext().ensureActive()`를 호출해 코루틴 취소를 삼키지 않습니다.
- 기능 경계를 넘을 때는 그 기능의 언어로 다시 매핑합니다. 예: `SignInWithGoogle`은 `AuthError`를 `SignInError`로 바꾸고, 로그인은 됐지만 기록 복원이 실패한 경우를 `RESTORE_FAILED`로 따로 알립니다.
- UI는 에러를 `UiText`(문자열 리소스)로 매핑해 보여 주고, 예외 메시지나 서버 메시지는 화면·로그 어디에도 내보내지 않습니다. 로그에는 타입화된 에러 값만 남깁니다.

→ [ADR 0002](docs/decisions/0002-typed-errors-with-outcome.ko.md)

## 프레젠테이션 (MVI)

- 화면마다 `XState`(`@Immutable` data class) / `XAction`(sealed interface) / `XViewModel` / `XScreen.kt`(Root + Screen + 상태별 Preview)를 둡니다.
- `XRoot`는 ViewModel을 얻고 상태를 수집해 내비게이션·권한 요청·스낵바처럼 Activity나 NavController가 필요한 일을 처리합니다. `XScreen`은 상태와 `onAction`만 받는 순수 composable입니다.
- 상태는 저장소 Flow(`.catch`로 에러를 상태로 바꿈)와 VM의 private `MutableStateFlow`를 `combine`해 `stateIn(WhileSubscribed(5_000))`으로 만듭니다. `init {}`에서 비동기 작업을 시작하지 않습니다.
- **단발성 동작도 State입니다.** 스낵바 메시지(`userMessage`), 저장 후 화면 닫기(`finishMessage`), 카메라 열기(`isCameraRequested`), 권한·계정 선택 요청(`is…RequestPending`)은 State 필드이고, Root가 처리한 뒤 비우는 Action(`OnMessageShown`, `OnCameraOpened` 등)을 보냅니다. `Channel` 이벤트는 쓰지 않습니다. → [ADR 0003](docs/decisions/0003-one-off-ui-events-as-state.ko.md)
- 텍스트 입력은 VM이 가진 `TextFieldState`이고, 에디터 초안(제목·내용·무드·날짜·사진)은 `SavedStateHandle`에 저장돼 프로세스가 종료돼도 복원됩니다.
- 라우트 인자는 Root가 받아 Hilt assisted factory로 VM에 넘깁니다(`EditorViewModel.Factory`).
- 화면을 떠나도 끝나야 하는 작업(로그인·로그아웃 절차)은 UseCase가 `@ApplicationScope`에서 실행하고, 호출한 VM은 결과만 기다립니다.

## 동기화 설계

journal 기록은 **오프라인 우선**입니다. Room DB(`journal.db`)가 유일한 진실 공급원이고, 화면은 Room Flow만 관찰합니다. Firestore는 로그인한 사용자의 클라우드 사본입니다.

- **dirty 플래그** — 저장·삭제는 로컬에만 쓰고 행을 미동기화(`isSynced = false`)로 표시합니다. 삭제는 바로 지우지 않고 툼스톤(`isDeleted = true`)으로 남겨 두었다가 클라우드에 반영된 뒤 지웁니다.
- **push → pull 순서** — `JournalSyncEngine.syncNow()`는 삭제 push → 변경 push → pull 순으로 실행합니다. pull은 워터마크(사용자별, Room의 `SyncStateEntity`)가 없으면 전체를, 있으면 워터마크에서 60초를 뺀 시점 이후의 변경분과 툼스톤을 가져옵니다. 워터마크는 pull이 성공했을 때만 전진합니다.
- **하나의 Mutex** — `JournalSyncEngine`은 `@Singleton`이고 `syncNow`·`pushPendingChanges`·`clearLocalData`가 같은 `Mutex`를 잡습니다. 백그라운드 동기화, 로그아웃 전 업로드, 로그아웃 후 삭제가 서로 끼어들지 않습니다.
- **미전송 수정 보호** — 충돌은 기존 앱처럼 "로컬 dirty 행은 절대 덮어쓰지 않고, 그 외에는 클라우드가 이김"입니다. 저장은 엔진의 락을 잡지 않으므로 이 규칙을 DB 트랜잭션으로 지킵니다.
  - pull 결과는 `JournalEntryDao.upsertPulled`(`@Transaction`)가 같은 트랜잭션 안에서 dirty 여부를 확인하고 dirty가 아닌 행만 씁니다. pull 도중 저장한 수정도 남습니다.
  - 다른 기기에서 삭제된 행은 `hardDeleteSynced`가 여전히 synced인 행만 지웁니다.
  - push 후 synced 표시는 `updatedAt`이 push한 값과 같을 때만 합니다(`markSyncedIfUnchanged`). push 도중 다시 수정된 행은 dirty로 남아 다음에 다시 올라갑니다.
- **사진** — 이미지 파일은 동기화하지 않으므로, pull한 기록은 이 기기가 이미 가진 사진 URI를 유지합니다. 영구 읽기 권한은 더 이상 어떤 기록도 참조하지 않을 때만 해제합니다.
- **주기 동기화** — `WorkManagerJournalSyncScheduler`가 unique periodic work(`journal-periodic-sync`, 3시간, 비종량제 네트워크, 지수 백오프, `ExistingPeriodicWorkPolicy.UPDATE`)를 등록합니다. `JournalSyncWorker`(`@HiltWorker`)는 `JournalCommands.syncNow()`만 호출하고, 일시적 실패(`NO_INTERNET`, `REQUEST_TIMEOUT`)만 최대 3번 재시도합니다. 로그인하지 않았으면 아무것도 하지 않고 성공합니다.
- **로그인** (`SignInWithGoogle`) — `signInWithGoogle` → `syncNow`(이 기기에 워터마크가 없으니 전체 pull) → `schedulePeriodicSync`. pull이 실패해도 로그인은 유지하고 주기 동기화가 나중에 가져옵니다.
- **로그아웃** (`SignOut`) — 10초 안에 `pushPendingChanges`가 성공해야만 진행합니다(실패·타임아웃이면 로그인 상태 그대로 중단). 이후 `cancelSync` → `signOut` → `clearLocalData`(기록, 워터마크, 검색 인덱스, 사진 권한 정리) 순입니다.
- **백업** — `journal.db`는 기기 백업에서 제외합니다. 워터마크가 데이터와 같은 DB에 있으므로 "워터마크만 복원돼 증분 pull이 데이터를 건너뛰는" 상황이 생기지 않습니다. 기록은 로그인 후 클라우드에서 복원됩니다.

Firestore 경로·필드명·무드 저장 값(`"기쁨"` 같은 한글 키)은 기존 앱과 호환됩니다.

## 테스트 전략

- **단위 테스트 480개** — JUnit 6(Jupiter) + AssertK + Turbine + kotlinx-coroutines-test. 컨벤션 플러그인이 모든 모듈에 추가합니다. 목 라이브러리는 쓰지 않고 페이크만 씁니다. 이름은 `subject_condition_expectedResult` 형식입니다.
- **페이크 위치** — 페이크는 그것이 구현하는 인터페이스의 패키지에, 쓰는 모듈의 test 소스셋에 둡니다. 두 모듈 이상이 쓰는 `feature:auth:api`·`feature:journal:api` 계약의 페이크(`FakeSessionObserver`, `FakeSessionCommands`, `FakeJournalCommands`, `FakeJournalSyncScheduler`)는 `java-test-fixtures`로 공유합니다.
- **무엇을 테스트하나** — ViewModel(모든 화면), 동기화 엔진(충돌·툼스톤·워터마크·락), 워커 결과 매핑, 저장소, 매퍼와 Firestore 문서 변환, 로그인·로그아웃 UseCase(타임아웃은 가상 시간), 다음 알림 시각 계산, DataStore 데이터 소스, `GoogleIdToken`의 마스킹.
- **기기 테스트 51개** — in-memory Room으로 DAO·저장소 통합(트랜잭션 보호 포함), `WorkManagerTestInitHelper`로 주기 동기화 예약, Firestore 예외 매핑, 사진 URI 권한, Compose v2 테스트 규칙(`androidx.compose.ui.test.junit4.v2.createComposeRule`)으로 에디터 → 카메라 → 에디터 결과 전달.

```bash
./gradlew test                                  # 모든 단위 테스트 (Android 모듈은 debug 변형)
./gradlew :feature:journal:impl:data:test       # 모듈 하나
./gradlew connectedDebugAndroidTest             # 기기 테스트 (에뮬레이터/기기 필요)
```

## 빌드와 실행

**준비물**

- Gradle을 실행할 JDK 17 이상(CI는 JDK 25). 모든 모듈의 바이트코드 타깃은 17입니다.
- Android SDK: compileSdk 37, targetSdk 36, minSdk 26.
- **`app/google-services.json`** — Firebase 프로젝트에서 받은 파일이 있어야 빌드됩니다(gitignore 대상). Google 로그인 웹 클라이언트 ID도 이 파일에서 읽습니다(`google-services` 플러그인이 만드는 `R.string.default_web_client_id`). 그래서 Firebase Authentication에서 Google 로그인을 켠 뒤 받은 파일이어야 로그인이 동작합니다. `local.properties`에 따로 넣을 키는 없습니다.

**명령**

```bash
./gradlew assembleDebug        # 디버그 APK
./gradlew installDebug         # 연결된 기기에 설치
./gradlew spotlessApply        # ktlint 포맷 + 라이선스 헤더
./gradlew spotlessCheck lintDebug test assembleDebug   # CI와 같은 검사
```

**CI** (`.github/workflows/Build.yml`) — PR과 `main` push마다 JDK 25로 `spotlessCheck` → `lintDebug` → `test` → `assembleDebug` → `assembleDebugAndroidTest`(기기 테스트가 컴파일되는지 확인)를 실행합니다. `google-services.json`은 저장소 secret에서 만듭니다.

## 수정 전/후 비교

재작성 전 코드: [`v1.0-legacy`](https://github.com/M1n9yu23/LifeLog-Compose-Clean-Architecture/tree/v1.0-legacy)

| 항목 | v1.0 | 현재 |
|---|---|---|
| 모듈 구조 | 레이어형 공유 모듈(`core:data`에 DB·DataStore·FTS·디스패처, `core:domain`에 모든 기능의 모델·저장소), `core:model`·`core:common`·`core:testing`, `:auth`·`:sync`·`:notifications`, 화면별 feature 6개, `:native` | 기능별 `api`/`impl`(auth, journal, settings, reminder), core는 인프라만(domain, presentation, designsystem, camera) |
| 기능 분할 | home/calendar/mood/photo/memo가 같은 테이블을 각자 다른 모듈에서 조회, 무드 표현 매핑이 6곳에 복사 | `feature:journal` 하나에 화면별 패키지, 무드 표현은 `MoodPresentation.kt` 한 곳 → [ADR 0004](docs/decisions/0004-journal-as-a-single-feature.ko.md) |
| 도메인 | UseCase 26개 중 25개가 위임만 함, `FlowUseCase` 등 베이스 클래스, 문자열 타입 무드 | 실제 절차가 있는 UseCase 2개, `Mood`/`MoodTone` enum |
| 에러 처리 | `kotlin.Result`·`runCatching`(코루틴 취소도 삼킴), `localizedMessage`를 화면에 노출, 에러 삼킴 | `Outcome` + 닫힌 enum 에러, `UiText` 매핑, 취소 전파 |
| 단발성 이벤트 | `Channel` 이벤트(Memo/Camera/Settings) | State 필드 + 비우는 Action |
| 설정 화면 | UseCase 13개와 로그인·로그아웃 절차를 가진 ViewModel, Activity를 붙잡는 싱글톤 `ActivityProvider` | 절차는 `SignInWithGoogle`/`SignOut`(`@ApplicationScope`), 계정 선택은 Root의 Credential Manager 요청기 |
| 저수준 API | CameraX·Firestore·FirebaseAuth·WorkManager·AlarmManager·ContentResolver를 직접 호출, 시계·디스패처 하드코딩 | 테스트 경계가 필요한 곳만 인터페이스로 감쌈, `Clock`·디스패처 주입 |
| 알림 권한 | 앱 시작 시 요청, 거부하면 실행할 때마다 설정 이동 다이얼로그 | 설정의 "매일 기록 알림" 토글(기본 꺼짐)을 켤 때 요청, 영구 거부면 "설정 열기" 버튼만 |
| 테스트 | JUnit 4 + mockk | JUnit 6 + AssertK + Turbine + 페이크, 단위 480개·기기 51개 |
| 로깅 | `android.util.Log` | Timber, 디버그 빌드에서만 |
| 툴체인 | Gradle 8.13, AGP 8.13.0, Kotlin 2.2.21, CI JDK 21 | Gradle 9.9.3, AGP 9.5.3, Kotlin 2.4.21, CI JDK 25 |

**고친 버그**

- 홈과 갤러리의 `text_empty_body` 리소스 이름 충돌 → 화면 접두어 키(`home_empty_body`, `gallery_empty_body`)
- 다크 모드에서 `LifeLogCard`가 라이트 색으로 고정 → 테마 `surface` 기본값
- `Typography`에 `titleMedium`이 없어 일부 텍스트의 폰트가 다름 → 전체 타입 스케일 정의
- 새 기록에도 삭제 메뉴 표시 → 새 기록에서는 숨김
- 기록을 불러오지 못하면 조용히 새 기록으로 전환 → 메시지를 보여 주고 에디터를 닫음
- 캘린더가 에러 시 빈 화면 → 에러 상태 표시
- Firestore 삭제 배치가 500회 쓰기 제한을 넘을 수 있음 → 제한에 맞게 배치 분할
- push 도중 수정된 행이 synced로 표시돼 수정이 업로드되지 않음 → `updatedAt`이 같을 때만 synced 표시
- pull 도중 저장한 수정이 클라우드 사본으로 덮어써짐 → dirty 확인과 쓰기를 한 트랜잭션으로
- 로그아웃 상태에서도 주기 동기화 예약 → 로그인할 때만 예약, 로그아웃 시 취소
- 기기 백업 복원 시 워터마크만 살아남아 증분 pull이 데이터를 놓침 → 워터마크를 Room에 두고 DB 전체를 백업에서 제외
- API 26–28에서 요청하지 않은 저장소 권한으로 MediaStore에 쓰다 실패 → 앱 전용 외부 저장소에 저장
- 알림을 눌러도 아무 동작 없음 → 앱 실행 인텐트 연결
- 사용하지 않는 `:native` 모듈 → 삭제(검색은 Maven Central의 hanfts 사용)

## 기술 스택

| 분류 | 내용 |
|---|---|
| 언어·빌드 | Kotlin 2.4.21, Gradle 9.9.3, AGP 9.5.3, KSP 2.3.14, 컨벤션 플러그인(`build-logic`), 버전 카탈로그 |
| UI | Jetpack Compose (BOM 2026.11.01), Material 3, Navigation Compose 2.10.2 (type-safe 라우트), Core Splashscreen 1.2.0, Coil 3.6.3 |
| 아키텍처 | 기능 기반 모듈(api/impl), MVI, Lifecycle 2.11.1 |
| 비동기 | Kotlin Coroutines 1.11.0, Flow |
| DI | Hilt 2.60.1, AndroidX Hilt 1.4.0 (ViewModel·Worker) |
| 로컬 저장소 | Room 2.8.5, DataStore Preferences 1.3.0 |
| 검색 | [hanfts](https://github.com/M1n9yu23/hanfts) 2.0.0 |
| 인증·동기화 | Firebase BOM 35.2.0 (Auth, Firestore), Credential Manager 1.6.0, Google ID 1.2.1 |
| 백그라운드 | WorkManager 2.12.0, AlarmManager, App Startup 1.2.0 |
| 카메라 | CameraX 1.7.0 (`camera-compose` 뷰파인더) |
| 직렬화 | kotlinx.serialization 1.13.0 |
| 로깅 | Timber 5.0.1 |
| 테스트 | JUnit 6.1.3, AssertK 0.28.1, Turbine 1.2.1, AndroidX Test, Room·WorkManager 테스트 도구 |
| 코드 품질 | Spotless 8.12.0 + ktlint 1.8.0, Android Lint, GitHub Actions |

## 설계 결정 기록 (ADR)

되돌리기 어려운 결정은 [MADR](https://adr.github.io/madr/) 형식으로 `docs/decisions/`에 기록합니다. 영어와 한국어 두 판이 있습니다.

| ID | 결정 |
|---|---|
| 0001 | [기능 단위 모듈 분할과 인프라 전용 core](docs/decisions/0001-feature-based-modules-with-infrastructure-only-core.ko.md) |
| 0002 | [예상 가능한 실패를 타입이 있는 `Outcome`으로 반환](docs/decisions/0002-typed-errors-with-outcome.ko.md) |
| 0003 | [단발성 UI 이벤트를 화면이 소비하고 비우는 State로 모델링](docs/decisions/0003-one-off-ui-events-as-state.ko.md) |
| 0004 | [다섯 개의 기록 화면을 하나의 `journal` 기능으로 유지](docs/decisions/0004-journal-as-a-single-feature.ko.md) |
| 0005 | [타입 안전 라우트와 기능별 그래프 함수로 Navigation 2 유지](docs/decisions/0005-keep-navigation-2.ko.md) |
| 0006 | [Google ID 토큰을 마스킹된 value class로 auth api에 전달](docs/decisions/0006-google-id-token-type-in-auth-api.ko.md) |

전체 목록: [index.ko.md](docs/decisions/index.ko.md) · [index.md (English)](docs/decisions/index.md)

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
