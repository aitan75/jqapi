# Phase 0 research — mathematical core and Studio review

The sources below establish which paths to review, which measurements reach them and which existing checks can detect a change. The two allocation candidates come from the [Java 25 review](../../docs/java-25-review.md). Their present cost still needs measurement.

## 1. Inventory public operations by signature and implementation

**Decision.** Start from the compiled core's public surface and reconcile it with declarations in `src/main/java/org/aitan/jqapi/`. Include overloads, interface methods, constructors, deprecated delegates, public numerical helpers and numerical accessors on result types. Record each signature once as a primary member. Cross-reference other groups it calls. Record each distinct execution path and its caller, including paths used only by direct Java callers. Check the browser exports, worker operations and Studio components for consumers and independent numerical logic such as probability and reduced-state display.

**Rationale.** For example, `ComplexVector.dotProduct` is bilinear while `innerProduct` conjugates the first argument. `Expectation.overlap` delegates to the latter and adds finite-input checks. Fidelity adds normalization checks. The analytic vector (1, i)/√2 distinguishes the two products even when real-valued examples agree. [Vector implementation](../../src/main/java/org/aitan/jqapi/math/ComplexVector.java) · [Conjugation and fidelity tests](../../src/test/java/org/aitan/jqapi/test/Issue108InnerProductTest.java)

**Alternatives considered.** A list of benchmark names or classes misses overloads, conversions and operations with no benchmark. A separate entry for each forwarding method duplicates the same implementation evidence. Grouping by shared implementation permits distinct boundary checks for each member.

## 2. Split the register-initialization candidate by input representation

**Decision.** Measure zero-state construction in isolation and through a public consumer that constructs registers repeatedly. Examine product-state constructors separately. Characterize each overload's state values, input access and copy behavior before changing its path.

**Rationale.** The zero-state constructor builds intermediate vectors by tensoring zero qubits and then flattens the result. The explicit qubit and real-alpha overloads build product states and retain input qubits. The normalized full-vector overload validates dimension and norm, then copies directly to interleaved storage. Its input-qubit accessor has distinct behavior. The tensor helper flattens an outer product column first. An asymmetric pair of complex qubit states distinguishes an operand reversal. `CircuitSampler.sample` creates a simulator per shot and selects either zero-state or full-vector construction. [Register](../../src/main/java/org/aitan/jqapi/quantum/QuantumRegister.java) · [Local simulator](../../src/main/java/org/aitan/jqapi/quantum/simulator/LocalSimulator.java) · [Shot loop](../../src/main/java/org/aitan/jqapi/quantum/simulator/CircuitSampler.java)

**Alternatives considered.** A primitive zero-state initializer is a possible measured change. Applying it indiscriminately to all constructors would skip distinct input semantics. Timing gates on an existing register cannot test construction cost.

## 3. Separate per-call setup from per-group scratch

**Decision.** Measure the existing-register H and non-adjacent CNOT workloads, then a simulator workload that calls the same kernel. If allocation accounts for a material cost, first evaluate moving the sequential scratch pair to the enclosing invocation. Evaluate the executor path separately if evidence warrants it.

**Rationale.** The two-argument `applyOperator` chooses a path using the configuration and state dimension. The explicit overload validates targets and matrix dimensions, prepares offsets and flattens the operator once. Both the serial loop and executor callback reach `applyOperatorGroup`, which allocates two arrays per group of amplitudes. The callback may run concurrently. A candidate must preserve the order of arithmetic within each group, target order, independent invocation state and executor behavior. [Register kernel](../../src/main/java/org/aitan/jqapi/quantum/QuantumRegister.java) · [Executor tests](../../src/test/java/org/aitan/jqapi/test/QuantumRegisterParallelTest.java)

**Alternatives considered.** A mutable shared buffer can corrupt simultaneously executing groups. Changing the executor or using a dense full-register operator would expand the change beyond the measured allocation site.

## 4. Compare equivalent workloads within each runtime

**Decision.** Use the bounded JVM harnesses and the actual Studio worker harness. Record identical inputs and harness revisions, fresh-process repetitions, raw samples and an independent correctness check. For default JVM performance claims exercise the public API with its default scheduling as well as any sequential diagnostic. Use a focused common harness if the existing workload misses the proposed change.

**Rationale.** Both JVM bounded baselines explicitly use sequential configuration. The gate harness excludes construction. The workload harness covers construction plus gates, production search and independent shots. The browser bridge benchmark times the generated ES module and JSON. The Studio benchmark includes worker startup, conversion and cloning. Playwright covers rendered behavior. These boundaries determine which costs can be attributed to each change. [Benchmark protocol](../../docs/benchmarks/README.md) · [Studio measurements](../../jqapi-web/benchmarks/studio.mjs)

**Alternatives considered.** Historic measurements use different revisions and policies. CI timings include other work. Neither supplies a matched candidate baseline. A fixed speedup threshold would ignore observed spread. A browser gain alone cannot justify a shared change that slows a representative JVM workload.

## 5. Follow the circuit revision through edit, import and display

**Decision.** Review an edit during a pending job and a file import that the grid cannot represent. Trace who owns mutation, job lifetime, validation, error translation and publication. Select a cleanup only where named callers repeat a decision or obscure ownership and a focused test can protect the behavior.

**Rationale.** `App.tsx` synchronizes edits and guards results using revision checks. `CircuitModel.fromSpec` determines representability before model replacement. `startJob` owns the worker, deadline and settlement. The worker dispatches typed requests to the bridge. The Java budget must also protect callers of the raw ES module. A late reply and a rejected import exercise different responsibilities. [Editor](../../jqapi-web/src/App.tsx) · [Worker client](../../jqapi-web/src/wasm/client.ts) · [Import and cancellation journeys](../../jqapi-web/e2e/qasm-budget.spec.ts)

**Alternatives considered.** Centralizing all checks in the UI would lose direct-call protection. Combining all result paths without first checking their revision and cancellation semantics risks publishing an obsolete result.

## 6. Select a correctness reference before comparing timings

**Decision.** Reuse analytic states and committed independent fixtures at their existing tolerances. Pair each proposed change with a boundary-level characterization or defect regression. Add the narrowest missing case before editing production code.

**Rationale.** The phase-sensitive Bell fixture catches MSB and relative-phase errors. Controlled-operator fixtures compare every column with exact phase. Biased sampling has a fixed seed, shot count and per-bin bound. The current operator validation test supplies a sequential configuration and an explicit execution flag. A touched operator path also needs the default two-argument call and a state-preserving rejection. [Scientific validation guide](../../docs/manual/scientific-validation.md) · [Operator validation tests](../../src/test/java/org/aitan/jqapi/test/QuantumRegisterOperatorValidationTest.java)

**Alternatives considered.** Comparing a candidate only to its own output can preserve an existing scientific error. A timing harness alone cannot establish equivalence. Re-generating fixtures from the changed code would lose independence.
