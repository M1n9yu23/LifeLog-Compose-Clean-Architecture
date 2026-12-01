---
status: accepted
date: 2026-11-29
---

# 예상 가능한 실패는 `Outcome`으로 반환

## 배경과 문제

v1.0은 실패를 `kotlin.Result`와 `runCatching`으로 넘겼습니다. `runCatching`은 코루틴을 취소하는
`CancellationException`까지 잡기 때문에, 취소된 작업이 그냥 실패한 것처럼 계속 진행될 수
있었습니다. 화면에는 `Throwable.localizedMessage`가 그대로 나와 서버나 라이브러리 문구가
보였습니다. 삼켜지는 실패도 있었습니다. 불러오지 못한 기록은 조용히 새 기록이 됐고, 캘린더는
에러가 나면 빈 화면을 보여 줬습니다. 호출하는 쪽은 시그니처만 보고 어떤 실패가 올지 알 수
없었습니다.

예상할 수 있는 실패를 데이터 레이어에서 UI까지 어떻게 전달할지 정해야 했습니다.

## 결정 요인

- 호출하는 쪽이 처리할 실패가 시그니처에 보이고, `when`으로 빠짐없이 다룰 수 있어야 함
- 코루틴 취소가 에러로 바뀌면 안 됨
- 예외 메시지, 페이로드, 서버 문구가 UI나 로그에 나가면 안 됨
- 테스트에서 에러를 쉽게 흉내 낼 수 있어야 함

## 검토한 선택지

- 예외를 에러로 담는 `kotlin.Result<T>`. v1.0의 방식입니다. 실패 타입이 항상 `Throwable`이라
  시그니처로는 아무것도 알 수 없습니다.
- 예외를 던지고 ViewModel에서 잡기. 이것도 시그니처에 드러나지 않고, ViewModel마다 각 레이어가
  어떤 예외를 던지는지 알아야 합니다.
- 닫힌 에러 enum을 쓰는 sealed `Outcome<D, E : RootError>`.

## 결정

닫힌 에러 enum과 `Outcome<D, E : RootError>`를 쓰기로 했습니다. 가능한 실패가 타입에 드러나고,
원래 예외는 그 API를 가진 레이어 밖으로 나가지 않습니다.

- `core:domain`에 마커 `interface RootError`, `Success`와 `Failure`를 가진
  `sealed interface Outcome`, `typealias EmptyOutcome<E> = Outcome<Unit, E>`, 헬퍼 `map`,
  `flatMap`, `mapError`, `fold`, `getOrNull`, `onSuccess`, `onFailure`, `asEmptyOutcome`을
  둡니다. 기본으로 import되는 `kotlin.Result`와 겹치지 않게 이름을 `Outcome`으로 했습니다.
- 에러는 `RootError`를 구현한 enum이고, 실제로 어떤 매핑이 내보내는 경우만 케이스로 둡니다.
  `core:domain`의 `DataError.Network`, `DataError.Local`, `auth:api`의 `AuthError`,
  `core:camera`의 `CameraError`, `settings:impl:domain`의 `SignInError`, `SignOutError`가
  있습니다.
- 예외는 그 API를 가진 레이어가 잡아서 바꿉니다. Room은 `DataError.Local`로, Firestore는
  `DataError.Network`로, FirebaseAuth는 `AuthError`로, CameraX는 `CameraError`로 바꿉니다.
  가능하면 구체적인 예외 타입을 잡고, suspend 코드에서 `catch (e: Exception)`으로 넓게 잡을
  때는 먼저 `currentCoroutineContext().ensureActive()`를 불러 취소가 그대로 전파되게 합니다.
- 기능 경계를 넘을 때는 호출하는 쪽의 에러로 다시 바꿉니다. `SignInWithGoogle`은 `AuthError`를
  `SignInError`로 바꾸고, "로그인은 됐지만 기록을 가져오지 못함"을 뜻하는 `RESTORE_FAILED`를
  더합니다.
- UI는 에러를 `UiText` 문자열 리소스로 바꿉니다(`DataError.toUiText()`,
  `SignInError`/`SignOutError` 매퍼). 로그에는 enum 값만 남깁니다.
- Room의 Flow는 감싸지 않습니다. 읽기 실패는 ViewModel의 `.catch`가 상태로 바꿉니다.

### 결과

좋은 점

- 화면에 나올 수 있는 실패마다 문자열 리소스와 테스트가 있습니다.
- 페이크는 예외를 던지지 않고 `Outcome.Failure(SomeError.X)`를 반환하면 됩니다.
- 취소가 실패로 보고되지 않습니다.

나쁜 점

- 호출을 이어 붙이려면 `flatMap`이나 조기 반환(`when (val r = ...)`)이 필요해서 예외보다
  길어집니다. 동기화 엔진에서 가장 많이 보입니다.
- 에러 enum에 케이스를 추가하면 그 enum을 다루는 `when`을 모두 고쳐야 합니다. 의도한
  동작이지만 손이 갑니다.

## 참고

enum은 일부러 작게 둡니다. 케이스는 미리 만들지 않고, 어떤 매핑이 그 값을 내보낼 때 추가합니다.
