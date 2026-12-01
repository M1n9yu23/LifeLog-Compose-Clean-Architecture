---
status: accepted
date: 2026-11-29
---

# Keep the five journal screens in one `journal` feature

## Context and problem statement

In v1.0 the home list, calendar, mood statistics, photo gallery and editor were five feature
modules (`home`, `calendar`, `mood`, `photo`, `memo`). They all read and wrote the same rows: the
database had one table, and each screen was a different view of the same journal entries. The
mapping from a mood to its icon, label and colour was copied into six places.

Now that features are split into `api` and `impl` (ADR 0001), should each tab be its own
feature, or should the journal be one?

## Decision drivers

- One aggregate (a journal entry with its mood, date and photos) has one owner for its schema,
  sync and search index.
- The mood vocabulary is defined once and presented once.
- A feature's `api` stays a small contract, not a data access layer.

## Considered options

- One feature per tab (`home`, `calendar`, `mood`, `gallery`, `editor`) on top of a shared
  journal data feature.
- One `feature:journal` with a package per screen.

## Decision outcome

Chosen option: one `feature:journal` with a package per screen. Splitting per tab would force the
shared data feature's `api` to expose the entry model and the whole repository (observe by date
and month, mood counts, photos, search, save, delete) to five consumers. That `api` would become
the repository, and every new query a screen needs would change a public contract.

- `journal:impl:domain` holds `JournalEntry`, `JournalEntryDraft`, `Mood` (14 values, each with a
  `MoodTone`) and the `JournalEntryRepository` interface.
- `journal:impl:data` owns `journal.db`, the hanfts search index, the Firestore data source and
  the sync engine.
- `journal:impl:presentation` has one package per screen (`home`, `calendar`, `mood`, `gallery`,
  `editor`, `camera`) and a `component` package for what they share: `EntryCard`, the mood badge
  and icon, and the month grid used by both the calendar tab and the editor's date dialog.
  `MoodPresentation.kt` is the only place that maps a mood to an icon, a label and a tone colour.
- `journal:api` exposes only what other features need: the routes (`JournalRoute`) and the two
  contracts settings uses around sign-in and sign-out (`JournalCommands`,
  `JournalSyncScheduler`). No model is public.

### Consequences

- Good, because the schema, sync and search index have one owner and change together.
- Good, because the mood mapping exists once instead of six times, and the calendar grid is
  shared without a new core component.
- Good, because the journal's public surface is the routes plus two contracts, and settings
  depends on nothing else from it.
- Bad, because `journal:impl:presentation` is the largest module (six screens and their ViewModel
  tests), so changing one screen recompiles all of them.
- Neutral, because a screen that ever gets data of its own (not entries) can still become a
  separate feature then.

## More information

The module rules this follows are in ADR 0001.
