---
status: accepted
date: 2026-11-29
---

# Return expected failures as a typed `Outcome`

## Context and Problem Statement

v1.0 reported failures with `kotlin.Result` and `runCatching`. `runCatching` also catches the
`CancellationException` that cancels a coroutine, so cancelled work could carry on as if it had
failed. Screens showed `Throwable.localizedMessage`, which exposes server and library text, and
some failures were swallowed (a journal entry that failed to load silently became a new entry;
the calendar showed an empty screen on error). The caller could not tell from a signature which
failures were possible. How should expected failures travel from the data layer to the UI?

## Decision Drivers

- A caller must see in the signature which failures it has to handle, and `when` must be
  exhaustive over them.
- Coroutine cancellation must never be turned into an error.
- No exception message, payload or server text may reach the UI or a log.
- Errors must be easy to fake in tests.

## Considered Options

- `kotlin.Result<T>` with exceptions as the error.
- Throwing exceptions and catching them in the ViewModel.
- A sealed `Outcome<D, E : RootError>` with closed error enums.

## Decision Outcome

Chosen option: "a sealed `Outcome<D, E : RootError>` with closed error enums", because it makes
the possible failures part of the type and keeps raw exceptions inside the layer that owns the API.

- `core:domain` defines the marker `interface RootError`, `sealed interface Outcome` with
  `Success` and `Failure`, `typealias EmptyOutcome<E> = Outcome<Unit, E>`, and the helpers `map`,
  `flatMap`, `mapError`, `fold`, `getOrNull`, `onSuccess`, `onFailure` and `asEmptyOutcome`. It is
  named `Outcome` so it never competes with the default-imported `kotlin.Result`.
- Errors are enums implementing `RootError`, with only the cases some mapping actually produces:
  `DataError.Network` and `DataError.Local` in `core:domain`, `AuthError` in `auth:api`,
  `CameraError` in `core:camera`, `SignInError` and `SignOutError` in `settings:impl:domain`.
- The layer that owns an API catches its exceptions and maps them: Room → `DataError.Local`,
  Firestore → `DataError.Network`, FirebaseAuth → `AuthError`, CameraX → `CameraError`. Specific
  exception types are caught where possible; a broad `catch (e: Exception)` in suspend code calls
  `currentCoroutineContext().ensureActive()` first so cancellation propagates.
- Crossing a feature boundary re-maps into the caller's language: `SignInWithGoogle` turns
  `AuthError` into `SignInError` and adds `RESTORE_FAILED` for "signed in, but the entries could
  not be pulled".
- The UI maps errors to `UiText` string resources (`DataError.toUiText()`,
  `SignInError`/`SignOutError` mappers). Logs carry only the enum value.
- Flows from Room are not wrapped: the ViewModel's `.catch` turns a read failure into state.

### Consequences

- Good, because every failure a screen can show has a string resource and a test.
- Good, because fakes return `Outcome.Failure(SomeError.X)` instead of throwing.
- Good, because cancellation is never reported as a failure.
- Bad, because chained calls need `flatMap` or early returns (`when (val r = ...)`), which is
  more verbose than exceptions; the sync engine is the clearest example.
- Bad, because adding a case to an error enum forces every exhaustive `when` over it to change;
  this is intended, but it is a cost.

## More Information

The enums are kept small on purpose: a case is added when a mapping emits it, not in advance.
