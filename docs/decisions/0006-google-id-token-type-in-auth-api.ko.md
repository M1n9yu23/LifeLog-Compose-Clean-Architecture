---
status: accepted
date: 2026-11-29
---

# Google ID 토큰은 `toString`을 가린 value class로 전달

## 배경과 문제

Google 로그인은 두 단계입니다. 먼저 Credential Manager가 계정 선택 창을 띄우고 ID 토큰을
돌려주는데, 여기에 Activity 컨텍스트가 필요합니다. 그다음 FirebaseAuth가 그 토큰으로
로그인합니다. v1.0에서는 auth 모듈이 두 단계를 모두 맡았고, 현재 Activity를 붙잡아 두는 싱글톤
`ActivityProvider`로 Activity를 얻었습니다.

다시 작성한 구조에서 `auth:api`는 순수 JVM 모듈이라(ADR 0001) Activity를 받을 수 없고, 계정
선택 창은 그 창을 여는 설정 화면이 맡는 것이 맞습니다. 그러면 토큰이 auth api를 건너가야
합니다. 자격 증명은 보통 auth 데이터 레이어 안에만 두는데, 어떤 형태로 넘기고 어떻게 새지 않게
할지 정해야 했습니다.

## 결정 요인

- 싱글톤이나 JVM 모듈이 Activity를 갖지 않아야 함
- ViewModel이 Credential Manager를 직접 쓰지 않아야 단위 테스트할 수 있음
- 자격 증명이 로그, UI 상태, `SavedStateHandle`, 라우트, WorkManager 데이터에 들어가면 안 됨.
  모두 출력되거나 디스크에 쓰일 수 있음
- data class는 `toString`을 자동으로 만들기 때문에, 토큰을 담은 Action이나 결과가 토큰을 그대로
  출력할 수 있음

## 검토한 선택지

- `SessionCommands.signInWithGoogle(idToken: String)`. 간단하지만, 그냥 `String`은 data class
  안에 있어도 그대로 출력됩니다.
- 계정 선택을 auth 기능에 두고 Activity를 받는 API를 만듦. `api`는 JVM 모듈이라 Activity를
  받을 수 없으니, v1.0의 `ActivityProvider`처럼 다른 경로로 Activity를 auth 기능에 넘겨야
  합니다.
- `toString`을 가린 `GoogleIdToken` value class를 `auth:api`에 둠.

## 결정

`toString`을 가린 `GoogleIdToken` value class를 `auth:api`에 두기로 했습니다. 계정 선택 창을
띄우는 화면이 어느 모듈에도 Activity를 넘기지 않고 토큰을 세션에 바로 전달할 수 있고, 실수로
출력해도 토큰이 드러나지 않습니다.

- `auth:api`에 `toString()`이 `GoogleIdToken(<redacted>)`를 반환하는
  `@JvmInline value class GoogleIdToken(val value: String)`과
  `SessionCommands.signInWithGoogle(idToken: GoogleIdToken): Outcome<User, AuthError>`를 둡니다.
- KDoc에 저장되는 세션 토큰이 아니라 한 번 쓰고 버리는 입력 자격 증명이라고 적었습니다. 세션
  자체는 `auth:impl:data`의 `FirebaseSession` 안에만 있습니다.
- `settings:impl:presentation`의 Root가 `rememberGoogleSignInRequester`로 토큰을 받습니다. 이
  요청기는 자격 증명 타입을 확인하고 `GoogleSignInResult`(`Success(idToken)`, `Cancelled`,
  `NoCredential`, `Failure`)를 돌려줍니다. ViewModel은 이 값을 `OnGoogleSignInResult` Action으로
  받아 `SignInWithGoogle` 유스케이스에 넘깁니다.
- 토큰은 `SettingsState`, `SavedStateHandle`, 라우트, WorkManager 데이터에 넣지 않고 로그에도
  남기지 않습니다.
- 단위 테스트로 `toString`이 단독일 때와 data class 안에 있을 때 모두 가려지는지 확인합니다.

### 결과

좋은 점

- `ActivityProvider`와 Activity를 붙잡는 싱글톤이 없어졌습니다. 계정 선택 창은 이미 Activity가
  있는 곳에서 뜹니다.
- `GoogleSignInResult.Success`와 `SettingsAction.OnGoogleSignInResult`는 data class지만, 로그나
  테스트 실패 메시지에 찍혀도 토큰이 보이지 않습니다.
- 타입만 봐도 매개변수가 무엇인지 알 수 있습니다. 그냥 `String`이면 어떤 문자열이든 들어올 수
  있습니다.

나쁜 점

- auth api에 특정 제공자의 자격 증명 이름이 들어갔습니다. 다른 로그인 제공자를 추가하면 별도
  타입이나 sealed 자격 증명 타입이 필요합니다.

가리는 것은 `toString`뿐입니다. 일부러 `.value`를 읽는 코드는 토큰을 그대로 얻습니다.

## 참고

"토큰은 auth 데이터 레이어 안에 둔다"는 원칙에서 일부러 뺀 예외입니다. 이 입력 자격 증명에만
해당하고, 저장되는 세션 토큰에는 해당하지 않습니다.
