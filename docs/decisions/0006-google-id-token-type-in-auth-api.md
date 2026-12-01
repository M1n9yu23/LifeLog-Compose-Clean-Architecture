---
status: accepted
date: 2026-11-29
---

# Pass the Google ID token through the auth api as a redacted value class

## Context and problem statement

Signing in with Google takes two steps. Credential Manager shows the account picker and returns
an ID token, which needs an Activity context. Then FirebaseAuth signs in with that token. In v1.0
the auth module did both, and reached the Activity through `ActivityProvider`, a singleton that
held the current Activity.

In the rewrite `auth:api` is a plain JVM module (ADR 0001), so it can't take an Activity, and the
picker belongs to the settings screen that starts it. The token therefore has to cross the auth
api, although credentials normally stay inside the auth data layer. In what form should it
cross, and how do we keep it from leaking?

## Decision drivers

- No Activity in singletons or JVM modules.
- The ViewModel doesn't touch Credential Manager, so it can be unit tested.
- A credential never ends up in a log, UI state, a `SavedStateHandle`, a route or WorkManager
  data. Any of these can be printed or written to disk.
- Data classes generate `toString`, so any action or result that carries the token can print it.

## Considered options

- `SessionCommands.signInWithGoogle(idToken: String)`. Simple, but a raw `String` prints as is
  wherever it ends up, including inside a data class.
- Keep the picker in the auth feature behind an API that takes an Activity. The `api` is a JVM
  module and can't take one, so the Activity would have to reach the auth feature some other way,
  as it did through `ActivityProvider` in v1.0.
- A `GoogleIdToken` value class in `auth:api` with a redacted `toString`.

## Decision outcome

Chosen option: a `GoogleIdToken` value class in `auth:api` with a redacted `toString`. The screen
that owns the picker hands the token straight to the session without passing an Activity to any
module, and printing the token by accident is safe.

- `auth:api` declares `@JvmInline value class GoogleIdToken(val value: String)`, whose
  `toString()` returns `GoogleIdToken(<redacted>)`, and
  `SessionCommands.signInWithGoogle(idToken: GoogleIdToken): Outcome<User, AuthError>`.
- Its KDoc says it is a one-shot inbound credential, used once and dropped, not a stored session
  token. The session itself stays inside `FirebaseSession` in `auth:impl:data`.
- In `settings:impl:presentation` the Root gets the token with `rememberGoogleSignInRequester`,
  which checks the credential type and returns a `GoogleSignInResult` (`Success(idToken)`,
  `Cancelled`, `NoCredential`, `Failure`). The ViewModel receives it in the
  `OnGoogleSignInResult` action and passes it to the `SignInWithGoogle` use case.
- The token never goes into `SettingsState`, a `SavedStateHandle`, a route or WorkManager data,
  and is never logged.
- Unit tests check that `toString` is redacted both on its own and inside a data class.

### Consequences

- Good, because `ActivityProvider` and the Activity-holding singleton are gone. The picker runs
  where the Activity already is.
- Good, because `GoogleSignInResult.Success` and `SettingsAction.OnGoogleSignInResult` are data
  classes that can show up in a log or a test failure without exposing the token.
- Good, because the type says what the parameter is. A plain `String` could be any text.
- Bad, because the auth api now names a credential of one provider. Adding another sign-in
  provider would need its own type or a sealed credential type.
- Neutral, because the redaction only covers `toString`. Code that reads `.value` on purpose
  still gets the token.

## More information

This is a deliberate exception to "tokens stay in the auth data layer". It covers only this
inbound credential, never a stored session token.
