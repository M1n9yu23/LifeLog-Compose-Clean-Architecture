---
status: accepted
date: 2026-11-29
---

# Model one-off UI events as state the screen consumes and clears

## Context and problem statement

Some things a ViewModel decides should happen exactly once: show a snackbar, close the editor
after a save and show "entry saved" on the app's snackbar, open the camera once the permission is
granted, launch the permission dialog or the Google account picker. In v1.0 the memo, camera and
settings ViewModels sent these through a `Channel` that the screen collected.

A `Channel` event lives outside the screen state. If the collector is cancelled between receiving
an event and handling it (during a configuration change, for example), the event is lost. It also
can't be checked as part of the state in a test. How should one-off things reach the UI?

## Decision drivers

- No message or navigation is lost or delivered twice across rotation and lifecycle changes.
- A screen test checks one state value, not a state stream plus an event stream.
- One source of truth per screen.

## Considered options

- A `Channel` (or `SharedFlow`) of events next to the state. This is what v1.0 did, with the
  delivery problem above.
- State fields that the Root handles and then clears with an action.

## Decision outcome

Chosen option: state fields the Root clears with an action, because the state already survives
the lifecycle, and the clearing action makes "handled" explicit.

- A one-off thing is a nullable or boolean field of `XState`: `userMessage: UiText?`,
  `finishMessage: UiText?` (editor), `isCameraRequested`, `isCameraPermissionRequestPending`,
  `isNotificationPermissionRequestPending`, `isGoogleSignInRequestPending`.
- The Root reacts in a `LaunchedEffect` keyed on the field and sends the matching action
  (`OnMessageShown`, `OnCameraOpened`, `OnCameraPermissionRequestLaunched`,
  `OnGoogleSignInLaunched`), which clears it. Where reopening must not happen, the action is sent
  before navigating.
- Work in progress is state too (`isRequestingCameraPermission`, `isSigningIn`, `isSaving`), so
  buttons stay disabled while it runs, also after rotation.
- No screen uses a `Channel` or an event type.

### Consequences

- Good, because rotation or a stopped screen can't drop a message: it stays in the state until
  the Root shows it.
- Good, because ViewModel tests check `state.value` after an action, including "the message was
  cleared".
- Good, because request flags in the state let the screen disable buttons that would start the
  same request twice.
- Bad, because every one-off field needs a clearing action, and the Root has to send it. A field
  that is never cleared is handled again whenever the Root re-enters composition, for example
  after rotation.
- Bad, because the state classes grow. The editor state has 17 fields, most of them flags for
  dialogs, permission requests and one-off messages.

## More information

A message that has to outlive its screen (the editor's "entry saved") goes to the app's snackbar
through a `(UiText) -> Unit` callback passed into the journal graph.
