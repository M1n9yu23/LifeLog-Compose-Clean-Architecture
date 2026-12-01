# Architectural Decision Log

This is the index of Architectural Decision Records (ADRs) for LifeLog, kept in the
[MADR](https://adr.github.io/madr/) format. Each row links to one decision record. New decisions
are appended with the next incrementing ID; accepted records are an immutable historical log — a
changed decision is captured as a new ADR that supersedes the old one.

Every record also has a Korean version (`NNNN-*.ko.md`); see [index.ko.md](index.ko.md).

| ID   | Title                                                                                                                  | Status   | Date       |
| ---- | ---------------------------------------------------------------------------------------------------------------------- | -------- | ---------- |
| 0001 | [Split modules by feature, with an infrastructure-only core](0001-feature-based-modules-with-infrastructure-only-core.md) | accepted | 2026-11-29 |
| 0002 | [Return expected failures as a typed `Outcome`](0002-typed-errors-with-outcome.md)                                     | accepted | 2026-11-29 |
| 0003 | [Model one-off UI events as state the screen consumes and clears](0003-one-off-ui-events-as-state.md)                  | accepted | 2026-11-29 |
| 0004 | [Keep the five journal screens in one `journal` feature](0004-journal-as-a-single-feature.md)                          | accepted | 2026-11-29 |
| 0005 | [Keep Navigation 2 with type-safe routes and per-feature graph functions](0005-keep-navigation-2.md)                   | accepted | 2026-11-29 |
| 0006 | [Pass the Google ID token through the auth api as a redacted value class](0006-google-id-token-type-in-auth-api.md)    | accepted | 2026-11-29 |
