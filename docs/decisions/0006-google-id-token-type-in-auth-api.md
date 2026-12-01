---
status: accepted
date: 2026-11-29
---

# Pass the Google ID token through the auth api as a redacted value class

## Context and Problem Statement

Signing in with Google takes two steps. First Credential Manager shows the account picker and
returns an ID token; this needs an Activity context. Then FirebaseAuth signs in with that token.
In v1.0 the auth module did both and reached the Activity through `ActivityProvider`, a singleton
holding the current Activity. In the rewrite `auth:api` is a plain JVM module (ADR 0001) and
cannot take an Activity, and the picker belongs to the settings screen that starts it. A token
therefore has to cross the auth api, which normally keeps credentials inside the auth data
layer. How should it cross, and how is it kept from leaking?

## Decision Drivers

- No Activity in singletons or in JVM modules.
- The ViewModel must not touch Credential Manager, so it stays unit-testable.
- A credential must never end up in a log, UI state, a `SavedStateHandle`, a route or WorkManager
  data, all of which can be printed or written to disk.
- Data classes generate `toString`, so any action or result that carries the token can print it.

## Considered Options

- `SessionCommands.signInWithGoogle(idToken: String)`.
- Keep the picker in the auth feature behind an Activity-taking API.
- A `GoogleIdToken` value class in `auth:api` with a redacted `toString`.

## Decision Outcome

Chosen option: "a `GoogleIdToken` value class in `auth:api` with a redacted `toString`",
because it lets the screen that owns the picker hand the token straight to the session without an
Activity crossing any module, and makes accidental printing safe by construction.

- `auth:api` declares `@JvmInline value class GoogleIdToken(val value: String)` whose
  `toString()` returns `GoogleIdToken(<redacted>)`, and
  `SessionCommands.signInWithGoogle(idToken: GoogleIdToken): Outcome<User, AuthError>`.
- It is documented as a one-shot inbound credential, not a stored session token: it is used once
  and dropped. The session itself stays inside `FirebaseSession` in `auth:impl:data`.
- `settings:impl:presentation` obtains it in the Root with `rememberGoogleSignInRequester`, which
  checks the credential type and returns a `GoogleSignInResult` (`Success(idToken)`, `Cancelled`,
  `NoCredential`, `Failure`). The ViewModel receives it in the `OnGoogleSignInResult` action and
  passes it to the `SignInWithGoogle` use case.
- The token is never put into `SettingsState`, a `SavedStateHandle`, a route or WorkManager data,
  and is never logged.
- Unit tests check that `toString` is redacted on its own and inside a data class.

### Consequences

- Good, because `ActivityProvider` and the Activity-holding singleton are gone; the picker runs
  where the Activity already is.
- Good, because `GoogleSignInResult.Success` and `SettingsAction.OnGoogleSignInResult` are data
  classes that can be logged or shown in a test failure without exposing the token.
- Good, because the type makes the parameter's meaning explicit; a plain `String` could be any
  text.
- Bad, because the auth api now names a provider-specific credential; another sign-in provider
  would need its own type or a sealed credential type.
- Neutral, because the redaction protects against `toString` only, not against code that reads `.value` on purpose.

## More Information

This is a deliberate exception to "tokens stay in the auth data layer": it applies only to the
inbound credential, never to a stored session token.
