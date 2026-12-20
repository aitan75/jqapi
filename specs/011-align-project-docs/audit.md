# Documentation audit — 011 align project docs

**Reference state (FR-002)**: `main` at `8f8d0315b94b3e71c2f008466f54b772e95ffe19` (2026-12-20). The maintainer reported CI green on `main` at this commit; it is the SC-006 baseline.

Field definitions: [data model](data-model.md). Checks: [quickstart](quickstart.md).

## Documentation set

| path | audience | kind |
| --- | --- | --- |
| `README.md` | library user, Studio user, contributor | guide |
| `CHANGELOG.md` | library user, Studio user | changelog |
| `jqapi-web/README.md` | Studio user, contributor | guide |
| `docs/java-25-review.md` | contributor | historical record |
| `docs/api/109-param-circuit.md` | library user | reference |
| `docs/api/README.md` | library user | reference |
| `docs/api/browser-bridge.md` | library user, Studio user | reference |
| `docs/api/classical-design.md` | library user | reference |
| `docs/api/gates.md` | library user | reference |
| `docs/api/math.md` | library user | reference |
| `docs/api/observables.md` | library user | reference |
| `docs/api/openqasm.md` | library user | reference |
| `docs/api/quantum.md` | library user | reference |
| `docs/api/simulator.md` | library user | reference |
| `docs/api/visualization.md` | library user | reference |
| `docs/benchmarks/2026-09-28/README.md` | contributor | historical record |
| `docs/benchmarks/2026-09-30/README.md` | contributor | historical record |
| `docs/benchmarks/README.md` | contributor | historical record |
| `docs/manual/109-parametric.md` | library user | guide |
| `docs/manual/109-reuse-measurement.md` | contributor | historical record |
| `docs/manual/README.md` | library user | guide |
| `docs/manual/build-integrity.md` | contributor | guide |
| `docs/manual/concepts.md` | library user | guide |
| `docs/manual/examples.md` | library user | guide |
| `docs/manual/openqasm.md` | library user | guide |
| `docs/manual/scientific-validation.md` | contributor | guide |
| `docs/manual/studio.md` | Studio user, contributor | guide |

## Baseline checks

| location | method | result |
| --- | --- | --- |
| quickstart V1 (links and anchors) | run | failed — `broken 4`: `docs/api/gates.md` and `docs/api/simulator.md` → `quantum.md#measurequbitatindexeslistinteger`, `#resetqubitatindexeslistinteger` |
| quickstart V2 (versions) | run | failed — `README.md:53` "Node.js 20.19+ (or 22+)" vs Vite 8.4.4 `engines` `^20.19.0 \|\| >=22.12.0`; `README.md:30` "Node 20.19+" with no note that CI uses Node 22 |
| quickstart V3 (commands) | run | unexecuted at baseline — run in T024 |
| quickstart V4 (API names) | run | failed — 7 public types undocumented: `UnsupportedSpecVersionException`, `OperatorExecutor`, `ParallelOperatorExecutor`, `SequentialOperatorExecutor`, `ClassicalRecord`, `ConditionPredicate`, `JsonParser`; all 10 bridge exports documented |
| quickstart V5 (changelog) | run | failed — #142, #143, #144, #166 absent from *Unreleased*; released 1.1.1 section differs from tag `v1.1.1` (Vite 8.3 → 8.4 plus an added advisory sentence, commit `c25a619`) |
| quickstart V6 (names and scope) | run | failed — 3 pages `docs/api/109-param-circuit.md`, `docs/manual/109-parametric.md`, `docs/manual/109-reuse-measurement.md`; 7 phase-label lines |
| quickstart V5 after US2 | run | passed — every user-facing PR after `v1.1.1` (R1 list) has an *Unreleased* entry; released sections unchanged from tags; one heading per category |
| CI on `main` `8f8d031` | reported by maintainer | passed — SC-006 baseline |

## Findings

