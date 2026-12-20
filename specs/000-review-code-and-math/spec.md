# Feature Specification — Review code quality and optimize the mathematical core

**Created** 2026-12-17 · **Status** Implemented ([PR #167](https://github.com/aitan75/jqapi/pull/167), [review](review.md)); requirements amended 2026-12-20 after implementation (see Clarifications, [PR #168](https://github.com/aitan75/jqapi/pull/168)) · **Feature branch** `feature/000-review-code-and-math`

**Source** Maintainer request. Review the existing frontend and Java code for maintainability and optimize the mathematical core.
The public Java API on the JVM is the primary consumer of the mathematical core. Studio gives
users graphical access to that core through the browser bridge.
This review precedes the feature backlog beginning with 001.

## Clarifications

### Session 2026-12-18

- Q: What mathematical coverage makes the review complete? → A: Inventory every public mathematical operation and its internal execution paths. Operations sharing an implementation may be grouped. Record a correctness reference and review outcome for every group. Benchmark optimization candidates.
- Q: Which consumer takes priority when a shared optimization has opposite performance effects on the JVM and in Studio? → A: Prefer the public Java API on the JVM. Quantify the effect on Studio and preserve its supported workflows and safeguards.

### Session 2026-12-20

Recorded after implementation from a `speckit-analyze` pass. These answers codify decisions the
review had already applied; they change no delivered behavior.

- Q: May a defect fix narrow the inputs an entry point accepts, although FR-004 and FR-005 ask to preserve them? → A: Only for inputs that were already silently altered or dropped, with the affected consumers, a regression that fails before and passes after, and a documented migration (FR-004). Applied to F-S3 and F-V1.
- Q: When is a timing effect beyond run-to-run variation? → A: When the min–max ranges of the baseline and candidate rounds do not overlap and, when the sessions include an unchanged control, the effect exceeds its drift (SC-002), as in review sections 7.1–7.3.
- Q: Does the documentation obligation of constitution principle VIII apply to this review? → A: Yes. Each delivered change updates its Javadoc, the affected documents and `CHANGELOG.md`, or records why it is internal only.

## User Scenarios & Testing

### User Story 1 – Trust the numerical foundations (Priority P1)

A library maintainer needs to know which numerical operations are expensive, which are fragile,
and which already perform well enough to keep. A benchmark for one gate cannot answer that
question for the entire library.

**Independent test.** Compare the review inventory with the public mathematical operations in
the four areas below. Trace each operation to its internal execution paths and each inventoried
group to its correctness reference and review outcome.

| Review area | Examples of behavior or cost to inspect |
| --- | --- |
| Complex scalars, vectors and matrices | Magnitudes and phases, conjugation, bilinear and Hermitian products, tensor products, matrix application, conversions and copies |
| State preparation and gate execution | Basis and arbitrary initial states, amplitude ordering, local and controlled operators, non-adjacent targets, serial and parallel execution |
| Readout and observables | Measurement and collapse, reset, independent shots, probabilities, overlap, fidelity, exact and sampled expectation values |
| Composed operations and their consumers | Gate construction, composition, QFT, Trotter evolution and existing search workloads that repeatedly call the primitives |

**Acceptance scenarios**

1. Given a concern about allocation during register initialization, when it is reviewed, the
   maintainer can see which constructor or simulator path reaches it and what representative
   workload pays the cost.
2. Given a candidate change to complex arithmetic, when it is checked, the evidence includes
   an input with an imaginary component or relative phase that would expose a conjugation or
   sign error hidden by a real-valued example.

### User Story 2 – Retain improvements that survive measurement (Priority P1)

A Java API user wants the same scientific result with less execution time or memory on
a representative JVM workload. A maintainer needs enough evidence to reproduce the gain.

**Independent test.** Re-run one selected candidate against its baseline using the same inputs,
runtime, warmup and repetitions. Verify its scientific result independently of the timings.

**Acceptance scenarios**

1. Given a measured hotspot, when the candidate reduces its stated cost beyond observed
   run-to-run variation and passes its correctness checks, the review records the improvement,
   the affected workload and any trade-off.
2. Given an apparent speedup that changes a controlled phase, weakens a resource check or
   disappears on repetition, when the candidate is evaluated, the review records why it was
   rejected. A faster isolated loop alone cannot establish faster end-to-end simulation.
3. Given a reproducible JVM gain and a slower Studio run on the affected operation, the
   reviewer may retain the change once the browser cost is measured and the supported Studio
   workflow still completes correctly within its existing limits. In the reverse case, retain
   the existing shared implementation when a Studio gain would slow the public Java API.

### User Story 3 – Make changes easier to review across Studio and Java (Priority P2)

A contributor following an editor action or a simulation request needs to find who owns
state, validation, execution and error reporting. The review should identify a concrete
maintenance problem, such as the same state transition being handled in multiple places.

**Independent test.** Trace an edit or import through the Studio model, worker request,
bridge and result display. For any proposed cleanup, identify the behavior that protects the
refactor and show where that responsibility lives afterward.

**Acceptance scenarios**

1. Given an edit during a pending run or import, when a late result arrives, the current
   circuit and its displayed results stay consistent after the cleanup.
2. Given apparently duplicated checks in Studio and the Java bridge, when the reviewer
   examines their callers, the review distinguishes duplicated policy from validation needed
   by independent public entry points. Direct bridge callers retain their protection.

### Edge Cases

- Preserve qubit 0 as MSB, target order, relative phase, normalized probabilities and the
  existing distinction between conjugated and unconjugated products. Check zero amplitudes,
  extreme supported finite inputs, invalid dimensions and non-adjacent targets where relevant.
- Preserve shot isolation and repeatability under the existing seed contract. Use the
  documented statistical bounds for sampled outputs. A single random histogram is insufficient
  evidence of numerical equivalence.
- Keep sequential execution available in TeaVM. For changes to shared scratch space or
  parallel JVM paths, check isolation and the current sequential/parallel equivalence contract.

### Test-first development and secure defaults

**Test first.** Before each selected cleanup or optimization, run the smallest characterization test
for its public path. For a register change, use the existing complex Bell reference on non-adjacent
qubits and check its relative phase. For Studio job handling, exercise a late reply after an edit.
Fill any coverage gap before refactoring, rerun the same checks afterward, and compare performance
separately under the existing benchmark protocol. If the review discovers a defect, first reproduce
it with a failing regression.

**Default boundary checks.** For a touched operator path, call the public Java entry point with
default configuration. A valid operation succeeds. Duplicate targets must be rejected before the
register changes. For a touched browser input path, call the rebuilt bridge directly with a valid
circuit and then one above its default budget. Expect success and `INPUT_LIMIT_EXCEEDED`,
respectively. For an internal cleanup that touches no control, record why in the plan.

In the plan, name the affected entry point, its default policy and its smallest test suite. Order
characterization or regression tasks before code changes. For a defect fix, observe the intended
failure, make it pass and refactor. The PR must link the results and record the disposition of new
findings from applicable security checks.

**Documentation.** Each delivered change updates, in the same change, the Javadoc of the public or
protected members it touches, the affected documents under `docs/` and `CHANGELOG.md` for a
user-visible effect. A strictly internal change records in the review why no update is needed.
See [Constitution v1.2.0, principles VI, VII and VIII](../../.specify/memory/constitution.md).

## Requirements

### Functional Requirements

- **FR-001** Produce a review record covering the numerical areas in Story 1, the Java library
  and bridge, and Studio components, model and worker client. For each area, identify the
  code inspected and its callers. Inventory every public mathematical operation and its
  internal execution paths. Operations may share an entry when they share an implementation.
  List each member and record a correctness reference and review outcome for every entry.
  Benchmark the candidates selected for optimization. For each finding, record the location,
  concrete impact, evidence, priority and disposition. Record the reason when retaining the existing code.
- **FR-002** Rank numerical candidates by measured cost on representative workloads and by
  correctness risk. Investigate repeated allocations, conversions, unnecessary dense work
  and numerical instability where the code suggests them. Check the current register
  initialization and per-group scratch arrays identified in the earlier Java review, including
  which execution paths actually use them. They are candidates for measurement.
- **FR-003** Apply the supported optimizations and cleanups selected by the review as
  independently verifiable changes. For each performance claim record the baseline and
  candidate revisions, input size, runtime, warmup, repetitions, timing spread and the metric
  improved. Distinguish elapsed time, bytes allocated and peak memory. Include a relevant
  consumer workload and report regressions or uncertainty alongside gains. For shared-core
  trade-offs, give precedence to representative public Java API workloads on the JVM.
  Compare each affected runtime with its own baseline.
- **FR-004** Verify numerical changes against analytic values or committed independent fixtures
  using their existing tolerances. Preserve directly applied state-vector gates, observable
  semantics, public APIs and configured resource bounds. Exercise the rebuilt bridge when a
  browser-reachable path changes. A defect fix may narrow the inputs an existing entry point
  accepts only when those inputs were already silently altered or dropped. It must name the
  affected consumers, add a regression that fails before and passes after, and document the
  migration in the manual or API reference and in `CHANGELOG.md` (Constitution I).
- **FR-005** Review frontend and Java maintainability through actual change scenarios. Inspect
  responsibility boundaries, duplicated decisions, names that obscure mathematical meaning,
  avoidable branching and error paths. Select a cleanup only when its benefit can be described
  at concrete call sites. Preserve saved circuits, worker cancellation, localized errors and
  frontend behavior on the affected journeys, except for an input narrowing that FR-004 allows.
- **FR-006** Use the applicable checks in the constitution for each accepted change. Reuse
  existing tests and benchmarks, adding a focused case when they miss a relevant regression
  or workload. Record which checks ran, their outcomes and any remaining limitations.

### Key Entities

A **finding** connects a reviewed code path to a maintenance cost, correctness risk or measured
performance cost. A **comparison** ties a baseline and candidate to the same workload, metric
and correctness reference. A **disposition** records what was changed, retained or deferred
and the evidence behind that decision.

## Success Criteria

### Measurable Outcomes

- **SC-001** All four numerical areas and all three delivery layers have a recorded review
  outcome. Every public mathematical operation maps to an inventory entry with its execution
  paths, correctness reference and disposition. A maintainer can locate every selected finding
  and its acceptance check.
- **SC-002** Every retained optimization has a reproducible before/after comparison on the
  affected workload and passes the relevant scientific checks. A change counts as beyond
  run-to-run variation when the min–max ranges of the baseline and candidate rounds, each run
  in a fresh process, do not overlap and, when the sessions include an unchanged control
  workload, the effect exceeds the control's drift. A drift against the effect, such as a control that
  slows while the candidate speeds up, only makes the estimate conservative. Overlapping ranges
  are reported as within variation, and
  a candidate with inconclusive measurements is recorded as such. For a cross-runtime
  trade-off, the record includes the JVM and Studio measurements, the decision under FR-003
  and the outcome of the affected Studio workflow. There is no assumed minimum percentage gain.
- **SC-003** Every retained cleanup identifies the responsibility clarified or duplication
  removed, names the affected caller or user journey, and passes its behavior checks.
- **SC-004** The final review lists the changes delivered, the measured effects and the
  remaining candidates in priority order, so subsequent feature plans can reuse the findings.

## Assumptions

“Backend” here means the Java library used through its public API on the JVM. The bridge
brings the same core to the Studio frontend. Scope covers existing code. Establishing review priority does not create dependencies
between otherwise independent backlog features. The measured workloads and their limits guide
optimization choices. Timing observations remain outside CI pass/fail thresholds.

Use the [previous Java review](../../docs/java-25-review.md) to identify prior decisions,
the [benchmark protocol](../../docs/benchmarks/README.md) to compare workloads, and the
[scientific validation guide](../../docs/manual/scientific-validation.md) to select references.
The [constitution](../../.specify/memory/constitution.md) defines compatibility and quality gates.
