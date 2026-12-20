# Implementation Plan: Align project documentation with the current state

**Branch**: `011-align-project-docs` (worktree under `jqapi-worktrees/`) | **Date**: 2026-12-20 | **Spec**: [spec.md](./spec.md)

## Summary

Bring the tracked user- and contributor-facing Markdown in line with `main` at `8f8d031`. Start with an audit (`audit.md`) seeded by the findings in [research](research.md), then fix the files: add the missing *Unreleased* entries (#142, #143, #144, #166), restore the released 1.1.1 section to its tagged text, repair four broken anchors, document the user-reachable public types that are missing, add three capabilities to the README and manual indexes, rewrite the outdated Studio README introduction, replace internal phase labels, and rename the three `109-*` pages. No code, version or generated file changes.

## Technical Context

**Language/Version**: Markdown (GitHub-flavored). The documented stack is Java 25, Maven 3.9+, TeaVM 0.15 on JDK 25, and Node 22 in CI with React 19, Vite 8, Vitest 4 and TypeScript 6.

**Studio Node.js compatibility**: The Vite dev server and production build use Node 20.19+ within Node 20 or Node 22.12+. The full development suite, including Vitest, uses Node 20.19–20.x, 22.12–22.x, or 24+. CI uses Node 22. See the [locked dependency evidence](research.md#d1-studio-nodejs-compatibility-follow-up).

**Primary Dependencies**: None added. The checks use `git`, `grep` and a standard-library Python 3 script run inline from the [quickstart](quickstart.md).

**Storage**: Files only: the documentation set (FR-001) and audit and supporting artifacts in `specs/011-align-project-docs/` (SC-006).

**Testing**: [Quickstart](quickstart.md) checks V1–V6. Per constitution principle VI, a documentation-only change verifies the affected links, examples and instructions. The existing CI suites must still pass unchanged (SC-006).

**Target Platform**: GitHub rendering of repository Markdown.

**Project Type**: Library plus browser studio; this feature changes documentation only.

**Performance Goals**: Not applicable.

**Constraints**: Do not edit code, POM or package versions, `jqapi-web/src/wasm/jqapi.js`, ignored paths, `AGENTS.md`/`CLAUDE.md` or `.specify/` (FR-014, FR-015). Do not rewrite released changelog sections except the R2 correction. Documentation stays in English.

**Scale/Scope**: 27 Markdown files, 4,450 lines including benchmark records; 15 user-facing PRs since `v1.1.1`; baseline findings: 4 broken anchors, 7 undocumented public types, 3 issue-numbered pages, 7 phase-label lines, 3 capabilities missing from indexes, 1 released-section edit.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principle | Assessment |
| --- | --- |
| I. Public behavior and boundaries | No Java entry point, bridge export, JSON payload, error code or saved-circuit meaning changes. Documentation describes them; it does not redefine them. Where a page and the code disagree and the code looks wrong, the audit defers the code fix (FR-014). |
| II. Extend existing behavior | Existing pages are edited in place; no new file is added outside the spec directory. Renames use `git mv` so history follows. `jqapi.js` is not touched. |
| III. Verify through consumer interfaces | Not applicable to behavior: no code changes. The consumer interface of this feature is the rendered Markdown; quickstart V1–V6 verify it. Commands in V3 are run against the real build; any that cannot run locally are recorded as unexecuted, not passed. |
| IV. Bound untrusted input | Not applicable: no input path, limit or persisted format changes. Documented limits (`JQAPIConfig` 24/12/30, `BrowserBudget` 8 qubits and its other budgets) are checked against source, not altered. |
| V. Ground in repository evidence | Each finding cites the file and line or `git` revision ([data model](data-model.md#discrepancy-finding)). The spec's discrepancy table and research R1–R11 are evidence at `8f8d031`. Untracked specs `001`–`010` are not documented as available features. |
| VI. Test-driven delivery | Documentation-only: run V1–V6 on the baseline first and record the failures (the "red" state: 4 broken anchors, 3 missing changelog entries, 3 numbered pages, 7 phase labels). Fix, then rerun until each prints its expected result. |
| VII. Security by design | No trust boundary changes. The #166 advisory update is recorded under *Security* in *Unreleased*. No credentials or tokens appear in docs or commands. |
| VIII. Synchronized documentation | This feature is the principle-VIII catch-up for PRs #142–#144 and #166. Javadoc is out of scope except where a page quotes it; quoted text must match the source. The README, `CHANGELOG.md` and `docs/` are updated in the same change. `CONTRIBUTING.md` is listed "as applicable" in principle VIII and the Governance section names the README guide, so no new file is needed ([research R9](research.md#r9-contribution-guide)). |

**Pre-research result**: Pass. No violations; Complexity Tracking is not needed.

**Post-design result**: Pass. The design adds one audit file in the spec directory and no tooling, workflow or dependency. The link check is an inline script in the quickstart, not a committed tool ([research R4](research.md#r4-links-and-anchors)).

## Project Structure

### Documentation (this feature)

```text
specs/011-align-project-docs/
├── spec.md
├── plan.md              # This file
├── research.md          # Phase 0: evidence and decisions R1–R11
├── data-model.md        # Phase 1: finding, changelog entry, example check
├── quickstart.md        # Phase 1: validation checks V1–V6
├── contracts/
│   └── documentation-contract.md
├── checklists/
│   └── requirements.md
├── audit.md             # Implementation: discrepancy findings and example checks
└── tasks.md             # Phase 2 ($speckit-tasks)
```

### Files changed by implementation

| Path | Change | Source |
| --- | --- | --- |
| `CHANGELOG.md` | *Unreleased*: merge the split *Added* list; add #142, #143, #144; add *Security* for #166. 1.1.1: restore the tagged frontend bullet. | R1, R2 |
| `README.md` | *What's inside* and documentation links: add composable unitaries, Trotter evolution, OpenQASM linter. Apply the running/building range to the Studio quick start and browser editor instructions. State the full development suite range separately in the installation table or adjacent prose, link to the Studio README, and identify Node 22 as the CI version. Update links to renamed pages. | R3, R6, R8, D1 |
| `jqapi-web/README.md` | Rewrite the introduction to the current Studio features, linking `docs/manual/studio.md`; remove phase and issue labels; describe the bridge as TeaVM-generated JavaScript. | R7 |
| `docs/api/quantum.md` | Fix the `measureQubitAtIndexes` heading anchor; add `resetQubitAtIndexes`. | R4, R5 |
| `docs/api/classical-design.md` | Document `ClassicalRecord` and `ConditionPredicate`, the public types behind classical records and conditions. | R5 |
| `docs/api/simulator.md`, `docs/api/gates.md` | Point the four anchors at the corrected headings. | R4 |
| `docs/api/visualization.md` | Document `UnsupportedSpecVersionException` with the CircuitSpec readers that throw it. | R5 |
| `docs/api/openqasm.md`, `docs/manual/openqasm.md` | Replace "Phase A/B" with the supported features. | R7 |
| `docs/api/109-param-circuit.md` → `docs/api/parametric-circuit.md` | Rename and retitle. | R8 |
| `docs/manual/109-parametric.md` → `docs/manual/parametric-circuits.md` | Rename and retitle. | R8 |
| `docs/manual/109-reuse-measurement.md` → `docs/manual/parametric-reuse-measurement.md` | Rename and retitle; mark as a dated record. | R8 |
| `docs/api/README.md`, `docs/manual/README.md` | Update links to renamed pages; add missing capabilities to the manual index. | R6, R8 |
| Other pages in the set | Only corrections found by the full audit. | FR-003 |

**Structure Decision**: Documentation-only change on a dedicated branch in a worktree under `/Users/aitan/workspace/jqapi-worktrees/`. No source tree changes.

## Delivery sequence

1. **Baseline (red)**: Run quickstart V1–V6 at `main`. Record outputs as the first audit entries.
2. **Audit (US1)**: Read every file in the set against the repository. Seed with research R1–R11 and the spec's table; add findings with dispositions.
3. **Changelog (US2)**: Fix *Unreleased* and restore the 1.1.1 bullet; V5 green.
4. **Install and indexes (US3)**: README, Studio README, manual index; run V2 and V3, recording each affected instruction and example.
5. **API reference (US4)**: Anchors, missing sections, sampled name checks; V1 and V4 green.
6. **Names and labels (US5)**: Renames, retitles, phase labels; V1 and V6 green.
7. **Close**: Every `correct`/`remove` finding resolved; V1–V6 at expected results; CI green on the PR with no code changes.

### D1 follow-up for FR-006 and US3

1. Use the [V2 Node.js check](quickstart.md#v2-versions) to record the root README mismatch against the lockfile. The combined running and development requirement currently includes Node 23, which Vitest excludes.
2. Update the root README as described above and compare its wording with the Studio README. Record the correction in the audit using the existing finding and check record definitions.
3. Rerun V2 and the affected README quick start on the Node 22 CI line. Record the dependency range comparison separately from the command run, including the Node version used for the latter.

**D1 constitution check (before and after design)**: Principles III and VI are addressed by checking the reader-facing requirements against the lockfile and verifying the affected quick start with the CI toolchain. Principle VIII requires the two README descriptions to agree before the correction closes. The design has no changes to dependencies, application behavior, or persisted records. The existing public documentation mismatch remains open until the README change and checks are complete.

## Residual items outside this feature

- `AGENTS.md` (ignored local file) is stale: generated 2025-01-02, Node 20+. Noted in the audit for the maintainer.
- A Markdown link check in CI would prevent anchor drift; propose separately if wanted.
- Public implementation types (`OperatorExecutor` and its two implementations, `JsonParser`) are listed as intentionally undocumented; narrowing their visibility would be an API change for a separate spec.
