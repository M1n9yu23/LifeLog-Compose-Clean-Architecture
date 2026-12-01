# Architectural decision log

Decisions about LifeLog that are hard to reverse, in the [MADR](https://adr.github.io/madr/)
format. A new record takes the next number. Accepted records are not edited: when a decision
changes, a new record replaces the old one.

Each record also has a Korean version (`NNNN-*.ko.md`), listed in [index.ko.md](index.ko.md).

| ID   | Title                                                                                                                  | Status   | Date       |
| ---- | ---------------------------------------------------------------------------------------------------------------------- | -------- | ---------- |
| 0001 | [Split modules by feature, with an infrastructure-only core](0001-feature-based-modules-with-infrastructure-only-core.md) | accepted | 2026-11-29 |
| 0002 | [Return expected failures as a typed `Outcome`](0002-typed-errors-with-outcome.md)                                     | accepted | 2026-11-29 |
| 0003 | [Model one-off UI events as state the screen consumes and clears](0003-one-off-ui-events-as-state.md)                  | accepted | 2026-11-29 |
| 0004 | [Keep the five journal screens in one `journal` feature](0004-journal-as-a-single-feature.md)                          | accepted | 2026-11-29 |
| 0005 | [Keep Navigation 2 with type-safe routes and per-feature graph functions](0005-keep-navigation-2.md)                   | accepted | 2026-11-29 |
| 0006 | [Pass the Google ID token through the auth api as a redacted value class](0006-google-id-token-type-in-auth-api.md)    | accepted | 2026-11-29 |
