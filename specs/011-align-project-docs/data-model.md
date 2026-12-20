# Data model — Align project documentation with the current state

The feature persists no runtime data. Its records are Markdown: the audit (`audit.md` in this directory, produced during implementation) and the `CHANGELOG.md` *Unreleased* section.

## Documentation file

| Field | Values | Rule |
| --- | --- | --- |
| path | One of the FR-001 paths | Must be tracked on `main` |
| audience | library user, Studio user, contributor | One or more |
| kind | reference, guide, changelog, historical record | Historical records keep their recorded figures (spec edge case) |

## Discrepancy finding

| Field | Rule |
| --- | --- |
| id | `D-NNN`, stable once assigned |
| location | `path:line` at the audit commit |
| statement | Short quote or paraphrase of the documented claim |
| observed | The repository fact |
| source | File and line, command output, or `git` revision that shows the fact |
| disposition | `correct`, `remove`, `keep-historical`, `defer`, `unverified`, `out-of-scope` |
| reason | Required for `keep-historical`, `defer`, `unverified`, `out-of-scope` |
| resolution | Commit or file change that resolves a `correct` or `remove` finding |

A finding is `open` while its `disposition` is not yet assigned. State transitions: `open` → (`correct` | `remove`) → `resolved` (a `resolution` is recorded), or `open` → (`keep-historical` | `defer` | `unverified` | `out-of-scope`), which are final for this feature. SC-001 requires no finding left `open` and every `correct`/`remove` finding `resolved`.

A code defect found during the audit is recorded with disposition `defer` and a note that it needs a separate change (FR-014).

## Unreleased change

| Field | Rule |
| --- | --- |
| pr | Merged after `v1.1.1` and user-facing per [research R1](research.md#r1-reference-state-and-what-counts-as-user-facing) |
| category | `Added`, `Changed`, `Fixed`, `Security` (one heading per category) |
| summary | What a user can now do or observe |
| migration | Required when previously accepted input is rejected or output changes |

## Example check record

| Field | Rule |
| --- | --- |
| location | Page and command or snippet |
| method | `run`, `name-check`, `compile` |
| result | `passed`, `failed`, `unexecuted` with the reason |
