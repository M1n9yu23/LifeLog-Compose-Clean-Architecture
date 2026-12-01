---
status: accepted
date: 2026-11-29
---

# Google ID 토큰을 마스킹된 value class로 auth api에 전달

## 배경과 문제

Google 로그인은 두 단계입니다. 먼저 Credential Manager가 계정 선택 창을 띄우고 ID 토큰을
돌려주는데, 여기에는 Activity 컨텍스트가 필요합니다. 그다음 FirebaseAuth가 그 토큰으로
로그인합니다. v1.0에서는 auth 모듈이 두 단계를 모두 했고, 현재 Activity를 붙잡아 두는 싱글톤
`ActivityProvider`로 Activity에 접근했습니다. 재작성에서 `auth:api`는 순수 JVM 모듈이라(ADR 0001)
Activity를 받을 수 없고, 계정 선택 창은 그것을 시작하는 설정 화면의 일입니다. 따라서 토큰이
auth api를 건너야 합니다. 보통 자격 증명은 auth 데이터 레이어 안에만 두는데, 어떤 형태로
건너게 하고 어떻게 새지 않게 할 것인가?

## 결정 요인

- 싱글톤이나 JVM 모듈에 Activity를 두지 않는다.
- ViewModel이 Credential Manager를 건드리지 않아야 단위 테스트할 수 있다.
- 자격 증명은 로그, UI 상태, `SavedStateHandle`, 라우트, WorkManager 데이터 어디에도 들어가면 안
  된다. 모두 출력되거나 디스크에 쓰일 수 있다.
- data class는 `toString`을 생성하므로, 토큰을 담은 Action이나 결과가 토큰을 출력할 수 있다.

## 검토한 선택지

- `SessionCommands.signInWithGoogle(idToken: String)`.
- 계정 선택을 auth 기능에 두고 Activity를 받는 API를 만든다.
- `toString`을 마스킹한 `GoogleIdToken` value class를 `auth:api`에 둔다.

## 결정

"`toString`을 마스킹한 `GoogleIdToken` value class를 `auth:api`에 둔다"를 선택했습니다. 계정
선택을 소유한 화면이 Activity를 어느 모듈에도 넘기지 않고 토큰을 세션에 바로 전달할 수 있고,
실수로 출력해도 안전한 구조가 됩니다.

- `auth:api`에 `toString()`이 `GoogleIdToken(<redacted>)`를 반환하는
  `@JvmInline value class GoogleIdToken(val value: String)`과
  `SessionCommands.signInWithGoogle(idToken: GoogleIdToken): Outcome<User, AuthError>`를 둡니다.
- 저장되는 세션 토큰이 아니라 한 번 쓰고 버리는 입력 자격 증명이라고 문서화합니다. 세션 자체는
  `auth:impl:data`의 `FirebaseSession` 안에 머뭅니다.
- `settings:impl:presentation`의 Root가 `rememberGoogleSignInRequester`로 토큰을 얻습니다. 이
  요청기는 자격 증명 타입을 확인하고 `GoogleSignInResult`(`Success(idToken)`, `Cancelled`,
  `NoCredential`, `Failure`)를 반환합니다. ViewModel은 `OnGoogleSignInResult` Action으로 이를
  받아 `SignInWithGoogle` UseCase에 넘깁니다.
- 토큰은 `SettingsState`, `SavedStateHandle`, 라우트, WorkManager 데이터에 넣지 않고 로그에도
  남기지 않습니다.
- 단위 테스트가 `toString`이 단독으로도, data class 안에서도 마스킹되는지 확인합니다.

### 결과

- 좋은 점: `ActivityProvider`와 Activity를 붙잡는 싱글톤이 사라졌습니다. 계정 선택은 이미
  Activity가 있는 곳에서 실행됩니다.
- 좋은 점: `GoogleSignInResult.Success`와 `SettingsAction.OnGoogleSignInResult`는 data class지만
  로그나 테스트 실패 메시지에 찍혀도 토큰이 드러나지 않습니다.
- 좋은 점: 타입이 매개변수의 의미를 드러냅니다. 그냥 `String`이면 어떤 문자열이든 될 수 있습니다.
- 나쁜 점: auth api가 특정 제공자의 자격 증명을 이름으로 갖게 됐습니다. 다른 로그인 제공자를
  추가하면 별도 타입이나 sealed 자격 증명 타입이 필요합니다.
- 중립: 마스킹은 `toString`만 막을 뿐 일부러 `.value`를 읽는 코드까지 막지는 않습니다.

## 참고

"토큰은 auth 데이터 레이어 안에 둔다"는 원칙의 의도된 예외입니다. 입력 자격 증명에만 적용되며,
저장되는 세션 토큰에는 적용되지 않습니다.
