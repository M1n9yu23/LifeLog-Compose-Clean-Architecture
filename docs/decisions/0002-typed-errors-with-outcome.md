---
status: accepted
date: 2026-11-29
---

# Return expected failures as a typed `Outcome`

## Context and problem statement

v1.0 reported failures with `kotlin.Result` and `runCatching`. `runCatching` also catches the
`CancellationException` that cancels a coroutine, so cancelled work could carry on as if it had
merely failed. Screens showed `Throwable.localizedMessage`, which exposed server and library text.
Some failures were swallowed: an entry that failed to load silently became a new entry, and the
calendar showed an empty screen on error. A caller could not tell from a signature which failures
were possible.

How should expected failures travel from the data layer to the UI?

## Decision drivers

- The signature shows which failures a caller has to handle, and `when` over them is exhaustive.
- Coroutine cancellation is never turned into an error.
- No exception message, payload or server text reaches the UI or a log.
- Tests can fake an error easily.

## Considered options

- `kotlin.Result<T>` with the exception as the error. This is what v1.0 did; the failure type is
  always `Throwable`, so the signature says nothing.
- Throw exceptions and catch them in the ViewModel. Nothing in the signature either, and every
  ViewModel has to know which exceptions each layer throws.
- A sealed `Outcome<D, E : RootError>` with closed error enums.

## Decision outcome

Chosen option: `Outcome<D, E : RootError>` with closed error enums, because the possible failures
become part of the type and raw exceptions stay inside the layer that owns the API.

- `core:domain` defines the marker `interface RootError`, `sealed interface Outcome` with
  `Success` and `Failure`, `typealias EmptyOutcome<E> = Outcome<Unit, E>`, and the helpers `map`,
  `flatMap`, `mapError`, `fold`, `getOrNull`, `onSuccess`, `onFailure` and `asEmptyOutcome`. It is
  called `Outcome` so it never clashes with the default-imported `kotlin.Result`.
- Errors are enums implementing `RootError`, with only the cases some mapping actually produces:
  `DataError.Network` and `DataError.Local` in `core:domain`, `AuthError` in `auth:api`,
  `CameraError` in `core:camera`, `SignInError` and `SignOutError` in `settings:impl:domain`.
- The layer that owns an API catches its exceptions and maps them: Room to `DataError.Local`,
  Firestore to `DataError.Network`, FirebaseAuth to `AuthError`, CameraX to `CameraError`.
  Specific exception types are caught where possible. A broad `catch (e: Exception)` in suspend
  code calls `currentCoroutineContext().ensureActive()` first, so cancellation still propagates.
- Crossing a feature boundary maps the error again, into the caller's terms. `SignInWithGoogle`
  turns `AuthError` into `SignInError` and adds `RESTORE_FAILED` for "signed in, but the entries
  could not be pulled".
- The UI maps errors to `UiText` string resources (`DataError.toUiText()` and the
  `SignInError`/`SignOutError` mappers). Logs get only the enum value.
- Room flows are not wrapped. The ViewModel's `.catch` turns a read failure into state.

### Consequences

- Good, because every failure a screen can show has a string resource and a test.
- Good, because fakes return `Outcome.Failure(SomeError.X)` instead of throwing.
- Good, because a cancellation is never reported as a failure.
- Bad, because chained calls need `flatMap` or early returns (`when (val r = ...)`), which is
  wordier than exceptions. The sync engine shows this the most.
- Bad, because adding a case to an error enum breaks every exhaustive `when` over it. That is the
  point, but it is still work.

## More information

The enums are kept small on purpose. A case is added when a mapping emits it, not in advance.
