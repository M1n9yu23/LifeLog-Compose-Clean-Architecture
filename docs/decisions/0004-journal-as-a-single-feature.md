---
status: accepted
date: 2026-11-29
---

# Keep the five journal screens in one `journal` feature

## Context and Problem Statement

The home list, calendar, mood statistics, photo gallery and editor were five feature modules in
v1.0 (`home`, `calendar`, `mood`, `photo`, `memo`). They all read and write the same rows: the
database had a single table, and every screen was a different view of one journal entry. The
mapping from a mood to its icon, label and colour was copied into six places. With features now
split into `api` and `impl` (ADR 0001), should each tab be its own feature, or should the
journal be one?

## Decision Drivers

- One aggregate (a journal entry with its mood, date and photos) should have one owner for its
  schema, sync and search index.
- The mood vocabulary should be defined once and presented once.
- A feature's `api` should stay a small contract, not a data access layer.

## Considered Options

- One feature per tab (`home`, `calendar`, `mood`, `gallery`, `editor`) over a shared journal
  data feature.
- One `feature:journal` with a package per screen.

## Decision Outcome

Chosen option: "one `feature:journal` with a package per screen", because splitting per tab
would force the shared data feature's `api` to expose the entry model and the whole repository
(observe by date and month, mood counts, photos, search, save, delete) to five consumers. The `api` would
become the repository, and every query a screen needs would be a public contract change.

- `journal:impl:domain` holds `JournalEntry`, `JournalEntryDraft`, `Mood` (14 values, each with a
  `MoodTone`) and the `JournalEntryRepository` interface.
- `journal:impl:data` owns `journal.db`, the hanfts search index, the Firestore data source and
  the sync engine.
- `journal:impl:presentation` has one package per screen (`home`, `calendar`, `mood`, `gallery`,
  `editor`, `camera`) and a `component` package for what they share: `EntryCard`, the mood badge
  and icon, and the month calendar grid used by both the calendar tab and the editor's date dialog.
  `MoodPresentation.kt` is the only place that maps a mood to an icon, a label and a tone colour.
- `journal:api` exposes only what other features need: the routes (`JournalRoute`), and the
  contracts settings uses around sign-in and sign-out (`JournalCommands`,
  `JournalSyncScheduler`). No model is public.

### Consequences

- Good, because the schema, sync and search index have one owner and change together.
- Good, because the mood mapping exists once instead of six times, and the calendar grid is
  shared without a new core component.
- Good, because the public surface of the journal is the routes plus two contracts, and settings
  depends on nothing else from it.
- Bad, because `journal:impl:presentation` is the largest module (six screens with their
  ViewModel tests), so a change to one screen recompiles all of them.
- Neutral, because if a screen ever gets its own data (not entries), it can become a separate
  feature then; nothing in this decision prevents it.

## More Information

ADR 0001 describes the module rules this applies.