| id | location | statement | observed | source | disposition | reason | resolution |
| --- | --- | --- | --- | --- | --- | --- | --- |
| D-001 | `CHANGELOG.md:6` | *Unreleased* lists no composable unitaries, linter or Trotter entry | `UnitaryOperation` (#142), `CircuitLinter` and bridge `lint`/`lintQasm` (#143), `TrotterEvolution` (#144) are merged | `git log v1.1.1..HEAD --merges`; research R1 | correct | | `CHANGELOG.md` *Unreleased → Added*: `UnitaryOperation` (#111), `TrotterEvolution` (#50), `CircuitLinter` (#127) |
| D-002 | `CHANGELOG.md:8-30` | *Added* split into three blocks by blank lines | One list per category is the file's convention | `CHANGELOG.md` 1.1.0, 1.1.1 sections | correct | | `CHANGELOG.md`: one list per category, ordered Added, Changed, Fixed, Security |
| D-003 | `CHANGELOG.md:93-94` | 1.1.1 *Changed*: "Vite 8.4" and "Vite 8.4.4, Vitest 4.1.12 and source-map-js 1.3.0 resolve published advisories" | Tag says "Vite 8.3" and has no advisory sentence; added after release by #166 | `git show v1.1.1:CHANGELOG.md`; commit `c25a619`; research R2 | correct | | `CHANGELOG.md` 1.1.1 bullet restored to tag text; `git diff v1.1.1 -- CHANGELOG.md` shows no change below `## 1.1.1` |
| D-004 | `CHANGELOG.md` *Unreleased* | No *Security* entry for #166 | #166 updated Vite, Vitest and source-map-js for OSV advisories | merge of #166; research R2 | correct | | `CHANGELOG.md` *Unreleased → Security* entry for #166 |
| D-005 | `README.md:30` | "Node 20.19+" | CI `web.yml:27` uses Node 22; no `engines` in `package.json` | `.github/workflows/web.yml:27`; research R3 | correct | | |
| D-006 | `README.md:53` | "Node.js 20.19+ (or 22+)" | Vite 8.4.4 requires `^20.19.0 \|\| >=22.12.0` | `jqapi-web/package-lock.json` vite `engines` | correct | | |
| D-007 | `.specify/memory/constitution.md:154` | Lists `CONTRIBUTING.md` among documents to update "as applicable" | No `CONTRIBUTING.md`; Governance names the README contribution guide; no file in the documentation set refers to it | research R9 | out-of-scope | Conditional reference in tracked tooling outside FR-001; FR-011 holds within the set | |
| D-008 | `docs/api/109-param-circuit.md`, `docs/manual/109-parametric.md`, `docs/manual/109-reuse-measurement.md` | Issue-numbered file names and `(#109)` titles | Other pages are named by topic | `git ls-files docs`; research R8 | correct | | |
| D-009 | `jqapi-web/README.md:4-5,28` | "Phase 2b", "Issue #5 phase 2c", grid MVP description, "WebAssembly/JS" bridge | Studio has QASM, live state views, teleportation, observables, workers and budgets; bridge is TeaVM ES2015 JavaScript | `docs/manual/studio.md`; `docs/api/browser-bridge.md:3`; research R7 | correct | | |
| D-010 | `docs/api/openqasm.md:67-70`, `docs/manual/openqasm.md:40-41` | "Phase A / Phase B" labels | Internal delivery phases; supported features are unitary gates, reset, measurement and one-bit `if` conditions | research R7 | correct | | |
| D-011 | `docs/api/simulator.md:224,227`, `docs/api/gates.md:232,249` | Anchors `quantum.md#measurequbitatindexeslistinteger`, `#resetqubitatindexeslistinteger` | Heading slug ends `-indexes`; no `resetQubitAtIndexes` section | `docs/api/quantum.md:191`; `QuantumRegister.java:499`; research R4 | correct | | |
| D-012 | `docs/api/` | No mention of `ClassicalRecord`, `ConditionPredicate`, `UnsupportedSpecVersionException` | Public, user-reachable types | quickstart V4; research R5 | correct | | |
| D-013 | `docs/api/` | No mention of `OperatorExecutor`, `ParallelOperatorExecutor`, `SequentialOperatorExecutor`, `JsonParser` | Public implementation details | quickstart V4; research R5 | out-of-scope | Intentionally undocumented implementation details; narrowing visibility is an API change for a separate spec | |
| D-014 | `README.md` *What's inside*, `docs/manual/README.md` contents | Trotter evolution, composable unitaries and the circuit linter absent | Documented in `docs/api/quantum.md`, `docs/manual/examples.md`, `docs/manual/openqasm.md` | research R6 | correct | | |

## Notes

- Migration notes (T018): the 8-bit browser limit and `MULTI_CONTROLLED` restriction (#113) gained a migration sentence; the parallel same-kind gate rejection and `GateSpec` measurement/reset validation already had one. Unreleased entries cite issue numbers, as the existing entries (#113, #125) do.

## Out of scope notes

- `AGENTS.md` (ignored by `.gitignore:8`) is stale: "Generated: 2025-01-02", "Node.js 20+" while CI uses Node 22. For the maintainer; not edited (FR-015).
