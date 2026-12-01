---
status: accepted
date: 2026-11-29
---

# 예상 가능한 실패를 타입이 있는 `Outcome`으로 반환

## 배경과 문제

v1.0은 실패를 `kotlin.Result`와 `runCatching`으로 전달했습니다. `runCatching`은 코루틴을
취소하는 `CancellationException`까지 잡기 때문에, 취소된 작업이 실패한 것처럼 계속 진행될 수
있었습니다. 화면은 `Throwable.localizedMessage`를 그대로 보여 줘 서버·라이브러리 문구가
노출됐고, 일부 실패는 삼켜졌습니다(불러오지 못한 기록이 조용히 새 기록이 되고, 캘린더는 에러 시
빈 화면). 호출하는 쪽은 시그니처만 보고 어떤 실패가 가능한지 알 수 없었습니다. 예상 가능한
실패를 데이터 레이어에서 UI까지 어떻게 전달할 것인가?

## 결정 요인

- 호출자가 처리해야 할 실패를 시그니처에서 보고, `when`으로 빠짐없이 다룰 수 있어야 한다.
- 코루틴 취소가 에러로 바뀌어서는 안 된다.
- 예외 메시지, 페이로드, 서버 문구가 UI나 로그에 닿으면 안 된다.
- 테스트에서 에러를 쉽게 흉내 낼 수 있어야 한다.

## 검토한 선택지

- 예외를 에러로 담는 `kotlin.Result<T>`.
- 예외를 던지고 ViewModel에서 잡기.
- 닫힌 에러 enum을 쓰는 sealed `Outcome<D, E : RootError>`.

## 결정

"닫힌 에러 enum을 쓰는 sealed `Outcome<D, E : RootError>`"를 선택했습니다. 가능한 실패가
타입의 일부가 되고, 원시 예외는 그 API를 소유한 레이어 안에 머뭅니다.

- `core:domain`에 마커 `interface RootError`, `Success`/`Failure`를 가진
  `sealed interface Outcome`, `typealias EmptyOutcome<E> = Outcome<Unit, E>`, 헬퍼 `map`,
  `flatMap`, `mapError`, `fold`, `getOrNull`, `onSuccess`, `onFailure`, `asEmptyOutcome`을
  둡니다. 기본 import되는 `kotlin.Result`와 겹치지 않도록 이름을 `Outcome`으로 했습니다.
- 에러는 `RootError`를 구현하는 enum이고, 실제로 어떤 매핑이 내보내는 케이스만 둡니다:
  `core:domain`의 `DataError.Network`·`DataError.Local`, `auth:api`의 `AuthError`,
  `core:camera`의 `CameraError`, `settings:impl:domain`의 `SignInError`·`SignOutError`.
- API를 소유한 레이어가 예외를 잡아 매핑합니다: Room → `DataError.Local`, Firestore →
  `DataError.Network`, FirebaseAuth → `AuthError`, CameraX → `CameraError`. 가능한 한 구체적인
  예외 타입을 잡고, suspend 코드에서 `catch (e: Exception)`처럼 넓게 잡을 때는 먼저
  `currentCoroutineContext().ensureActive()`를 호출해 취소가 전파되게 합니다.
- 기능 경계를 넘을 때는 호출자의 언어로 다시 매핑합니다. `SignInWithGoogle`은 `AuthError`를
  `SignInError`로 바꾸고, "로그인은 됐지만 기록을 가져오지 못함"을 `RESTORE_FAILED`로 추가합니다.
- UI는 에러를 `UiText` 문자열 리소스로 매핑합니다(`DataError.toUiText()`,
  `SignInError`/`SignOutError` 매퍼). 로그에는 enum 값만 남깁니다.
- Room의 Flow는 감싸지 않습니다. ViewModel의 `.catch`가 읽기 실패를 상태로 바꿉니다.

### 결과

- 좋은 점: 화면이 보여 줄 수 있는 모든 실패에 문자열 리소스와 테스트가 있습니다.
- 좋은 점: 페이크는 예외를 던지는 대신 `Outcome.Failure(SomeError.X)`를 반환합니다.
- 좋은 점: 취소가 실패로 보고되지 않습니다.
- 나쁜 점: 연속 호출에 `flatMap`이나 조기 반환(`when (val r = ...)`)이 필요해 예외보다 장황합니다.
  동기화 엔진이 가장 뚜렷한 예입니다.
- 나쁜 점: 에러 enum에 케이스를 추가하면 그 enum을 빠짐없이 다루는 모든 `when`을 고쳐야 합니다.
  의도한 동작이지만 비용입니다.

## 참고

enum은 일부러 작게 유지합니다. 케이스는 미리 만들지 않고, 어떤 매핑이 그 값을 내보낼 때 추가합니다.
