---
status: accepted
date: 2026-11-29
---

# 기능 단위 모듈 분할과 인프라 전용 core

## 배경과 문제

v1.0까지 앱은 레이어 단위로 나뉘어 있었습니다. `core:data`가 Room DB, DataStore, 전문 검색,
디스패처 바인딩을 모두 가졌고, `core:domain`에는 모든 기능의 모델·저장소·UseCase가 있었으며,
`core:model`은 공유 UI 모델을, `core:designsystem`은 무드 아이콘과 색 때문에 `core:domain`을
의존했습니다. 기능 성격의 모듈(`:auth`, `:sync`, `:notifications`)과 화면 모듈 6개가 그 옆에
있었습니다. 기능 하나를 고쳐도 공유 레이어 모듈을 건드려야 했고, 한 화면이 다른 기능의 데이터에
손대는 것을 빌드가 막지 못했습니다. 다시 작성하는 앱을 어떻게 나눌 것인가?

## 결정 요인

- 기능 하나의 변경은 그 기능의 모듈 안에서 끝나야 한다.
- 기능 간 의존은 적고 명시적이며 빌드가 검사해야 한다.
- 공유 모듈에 비즈니스 지식이 쌓이지 않아야 한다.
- 각 모듈은 의존하는 계약의 페이크만으로 독립적으로 테스트할 수 있어야 한다.

## 검토한 선택지

- 레이어 모듈(`core:data`, `core:domain`, `core:model`)을 유지하며 정리한다.
- 기능 모듈을 `api`와 `impl:*`로 나누고 core는 인프라로 한정한다.
- `api`/`impl` 분리 없이 기능당 모듈 하나를 둔다.

## 결정

"기능 모듈을 `api`와 `impl:*`로 나누고 core는 인프라로 한정"을 선택했습니다. 누가 무엇에
의존할 수 있는지를 빌드가 강제하는 유일한 선택지이기 때문입니다.

규칙:

- 기능은 `feature:<name>:api`와 필요한 `impl` 레이어(`impl:domain`, `impl:data`,
  `impl:presentation`)로 구성합니다. `auth`와 `reminder`는 `impl:data`만 있습니다.
- `api`는 라우트, 계약 인터페이스, 그 시그니처에 나오는 타입만 담는 순수 JVM 모듈이고
  `core:domain`과 다른 기능의 `api`만 의존합니다.
- 다른 기능의 `impl`은 어느 모듈도 의존하지 않습니다. 기능 간 엣지는
  `journal:impl:data → auth:api`(동기화가 세션을 확인)와
  `settings:impl:* → auth:api, journal:api, reminder:api`뿐입니다.
- core는 기능을 모르는 인프라입니다: `core:domain`(`Outcome`, `DataError`, 코루틴 한정자),
  `core:presentation`(`UiText`, 권한 요청), `core:designsystem`(테마, 토큰, 아이콘, 컴포넌트),
  `core:camera`(CameraX 래퍼).
- 공유는 "승격"이 아니라 소유로 합니다. 두 기능이 쓰는 코드는 그 개념을 소유한 기능의 `api`에
  둡니다(세션은 `auth`, 동기화 명령은 `journal`, 알림 토글은 `reminder`). 저장소 파일은 각
  기능의 `impl:data`가 소유합니다.
- `impl` 모듈은 `:app`만 의존하며, `:app`이 Hilt 그래프를 닫고 내비게이션을 조립합니다.
- 담을 것이 없는 모듈은 만들지 않습니다. Firestore는 journal만 쓰고 `journal:impl:data`에서
  감싸므로 `core:network`가 없습니다. DB와 DataStore 파일은 모두 한 기능에 속하므로
  `core:database`·`core:datastore`도 없습니다. Navigation 2에서는 각 기능이 자기 그래프를
  등록하므로 `core:navigation`도 없습니다(ADR 0005).

### 결과

- 좋은 점: 한 기능의 저장소·동기화·화면을 다른 기능과 무관하게 바꿀 수 있고, 기능 간 `impl`
  의존은 빌드가 거부합니다.
- 좋은 점: `api`의 계약이 작은 인터페이스라 그 페이크를 `java-test-fixtures`로 공유합니다
  (`FakeSessionCommands`, `FakeJournalCommands` 등).
- 좋은 점: 무드 표현이 디자인 시스템에서 무드를 아는 유일한 기능인 journal로 옮겨졌습니다.
- 나쁜 점: 모듈(`:app` 외 16개)과 빌드 파일이 늘어납니다. `build-logic`의 컨벤션 플러그인으로
  빌드 파일을 몇 줄로 유지합니다.
- 나쁜 점: 다른 기능이 새로 필요로 하는 타입은 import로 끝나지 않고 `api`로 의도적으로 옮겨야
  합니다.
- 중립: `reminder`처럼 자기 화면이 없는 기능도 기능입니다. 토글은 settings에 있고
  `ReminderSettings`를 호출합니다.

### 확인 방법

`settings.gradle.kts`에 모듈 목록이, 각 모듈의 `build.gradle.kts`에 프로젝트 의존성이
있습니다. `./gradlew :app:assembleDebug`가 `:app`이 닫는 Hilt 그래프를 검증합니다.

## 참고

- 다섯 개의 journal 화면을 기능 다섯 개가 아닌 하나로 둔 이유는 ADR 0004에 있습니다.
- `core:navigation`이 없는 이유는 ADR 0005에 있습니다.
