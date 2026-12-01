---
status: accepted
date: 2026-11-29
---

# 타입 안전 라우트와 기능별 그래프 함수로 Navigation 2 유지

## 배경과 문제

앱은 하단 탭 네 개(홈, 캘린더, 무드, 갤러리), 에디터, 에디터가 여는 카메라, 설정 사이를
이동합니다. v1.0은 Navigation Compose 2를 썼습니다. Navigation 3은 더 새로운 선택지로, 앱이
백 스택을 키 목록으로 직접 소유하고 entry provider로 화면을 찾습니다. 모듈화된 앱에서는 보통
공유 navigator를 담은 `core:navigation` 모듈이 필요합니다. 이번 재작성은 모듈 구조를 바꾸는데
(ADR 0001), 내비게이션 라이브러리도 바꿔야 하는가?

## 결정 요인

- 재작성의 초점을 구조와 정확성에 둔다. 사용자가 보는 내비게이션은 바뀌지 않는다.
- 기능은 서로의 화면을 모른 채 자기 목적지를 등록해야 한다.
- 라우트는 타입 안전해야 하고 클래스를 옮겨도 바뀌지 않아야 한다.
- 에디터는 카메라가 찍은 사진을 받아야 한다.

## 검토한 선택지

- `core:navigation` 모듈과 함께 Navigation 3으로 전환한다.
- 기능별 그래프 함수로 Navigation 2(2.10, 타입 안전 라우트)를 유지한다.

## 결정

"기능별 그래프 함수로 Navigation 2 유지"를 선택했습니다. 앱의 내비게이션은 평평한 탭 집합과
그 위에 쌓이는 화면 두 개가 전부이고, Navigation 3이 쉽게 만들어 줄 멀티 페인 레이아웃이나
특수한 백 스택 로직이 없습니다. 전환하면 모듈이 하나 늘고 모든 화면의 진입점이 바뀌지만
사용자가 얻는 것은 없습니다.

- 라우트는 기능 `api`의 `@Serializable` 타입이고 `@SerialName`을 고정합니다(`journal.home`,
  `journal.editor`, `settings` 등). 클래스를 옮겨도 저장되는 라우트 문자열이 바뀌지 않습니다.
  `EditorRoute(entryId: String?)`는 인자를 담습니다.
- 각 `impl:presentation`은 목적지를 등록하는 `NavGraphBuilder` 확장 함수(`journalGraph`,
  `settingsGraph`)를 노출합니다. `:app`이 `LifeLogNavHost`에서 이를 조립하고, 기능 간 이동은
  `LifeLogAppState`(`navigateToEditor`, `navigateToSettings`, 상태를 보존하는 탭 전환)가 맡습니다.
- 그래프 함수가 `NavGraphBuilder`와 `NavController`를 받으므로 `android.feature` 컨벤션
  플러그인이 `navigation-compose`를 `api` 의존성으로 노출합니다.
- 한 기능만 여는 목적지는 internal로 둡니다. 카메라는 에디터만 열기 때문에 `CameraRoute`는
  `journal:impl:presentation`에 `internal`로 선언합니다.
- 카메라는 에디터의 백 스택 엔트리로 사진을 돌려줍니다. `previousBackStackEntry.savedStateHandle`에
  `CAPTURED_PHOTO_KEY`로 URI를 쓰고 pop합니다. journal 그래프가 에디터 엔트리에서 그 키를
  수집해 `EditorRoot`에 넘기고, Root는 `OnPhotoCaptured`를 보낸 뒤 키를 지웁니다. Hilt
  ViewModel의 `SavedStateHandle`은 엔트리의 것과 다른 인스턴스라서 키를 그래프에서 읽습니다.
- pop은 "이 엔트리가 맨 위에 있을 때만" 확인을 거쳐, 두 번 탭하거나 늦게 온 콜백이 아래 화면을
  닫지 않게 합니다.
- `core:navigation` 모듈은 없습니다. 이동을 위해 기능끼리 공유할 것이 없습니다.

### 결과

- 좋은 점: 기능의 내비게이션은 앱이 호출하는 함수 하나이고, 카메라 라우트는 어떤 공개 API에도
  속하지 않습니다.
- 좋은 점: 에디터 → 카메라 → 에디터 결과 전달을 Compose 기기 테스트
  (`EditorCameraNavigationTest`)로 검증합니다.
- 나쁜 점: 카메라 결과가 타입 있는 결과가 아니라 `SavedStateHandle`의 문자열 키를 씁니다. 키는
  `internal const` 하나로 한 곳에 둡니다.
- 나쁜 점: `navigation-compose` 타입이 모든 presentation 모듈의 공개 API에 드러납니다.
- 중립: 나중에 Navigation 3으로 옮기더라도 그래프 함수와 `:app` 안에서 끝납니다. 라우트는 이미
  각 기능 `api`의 직렬화 가능한 타입입니다.

## 참고

적응형 멀티 페인 레이아웃이나 Navigation 3이 직접 모델링하는 백 스택 로직이 필요해지면 다시
검토합니다.
