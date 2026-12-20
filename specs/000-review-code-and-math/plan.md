# Implementation plan — review code quality and optimize the mathematical core

**Feature** `000-review-code-and-math` · **Git checkout at planning** `main` · **Date** 2026-12-18 · [Specification](spec.md)

## Summary

Deliver a review in which a maintainer can look up any public mathematical operation, follow it to its execution paths and see why its implementation was changed, retained or deferred. Begin with a signature inventory. Measure the register initialization and gate scratch candidates identified by the earlier review. Select scientific changes on representative public JVM workloads, quantify the cost for affected Studio workflows, and verify both independently. Review maintainability by following specific callers through Java, the bridge and Studio.

## Technical context

| Topic | Design |
| --- | --- |
| Language and platform | Java 25 core JAR, Maven 3.9+, TeaVM 0.15 ES2015 module built with JDK 25. React 19, Konva, TypeScript, Vite and a module worker in the browser. Node 22 matches CI. Local browser runs used Node 24, a recorded deviation; CI confirmed them on Node 22 ([review](review.md) §1, §9.5). |
| Dependencies and storage | Core has no runtime dependencies. Reuse the repository's tests, benchmarks, mapper and codecs. Review evidence is Markdown and raw benchmark output. Persisted user data is versioned CircuitSpec JSON. |
| Execution and scale | Direct interleaved state vector, storage proportional to 2^n. JVM defaults are 24 register qubits, 12 search qubits, hard cap 30. Default operator scheduling switches at 65,536 amplitudes. Browser execution is sequential with an 8-qubit limit and separate work, input, output and trace limits. |
| Testing | JUnit Jupiter 6, JaCoCo, committed scientific fixtures, compiled-module Node cross-checks, Vitest and Chromium Playwright. |
| Performance goal | Improve the specified cost beyond observed variation for a representative JVM workload, as SC-002 defines it: non-overlapping min–max ranges across fresh-process rounds and, where the sessions include an unchanged control, an effect larger than its drift. Record the spread and trade-offs, including browser results for shared paths. Timings stay outside CI pass/fail criteria. |
| Scope | The current public numerical surface in all four review areas, its internal variants and consumers, plus maintainability at each of the three delivery layers. Each retained change is independently reviewable. |

## Constitution check before research

