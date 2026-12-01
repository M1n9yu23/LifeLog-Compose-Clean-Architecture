---
status: accepted
date: 2026-11-29
---

# Split modules by feature, with an infrastructure-only core

## Context and problem statement

Up to v1.0 the app was split by layer. `core:data` held the Room database, DataStore, the
full-text search and the dispatcher bindings. `core:domain` held the models, repositories and use
cases of every feature, and `core:designsystem` depended on it because the mood icons and colours
lived there. `core:model` held shared UI models. Next to these sat six screen modules and
`:auth`, `:sync` and `:notifications`.

Changing one feature meant touching the shared modules, and nothing in the build stopped a screen
from reading another feature's data. How should the rewrite divide the app?

## Decision drivers

- A change to one feature stays inside that feature's modules.
- Dependencies between features are few, and the build checks them.
- Shared modules don't collect business logic.
- Each module can be tested with fakes of the contracts it uses.

## Considered options

- Keep the layer modules (`core:data`, `core:domain`, `core:model`) and tidy them up. Least
  work, but the shared modules grow with every feature and the build still can't stop one
  feature from reaching into another's data.
- Split each feature into `api` and `impl:*` modules, and limit core to infrastructure.
- One module per feature, without an `api`/`impl` split. Fewer modules, but a feature that needs
  another feature's contract would depend on its whole implementation.

## Decision outcome

Chosen option: split each feature into `api` and `impl:*`, because it is the only option where the
build enforces who may depend on what.

- A feature is `feature:<name>:api` plus the `impl` layers it needs (`impl:domain`, `impl:data`,
  `impl:presentation`). `auth` and `reminder` only have `impl:data`.
- `api` is a plain JVM module with routes, contract interfaces and the types in their
  signatures. It depends only on `core:domain` and other features' `api`.
- No module depends on another feature's `impl`. The only edges between features are
  `journal:impl:data` → `auth:api` (sync checks the session) and settings' `impl` modules →
  `auth:api`, `journal:api`, `reminder:api`.
- Core knows nothing about features: `core:domain` (`Outcome`, `DataError`, coroutine
  qualifiers), `core:presentation` (`UiText`, permission requests), `core:designsystem` (theme,
  tokens, icons, components) and `core:camera` (the CameraX wrapper).
- Code that two features share goes into the `api` of the feature that owns the concept, not into
  core: the session in `auth`, sync commands in `journal`, the reminder toggle in `reminder`. Each
  feature's `impl:data` owns its own storage files.
- Only `:app` depends on `impl` modules. It closes the Hilt graph and assembles navigation.
- A module with nothing to hold is not created. There is no `core:network`, since only the journal
  uses Firestore and wraps it in `journal:impl:data`. There is no `core:database` or
  `core:datastore`, since every database and DataStore file belongs to one feature. There is no
  `core:navigation`, since with Navigation 2 each feature registers its own graph (ADR 0005).

### Consequences

- Good, because a feature's storage, sync and screens can change without touching other
  features, and the build rejects an `impl` dependency across features.
- Good, because the `api` contracts are small interfaces, and their fakes are shared through
  `java-test-fixtures` (`FakeSessionCommands`, `FakeJournalCommands` and others).
- Good, because mood presentation moved out of the design system into the journal, the only
  feature that knows about moods.
- Bad, because there are 16 modules besides `:app`, each with its own build file. The convention
  plugins in `build-logic` keep those files to a few lines.
- Bad, because when a second feature needs a type, the type has to be moved into an `api` on
  purpose instead of just imported.
- Neutral, because a feature can have no screen of its own: the `reminder` toggle lives in
  settings and calls `ReminderSettings`.

### Confirmation

`settings.gradle.kts` lists the modules, and each module's `build.gradle.kts` shows its project
dependencies. `./gradlew :app:assembleDebug` checks the Hilt graph that `:app` closes.

## More information

ADR 0004 explains why the five journal screens are one feature, and ADR 0005 why there is no
`core:navigation`.
