---
status: accepted
date: 2026-11-29
---

# 단발성 UI 이벤트를 State로 처리

## 배경과 문제

ViewModel이 정하는 일 중에는 딱 한 번만 일어나야 하는 것이 있습니다. 스낵바 띄우기, 저장 후
에디터를 닫고 앱 스낵바에 "저장됨" 보여 주기, 권한이 허용되면 카메라 열기, 권한 대화상자나
Google 계정 선택 창 띄우기 같은 것들입니다. v1.0에서는 메모, 카메라, 설정 ViewModel이 이런
일을 `Channel`로 보내고 화면이 수집했습니다.

`Channel` 이벤트는 화면 상태 밖에 있습니다. 이벤트를 받은 뒤 처리하기 전에 수집이 취소되면
(구성 변경 중처럼) 이벤트가 사라지고, 테스트에서 상태의 일부로 확인할 수도 없습니다. 이런 단발성
동작을 UI에 어떻게 전달할지 정해야 했습니다.

## 결정 요인

- 회전이나 생명주기 변화 중에 메시지나 화면 이동이 사라지거나 두 번 일어나면 안 됨
- 화면 테스트는 상태 스트림과 이벤트 스트림 두 개가 아니라 상태 값 하나만 확인해야 함
- 화면마다 진실 공급원은 하나

## 검토한 선택지

- 상태 옆에 이벤트용 `Channel`(또는 `SharedFlow`)을 둠. v1.0의 방식이고, 위에서 말한 대로
  이벤트가 사라질 수 있습니다.
- Root가 처리한 뒤 Action으로 비우는 State 필드로 둠.

## 결정

Root가 처리한 뒤 Action으로 비우는 State 필드로 두기로 했습니다. 상태는 이미 생명주기를
견디고, 비우는 Action이 "처리했다"는 것을 분명히 해 줍니다.

- 단발성 동작은 `XState`의 nullable 또는 boolean 필드입니다. `userMessage: UiText?`,
  `finishMessage: UiText?`(에디터), `isCameraRequested`, `isCameraPermissionRequestPending`,
  `isNotificationPermissionRequestPending`, `isGoogleSignInRequestPending`이 있습니다.
- Root는 그 필드를 키로 한 `LaunchedEffect`에서 반응하고, 필드를 비우는 Action
  (`OnMessageShown`, `OnCameraOpened`, `OnCameraPermissionRequestLaunched`,
  `OnGoogleSignInLaunched`)을 보냅니다. 다시 열리면 안 되는 경우에는 화면을 이동하기 전에
  Action부터 보냅니다.
- 진행 중인 작업도 상태입니다(`isRequestingCameraPermission`, `isSigningIn`, `isSaving`). 작업이
  끝날 때까지 버튼이 비활성화되고, 회전해도 그대로입니다.
- `Channel`이나 이벤트 타입을 쓰는 화면은 없습니다.

### 결과

좋은 점

- 회전하거나 화면이 멈춰도 메시지가 사라지지 않습니다. Root가 보여 줄 때까지 상태에 남아
  있습니다.
- ViewModel 테스트는 Action을 보낸 뒤 `state.value`만 확인합니다. "메시지가 비워졌다"도 그렇게
  확인합니다.
- 요청 플래그가 상태에 있어서, 같은 요청을 두 번 시작할 수 있는 버튼을 막을 수 있습니다.

나쁜 점

- 단발성 필드마다 비우는 Action이 있어야 하고, Root가 그 Action을 빠뜨리지 않고 보내야 합니다.
  비우지 않은 필드는 Root가 컴포지션에 다시 들어올 때마다(회전 후 등) 또 처리됩니다.
- 상태 클래스가 커집니다. 에디터 상태는 필드가 17개이고, 대부분이 대화상자, 권한 요청, 단발성
  메시지용입니다.

## 참고

화면이 닫힌 뒤에도 보여야 하는 메시지(에디터의 "저장됨")는 journal 그래프에 넘긴
`(UiText) -> Unit` 콜백으로 앱 스낵바에 전달합니다.