| Principle | Entry point, owner and gate |
| --- | --- |
| I. Public behavior and boundaries | Core owns register evolution, arithmetic and observable semantics. Studio uses the typed worker/bridge. Retain Java and ES exports, declared target order, relative phase, MSB order and supported saved circuits. |
| II. Extend existing behavior | Inspect the constructor overloads, register kernel, simulator dispatch and existing worker client before selecting code. Both Java modules retain the TeaVM string-concatenation flag. Rebuild and copy the bridge for core or bridge changes. |
| III. Verify consumer interfaces | Use analytic and independent references for the public Java path, compiled JVM/Node parity for browser-reachable changes, and actual worker and rendered editor journeys for affected Studio behavior. |
| IV. Bound inputs and preserve data | Java callers supply targets and dimensions to the register. Use default JQAPIConfig and validate before mutation. Direct bridge callers control JSON/QASM. BrowserBudget and the bridge enforce size and work limits. Studio verifies representability before replacing the canvas. No format migration is planned. A defect fix that narrows accepted input follows FR-004: affected consumers, a failing-then-passing regression and a documented migration. |
| V. Ground decisions in current code | Reconcile signatures against source and follow actual callers. Use the existing reviews as candidate lists. Escalate a conflict that would change a public contract or stored meaning before deciding it. |
| VI. Test first | For an optimization or cleanup, run the smallest distinguishing test, fill coverage gaps, then edit and rerun. For a defect, observe a regression fail for the intended reason before fixing it, then refactor with it green. |
| VII. Safe defaults | Every selected change names the rows of the [boundary control register](#boundary-control-register) it touches, or records why it touches none under [Changes that touch no control](#changes-that-touch-no-control). Each touched row is checked with its own valid and negative case at its enforcing entry point, under default configuration, before and after the edit. A check on one control does not substitute for another: the 9-qubit rejection covers only the browser qubit cap. Record the disposition of new scan findings in the PR. |
| VIII. Synchronized documentation | Apply principle VIII in full to each delivered change, in the same change. Update the Javadoc of every public or protected member it adds or modifies. If it removes a member, update the remaining Javadoc that describes or references it. Mark deprecations with `@deprecated` and replacement guidance, and document compatibility and migration when behavior changes. Update `README.md` whenever the change affects installation, startup, environment variables, CLI commands, dependencies, user-facing features or default behavior. Likely affected documents in this review are `docs/api/{math,quantum,gates,simulator,observables,browser-bridge}.md` for API behavior or limits, `docs/benchmarks/README.md` for a new harness or workload, `docs/java-25-review.md` for the outcome of its two historical candidates and `CHANGELOG.md` for any user-visible effect. This list does not limit the principle. A strictly internal change records in `review.md` why README or Javadoc updates are unnecessary. The repository has no Javadoc build, so use the JDK `javadoc` check in the [quickstart](quickstart.md): members a change adds or modifies must produce no doclint warning. The baseline reports 361 warnings once the default cap of 100 is lifted with `-Xmaxwarns` (132 in `quantum/`, 95 in `visualization/`, 70 in `utils/`). Record them as residual debt; they are in scope only for members a change touches. |

**Pre-research result:** Pass for the proposed review scope. The open design choices were how to establish coverage, which callers reach each candidate, which workloads measure them and where stale Studio replies are rejected. [Research decisions](research.md)

## Boundary control register

Controls reachable from the review scope at the planning baseline. Before relying on a row, verify it at the T001 baseline revision when T013 or T021 marks it as touched; T014, T022 and T023 run its cases. All checks run with default configuration and call the enforcing entry point directly, bypassing Studio pre-checks unless the row belongs to Studio.

| Control | Input and who controls it | Enforcing entry point and component | Default policy | Observable rejection | Valid case | Control-specific negative case |
| --- | --- | --- | --- | --- | --- | --- |
| Operator targets | Target indexes from a Java caller | Default two-argument operator call on `QuantumRegister` | Distinct, in-range targets | Exception before mutation; amplitudes unchanged | H on q0 | Duplicate targets with a pre-call snapshot compared after rejection (`QuantumRegisterOperatorValidationTest`) |
| JVM qubit caps | Register and search sizes from a Java caller | `JQAPIConfig` defaults at register or search construction | 24 register qubits, 12 search qubits, hard cap 30 | `JQApiLimitException` before state allocation | Small register (e.g. 2 qubits) and a search under the default limits | One qubit above each limit, plus a configured value above the hard cap (`ConfigLimitsTest`) |
| Browser qubits and classical bits | CircuitSpec JSON or QASM from a direct bridge caller | `JqapiBridge` exports through `BrowserBudget.check` | 8 qubits, 8 classical bits | `INPUT_LIMIT_EXCEEDED` before allocation | 1-qubit `run` in the quickstart | 9 qubits on `run`, `sample`, `trace` and `importQasm`; 9 classical bits on `sample` (`BridgeBudgetQasmTest#rejectsBeforeAllocatingLargeStatesOrHistograms`) |
| Input size | Raw JSON or QASM text from a direct bridge caller | `BrowserBudget.input` on bridge exports | 1,000,000 characters | `INPUT_LIMIT_EXCEEDED` before parsing | Source under the limit | `MAX_INPUT_CHARS + 1` characters on `run` and `importQasm` (same test) |
| Depth, gates and dense cells | CircuitSpec or QASM structure | `BrowserBudget.check` | 256 levels, 1,024 gates, 4,096 matrix cells | `INPUT_LIMIT_EXCEEDED` before gate construction | 256-level circuit runs | 257 levels; gate count and total dense cells above limit (`#rejectsDepthTraceAndTrajectoryBudgetsIndependently`, `#boundsTotalDenseStorageAndGateCount`) |
| Work, trajectories and trace | Circuit size times shots or trace frames | `BrowserBudget.work` and the trace frame check in `JqapiBridge.trace` | 20,000,000 amplitude visits, 65,536 trace amplitudes | `INPUT_LIMIT_EXCEEDED` before simulation | 256-level `run` succeeds | Same circuit on `trace`; 8 levels sampled 10,000 times (`#rejectsDepthTraceAndTrajectoryBudgetsIndependently`) |
| Observable terms and result size | Observable JSON; size of the serialized result | Observable check and `boundedResult` in `JqapiBridge` | 64 terms, 8 MiB result | `INPUT_LIMIT_EXCEEDED`; no partial result | Observable within the term limit | 65 terms; add an over-size result case if the change touches serialization and none exists |
| Studio deadline | Worker job duration | `jqapi-web/src/wasm/client.ts` timer | 5,000 ms, then worker termination | `TIMEOUT`; stale reply ignored | Normal job settles | Unresponsive worker (`client.test.ts`) |
| Measurement and reset shape | `MEASUREMENT`/`RESET` placements in CircuitSpec JSON or Java | `GateSpec` constructor, reached by `CircuitSpecJson.fromJson` and every bridge export | At least one target; no controls, parameters or matrix | `IllegalArgumentException`; bridge `INVALID_CIRCUIT_SPEC` before conversion | Single-target measurement runs (`BridgeCrossCheckTest#measurementWithDroppedOperandsIsRejectedLikeJvm`) | Measurement with a control on the JVM bridge and compiled module (same test); controls, parameters, matrix and no target in `CircuitSpecRoundTripV2Test` |
| Studio import representability | Imported file or shared link | Editor import path in `App.tsx` | Replace the canvas only after a successful import | Localized error; canvas unchanged | Supported v2 load | Over-budget or invalid import (`e2e/qasm-budget.spec.ts`) |

Rules for implementation:

1. In `review.md`, list the touched rows for every selected change. For a change that touches no control, add a one-line explanation under *Changes that touch no control* below, as principle VII requires, and link it from `review.md`.
2. For each touched row, run its valid case and its own negative case before the edit and again after it. A browser row needs a rebuilt and copied module.
3. If a change reaches a control not listed here, add a row with the same fields before editing. If an existing test lacks the row's negative case, add it first.
4. A change must not broaden a default policy. A broader limit needs explicit configuration and a documented need.

### Changes that touch no control

Filled in during implementation by T013 and T021: one line per selected change, naming the change and why no register row applies.

- **F-S2** (Re-run keeps other work): changes which job a reseed cancels and how counts are guarded; no limit, budget, deadline, input size or import check changes.

## Project structure

| Repository path | Responsibility in the review |
| --- | --- |
| `src/main/java/org/aitan/jqapi/{math,observable,quantum,utils}/` and `Algorithm.java` | Inventory numerical declarations, gate factories and consumers, conversions, register kernels, simulator paths, readout and composed algorithms. |
| `src/main/java/org/aitan/jqapi/visualization/` | Follow supported CircuitSpec mappings and interchange semantics into simulation. |
| `src/test/java/org/aitan/jqapi/{test,benchmark}/`, `src/test/resources/scientific/` | Characterization, independent references and JVM baselines. |
| `jqapi-wasm/src/{main,test}/java/` | Direct exports, budget enforcement and compiled-module comparisons. |
| `jqapi-web/src/{components,model,wasm}/`, `jqapi-web/src/App.tsx` | Editor state, readout, job lifecycle, typed bridge and localized error journeys. |
| `jqapi-web/{e2e,benchmarks}/` | Rendered workflows and measured worker/bridge calls. |
| `specs/000-review-code-and-math/` | This plan, [research](research.md), [review data model](data-model.md), [consumer contracts](contracts/consumer-behavior.md) and [validation guide](quickstart.md). During implementation, assemble the inventory, findings and ranked dispositions in `review.md` here and link raw comparison records. Store the declaration snapshot and raw benchmark records under `evidence/<revision>/`, where `<revision>` is the full commit SHA. |

## Delivery sequence

1. **Establish coverage (FR-001, SC-001).** At a recorded baseline revision, list the core's public signatures, including constructor variants, auxiliary packages and built-in gate families. Reconcile this list in both directions with the inventory. Document classifications for excluded non-mathematical members. Trace each member to actual implementations, conditional paths, callers and references. Review component/model/worker and bridge callers in addition to the JVM surface. On the Java side, follow a measurement through LocalSimulator.step into QuantumRegister and back to the classical record. Inspect which class owns collapse, bit-address mapping and error reporting. In Studio, trace probability, phase and reduced Bloch-vector display through src/model/results.ts and its component callers.
2. **Triage and measure (FR-002, FR-003).** Rank candidates by observed cost in a named consumer, correctness risk and reach. For zero initialization compare a construction workload and per-shot execution. For group scratch compare existing-register H and non-adjacent CNOT, circuit execution and relevant parallel paths. For other candidates select a representative workload from the inventory. Keep separate results for elapsed time, allocation and peak-memory observations.
3. **Characterize the selected path first (FR-004, FR-005).** Start with the smallest check in the [consumer contracts](contracts/consumer-behavior.md) for the affected interface. Add the missing default-overload case for a touched operator. For a change to UI reply publication, deliver a controlled late success after an edit and assert that the newer canvas and results survive. Record the baseline or intended failing regression before changing production code.
4. **Implement and decide one change at a time (FR-003–FR-005, SC-002–SC-003).** Make the smallest change in the owning component, rerun its check, then refactor. Compare matched revisions and report uncertainty. A reproducible JVM gain can justify a measured Studio slowdown if the supported workflow still succeeds within budget. Retain the shared baseline when only Studio gains and the representative JVM workload slows. Reject scientific or boundary regressions. For a cleanup record the former and resulting owner and which callers benefit.
5. **Publish the review (FR-006, SC-004).** Reconcile inventory coverage again. Link each finding to its evidence and disposition, list delivered changes and effects, then sort remaining candidates with reasons. Report passed, skipped, failed and unexecuted checks separately and link PR checks and scan dispositions. A review area with no selected change still needs an evidence-backed outcome.

## Constitution check after design

| Gate | Phase 1 assessment |
| --- | --- |
| I–II. Ownership and compatibility | Pass. Contracts identify the existing register, simulator, mapper, worker and editor owners. The design introduces no new runtime API, dependency, stored format or executor. *Updated after implementation:* two input narrowings were added under FR-004, both defect fixes for inputs that were silently altered: F-S3 at the Studio import guard and F-V1 at the `GateSpec` constructor. Their consumers, regressions and migrations are in [review](review.md) §8 and §9.5, `CHANGELOG.md`, `docs/manual/studio.md` and `docs/api/visualization.md`. |
| III and VI. Verification and test order | Pass. Each candidate has a public consumer, a distinguishing result and a smallest test or explicit coverage gap. The comparison model records correctness separately from timing. Characterization or a failing defect regression precedes the edit. |
| IV and VII. Enforcement | Pass. The boundary control register gives each control its input, enforcing entry point, default policy, observable rejection and its own valid and negative case. Touched rows are checked before and after each edit. The editor scenario covers representability and stale results. Dependency, credential and workflow changes are outside the design. Applicable CI and security results are still reviewed for each delivered change. |
| V. Evidence and completeness | Pass. The signature reconciliation and disposition rules make omissions visible. Candidate selection and measured outcomes are implementation results. The design requires neither a speculative rewrite nor a predetermined speedup. |
| VIII. Documentation | Pass. Each delivered change carries its Javadoc and document updates or a recorded internal-only exception. T018 and T024 make the updates and T027 verifies them with the Javadoc check. |

These are design-gate results. Runtime checks and performance comparisons are recorded against the revisions actually changed during implementation.
