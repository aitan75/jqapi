# Simulator — `org.aitan.jqapi.quantum.simulator`

Runs a [`Circuit`](quantum.md#circuit) and exposes the resulting
[`QuantumRegister`](quantum.md#quantumregister).

- [Back to API index](README.md)
- Related: [Quantum core](quantum.md) · [Gates](gates.md) · [Math](math.md)

## Contents

- [QuantumSimulator (interface)](#quantumsimulator-interface)
- [LocalSimulator](#localsimulator)
- [CircuitSampler](#circuitsampler)
- [ExpectationSampler](#expectationsampler)
- [Browser bridge trace export](#browser-bridge-trace-export)
- [Browser bridge expectation exports](#browser-bridge-expectation-exports)

---

## `QuantumSimulator` (interface)

The contract for anything that can execute a circuit.

| Method | Returns | Description |
|--------|---------|-------------|
| `execute()` | `void` | Runs the circuit, evolving the register state. |
| `getQuantumRegister()` | `QuantumRegister` | The register holding the (post-execution) quantum state. |

Typical lifecycle: construct → `execute()` → read via `getQuantumRegister()`,
then measure or inspect the register.

---

## `CircuitSampler`

`CircuitSampler.sample(circuit, options)` returns immutable `SamplingResult`
counts for final computational-basis measurements. Every shot starts at
`|0...0>`, executes the entire circuit, including measurement and reset gates,
then measures the full register. Intermediate measurement records are not the
output. No final-state reuse optimization is performed.

The overload `sample(circuit, options, initialState)` accepts a finite,
normalized `ComplexVector` of dimension `2^numQubits`, including entangled and
complex states. A fresh copy initializes every trajectory; sampling does not
modify the supplied vector. Do not mutate the circuit or input state during a call.

```java
SamplingOptions options = new SamplingOptions(4096).withSeed(107L);
SamplingResult result = CircuitSampler.sample(circuit, options);
int[] counts = result.counts();
SamplingResult q0 = result.marginal(0);
```

Counts are dense arrays whose sum equals `result.shots()`. By default the array
index is the basis-state integer with qubit 0 as its most significant bit:
three-qubit `|100>` contributes to `counts[4]`. Use
`options.withMeasuredQubits(2, 0)` to select output qubits; the first requested
qubit is the output MSB, so the same `|100>` contributes to `counts[1]`.
`result.measuredQubits()` records this order. `result.marginal(2, 0)` aggregates
existing counts by physical qubit index without further simulation or randomness.
It can only select qubits present in the result. Arrays returned by results are
defensive copies. Index lists must be nonempty, distinct and in range.

`SamplingOptions` is immutable. Its default source is a fresh `SecureRandom`
per call. `withSeed(long)` creates a fresh `java.util.Random` per call, used for
all mid-circuit measurements, resets and final readouts across that call's
sequential shots. With equal inputs, seed, library version and runtime/execution
configuration, repeated calls reproduce counts; unrelated simulations do not
advance their stream. Cross-JVM/TeaVM identical streams and equality between
different execution configurations are not promised. Seeded randomness is for
simulation reproducibility, not cryptographic use.

For controlled experiments, `withRandomSource(Supplier<DoubleSupplier>)`
injects a factory invoked once per call. It must supply a fresh, exclusively
owned source returning finite values in `[0, 1)`. Returning a shared source
breaks isolation and reproducibility; invalid random values are rejected.
Existing simulator/register constructors retain their secure default source.
`LocalSimulator(circuit, random)` and
`LocalSimulator(circuit, initialState, random)` expose the same injection for
individual trajectories.

Shots must be in `[1, 10000]`. The circuit's `JQAPIConfig.maxQubits` remains in
force. Sampling also checks a work budget before allocating counts or registers:
`shots * 2^numQubits * (1 + sum of gate index counts)`, including identity gates.
The default is `SamplingOptions.DEFAULT_MAX_WORK` (1,000,000,000); use
`withMaxWork(long)` for an explicit positive limit. This bounds trajectory volume,
not exact arithmetic operations or elapsed time; gate arity affects actual cost.
Memory still grows exponentially. Invalid options/state/indexes throw
`IllegalArgumentException`; an exceeded budget throws `JQApiLimitException`.

Shots, seeds and budgets are execution options and are never stored in
`CircuitSpec`. The browser bridge delegates to this sampler while retaining
`sample(specJson, shots)`, its counts JSON shape and stable error codes;
exceeded sampling budgets use `INPUT_LIMIT_EXCEEDED`.

---

## `ExpectationSampler`

`ExpectationSampler.estimate(circuit, observable, options[, initialState])`
estimates `⟨H⟩` for a [`PauliSum`](observables.md#paulisum) from shots, as on
hardware. It returns an immutable `SampledExpectation(value, standardError,
totalShots, terms)` with one `TermEstimate(coeff, pauli, shots, mean, variance)`
per term, in observable order.

For every non-identity term the sampler runs `options.shots()` complete shots
of the circuit followed by a rotation into the term's eigenbasis — X: `Hadamard`;
Y: `Phase(−π/2)` (S†) then `Hadamard`; Z: none — and measures only the qubits the
term acts on. A shot's eigenvalue is `(−1)^parity` of those bits. Identity terms
are added exactly and use 0 shots. Mid-circuit measurement and reset are
supported; the circuit must act on `observable.numQubits()` qubits.

**Estimator.** With `N` shots per term, `n₊`/`n₋` eigenvalue counts:

- `mean mₖ = (n₊ − n₋) / N` (unbiased for `⟨Pₖ⟩`)
- `variance Var(mₖ) = (1 − mₖ²) / (N − 1)`, so `N ≥ 2` is required
- `value = Σ cₖ mₖ`, `standardError = sqrt(Σ cₖ² Var(mₖ))`, terms treated as
  independent (combined with `Math.hypot`, so large finite coefficients do not
  overflow early)

Shots are allocated **uniformly**: each non-identity term gets `options.shots()`
(2 to 10,000); `totalShots` is their sum. Measured-qubit and classical-bit
selections in `options` are ignored.

**Randomness.** The options' random factory is called **once** per estimate and
its stream is shared, in order, by all terms: equal seeds reproduce the whole
estimate, and two identical terms do not replay the same stream. The seed rules
of [`CircuitSampler`](#circuitsampler) apply.

**Limits.** The work budget `options.maxWork()` bounds the **sum** over all
terms (`shots · 2^n · passes` with the basis-change gates included) and is
checked before any shot runs. An `initialState` is validated even when only
identity terms are present. A value or standard error outside the `double`
range throws `JQApiLimitException`.

```java
SampledExpectation e = ExpectationSampler.estimate(ansatz, h,
        new SamplingOptions(10_000).withSeed(32));
double estimate = e.value();         // ≈ Expectation.of(psi, h)
double uncertainty = e.standardError();
int shotsForTerm0 = e.terms().get(0).shots();
```

---

## Browser bridge expectation exports

`jqapi-wasm`'s `JqapiBridge` exposes both estimators to JavaScript with the same
JSON-in/JSON-out contract as `run`/`sample`. The circuit is `CircuitSpec` JSON,
the observable is [`PauliSumJson`](observables.md#paulisumjson), and the bridge
uses `BrowserBudget.config()`, i.e. `JQAPIConfig.sequential(8)`.

| Export | Success |
|--------|---------|
| `expectation(specJson, observableJson)` | `{"ok":true,"value":…,"terms":[{"coeff","pauli","value"}]}` |
| `sampleExpectation(specJson, observableJson, shots)` | `{"ok":true,"value":…,"standardError":…,"totalShots":…,"terms":[{"coeff","pauli","shots","mean","variance"}]}` |

`expectation` evaluates the final state exactly and rejects circuits containing
measurement, reset or classical conditions, which have no single final state;
`sampleExpectation` accepts them. The exact budget is checked before the state
is allocated. Failures are `{"ok":false,"error":{"code":…}}` with:

| Code | Meaning |
|------|---------|
| `INVALID_SHOT_COUNT` | `shots` outside `[2, 10000]`, checked before parsing. |
| `INVALID_CIRCUIT_SPEC` / `UNSUPPORTED_SPEC_VERSION` | As for `run`. |
| `INVALID_OBSERVABLE` | Malformed observable, or its `numQubits` differs from the circuit. |
| `NON_UNITARY_CIRCUIT` | `expectation` on a circuit with measurement, reset or conditions. |
| `INPUT_LIMIT_EXCEEDED` | Too many terms, work budget exceeded, or a value outside the `double` range. |
| `SIMULATION_FAILED` | Any other failure. |

Responses never contain `NaN` or `Infinity`. `BridgeCrossCheckTest` compares the
compiled JavaScript with the JVM for both exports.

---

## `LocalSimulator`

`implements QuantumSimulator`

Local **state-vector** simulator. During execution, it delegates the gate application to [`QuantumRegister.applyOperator(...)`](quantum.md#applyoperatorcomplexmatrix-operator-listinteger-targetqubits), evolving the register state in-place without exposing or mutating its internal vector representation directly. For a gate acting on `k` qubits, only the `2^k` amplitudes of each affected group are combined, so the full `2^n x 2^n` operator of a circuit level is **never materialized**. This keeps memory at `O(2^n)` and lets gates act on arbitrary, non-adjacent qubits.

### Constructors

| Constructor | Description |
|-------------|-------------|
| `LocalSimulator(Circuit circuit)` | Register initialized to `\|0...0>`. |
| `LocalSimulator(Circuit circuit, Qubit... qubits)` | Register initialized from explicit per-qubit states. |
| `LocalSimulator(Circuit circuit, double... alphas)` | Register initialized from `\|0>`-amplitude coefficients (each becomes a `QubitSuperposition`). |
| `LocalSimulator(Circuit circuit, DoubleSupplier random)` | Zero state with explicit measurement/reset randomness. |
| `LocalSimulator(Circuit circuit, ComplexVector initialState, DoubleSupplier random)` | Copies a finite normalized complex state vector in MSB order, with explicit randomness. |

- **Throws** `IllegalArgumentException` (both the `Qubit...` and `double...`
  overloads) if the number of supplied inputs differs from
  `circuit.getInputSize()` (`"Number of input qubits are different from circuit
  size"`).
- Every constructor runs `circuit.validateClassicalOperations()`
  (`IllegalArgumentException` for invalid classical operations) and builds a
  `QuantumRegister` bounded by `circuit.getConfig()`; the `initialState`
  constructor also throws the register's `IllegalArgumentException`s for an
  invalid state vector.

### Methods

| Method | Returns | Description |
|--------|---------|-------------|
| `execute()` | `void` | Applies every gate of every level, in order. |
| `execute(OperationListener listener)` | `void` | Reports every non-identity operation after execution, including skipped conditions. |
| `getQuantumRegister()` | `QuantumRegister` | The register after (or before) execution. |
| `extractClassicalRecords()` | `List<ClassicalRecord>` | Immutable snapshot of the classical bits in address order; each `ClassicalRecord(int bit)` holds 0 or 1. See [Classical execution](#classical-execution). |

### Per-operation listener

`LocalSimulator.execute(OperationListener listener)` calls
`listener.onOperation(level, gateIndex, gate, applied)` immediately after each
non-identity operation, including skipped conditional gates (`applied == false`).
The initial state is available before `execute`; read the register and classical
records inside the callback to capture subsequent states. Copy any quantum state
you retain, because the register continues to evolve. Callbacks must not mutate
the circuit or register. Measurement/reset draws and final results are identical
to `execute()` with the same initial state and random source. Listener exceptions
propagate and stop execution.

### Execution semantics

During `execute()`, for each gate in each level:

- **Identity** gates are skipped (no-op).
- **Measurement** gates trigger
  [`QuantumRegister.measureQubitAtIndexes`](quantum.md#measurequbitatindexeslistinteger-indexes)
  on their indexes (the matrix is the identity, so nothing else is applied).
- **Reset** gates trigger
  [`QuantumRegister.resetQubitAtIndexes`](quantum.md#resetqubitatindexeslistinteger-indexes),
  forcing each listed qubit to `|0>`; non-unitary, handled by type like `Measurement`.
- **Single-qubit** gates declared over several indexes are applied once per
  index.
- **Multi-qubit** gates are applied to their declared index group.

- **Throws** `IllegalArgumentException` if a gate matrix's dimension does not
  match the number of target qubits (`"Gate matrix of dimension RxC cannot be
  applied to K qubit(s)"`).

### Example

```java
import org.aitan.jqapi.quantum.*;
import org.aitan.jqapi.quantum.gates.*;
import org.aitan.jqapi.quantum.simulator.*;

// Bell state: (|00> + |11>) / sqrt(2)
Circuit circuit = new Circuit(2);
CircuitLevel level1 = new CircuitLevel();
CircuitLevel level2 = new CircuitLevel();
level1.addGate(new Hadamard(0));
level2.addGate(new ControlledNot(0, 1));
circuit.addLevel(level1, level2);

QuantumSimulator simulator = new LocalSimulator(circuit); // starts at |00>
simulator.execute();

QuantumRegister qreg = simulator.getQuantumRegister();
qreg.measure();
Qubit q0 = qreg.getResult()[0];
Qubit q1 = qreg.getResult()[1];
// q0 and q1 are perfectly correlated: both |0> or both |1>
```

### Initializing from custom inputs

```java
// Per-qubit initial states
QuantumSimulator s1 = new LocalSimulator(circuit, new QubitOne(), new QubitZero());

// Amplitude coefficients (|0> amplitude of each qubit)
QuantumSimulator s2 = new LocalSimulator(circuit, 0.5, 0.8);
```

### Scaling note

Because the full level operator is never built, large circuits are feasible: a
10-qubit GHZ circuit and a 16-qubit Hadamard-layer circuit both run without
constructing the corresponding `1024x1024` / `65536x65536` operators. See the
`StateVectorSimulatorTest` suite for verified large-circuit examples.

## Parallelism

A gate on `k` qubits updates independent groups of `2^k` amplitudes. The
two-argument `QuantumRegister.applyOperator` uses the configured executor when
parallelism is enabled and the state-vector dimension reaches the threshold
(default `2^16`, or 16 qubits). Otherwise it uses the inline sequential loop.
Results are **bit-for-bit identical** across execution paths because the groups
are independent and there is no cross-group reduction.

### Configuring parallelism (`JQAPIConfig`)

Parallelism *policy* is per-`JQAPIConfig`, so a project embedding jqapi controls it
in code (no JVM flags required):

- `config.withParallel(enabled, threshold)` — enable/disable, and set the dimension
  threshold. Defaults: enabled, threshold `2^16`. Also readable from the
  `jqapi.parallel.enabled` / `jqapi.parallel.threshold` system properties (frozen
  at class initialization, like the qubit limits).
- `config.withExecutor(forkJoinPool)` — submit the parallel work to a
  **caller-supplied** `ForkJoinPool` instead of the shared common pool. This keeps
  jqapi from contending with the host application's other parallel-stream work.
  The caller owns the pool's lifecycle; passing `null` uses the common pool.

```java
ForkJoinPool pool = new ForkJoinPool(4);
JQAPIConfig cfg = JQAPIConfig.of(24, 12)
        .withParallel(true, 1 << 16)
        .withExecutor(pool);
QuantumRegister reg = new QuantumRegister(20, cfg); // gates run on `pool`
```

- **Degree of parallelism (common pool only):** if no executor is supplied,
  `-Djava.util.concurrent.ForkJoinPool.common.parallelism=N` sizes the common pool.
  For embedded use prefer `withExecutor(...)`, since the common-pool flag is a
  JVM-wide launch option and cannot be set per computation from library code.
- **Explicit execution path**. `applyOperator(operator, targets, boolean parallel)`
  bypasses the automatic enable flag and threshold. `false` uses the inline
  sequential loop. `true` delegates to the configured `OperatorExecutor`.
  With `JQAPIConfig.sequential(...)`, that executor also runs sequentially.
- Only the work **inside** a single gate is parallelized; gate and level ordering in
  `LocalSimulator.execute` remains sequential.


## Classical execution

`new Circuit(numQubits, numClassicalBits[, config])` allocates classical addresses;
`LocalSimulator` owns their values, initially zero. `Measurement.into(qubit, bit)`
writes one outcome, and `new ConditionalGate(gate, new Condition(bit, expected))`
guards the specified unitary gate. `expected` must be 0 or 1. The condition is
read when the gate executes, before subsequent levels. Quantum `Reset` does not
clear classical records. Same-level read/write dependencies and duplicate writes
are rejected; writes in later levels replace earlier values.

`extractClassicalRecords()` returns an immutable snapshot in classical-address
order. With no classical register it returns an empty list; it never infers bits
from unmeasured quantum state. Reusing a simulator continues its state, while a
new simulator or sampling shot starts with new zero-valued classical bits.

```java
SamplingOptions options = new SamplingOptions(1024)
        .withSeed(110).withClassicalBits(1, 0);
SamplingResult result = CircuitSampler.sample(circuit, options);
int[] classicalCounts = result.classicalCounts();
int[] selectedAddresses = result.classicalBits(); // [1, 0], first address is MSB
```

`counts()` remains the final quantum histogram. Classical counts describe the
last stored values, including outcomes before quantum reset. Result arrays are
copied defensively. The register size is bounded by `config.maxQubits()` and
sampling histogram allocation is checked against `maxWork` before allocation.

See the [v2 contract and migration](classical-design.md) for JSON and capability
handling, and the [manual example](../manual/examples.md#10-classical-feed-forward).

## Numerical and statistical validation contracts

The [scientific validation guide](../manual/scientific-validation.md) defines state-vector
error metrics, valid global-phase comparisons, exact controlled-operator comparisons,
MSB/classical ordering and seeded sampling confidence bounds. These are reference-test
tolerances, not a universal accuracy guarantee for arbitrary circuit depths.

[Standalone resource benchmarks](../benchmarks/README.md) measure concrete workloads
separately from correctness CI. Configuration guards and sampling work budgets do not
guarantee that every permitted workload fits a particular JVM or browser.

## Browser bridge trace export

`trace(specJson, seed)` executes one trajectory with a signed 32-bit integer seed
and a fresh `java.util.Random` source. Success returns
`{ "ok": true, "frames": [...] }`; failure returns the same stable error envelope
as `run`. Repeating a supported input and seed reproduces the trajectory.

Each frame contains `level`, `gateIndex`, `gate`, `applied`, `amplitudes` and
`classicalRecords`. The initial frame has `level: -1`, `gateIndex: -1` and
`gate: null`. Subsequent frames are captured after each non-identity operation.
`gate` contains the canonical `kind`, `targets`, `controls`, and (when present)
`classicalTarget`. Indices are zero-based; q0 is the state-vector MSB.
`gateIndex` refers to the runtime level, including any identity padding.
`applied: false` means a classical condition skipped the operation.

The frame immediately before a measurement is its pre-measurement state; the
measurement frame contains the collapsed, normalized post-state and updated
classical record. For measurements without a classical destination, infer the
outcome from the post-state. Compute the outcome's probability from the preceding
frame. Adjacent measurements share a post/pre boundary; navigation never resamples.

Before allocating the state vector, the bridge checks
`(1 + nonIdentityOperations) * 2^numQubits <= MAX_TRACE_AMPLITUDES` (65,536,
`BrowserBudget.MAX_TRACE_AMPLITUDES`). Exceeding this snapshot budget returns
`INPUT_LIMIT_EXCEEDED`. This is a count of complex amplitudes, not a byte or
execution-time limit; the other browser budgets (8 qubits, work, result size)
still apply. Studio runs `trace` in a cancellable Web Worker with a deadline; see
the [browser bridge policy](browser-bridge.md).
