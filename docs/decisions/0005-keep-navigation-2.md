---
status: accepted
date: 2026-11-29
---

# Keep Navigation 2 with type-safe routes and per-feature graph functions

## Context and Problem Statement

The app navigates between four bottom-bar tabs (home, calendar, mood, gallery), the editor, the
camera the editor opens, and the settings. v1.0 used Navigation Compose 2. Navigation 3 is the
newer option: the app owns the back stack as a list of keys, and screens are resolved through an
entry provider, which in a modular app usually means a `core:navigation` module with a shared
navigator. The rewrite changes the module structure (ADR 0001); should it also change the
navigation library?

## Decision Drivers

- Keep the rewrite focused on structure and correctness; user-visible navigation does not change.
- Features should register their own destinations without knowing each other's screens.
- Routes should be type-safe and stable when classes move.
- The editor must receive the photo the camera took.

## Considered Options

- Migrate to Navigation 3 with a `core:navigation` module.
- Keep Navigation 2 (2.10, type-safe routes) with graph functions per feature.

## Decision Outcome

Chosen option: "keep Navigation 2 with graph functions per feature", because the app's
navigation is a flat set of tabs plus two stacked screens, with no multi-pane layout or custom
back stack logic that Navigation 3 would make easier. Migrating would add a module and change
every screen's entry point without a user-visible gain.

- Routes are `@Serializable` types in the feature's `api` with a pinned `@SerialName`
  (`journal.home`, `journal.editor`, `settings`, ...), so moving a class does not change the
  stored route string. `EditorRoute(entryId: String?)` carries its argument.
- Each `impl:presentation` exposes a `NavGraphBuilder` extension (`journalGraph`,
  `settingsGraph`) that registers its destinations. `:app` assembles them in `LifeLogNavHost`
  and owns cross-feature movement in `LifeLogAppState` (`navigateToEditor`,
  `navigateToSettings`, tab switching with saved state).
- Because graph functions take `NavGraphBuilder` and `NavController`, the `android.feature`
  convention plugin exposes `navigation-compose` as an `api` dependency.
- A destination only one feature opens stays internal: `CameraRoute` is declared `internal` in
  `journal:impl:presentation`, since only the editor opens the camera.
- The camera returns its photo through the editor's back stack entry: it writes the URI under
  `CAPTURED_PHOTO_KEY` in `previousBackStackEntry.savedStateHandle` and pops. The journal graph
  collects that key from the editor entry, passes it to `EditorRoot`, which sends
  `OnPhotoCaptured` and removes the key. The key is read in the graph because the Hilt
  ViewModel's own `SavedStateHandle` is a different instance from the entry's.
- Pops go through a "pop only if this entry is on top" check, so a double tap or a late callback
  cannot pop the screen below.
- There is no `core:navigation` module: nothing needs to be shared between features to navigate.

### Consequences

- Good, because each feature's navigation is one function the app calls, and the camera route
  is not part of any public API.
- Good, because the editor-to-camera result round trip is covered by a Compose device test
  (`EditorCameraNavigationTest`).
- Bad, because the camera result uses a string key on a `SavedStateHandle` instead of a typed
  result; the key is a single `internal const` to keep it in one place.
- Bad, because `navigation-compose` types leak into every presentation module's public API.
- Neutral, because a later move to Navigation 3 would be contained in the graph functions and
  `:app`: routes are already serializable types in each feature's `api`.

## More Information

Revisit when the app needs adaptive multi-pane layouts or other back stack logic that Navigation 3
models directly.
