---
status: accepted
date: 2026-11-29
---

# 기능 단위 모듈 분리와 인프라 전용 core

## 배경과 문제

v1.0은 레이어 단위로 모듈을 나눴습니다. `core:data`에 Room DB, DataStore, 전문 검색, 디스패처
바인딩이 모여 있었고, `core:domain`에는 모든 기능의 모델과 저장소, UseCase가 있었습니다. 무드
아이콘과 색이 `core:domain`에 있어서 `core:designsystem`도 `core:domain`을 의존했고, 공유 UI
모델은 `core:model`에 있었습니다. 그 옆에 화면 모듈 여섯 개와 `:auth`, `:sync`,
`:notifications`가 있었습니다.

기능 하나를 고쳐도 공유 모듈을 건드려야 했고, 한 화면이 다른 기능의 데이터를 읽어도 빌드는
막지 못했습니다. 다시 작성하면서 모듈을 어떻게 나눌지 정해야 했습니다.

## 결정 요인

- 기능 하나를 고치면 그 기능의 모듈 안에서 끝나야 함
- 기능 사이의 의존은 적어야 하고, 빌드가 검사해야 함
- 공유 모듈에 비즈니스 로직이 쌓이지 않아야 함
- 모듈마다 의존하는 계약의 페이크만으로 테스트할 수 있어야 함

## 검토한 선택지

- 레이어 모듈(`core:data`, `core:domain`, `core:model`)을 유지하고 정리. 고칠 양은 가장
  적지만, 기능이 늘수록 공유 모듈도 커지고 다른 기능의 데이터에 손대는 것을 여전히 빌드가 막지
  못합니다.
- 기능마다 `api`와 `impl:*` 모듈로 나누고 core는 인프라만 둠.
- `api`/`impl` 구분 없이 기능당 모듈 하나. 모듈 수는 적지만, 다른 기능의 계약만 필요한 기능도
  그 기능의 구현 전체를 의존하게 됩니다.

## 결정

기능마다 `api`와 `impl:*`로 나누고 core에는 인프라만 두기로 했습니다. 누가 무엇을 의존할 수
있는지를 빌드가 강제하는 선택지는 이것뿐입니다.

- 기능은 `feature:<name>:api`와 필요한 `impl` 레이어(`impl:domain`, `impl:data`,
  `impl:presentation`)로 이뤄집니다. `auth`와 `reminder`에는 `impl:data`만 있습니다.
- `api`는 라우트, 계약 인터페이스, 그 시그니처에 나오는 타입만 담는 순수 JVM 모듈입니다.
  `core:domain`과 다른 기능의 `api`만 의존합니다.
- 다른 기능의 `impl`은 어떤 모듈도 의존하지 않습니다. 기능 사이의 의존은
  `journal:impl:data` → `auth:api`(동기화할 때 세션 확인)와 settings의 `impl` 모듈 →
  `auth:api`, `journal:api`, `reminder:api`뿐입니다.
- core는 기능을 모릅니다. `core:domain`(`Outcome`, `DataError`, 코루틴 한정자),
  `core:presentation`(`UiText`, 권한 요청), `core:designsystem`(테마, 토큰, 아이콘, 컴포넌트),
  `core:camera`(CameraX 래퍼)가 있습니다.
- 두 기능이 같이 쓰는 코드는 core로 올리지 않고, 그 개념을 가진 기능의 `api`에 둡니다. 세션은
  `auth`, 동기화 명령은 `journal`, 알림 토글은 `reminder`에 있습니다. 저장소 파일도 각 기능의
  `impl:data`가 가집니다.
- `impl` 모듈을 의존하는 것은 `:app`뿐입니다. `:app`이 Hilt 그래프를 닫고 내비게이션을
  조립합니다.
- 담을 것이 없는 모듈은 만들지 않습니다. Firestore는 journal만 쓰고 `journal:impl:data`에서
  감싸기 때문에 `core:network`가 없습니다. DB와 DataStore 파일은 모두 한 기능에 속하므로
  `core:database`, `core:datastore`도 없습니다. Navigation 2에서는 기능마다 자기 그래프를
  등록하므로 `core:navigation`도 없습니다(ADR 0005).

### 결과

좋은 점

- 한 기능의 저장소, 동기화, 화면을 다른 기능과 상관없이 바꿀 수 있습니다. 다른 기능의 `impl`을
  의존하면 빌드가 실패합니다.
- `api`의 계약이 작은 인터페이스라서 페이크를 `java-test-fixtures`로 공유합니다
  (`FakeSessionCommands`, `FakeJournalCommands` 등).
- 무드 표현이 디자인 시스템에서 빠져, 무드를 아는 유일한 기능인 journal로 옮겨졌습니다.

나쁜 점

- `:app` 말고도 모듈이 16개이고 빌드 파일도 그만큼 있습니다. `build-logic`의 컨벤션 플러그인
  덕분에 빌드 파일은 몇 줄로 끝납니다.
- 다른 기능이 어떤 타입을 새로 필요로 하면 import로 끝나지 않고, 그 타입을 `api`로 일부러
  옮겨야 합니다.

`reminder`처럼 자기 화면이 없는 기능도 있습니다. 알림 토글은 settings 화면에 있고
`ReminderSettings`를 호출합니다.

### 확인 방법

모듈 목록은 `settings.gradle.kts`에, 프로젝트 의존성은 각 모듈의 `build.gradle.kts`에
있습니다. `./gradlew :app:assembleDebug`가 `:app`이 닫는 Hilt 그래프를 검증합니다.

## 참고

journal 화면 다섯 개를 기능 하나로 둔 이유는 ADR 0004에, `core:navigation`이 없는 이유는
ADR 0005에 있습니다.
