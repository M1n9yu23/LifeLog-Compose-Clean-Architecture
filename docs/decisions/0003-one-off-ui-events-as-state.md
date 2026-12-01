---
status: accepted
date: 2026-11-29
---

# Model one-off UI events as state the screen consumes and clears

## Context and Problem Statement

Some things a ViewModel decides happen once: show a snackbar, close the editor after a save and
show "entry saved" on the app's snackbar, open the camera once the permission is granted, launch
the permission dialog or the Google account picker. In v1.0 the memo, camera and settings
ViewModels sent these through a `Channel` the screen collected. A `Channel` event lives outside
the screen state: it can be lost if the collector is cancelled between receiving and handling it
(for example during a configuration change), and it cannot be inspected as part of the state in
a test. How should one-off things reach the UI?

## Decision Drivers

- No message or navigation may be lost or delivered twice across rotation and lifecycle changes.
- Screen tests should assert one state value, not a state stream plus an event stream.
- One source of truth per screen.

## Considered Options

- A `Channel` (or `SharedFlow`) of events next to the state.
- State fields the Root consumes and then clears with an action.

## Decision Outcome

Chosen option: "state fields the Root consumes and then clears with an action", because the
state is already lifecycle-safe and the clearing action makes "handled" explicit.

- A one-off thing is a nullable or boolean field of `XState`: `userMessage: UiText?`,
  `finishMessage: UiText?` (editor), `isCameraRequested`, `isCameraPermissionRequestPending`,
  `isNotificationPermissionRequestPending`, `isGoogleSignInRequestPending`.
- The Root reacts to it in a `LaunchedEffect` keyed on the field and sends the matching action
  (`OnMessageShown`, `OnCameraOpened`, `OnCameraPermissionRequestLaunched`,
  `OnGoogleSignInLaunched`), which clears it. Where reopening must be prevented, the action is sent
  before navigating.
- Work in flight is also state (`isRequestingCameraPermission`, `isSigningIn`, `isSaving`), so
  buttons are disabled while it runs and the state survives rotation.
- No screen uses a `Channel` or an event type.

### Consequences

- Good, because a rotation or a stopped screen cannot drop the message: it stays in the state
  until the Root shows it.
- Good, because ViewModel tests assert `state.value` after an action, including "the message was
  cleared".
- Good, because request flags in the state let the screen disable the buttons that would start
  the same request twice.
- Bad, because every one-off field needs a clearing action and the Root must remember to send it;
  a field left set is handled again whenever the Root re-enters composition, for example after
  rotation.
- Bad, because the state classes grow (the editor state has a dozen such fields).

## More Information

Messages that outlive the screen that raised them (the editor's "entry saved") are handed to the
app's snackbar through a `(UiText) -> Unit` callback passed into the journal graph.
