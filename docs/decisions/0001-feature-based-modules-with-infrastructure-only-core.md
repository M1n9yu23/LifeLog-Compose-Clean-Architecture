---
status: accepted
date: 2026-11-29
---

# Split modules by feature, with an infrastructure-only core

## Context and Problem Statement

Up to v1.0 the app was split by layer. `core:data` held the Room database, DataStore, the
full-text search and the dispatcher bindings; `core:domain` held the models, repositories and use
cases of every feature; `core:model` held shared UI models, and `core:designsystem` depended on
`core:domain` because mood icons and colours lived there. Capability modules (`:auth`, `:sync`,
`:notifications`) sat beside six screen modules. Any change to one feature touched the shared
layer modules, and nothing in the build stopped a screen from reaching into another feature's
data. How should the rewritten app be divided?

## Decision Drivers

- A change to one feature should stay inside that feature's modules.
- Cross-feature dependencies should be few, explicit and checked by the build.
- Shared modules should not accumulate business knowledge.
- Each module should be testable on its own, with fakes of the contracts it depends on.

## Considered Options

- Keep the layer modules (`core:data`, `core:domain`, `core:model`) and tidy them up.
- Feature modules split into `api` and `impl:*`, with core limited to infrastructure.
- One module per feature without an `api`/`impl` split.

## Decision Outcome

Chosen option: "feature modules split into `api` and `impl:*`, with core limited to
infrastructure", because it is the only option where the build enforces who may depend on what.

The rules:

- A feature is `feature:<name>:api` plus the `impl` layers it needs (`impl:domain`, `impl:data`,
  `impl:presentation`). `auth` and `reminder` have only `impl:data`.
- `api` is a plain JVM module holding routes, contract interfaces and the types in their
  signatures. It depends only on `core:domain` and other features' `api`.
- No module depends on another feature's `impl`. The cross-feature edges are
  `journal:impl:data → auth:api` (the sync checks the session) and
  `settings:impl:* → auth:api, journal:api, reminder:api`.
- Core is infrastructure with no feature knowledge: `core:domain` (`Outcome`, `DataError`,
  coroutine qualifiers), `core:presentation` (`UiText`, permission requests), `core:designsystem`
  (theme, tokens, icons, components) and `core:camera` (the CameraX wrapper).
- Sharing goes by ownership, not promotion: code two features use lives in the `api` of the
  feature that owns the concept (the session in `auth`, sync commands in `journal`, the reminder
  toggle in `reminder`). Each feature's `impl:data` owns its own storage file.
- Only `:app` depends on the `impl` modules, closes the Hilt graph and assembles navigation.
- Modules with nothing to hold are not created: no `core:network`, because Firestore is used
  only by the journal and is wrapped in `journal:impl:data`; no `core:database` or
  `core:datastore`, because every database and DataStore file belongs to one feature; no
  `core:navigation`, because with Navigation 2 each feature registers its own graph (see ADR 0005).

### Consequences

- Good, because a feature's storage, sync and screens can change without touching another
  feature; the build rejects an `impl` dependency across features.
- Good, because contracts in `api` are small interfaces whose fakes are shared through
  `java-test-fixtures` (`FakeSessionCommands`, `FakeJournalCommands`, ...).
- Good, because mood presentation moved out of the design system into the journal, the only
  feature that knows moods.
- Bad, because there are more modules (16 besides `:app`) and more build files; convention
  plugins in `build-logic` keep each build file to a few lines.
- Bad, because a type that a second feature suddenly needs has to move into an `api`
  deliberately instead of being imported.
- Neutral, because a feature such as `reminder` with no screen of its own is still a feature:
  its toggle lives in settings and talks to `ReminderSettings`.

### Confirmation

`settings.gradle.kts` lists the modules; each module's `build.gradle.kts` shows its project
dependencies. `./gradlew :app:assembleDebug` validates the Hilt graph that only `:app` closes.

## More Information

- ADR 0004 explains why the five journal screens are one feature rather than five.
- ADR 0005 explains why there is no `core:navigation`.
