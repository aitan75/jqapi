---

description: "Task list for aligning project documentation with the current state"
---

# Tasks: Align project documentation with the current state

**Input**: Design documents from `specs/011-align-project-docs/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md), [data-model.md](data-model.md), [contracts/documentation-contract.md](contracts/documentation-contract.md), [quickstart.md](quickstart.md)

**Tests**: Constitution principle VI applies. For this documentation-only change, the "test" for each story is the quickstart check that covers it. Each story runs its check first and records the failure (red), then edits, then reruns it until it shows the expected result (green). No production code changes, so no JUnit, Vitest or Playwright tests are added.

**Organization**: Tasks are grouped by user story. US1 (audit) and US2 (changelog) are both P1; US1 is the MVP because every other fix is traced to an audit finding.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: User story from spec.md (US1–US5)
- `audit.md` means `specs/011-align-project-docs/audit.md`. Every finding uses the fields of `data-model.md` Discrepancy finding (`id`, `location`, `statement`, `observed`, `source`, `disposition`, `reason`, `resolution`); every executed check uses `data-model.md` Example check record (`location`, `method`, `result`).

## Path Conventions

Documentation set (FR-001): `README.md`, `CHANGELOG.md`, `jqapi-web/README.md`, `docs/api/**`, `docs/manual/**`, `docs/benchmarks/**`, `docs/java-25-review.md`. Nothing outside this set and `specs/011-align-project-docs/` may change (FR-014, FR-015, contract C8).

---

## Phase 1: Setup

**Purpose**: Branch and working record

- [X] T001 Create branch `011-align-project-docs` from `main` in a new worktree at `/Users/aitan/workspace/jqapi-worktrees/011-align-project-docs`, and copy `specs/011-align-project-docs/` from the main checkout into it (the spec directory is untracked on `main`). Record the base commit SHA at the top of `specs/011-align-project-docs/audit.md` as the reference state (FR-002).
- [X] T002 Create `specs/011-align-project-docs/audit.md` with four sections: *Documentation set* (one row per file from `git ls-files` with `data-model.md` Documentation file.path, Documentation file.audience and Documentation file.kind), *Baseline checks* (columns `data-model.md` Example check record.location, Example check record.method, Example check record.result), *Findings* (columns from `data-model.md` for `Discrepancy finding.id`, `Discrepancy finding.location`, `Discrepancy finding.statement`, `Discrepancy finding.observed`, `Discrepancy finding.source`, `Discrepancy finding.disposition`, `Discrepancy finding.reason` and `Discrepancy finding.resolution`), *Out of scope notes*.

---

## Phase 2: Foundational

**Purpose**: Red baseline and seeded findings that every story depends on

**⚠️ CRITICAL**: No story work begins until T003 and T004 are done

- [X] T003 Run quickstart checks V1, V2, V4, V5 and V6 from `specs/011-align-project-docs/quickstart.md` at the base commit and record each output in `audit.md` *Baseline checks*, setting `Example check record.result` to `failed` where the output differs from the expected result. Expected baseline: V1 `broken 4`; V4 seven undocumented types; V5 #142, #143, #144 missing and a 1.1.1 diff; V6 three `109-*` pages and seven phase-label lines.
- [X] T004 Seed `audit.md` *Findings* with one finding per row of the spec's *Context and observed discrepancies* table and per observation in research R1–R11, using the definitions in `data-model.md` for `Discrepancy finding.location`, `Discrepancy finding.statement`, `Discrepancy finding.observed`, `Discrepancy finding.source` and `Discrepancy finding.disposition` (for example R9 `CONTRIBUTING.md` → `out-of-scope` with the R9 reason as `Discrepancy finding.reason`, which satisfies FR-011). Leave `.resolution` empty.

**Checkpoint**: Baseline is red and recorded; stories can start.

---

## Phase 3: User Story 1 – Know which documentation statements are wrong (Priority: P1) 🎯 MVP

**Goal**: A complete, dispositioned audit of the documentation set (FR-003, SC-001).

**Independent Test**: A reviewer picks five findings from `audit.md` and confirms each against its `source`.

- [X] T005 [US1] Audit `README.md` against `pom.xml`, `jqapi-web/package.json`, `.github/workflows/*.yml` and `src/main/java/`: requirements, commands, *What's inside* (missing observables, parametric circuits, composable unitaries, Trotter evolution, the linter, Studio live state views, teleportation and budgets), the *Documentation* link list (missing observables, OpenQASM reference, browser bridge, classical design), *Size limits* and *Supported gates*. Add findings to `audit.md`.
- [X] T006 [US1] Audit `CHANGELOG.md` against `git log v1.1.1..HEAD --merges` and `git show v1.1.1:CHANGELOG.md` using research R1 and R2; add one finding per missing or misplaced entry to `audit.md`.
- [X] T007 [US1] Audit `jqapi-web/README.md` against `jqapi-web/package.json`, `jqapi-web/src/` and `docs/manual/studio.md` (feature list, scripts, Node version, regeneration steps, phase labels per research R7); add findings to `audit.md`.
- [X] T008 [US1] Audit `docs/api/README.md`, `docs/api/quantum.md`, `docs/api/gates.md`, `docs/api/simulator.md`, `docs/api/math.md` against the matching classes in `src/main/java/org/aitan/jqapi/{quantum,math}/`: every named type and method exists with the documented parameters, return type and exceptions (FR-009); limits match `JQAPIConfig`. Add findings to `audit.md`.
- [X] T009 [US1] Audit `docs/api/visualization.md`, `docs/api/openqasm.md`, `docs/api/observables.md`, `docs/api/browser-bridge.md`, `docs/api/classical-design.md` and `docs/api/109-param-circuit.md` against `src/main/java/org/aitan/jqapi/{visualization,observable,quantum/classical}/` and `jqapi-wasm/src/main/java/org/aitan/jqapi/wasm/` (exports, error codes, `BrowserBudget` limits, JSON fields); add findings to `audit.md`.
- [X] T010 [US1] Audit `docs/manual/*.md` (README, concepts, examples, openqasm, studio, scientific-validation, build-integrity, `109-parametric.md`, `109-reuse-measurement.md`): instructions, versions, class and method names in snippets, and whether any snippet presented as a complete program needs compiling (research R10). Add findings to `audit.md`.
- [X] T011 [US1] Audit `docs/benchmarks/**` and `docs/java-25-review.md`, whose `data-model.md` Documentation file.kind is historical record: each states its date and commit; only factual errors about their own date get `correct`, everything else `keep-historical` (see `data-model.md` for `Discrepancy finding.disposition` and `Discrepancy finding.reason`). Add findings to `audit.md`.
- [X] T012 [US1] Record in `audit.md` *Out of scope notes* the stale `AGENTS.md` facts (research R11) and any code defect found by T005–T011 with disposition `defer` and a note that it needs a separate change (FR-014).
- [X] T013 [US1] Review `audit.md`: every finding has a `disposition` from `data-model.md` Discrepancy finding.disposition and a `reason` where that field requires one; no finding is left `open`.

**Checkpoint**: Audit complete; US2–US5 resolve its `correct`/`remove` findings.

---

## Phase 4: User Story 2 – Learn what changed since 1.1.1 from the changelog (Priority: P1)

**Goal**: *Unreleased* lists every user-facing change since `v1.1.1`; released sections match their tags (FR-004, FR-005, contract C5, C6).

**Independent Test**: Quickstart V5.

### Test for User Story 2

- [X] T014 [US2] Rerun quickstart V5 and confirm it fails for the intended reasons (#142, #143, #144 absent from *Unreleased*; 1.1.1 differs from the tag); record in `audit.md`.

### Implementation for User Story 2

- [X] T015 [US2] In `CHANGELOG.md` *Unreleased*, merge the three blank-line-separated *Added* blocks into one list and order categories Added, Changed, Fixed, Security (contract C5).
- [X] T016 [US2] In `CHANGELOG.md` *Unreleased → Added*, add entries per `data-model.md` definitions of `Unreleased change.pr`, `Unreleased change.category` and `Unreleased change.summary` for #142 (`UnitaryOperation`: adjoint, powers, controlled powers, qubit remapping), #143 (`CircuitLinter` educational hints for circuits and OpenQASM, bridge `lint`/`lintQasm` exports) and #144 (`TrotterEvolution`, first- and second-order Trotter–Suzuki). Take wording from `docs/api/quantum.md` `UnitaryOperation` and `TrotterEvolution` sections and `docs/manual/openqasm.md` *Educational circuit hints*.
- [X] T017 [US2] In `CHANGELOG.md` 1.1.1 *Changed*, restore the frontend bullet to the text in `git show v1.1.1:CHANGELOG.md` (Vite 8.3, no advisory sentence), and add under *Unreleased → Security* the #166 update (Vite 8.4.4, Vitest 4.1.12, source-map-js 1.3.0 resolving published advisories in development tooling) per research R2.
- [X] T018 [US2] Check every *Unreleased* entry that rejects previously accepted input or changes output (#141 `MULTI_CONTROLLED` import restriction and 8-bit browser limit, #167 `GateSpec` measurement/reset validation, the parallel same-kind gate rejection) has the migration text required by `data-model.md` Unreleased change.migration; add it in `CHANGELOG.md` where missing.
- [X] T019 [US2] Rerun quickstart V5; it shows the expected result. Set `data-model.md` Discrepancy finding.resolution for the resolved US2 findings in `audit.md`.

**Checkpoint**: Changelog complete and independently verifiable.

---

## Phase 5: User Story 3 – Install, build and run by following the README and manuals (Priority: P2)

**Goal**: Requirements, commands and feature overviews match the build and CI (FR-006, FR-007, FR-010, contract C2, C3).

**Independent Test**: Quickstart V2 and V3.

### Test for User Story 3

- [X] T020 [US3] Rerun quickstart V2 and confirm the README Node statement (20.19+ with no CI note) and any other T005/T007 version findings appear; record in `audit.md`.

### Implementation for User Story 3

- [X] T021 [P] [US3] In `README.md`: update *What's inside* with the capabilities missing per T005 (observables, parametric circuits, composable unitaries, Trotter evolution, circuit linter, Studio live state views, guided teleportation and browser budgets), each linked to its existing reference section; complete the *Documentation* list with links to `docs/api/observables.md`, `docs/api/openqasm.md`, `docs/api/browser-bridge.md`, `docs/api/classical-design.md`; state Node 20.19+ within Node 20 or 22.12+, and that CI uses Node 22 (research R3); apply the other T005 `correct` findings.
- [X] T022 [P] [US3] In `jqapi-web/README.md`: rewrite the introduction to summarize current Studio features and link `../docs/manual/studio.md` instead of repeating it; describe `src/wasm/jqapi.js` as TeaVM-generated JavaScript; remove "Phase 2b" and "Issue #5 phase 2c" (research R7); apply the other T007 `correct` findings.
- [X] T023 [P] [US3] In `docs/manual/README.md`: add Trotter evolution, composable unitaries and the circuit linter to *Manual contents* or point to their sections in `examples.md`/`openqasm.md` (research R6); apply the T010 `correct` findings for requirements and installation.
- [X] T024 [US3] Run quickstart V3 on JDK 25, Maven 3.9+ and Node 22.12 or newer within Node 22. Record each affected command and example in `audit.md` as `data-model.md` Example check record.location (page and command), Example check record.method and Example check record.result; a command that cannot run locally is `unexecuted` with its reason (spec edge case). Fix any page whose command fails as written.
- [X] T025 [US3] Rerun quickstart V2; every printed version matches a build or CI fact, is historical, or is explained. Set `data-model.md` Discrepancy finding.resolution for the US3 findings in `audit.md`.

**Checkpoint**: A new contributor can follow the README alone (SC-005).

---

## Phase 6: User Story 4 – Trust API reference examples and links (Priority: P2)

**Goal**: Links resolve and named API elements match the source (FR-008, FR-009, contract C1, C4).

**Independent Test**: Quickstart V1 and V4, plus a 10-item sample (SC-004).

### Test for User Story 4

- [X] T026 [US4] Rerun quickstart V1 and V4; confirm `broken 4` and the seven undocumented types; record in `audit.md`.

### Implementation for User Story 4

- [X] T027 [US4] In `docs/api/quantum.md`, rename the heading `measureQubitAtIndexes(List<Integer> indexes)` to the `measureQubitAtIndexes(List<Integer>)` form so the existing anchors resolve, and add a `resetQubitAtIndexes(List<Integer>)` section after it describing the method at `src/main/java/org/aitan/jqapi/quantum/QuantumRegister.java:499` (parameters, effect, exceptions from its Javadoc). Check `git grep -n 'measurequbitatindexes'` for other inbound anchors.
- [X] T028 [US4] Rerun quickstart V1 against `docs/api/simulator.md` and `docs/api/gates.md`; if an anchor still fails, update the link in that file to the heading's actual slug.
- [X] T029 [P] [US4] In `docs/api/classical-design.md`, document `ClassicalRecord` from `src/main/java/org/aitan/jqapi/quantum/classical/` and list it in `docs/api/README.md`. Record the intentional `ConditionPredicate` exception in the audit.
- [X] T030 [P] [US4] In `docs/api/visualization.md`, document `UnsupportedSpecVersionException` as thrown by `CircuitSpec` construction and `CircuitSpecJson.fromJson` for versions other than 1 and 2 (`src/main/java/org/aitan/jqapi/visualization/spec/CircuitSpec.java:11`, `CircuitSpecJson.java:224`).
- [X] T031 [US4] Record in `audit.md` `OperatorExecutor`, `ParallelOperatorExecutor`, `SequentialOperatorExecutor` and `JsonParser` as public implementation details intentionally undocumented with disposition `out-of-scope` and the research R5 reason.
- [X] T032 [US4] Apply the remaining T008 and T009 `correct` findings in the `docs/api/*.md` files they name.
- [X] T033 [US4] Sample 10 documented API names, error codes or JSON fields across `docs/api/` and confirm each against source; record the sample and result in `audit.md` (SC-004). Rerun V1 and V4: `broken 0` and no missing entries. Add missing user-facing types and bridge exports to `docs/api/README.md` and check documented exceptions against the audit. Set `data-model.md` Discrepancy finding.resolution for the US4 findings in `audit.md`.

**Checkpoint**: Reference pages resolve and match the source.

---

## Phase 7: User Story 5 – Navigate documentation by topic (Priority: P3)

**Goal**: Topic names, no internal phase labels, dated records marked (FR-012, FR-013, contract C7).

**Independent Test**: Quickstart V6 and V1.

### Test for User Story 5

- [X] T034 [US5] Rerun quickstart V6; confirm the three `109-*` pages and the phase-label lines; record in `audit.md`.

### Implementation for User Story 5

- [X] T035 [US5] `git mv docs/api/109-param-circuit.md docs/api/parametric-circuit.md`, `git mv docs/manual/109-parametric.md docs/manual/parametric-circuits.md`, `git mv docs/manual/109-reuse-measurement.md docs/manual/parametric-reuse-measurement.md`; remove `(#109)` from their titles.
- [X] T036 [US5] Update every inbound link found by `git grep -n '109-'` in the documentation set, including `docs/api/README.md`, `docs/manual/README.md`, `README.md` and the renamed pages' links to each other.
- [X] T037 [US5] At the top of `docs/manual/parametric-reuse-measurement.md`, state that the figures apply to the recorded date and commit and are not a current performance claim; confirm `docs/benchmarks/*/README.md` and `docs/java-25-review.md` already do so or fix per T011 findings.
- [X] T038 [P] [US5] In `docs/api/openqasm.md`, retitle *Classical execution: phases A and B* and replace "Phase A/B" with the supported features (unitary gates, reset and measurement; one-bit `if` conditions); update any inbound anchor found by `git grep -n 'phases-a-and-b'`.
- [X] T039 [P] [US5] In `docs/manual/openqasm.md`, replace the "Phase A / phase B" sentences at lines 40–41 with the supported features.
- [X] T040 [US5] Rerun quickstart V6 and V1; both show the expected results. Set `data-model.md` Discrepancy finding.resolution for the US5 findings in `audit.md`.

**Checkpoint**: All stories complete.

---

## Phase 8: Polish & Cross-Cutting Concerns

- [X] T041 Run quickstart V1–V6 in full on the branch and record final results in `audit.md`; every `correct`/`remove` finding has a `data-model.md` Discrepancy finding.resolution (SC-001).
- [X] T042 Run `mvn -B verify` from the worktree root and compare the core, bridge and Studio results at the audit baseline and candidate using equivalent toolchains (SC-006). Record each suite result or its exact blocker in `specs/011-align-project-docs/audit.md`.
- [X] T043 Run `git diff --name-only 8f8d031` and confirm only documentation-set files and `specs/011-align-project-docs/` changed (contract C8); confirm no `.java`, `pom.xml`, `package.json`, lockfile or `jqapi-web/src/wasm/jqapi.js` change.
- [X] T044 Write the PR description: link each user story to its quickstart check with the red baseline and green result (constitution VI review rule), and list the `defer` and out-of-scope notes from `audit.md`.

---

## Dependencies & Execution Order

### Phase dependencies

- **Setup (T001–T002)** → **Foundational (T003–T004)** → stories.
- **US1 (T005–T013)** feeds US2–US5: each story's implementation resolves US1 findings. US2–US5 may start once the audit task for their files is done:
  - US2 needs T006.
  - US3 needs T005, T007, T010.
  - US4 needs T008, T009.
  - US5 needs T009, T010, T011.
- **US5 after US3/US4 on shared files**: T036 edits `README.md`, `docs/api/README.md` and `docs/manual/README.md`, which T021, T023 and T029 also edit; run T036 after them.
- **Polish (T041–T044)** after all stories.
- **US3 D1 follow-up (T047–T049)** after the completed feature and convergence work. Run T047 before T048, then T049 to verify the corrected instructions and close the audit finding.

### Within each story

Test task (red) → edits → rerun (green) → `resolution` recorded.

### Parallel opportunities

- T021, T022, T023 (different files) in US3.
- T029, T030 in US4.
- T038, T039 in US5.
- After T013, US2 and US4 touch disjoint files and can run side by side; US3 and US5 share index files (see above).
- The D1 follow-up is sequential. The README edit depends on the recorded baseline, and the final checks depend on the edit.

## Parallel Example: User Story 3

```text
T021 README.md
T022 jqapi-web/README.md
T023 docs/manual/README.md
```

## Implementation Strategy

### MVP

T001–T013: the audit alone tells the maintainer everything that is wrong (US1 independent test).

### Incremental delivery

1. Audit (US1), then changelog (US2): the two P1 stories, shippable as one PR.
2. US3 and US4 next, US5 last.
3. One PR for the feature is expected; if it grows, split after US2 at a green V5.

## Notes

- Commit after each story's green rerun.
- Do not regenerate expected outputs or edit code to make a check pass; a code defect is a `defer` finding (FR-014).

---

## Phase 9: Convergence

- [X] T045 In `specs/011-align-project-docs/audit.md`, fill `Discrepancy finding.resolution` per `data-model.md` for D-008 with the renames to `docs/api/parametric-circuit.md`, `docs/manual/parametric-circuits.md` and `docs/manual/parametric-reuse-measurement.md` (T035–T036); check that no `correct`/`remove` finding has an empty resolution, per SC-001
- [X] T046 In `CHANGELOG.md` *Unreleased*, make the number references consistent: 7 entries cite issue numbers (#125, #113, #111, #50, #127) and the rest cite none. Remove all seven references to match the 1.1.0 and 1.1.1 sections. Use the V5 format check to verify there are no parenthesized issue or PR numbers and the released sections are unchanged.

---

## Phase 10: User Story 3 follow-up for D1 (Priority: P2)

**Goal**: State the Node.js requirements for starting or building Studio and for running its full development suite (FR-006, contract C2).

**Independent Test**: Use V2 to compare the two README ranges with the locked tools and the CI workflow, taking Node 23 as the boundary case. Use the V3 README Studio quick start on a clean checkout with Node 22.12 or later within Node 22 and confirm the Studio home page responds over HTTP (SC-005).

### Baseline check

- [X] T047 [US3] Before editing `README.md`, run the D1 block in `specs/011-align-project-docs/quickstart.md` V2 against `jqapi-web/package-lock.json`, `jqapi-web/README.md` and `.github/workflows/web.yml`. Confirm that the root installation table's combined range includes Node 23, which Vitest excludes. Record the failed comparison in `specs/011-align-project-docs/audit.md` using the `data-model.md` definitions of `Example check record.location`, `Example check record.method` and `Example check record.result`. Add a finding with disposition `correct` and a stable ID from `data-model.md` `Discrepancy finding.id`.

### Documentation correction

- [X] T048 [US3] Update `README.md` after T047. Apply the starting/building range to the Studio quick start and browser editor instructions. State the full development suite range separately in or next to the installation table, link `jqapi-web/README.md`, and identify Node 22 as the CI major. Check that the ranges agree with the D1 decision in `specs/011-align-project-docs/research.md`.

### Verification

- [X] T049 [US3] After T048, rerun the D1 V2 check in `specs/011-align-project-docs/quickstart.md` and the V3 Studio quick-start block from `README.md` in a clean checkout with Node 22.12 or later within Node 22. Confirm the home page responds over HTTP and stop the server. In `specs/011-align-project-docs/audit.md`, record the range comparison and the command run separately using the `data-model.md` definitions of `Example check record.location`, `Example check record.method` and `Example check record.result`. Include the exact Node version used. After both checks pass, record the README correction under `data-model.md` `Discrepancy finding.resolution` for the T047 finding.

**Checkpoint**: Both READMEs agree with the locked tools, the Node 22 quick start succeeds, and the audit records the correction.


## Phase 11: Convergence

- [X] T050 Complete the missing source citations for D-409, D-418 and D-419 in `specs/011-align-project-docs/audit.md`, record the delivered renames for D-420, and reconcile the migration note with T046. Verify that every finding has its evidence source and that every `correct` or `remove` finding links to its resolution per FR-003, US1/AC1, SC-001 (partial)
- [X] T051 Correct the `GateSpec` migration entry in `CHANGELOG.md` *Unreleased* so it describes how to preserve the prior behavior for valid-target measurements and resets separately, and what to do with targetless gates. Verify the rejected operands against `GateSpec.java` and `CircuitSpecRoundTripV2Test.java`, and rerun V5 per FR-004, US2/AC2, T018 (partial)
- [X] T052 Add direct reference links from the capability entries in `README.md` *What's inside* and `docs/manual/README.md` for sampling, parameterized circuits, composable unitaries, Trotter evolution, circuit lint, and Studio live views, teleportation and budgets. Check that the corresponding available API and manual index entries link to the relevant sections and rerun V1 per FR-007, US3/AC3, T021–T023 (partial)
- [X] T053 Correct the `lintQasm` success shape in `docs/api/browser-bridge.md` so diagnostic objects contain their own line/column locations, clarify the disabled-rule argument for both lint exports, and scope the zero-classical-bit v2 conversion to the QASM import path. Verify the response and Studio import distinction against `JqapiBridge.java`, `jqapi-web/src/model/qasm.ts`, `jqapi-web/src/model/circuit.ts` and their existing tests per FR-009, US4/AC2, T009 (partial)
- [X] T054 Document the classical-register restriction on ASCII rendering in `README.md` and the renderer section of `docs/api/visualization.md`. Describe the JSON limits in `docs/api/visualization.md` and `docs/api/observables.md` as Java string lengths and verify the wording against `AsciiCircuitRenderer.draw(CircuitSpec)`, `CircuitSpecJson.fromJson` and `PauliSumJson.fromJson` per FR-009, US4/AC2 (partial)
- [X] T055 Reconcile the runnable examples inventory with `specs/011-align-project-docs/audit.md` V3 results. Record separate checks for uncovered commands, including the Python interop block in `docs/api/openqasm.md` and fixture regeneration in `docs/manual/scientific-validation.md`. Use a disposable checkout for regeneration and record the result or exact blocker for each example per FR-010, T024, T041 (partial)
- [X] T056 Use consistent TeaVM JavaScript terminology for the bundled engine in `README.md`, `jqapi-web/README.md` and `docs/manual/README.md`, and make the root rebuild heading and toolchain table cover changes in either core or the bridge. Verify the build description against `jqapi-wasm/pom.xml` and both README command blocks, then rerun the affected V1 and V2 checks per FR-006, plan: TeaVM ES2015 bridge, T021–T022 (partial)
- [X] T057 Update the localization description in `jqapi-web/README.md` to match the messages shown in the Studio, including the remaining English-only diagnostics. Check the wording against `jqapi-web/src/App.tsx` and `jqapi-web/src/i18n.ts`, and record the documentation correction and separate code follow-up for D-119 in `specs/011-align-project-docs/audit.md` per FR-003, FR-014, T007 (partial)


## Phase 12: Convergence

- [X] T058 Clarify the same-level multi-qubit import rule in `CHANGELOG.md` *Unreleased*, `jqapi-web/README.md` and `docs/manual/studio.md`. Explain that the editor treats controlled X and single-control phase as distinct types even though both use `MULTI_CONTROLLED` in JSON. Scope the MC-X statement in the root `README.md` to the palette. Verify that one controlled X and one controlled phase on disjoint wires are accepted and preserved in one level, while two controlled-X gates in that level are rejected. Record the check in `specs/011-align-project-docs/audit.md` per FR-004, FR-009, US4/AC2 (partial)
- [X] T059 In the root `README.md` *What's inside* table, link the simulator, algorithm APIs, CircuitSpec and ASCII renderer entries directly to their existing reference sections in `docs/api/`, then rerun V1 to verify the targets per FR-007, US3/AC3 (partial)
- [X] T060 Correct the explanation of the 30-qubit integer-dimension cap in `README.md` *Size limits*. Check it against `JQAPIConfig.ABSOLUTE_MAX_QUBITS` and verify that `2^30` fits in a signed Java `int` while `2^31` exceeds its positive range per FR-009, T005 (partial)


## Phase 13: Convergence

- [X] T061 Correct `docs/api/quantum.md` and `docs/manual/concepts.md` to describe `getQubitRegisterState()` as a marginal-probability reconstruction that rejects nonfactorizing basis probabilities and cannot detect every entangled state. Describe `getRegisterState()` as returning a mutable defensive copy. Verify a phase-entangled input with independent basis probabilities and a mutation of the returned snapshot, then record the discrepancy and the observed behavior for a separate code follow-up in `specs/011-align-project-docs/audit.md` per FR-009, US4/AC2, FR-003, FR-014, T008 (contradicts)
- [X] T062 Clarify in `docs/manual/openqasm.md` that an unconditional explicit `id` on the same qubit can intervene between Hadamards flagged by `QED001`. Verify against `CircuitLinterTest.explicitIdentityCountsAsUsageButNotAsAnOperation` and record the correction in `specs/011-align-project-docs/audit.md` per FR-009, US4/AC2 (contradicts)
- [X] T063 In `specs/011-align-project-docs/audit.md`, record a separate V3 result or exact blocker for the `src/test/python/openqasm_interop.py --generate` workflow documented in `docs/api/openqasm.md`. Use a disposable checkout, check the regenerated OpenQASM fixtures with the Maven and external interoperability steps, and record the outcome per FR-010, T024, T041, T055 (partial)
- [X] T064 Link CircuitSpec JSON and ASCII rendering from the reference index in `docs/manual/README.md` to their existing sections in `docs/api/visualization.md`, then rerun V1 to verify the targets per FR-007, US3/AC3 (partial)

## Phase 14: Convergence

- [X] T065 Correct `README.md` *What's inside* and *Size limits* to distinguish the `JQAPIConfig` ceiling from the capacity of the interleaved state array. Verify that `2^30` fits in a Java `int` and that `new QuantumRegister(30, JQAPIConfig.sequential(30))` throws `NegativeArraySizeException` when the required `2^31` array length overflows. Record the observed failure in `specs/011-align-project-docs/audit.md` as a separate code follow-up per FR-003, FR-009, FR-014, US4/AC2, T060 (contradicts)
- [X] T066 In `docs/api/math.md`, describe `ComplexVector.factorize` as per-qubit marginal reconstruction and explain that `QuantumRegister.getQubitRegisterState()` checks whether joint basis probabilities factorize. Add the missing `QubitOne` and `QubitZero` imports to the tensor-product example. Run the snippet in a Java 25 harness, verify the `|10>` result and use the T061 phase-entangled probe to confirm the documented distinction. Record both checks in `specs/011-align-project-docs/audit.md` per FR-009, FR-010, US4/AC2, T008, T061 (partial)
- [X] T067 Clarify the boolean `QuantumRegister.applyOperator` overload in `docs/api/quantum.md` and `docs/api/simulator.md`. Document that `false` uses the inline loop and `true` delegates to the configured `OperatorExecutor` regardless of the automatic threshold and enable flag. Verify that `JQAPIConfig.sequential(...)` supplies a `SequentialOperatorExecutor` and cross-check the explicit paths against `QuantumRegisterParallelTest`. Record the correction in `specs/011-align-project-docs/audit.md` per FR-009, US4/AC2, T008 (contradicts)
- [X] T068 In `README.md` *Size limits*, attribute the five-second deadline to the Studio worker client and list the Java `BrowserBudget` admission limits separately. Verify against `jqapi-web/src/wasm/client.ts`, `jqapi-web/src/wasm/policy.ts`, `BrowserBudget.java` and the existing browser bridge reference. Record the correction in `specs/011-align-project-docs/audit.md` per FR-009, US4/AC2, T005 (contradicts)
- [X] T069 Add direct links in `docs/manual/README.md` for the classical feed-forward and Hamiltonian expectation examples and the Studio observables walkthrough in `docs/manual/examples.md`. Rerun V1 and record the index correction in `specs/011-align-project-docs/audit.md` per FR-007, US3/AC3, T023, T052 (partial)

## Phase 15: Convergence

- [X] T070 Correct the reflected parametric gate descriptions in `docs/api/visualization.md` and `docs/api/parametric-circuit.md`. Verify with Java 25 that a rotation targeting non-adjacent qubits runs when bound directly, that `CircuitSpecs.toSpec` produces a multi-target `GENERIC` placement with a 2×2 matrix that fails JSON reload and execution, and that `bindToSpec` preserves the equivalent executable circuit through JSON. Record the discrepancy and defer the mapper fix in `specs/011-align-project-docs/audit.md` per FR-003, FR-009, FR-014, US4/AC2, T009, T032 (contradicts)
- [X] T071 In `docs/api/visualization.md`, distinguish the canonical matrix convention for `GENERIC`, `ORACLE` and `MULTI_CONTROLLED` from the JVM reader and mapper behavior. Verify that `CircuitSpecJson.fromJson` retains a correctly sized explicit matrix on an `H` placement and that `CircuitSpecs.toCircuit` still applies the built-in Hadamard. Record the check and correction in `specs/011-align-project-docs/audit.md` per FR-003, FR-009, US4/AC2, T009, T032 (contradicts)
