---
status: accepted
date: 2026-11-29
---

# Keep Navigation 2 with type-safe routes and per-feature graph functions

## Context and problem statement

The app moves between four bottom-bar tabs (home, calendar, mood, gallery), the editor, the
camera the editor opens, and the settings. v1.0 used Navigation Compose 2.

Navigation 3 is the newer option. The app owns the back stack as a list of keys and resolves
screens through an entry provider, which in a modular app usually means a `core:navigation` module
with a shared navigator. The rewrite already changes the module structure (ADR 0001). Should it
change the navigation library too?

## Decision drivers

- The rewrite is about structure and correctness; navigation the user sees stays the same.
- Features register their own destinations without knowing each other's screens.
- Routes are type-safe and don't change when a class moves.
- The editor has to receive the photo the camera took.

## Considered options

- Move to Navigation 3 with a `core:navigation` module.
- Keep Navigation 2 (2.10, type-safe routes) with a graph function per feature.

## Decision outcome

Chosen option: keep Navigation 2 with a graph function per feature. The app's navigation is a
flat set of tabs plus two screens stacked on top, with no multi-pane layout or custom back stack
logic that Navigation 3 would make easier. Moving would add a module and change every screen's
entry point, and the user would see no difference.

- Routes are `@Serializable` types in the feature's `api` with a fixed `@SerialName`
  (`journal.home`, `journal.editor`, `settings` and so on), so moving a class doesn't change the
  stored route string. `EditorRoute(entryId: String?)` carries its argument.
- Each `impl:presentation` exposes a `NavGraphBuilder` extension (`journalGraph`,
  `settingsGraph`) that registers its destinations. `:app` puts them together in
  `LifeLogNavHost`, and `LifeLogAppState` handles movement between features
  (`navigateToEditor`, `navigateToSettings`, tab switching that keeps each tab's state).
- Graph functions take `NavGraphBuilder` and `NavController`, so the `android.feature`
  convention plugin exposes `navigation-compose` as an `api` dependency.
- A destination that only one feature opens stays internal. Only the editor opens the camera, so
  `CameraRoute` is `internal` in `journal:impl:presentation`.
- The camera returns the photo through the editor's back stack entry. It writes the URI under
  `CAPTURED_PHOTO_KEY` in `previousBackStackEntry.savedStateHandle` and pops. The journal graph
  collects that key from the editor entry and passes it to `EditorRoot`, which sends
  `OnPhotoCaptured` and removes the key. The key is read in the graph, not in the ViewModel,
  because the Hilt ViewModel's `SavedStateHandle` is a different instance from the entry's.
- A screen pops only if its entry is still on top, so a double tap or a late callback can't pop
  the screen below.
- There is no `core:navigation` module, since features share nothing to navigate.

### Consequences

- Good, because each feature's navigation is one function the app calls, and the camera route
  isn't part of any public API.
- Good, because the editor to camera and back round trip is covered by a Compose device test
  (`EditorCameraNavigationTest`).
- Bad, because the camera result is a string key on a `SavedStateHandle` instead of a typed
  result. The key is a single `internal const`, so it lives in one place.
- Bad, because `navigation-compose` types show up in every presentation module's public API.
- Neutral, because moving to Navigation 3 later would stay inside the graph functions and `:app`;
  the routes are already serializable types in each feature's `api`.

## More information

Revisit this when the app needs adaptive multi-pane layouts or other back stack logic that
Navigation 3 models directly.
