---
status: accepted
date: 2026-11-29
---

# 단발성 UI 이벤트를 화면이 소비하고 비우는 State로 모델링

## 배경과 문제

ViewModel이 결정하는 일 중에는 한 번만 일어나야 하는 것이 있습니다. 스낵바 표시, 저장 후
에디터를 닫고 앱 스낵바에 "저장됨" 표시, 권한이 허용되면 카메라 열기, 권한 대화상자나 Google
계정 선택 띄우기 등입니다. v1.0에서는 메모·카메라·설정 ViewModel이 이를 화면이 수집하는
`Channel`로 보냈습니다. `Channel` 이벤트는 화면 상태 바깥에 있어서, 받은 뒤 처리하기 전에
수집자가 취소되면(예: 구성 변경 중) 사라질 수 있고, 테스트에서 상태의 일부로 검사할 수도
없습니다. 단발성 동작을 UI에 어떻게 전달할 것인가?

## 결정 요인

- 회전과 생명주기 변화 중에 메시지나 이동이 사라지거나 두 번 일어나면 안 된다.
- 화면 테스트는 상태 스트림과 이벤트 스트림 두 개가 아니라 상태 값 하나를 검사해야 한다.
- 화면마다 진실 공급원은 하나여야 한다.

## 검토한 선택지

- 상태 옆에 이벤트용 `Channel`(또는 `SharedFlow`)을 둔다.
- Root가 소비한 뒤 Action으로 비우는 State 필드로 둔다.

## 결정

"Root가 소비한 뒤 Action으로 비우는 State 필드"를 선택했습니다. 상태는 이미 생명주기에
안전하고, 비우는 Action이 "처리됨"을 명시적으로 만듭니다.

- 단발성 동작은 `XState`의 nullable 또는 boolean 필드입니다: `userMessage: UiText?`,
  `finishMessage: UiText?`(에디터), `isCameraRequested`, `isCameraPermissionRequestPending`,
  `isNotificationPermissionRequestPending`, `isGoogleSignInRequestPending`.
- Root는 그 필드를 키로 한 `LaunchedEffect`에서 반응하고, 필드를 비우는 Action
  (`OnMessageShown`, `OnCameraOpened`, `OnCameraPermissionRequestLaunched`,
  `OnGoogleSignInLaunched`)을 보냅니다. 다시 열리면 안 되는 경우에는 이동하기 전에 Action을
  먼저 보냅니다.
- 진행 중인 작업도 상태입니다(`isRequestingCameraPermission`, `isSigningIn`, `isSaving`). 그동안
  버튼이 비활성화되고 회전 후에도 유지됩니다.
- 어떤 화면도 `Channel`이나 이벤트 타입을 쓰지 않습니다.

### 결과

- 좋은 점: 회전하거나 화면이 멈춰도 메시지가 사라지지 않습니다. Root가 보여 줄 때까지 상태에
  남아 있습니다.
- 좋은 점: ViewModel 테스트가 Action 뒤의 `state.value`만 검사합니다("메시지가 비워졌다" 포함).
- 좋은 점: 요청 플래그가 상태에 있어 같은 요청을 두 번 시작할 버튼을 막을 수 있습니다.
- 나쁜 점: 단발성 필드마다 비우는 Action이 필요하고 Root가 이를 잊지 않고 보내야 합니다.
  비우지 않은 필드는 Root가 다시 컴포지션에 들어올 때마다(예: 회전 후) 또 처리됩니다.
- 나쁜 점: 상태 클래스가 커집니다(에디터 상태에는 이런 필드가 열 개 남짓 있습니다).

## 참고

화면이 닫힌 뒤에도 보여야 하는 메시지(에디터의 "저장됨")는 journal 그래프에 넘긴
`(UiText) -> Unit` 콜백으로 앱 스낵바에 전달합니다.
