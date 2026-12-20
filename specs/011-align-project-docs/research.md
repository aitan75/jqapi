# Research — Align project documentation with the current state

Baseline: `main` `8f8d031` on 2026-12-20. All observations below were made at that commit.

## R1. Reference state and what counts as user-facing

- **Decision**: The reference is the tracked tree on `main`. A merged PR is user-facing when it changes public Java API, bridge exports, CircuitSpec/QASM behavior, Studio behavior, supported tool versions or the security posture of shipped artifacts. Spec-only PRs (#164, #165, #168, #169) and Dependabot bumps of CI actions or build plugins are not user-facing.
- **Rationale**: Matches how earlier releases were written: 1.1.0 and 1.1.1 list features, fixes and dependency changes that affect users, and omit tooling-only bumps.
- **Alternatives considered**: One entry per merged PR (rejected: adds noise from 13 Dependabot merges); only `feat:` PRs (rejected: drops #136 and #134 fixes and the #166 security update).

User-facing merges after `v1.1.1` (`git log v1.1.1..HEAD --merges`):

| PR | Subject | In *Unreleased* today |
| --- | --- | --- |
| #129 | Correct TeaVM JDK 25 requirements | Yes (Changed) |
| #130 | OpenQASM 2 parser/serializer | Yes (Added) |
| #132 | README refresh | Yes (Changed) |
| #133 | Pauli observables | Yes (Added) |
| #134 | OpenQASM interop bitstring, CI parser job | Yes (Fixed) |
| #135 | Parameterized circuit templates | Yes (Added) |
| #136 | U3 angle overflow | Yes (Fixed) |
| #137 | Scientific fixtures and benchmarks | Yes (Added) |
| #138 | Live state views and guided teleportation | Yes (Added) |
| #141 | Studio QASM editing and browser budgets | Yes (Added, Changed) |
| #142 | Composable unitaries and controlled powers | **No** |
| #143 | Educational OpenQASM linter (Java, bridge `lint`/`lintQasm`) | **No** |
| #144 | Trotter–Suzuki Hamiltonian evolution | **No** |
| #166 | Vite, Vitest, source-map-js for OSV advisories | **Written into released 1.1.1** |
| #167 | Code and math review: GateSpec measurement/reset validation, Re-run fix, scratch buffer | Yes (Fixed, Changed) |

## R2. Released changelog section edited after release

- **Observation**: `git show v1.1.1:CHANGELOG.md` says "Vite 8.3". Commit `c25a619` (#166) changed the released 1.1.1 section to "Vite 8.4" and added a line about Vite 8.4.4, Vitest 4.1.12 and source-map-js 1.3.0 resolving advisories. Those versions were not in the 1.1.1 release.
- **Decision**: Restore the 1.1.1 section to the tagged text for that bullet and move the advisory update to *Unreleased* under **Security**. This is the factual correction FR-005 allows.
- **Alternatives considered**: Leave it (rejected: misstates what 1.1.1 shipped).

## R3. Tool and version statements

| Statement | Location | Build/CI fact | Decision |
| --- | --- | --- | --- |
| Java 25+, Maven 3.9+ | `README.md`, `docs/api/README.md`, `docs/manual/README.md` | `maven.compiler.release` 25; Enforcer accepts Maven 3.8.1+, constitution documents 3.9+ | Keep |
| TeaVM 0.15 needs JDK 25 exactly | READMEs | `teavm.version` 0.15.0 | Keep |
| Library `1.1.1` | READMEs, manual, API index | both POMs `1.1.1` | Keep (no release, spec assumption) |
| Node 20.19+ | `README.md:30` | CI `web.yml` Node 22; no `engines`; Vite 8 and oxlint require `^20.19.0 \|\| >=22.12.0`; Vitest also limits the supported development majors | Document the Studio runtime and full development ranges separately; CI uses Node 22 |
| Frontend versions | `CHANGELOG.md` 1.1.1 | `package.json`: React ^19.2.7, Vite ^8.4.4, Vitest ^4.1.12, TypeScript ~6.0.2 | Handled by R2 |

- **Decision**: Version statements are checked with a grep of every version-like token in the documentation set against `pom.xml`, `jqapi-wasm/pom.xml`, `jqapi-web/package.json` and `.github/workflows/*.yml` (quickstart V2).

### D1. Studio Node.js compatibility follow-up

- **Evidence**: The [root README installation table](../../README.md#installation) gives the Vite range for both running and developing Studio. In [the lockfile](../../jqapi-web/package-lock.json), Vite 8.4.4, the React plugin, and oxlint require `^20.19.0 || >=22.12.0`. Vitest 4.1.12 requires `^20.0.0 || ^22.0.0 || >=24.0.0`. The [Studio workflow](../../.github/workflows/web.yml) uses Node 22 for both build and tests.
- **Decision**: Describe starting Studio and building the production bundle as Vite operations. Give their range as Node 20.19+ within Node 20 or Node 22.12+. For the full development suite, document the intersection of Vite and Vitest as Node 20.19–20.x, 22.12–22.x, or 24+. Use the same distinction in both READMEs.
- **Rationale**: Node 23 satisfies Vite's engine declaration and falls outside Vitest's. Node 22.12.0 satisfies both declarations. The lockfile establishes the declared ranges, and the Node 22 command run verifies the CI toolchain.
- **Alternatives considered**: Advertising only the full-suite range would narrow the stated options for users who just start or build Studio. Advertising only the CI major would omit other majors accepted by the locked tools.

## R4. Links and anchors

- **Observation**: A relative link and anchor check over the 27 files in the documentation set finds 4 broken anchors, all pointing to `quantum.md`: `#measurequbitatindexeslistinteger` (the heading includes the parameter name, so its slug is `...listinteger-indexes`) and `#resetqubitatindexeslistinteger` (no heading exists; `resetQubitAtIndexes` is public in `QuantumRegister.java:499` but has no reference section). Sources: `docs/api/simulator.md:224,227`, `docs/api/gates.md:232,249`.
- **Decision**: Add a `resetQubitAtIndexes` section and align headings with the existing `measure()` style. Use a small Python script run with `python3 -I` from the feature's quickstart, not a new dependency or CI job.
- **Alternatives considered**: Add a Markdown link checker to CI (rejected: new workflow and dependency for a one-off; can be proposed separately).

## R5. API reference coverage

- **Observation**: Public top-level types with no mention anywhere in `docs/` or `README.md`: `UnsupportedSpecVersionException`, `OperatorExecutor`, `ParallelOperatorExecutor`, `SequentialOperatorExecutor`, `ClassicalRecord`, `ConditionPredicate`, `JsonParser`. The bridge exports `capabilities`, `run`, `trace`, `sample`, `expectation`, `sampleExpectation`, `importQasm`, `exportQasm`, `lint`, `lintQasm` all appear in `docs/api/browser-bridge.md`. These are the 10 exported methods in `JqapiBridge.java`; the other two `JSExport` matches are the import and a comment.
- **Decision**: Document user-reachable types (`UnsupportedSpecVersionException` thrown by CircuitSpec readers, `ClassicalRecord` returned by classical execution). For internal-but-public types (executors, `JsonParser`, and the test-only `ConditionPredicate`), record in the audit that they are implementation details and are intentionally not documented. Do not change visibility (FR-014).
- **Alternatives considered**: Document everything public (rejected: would present internals as supported API).

## R6. Indexes and feature overview

- **Observation**: `docs/api/README.md` lists Trotter and `UnitaryOperation`. `README.md` *What's inside* and `docs/manual/README.md` do not mention Trotter evolution, composable unitaries or the OpenQASM linter; `docs/manual/openqasm.md` documents the linter.
- **Decision**: Add the three capabilities to the README overview and manual index with links to their existing reference sections. No new pages.

## R7. Studio README and internal references

- **Observation**: `jqapi-web/README.md:4-5` describes Studio as a grid editor showing outcome probabilities, citing "Phase 2b" and "Issue #5 phase 2c". Studio now includes QASM import/export, live state views, teleportation, observables, budgets and workers (`docs/manual/studio.md`). It also calls the TeaVM JavaScript output "WebAssembly/JS". `docs/api/openqasm.md:69-70` and `docs/manual/openqasm.md:40-41` describe "Phase A / Phase B".
- **Decision**: Rewrite the `jqapi-web/README.md` introduction to the current feature set, linking `docs/manual/studio.md` rather than repeating it. Replace phase labels with what is supported ("unitary gates, reset and measurement" / "one-bit `if` conditions"). Describe the bridge as TeaVM-generated JavaScript; the module name `jqapi-wasm` stays.

## R8. Issue-numbered pages

- **Observation**: `docs/api/109-param-circuit.md`, `docs/manual/109-parametric.md`, `docs/manual/109-reuse-measurement.md`, linked from both indexes and from each other.
- **Decision**: Rename to `docs/api/parametric-circuit.md`, `docs/manual/parametric-circuits.md`, `docs/manual/parametric-reuse-measurement.md` with `git mv`, retitle without `(#109)`, and update every inbound link (`git grep -n '109-'`). Keep the merge-PR mapping in R1 and omit parenthesized issue or PR references from the changelog.
- **Alternatives considered**: Keep names and only retitle (rejected: FR-012 requires topic names). Leave redirect stubs (rejected: these are repository files, not a published site with external inbound links that we know of).

## R9. Contribution guide

- **Observation**: No `CONTRIBUTING.md`. The only tracked reference is the constitution principle VIII list, which says "as applicable", and its Governance section already points to "the README contribution guide".
- **Decision**: No new file and no constitution amendment. The README *Contributing* section is the guide; the audit records that the constitution reference is conditional and therefore not broken. This satisfies FR-011.
- **Alternatives considered**: Extract a `CONTRIBUTING.md` (rejected: duplicate content and a constitution-neutral change nobody asked for).

## R10. Verifying examples

- **Decision**: Runnable shell commands in the READMEs and manual are run as quickstart V3. Java snippets are checked by name and signature against source (R5 method); a snippet is compiled only if it is presented as a complete program. Commands that need JDK 25 or Playwright browsers and cannot be run locally are recorded as unexecuted (spec edge case), with CI as the authoritative run.

## R11. Out-of-scope stale facts

- `AGENTS.md` (ignored by `.gitignore:8`): "Generated 2025-01-02", Node.js 20+ while CI uses 22. Recorded in the audit as a note for the maintainer, not edited (FR-015).
- `docs/superpowers/` is ignored by `.gitignore:33`; not in scope.
