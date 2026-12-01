---
status: accepted
date: 2026-11-29
---

# Navigation 2를 유지하고 기능별 그래프 함수로 등록

## 배경과 문제

앱은 하단 탭 네 개(홈, 캘린더, 무드, 갤러리), 에디터, 에디터가 여는 카메라, 설정 사이를
오갑니다. v1.0은 Navigation Compose 2를 썼습니다.

더 새로운 선택지로 Navigation 3이 있습니다. 앱이 백 스택을 키 목록으로 직접 갖고 entry
provider로 화면을 찾는 방식이라, 모듈화된 앱에서는 보통 공유 navigator를 담은
`core:navigation` 모듈이 생깁니다. 이번에 모듈 구조를 바꾸면서(ADR 0001) 내비게이션
라이브러리까지 바꿀지 정해야 했습니다.

## 결정 요인

- 이번 작업의 목적은 구조와 정확성이고, 사용자가 보는 화면 이동은 그대로임
- 기능은 서로의 화면을 몰라도 자기 목적지를 등록할 수 있어야 함
- 라우트는 타입 안전해야 하고, 클래스를 옮겨도 바뀌지 않아야 함
- 에디터는 카메라로 찍은 사진을 받아야 함

## 검토한 선택지

- `core:navigation` 모듈을 만들고 Navigation 3으로 전환.
- Navigation 2(2.10, 타입 안전 라우트)를 유지하고 기능마다 그래프 함수를 둠.

## 결정

Navigation 2를 유지하고 기능마다 그래프 함수를 두기로 했습니다. 이 앱의 화면 이동은 평평한 탭
몇 개와 그 위에 쌓이는 화면 두 개가 전부입니다. Navigation 3이 편하게 해 줄 멀티 페인
레이아웃이나 특별한 백 스택 처리가 없습니다. 바꾸면 모듈이 하나 늘고 모든 화면의 진입점이
바뀌지만, 사용자 입장에서 달라지는 것은 없습니다.

- 라우트는 기능 `api`에 있는 `@Serializable` 타입이고 `@SerialName`을 고정합니다(`journal.home`,
  `journal.editor`, `settings` 등). 클래스를 옮겨도 저장되는 라우트 문자열은 그대로입니다.
  `EditorRoute(entryId: String?)`는 인자를 담습니다.
- 각 `impl:presentation`은 목적지를 등록하는 `NavGraphBuilder` 확장 함수(`journalGraph`,
  `settingsGraph`)를 공개합니다. `:app`의 `LifeLogNavHost`가 이 함수들을 모으고, 기능 사이의
  이동은 `LifeLogAppState`(`navigateToEditor`, `navigateToSettings`, 탭 상태를 유지하는 탭
  전환)가 맡습니다.
- 그래프 함수가 `NavGraphBuilder`와 `NavController`를 받기 때문에, `android.feature` 컨벤션
  플러그인이 `navigation-compose`를 `api` 의존성으로 노출합니다.
- 한 기능 안에서만 여는 목적지는 internal로 둡니다. 카메라는 에디터만 열기 때문에
  `CameraRoute`는 `journal:impl:presentation`에 `internal`로 선언합니다.
- 카메라는 에디터의 백 스택 엔트리로 사진을 돌려줍니다. `previousBackStackEntry.savedStateHandle`에
  `CAPTURED_PHOTO_KEY`로 URI를 쓰고 pop합니다. journal 그래프가 에디터 엔트리에서 그 키를
  수집해 `EditorRoot`에 넘기고, Root는 `OnPhotoCaptured`를 보낸 뒤 키를 지웁니다. Hilt
  ViewModel의 `SavedStateHandle`은 엔트리의 것과 다른 인스턴스라서, 키는 ViewModel이 아니라
  그래프에서 읽습니다.
- 화면은 자기 엔트리가 아직 맨 위에 있을 때만 pop합니다. 두 번 탭하거나 콜백이 늦게 와도 아래
  화면이 닫히지 않습니다.
- `core:navigation` 모듈은 없습니다. 화면 이동을 위해 기능끼리 공유할 것이 없습니다.

### 결과

좋은 점

- 기능의 내비게이션은 앱이 호출하는 함수 하나이고, 카메라 라우트는 어떤 공개 API에도 들어가지
  않습니다.
- 에디터에서 카메라로 갔다가 결과를 들고 돌아오는 흐름을 Compose 기기 테스트
  (`EditorCameraNavigationTest`)로 확인합니다.

나쁜 점

- 카메라 결과가 타입 있는 값이 아니라 `SavedStateHandle`의 문자열 키로 전달됩니다. 키는
  `internal const` 하나로 한 곳에만 둡니다.
- 모든 presentation 모듈의 공개 API에 `navigation-compose` 타입이 드러납니다.

나중에 Navigation 3으로 옮기더라도 그래프 함수와 `:app` 안에서 끝납니다. 라우트는 이미 각 기능
`api`의 직렬화 가능한 타입입니다.

## 참고

적응형 멀티 페인 레이아웃이나 Navigation 3이 직접 다루는 백 스택 처리가 필요해지면 다시
검토합니다.
