# jqapi API Reference

Developer-facing reference for **jqapi** (Java Quantum API) `1.1.1`, a Java
library for building and simulating quantum-computing circuits with a local
state-vector simulator.

- **Package root:** `org.aitan.jqapi`
- **Requirements:** Java 25+, Maven 3.9+
- **Runtime dependencies:** none (Java 25 standard library only)

If you are new to the library, start with the [User Manual](../manual/README.md);
this reference documents the public API surface class by class.

---

## Conventions

These conventions apply throughout the API and are essential to reading the
signatures below:

- **Qubit ordering.** Qubit `0` is the **most significant bit** of the state
  index. For a 3-qubit register the basis state `|q0 q1 q2>` maps to the integer
  index `q0*4 + q1*2 + q2`.
- **Multi-qubit gate ordering.** Within a multi-qubit gate the **first declared
  qubit is the most significant** bit of the gate matrix. For example, in
  `new ControlledNot(control, target)` the control is the first (most
  significant) qubit.
- **State vector size.** A register of `n` qubits holds a `2^n` complex
  amplitude vector.
- **Zero-based indexing.** All qubit indexes are zero-based and must satisfy
  `0 <= index < inputSize`.

---

## Subsystems

| Subsystem | Package | Reference |
|-----------|---------|-----------|
| Quantum core (qubits, register, circuit) | `org.aitan.jqapi.quantum` | [quantum.md](quantum.md) |
| Reusable parameterized circuits | `org.aitan.jqapi.quantum` | [parametric-circuit.md](parametric-circuit.md) |
| Hamiltonian evolution (Trotter–Suzuki) | `org.aitan.jqapi.quantum` | [TrotterEvolution](quantum.md#trotterevolution) |
| Gates | `org.aitan.jqapi.quantum.gates` | [gates.md](gates.md) |
| Simulator | `org.aitan.jqapi.quantum.simulator` | [simulator.md](simulator.md) |
| Linear algebra | `org.aitan.jqapi.math` | [math.md](math.md) |
| Observables (Pauli sums, overlap, expectation) | `org.aitan.jqapi.observable` | [observables.md](observables.md) |
| Visualization (spec + ASCII renderer) | `org.aitan.jqapi.visualization` | [visualization.md](visualization.md) |
| OpenQASM 2 import/export | `org.aitan.jqapi.visualization.openqasm` | [openqasm.md](openqasm.md) |
| Browser bridge and budgets | `org.aitan.jqapi.wasm` | [browser-bridge.md](browser-bridge.md) |
| Algorithms & utilities | `org.aitan.jqapi`, `org.aitan.jqapi.utils`, `org.aitan.jqapi.exceptions` | (below) |

---

## Package overview

### `org.aitan.jqapi.quantum` — [full reference](quantum.md)

The core domain model.

| Class | Responsibility |
|-------|----------------|
| `Qubit` (abstract) | Base single-qubit state holding a 2-component amplitude vector. |
| `QubitZero` | The `\|0>` basis state. |
| `QubitOne` | The `\|1>` basis state. |
| `QubitSuperposition` | An arbitrary normalized single-qubit state. |
| `QuantumRegister` | The `2^n` amplitude state of `n` qubits; supports full and partial measurement. |
| `Circuit` | An ordered sequence of `CircuitLevel`s over a fixed number of qubits. |
| `CircuitLevel` | A single time-step: gates applied in parallel to distinct qubits. |
| `Qft` | Static builder for exact forward and inverse quantum Fourier transforms. |
| [`UnitaryOperation`](quantum.md#unitaryoperation) | Composable unitary: adjoint, powers, controlled powers and qubit remapping without full-system matrices. |
| `TrotterEvolution` | Static builders for Pauli exponentials and first/second-order Trotter–Suzuki `exp(-i H t)` as `UnitaryOperation`s. |
| `ParametricCircuit` | Immutable template of parameterized `ParametricCircuit.ParametricGate` placements, bound to a `Circuit` or `CircuitSpec` ([reference](parametric-circuit.md)). |

### `org.aitan.jqapi.quantum.classical` — [classical contract](classical-design.md)

| Type | Responsibility |
|------|----------------|
| `Condition(int bitIndex, int expected)` | Immutable equality predicate on a classical bit, used by `ConditionalGate`; `bitIndex` must be in `[0, 30)` and `expected` 0 or 1. |
| `ClassicalRecord(int bit)` | Immutable snapshot of one classical bit (0 or 1), returned in address order by `LocalSimulator.extractClassicalRecords()`. |

### `org.aitan.jqapi.quantum.gates` — [full reference](gates.md)

The gate library. `Gate` is the abstract base; every concrete gate wraps a
unitary `ComplexMatrix` and the qubit indexes it acts on.

Single-qubit: `Identity`, `Hadamard`, `PauliX`, `PauliY`, `PauliZ`, `PauliS`,
`PauliT`, `Measurement`, `Reset`.
Parametric single-qubit: `Rx`, `Ry`, `Rz`, `Phase`, `U3`.
Multi-qubit: `ControlledNot`, `ControlledY`, `ControlledZ`, `Swap`,
`ControlledSwap`, `Toffoli`, `MultiControlled` (generic Cᵐ(U)).
Custom: `Oracle`, `GenericGate` (both wrap a user-supplied matrix).
Classical guard: `ConditionalGate` (applies a unitary gate only when a
classical bit matches a `Condition`).

### `org.aitan.jqapi.quantum.simulator` — [full reference](simulator.md)

| Type | Responsibility |
|------|----------------|
| `QuantumSimulator` (interface) | Runs a circuit and exposes the resulting register. |
| `LocalSimulator` | State-vector implementation that applies gates directly to the amplitude vector. |
| [`CircuitSampler`](simulator.md#circuitsampler) | Reproducible shot sampling of final basis outcomes. |
| `ExpectationSampler` | Shot-based estimate of a Pauli-sum expectation with standard error. |
| `SamplingOptions` | Immutable sampling options: shots (1–10,000), output qubits, classical bits, seed or random source, work budget. |
| `SamplingResult` | Immutable dense counts, measured-qubit order, classical counts and marginals. |
| `SampledExpectation` | Immutable `ExpectationSampler` result, with one `SampledExpectation.TermEstimate` per term. |
| `LocalSimulator.OperationListener` | Functional callback `onOperation(level, gateIndex, gate, applied)` for `LocalSimulator.execute(listener)`. |

### `org.aitan.jqapi.observable` — [full reference](observables.md)

| Type | Responsibility |
|------|----------------|
| `Pauli`, `PauliString` | Immutable Pauli tensor products; label character 0 is qubit 0. |
| `PauliSum`, `PauliSum.Term` | Immutable real combination of Pauli strings (a Hamiltonian) and its individual weighted terms. |
| `Expectation` | Hermitian overlap, fidelity and exact `⟨ψ\|H\|ψ⟩` without dense operators. |
| `PauliSumJson` | Deterministic JSON for observables, used by the browser bridge. |

### Visualization and interchange

| Types | Reference |
|-------|-----------|
| `CircuitSpec`, `LevelSpec`, `GateSpec`, `GateKind`, `ComplexCell` | [Circuit spec model](visualization.md#the-spec-model-spec) |
| `CircuitSpecs`, `CircuitSpecJson`, `AsciiCircuitRenderer` | [Circuit mapping, JSON and ASCII output](visualization.md) |
| `OpenQasmParser`, `OpenQasmParser.Program`, `OpenQasmParser.Location`, `OpenQasmParser.Barrier`, `OpenQasmSerializer` | [OpenQASM import, export and source maps](openqasm.md) |
| `CircuitLinter`, `CircuitLinter.Diagnostic`, `CircuitLinter.Severity` | [Circuit and OpenQASM diagnostics](../manual/openqasm.md#educational-circuit-hints) |

### Browser bridge exports

- `run`, `sample`, `trace`, `capabilities`
- `expectation`, `sampleExpectation`
- `importQasm`, `exportQasm`, `lint`, `lintQasm`

See the [browser bridge reference](browser-bridge.md) for signatures, result
payloads and error codes.

### `org.aitan.jqapi.math` — [full reference](math.md)

| Class | Responsibility |
|-------|----------------|
| `Complex` | Immutable complex scalar (`ZERO`, `ONE`, `I`, `expI`). |
| `ComplexVector` | Complex-valued vector with tensor product and factorization helpers. |
| `ComplexMatrix` | Complex-valued matrix with identity, Kronecker-product and multi-controlled factories. |

### `org.aitan.jqapi` — configuration

**`JQAPIConfig`** — immutable resource limits and parallelism policy, passed to
`Circuit`, `QuantumRegister`, `Algorithm.search` and the spec/QASM parsers.

| Limit | Default | Constant | System property |
|-------|---------|----------|-----------------|
| Max qubits in circuits and registers | 24 | `DEFAULT_MAX_QUBITS` | `jqapi.max.qubits` |
| Max qubits for search (`Algorithm.search`) | 12 | `DEFAULT_MAX_SEARCH_QUBITS` | `jqapi.max.search.qubits` |
| Hard cap for both limits | 30 | `ABSOLUTE_MAX_QUBITS` | — |
| Parallel gate application | enabled | `DEFAULT_PARALLEL_ENABLED` | `jqapi.parallel.enabled` |
| Parallel threshold (state dimension) | `2^16` | `DEFAULT_PARALLEL_THRESHOLD` | `jqapi.parallel.threshold` |

System properties are read once, when the class is initialized; absent,
non-integer or out-of-range qubit values fall back to the defaults, so later
`System.setProperty` calls cannot raise the limits.

| Method | Returns | Description |
|--------|---------|-------------|
| `of(int maxQubits, int maxSearchQubits)` *(static)* | `JQAPIConfig` | Explicit limits; throws `JQApiLimitException` if either is outside `[1, 30]`. |
| `getDefault()` *(static)* | `JQAPIConfig` | The frozen process-wide default. |
| `sequential(int maxQubits)` *(static)* | `JQAPIConfig` | Parallelism disabled and a single-threaded executor (used by the browser bridge); throws `JQApiLimitException` if `maxQubits` is outside `[1, 30]`. |
| `maxQubits()` / `maxSearchQubits()` | `int` | The two limits. |
| `parallelEnabled()` / `parallelThreshold()` | `boolean` / `int` | The parallelism policy. |
| `parallelExecutor()` | `ForkJoinPool` | The supplied pool, or `null` for the common pool (also `null` for a `sequential` config). |
| `withParallel(boolean enabled, int threshold)` | `JQAPIConfig` | Copy with a new policy; throws `JQApiLimitException` if `threshold < 1`. |
| `withExecutor(ForkJoinPool executor)` | `JQAPIConfig` | Copy that submits parallel work to `executor` (`null` = common pool). |
| `operatorExecutor()` | `OperatorExecutor` | Internal strategy hook used by `QuantumRegister.applyOperator`; configure parallelism with `withParallel`/`withExecutor` instead. |

See [Parallelism](simulator.md#parallelism) for usage.

### `org.aitan.jqapi` — algorithms

**`Algorithm`** — a collection of static helpers implementing ready-made
quantum algorithms.

| Method | Signature | Description |
|--------|-----------|-------------|
| `randomBit` | `static int randomBit()` | Produces a uniformly random bit (0 or 1) via a Hadamard coin flip. |
| `search` | `static <T> T search(List<T> list, Function<T,Boolean> predicate)` | Grover search: returns an element matching `predicate`, using `JQAPIConfig.getDefault()`. Throws `JQApiException`. |
| `search` | `static <T> T search(List<T> list, Function<T,Boolean> predicate, JQAPIConfig config)` | Same, bounded by `config.maxSearchQubits()`. Throws `JQApiException`. |

```java
// A single quantum-random bit
int bit = Algorithm.randomBit(); // 0 or 1, ~50/50

// Grover search over a classical list
List<Person> people = ...;
Person match = Algorithm.search(people, p -> p.age() == 45 && p.name().startsWith("P"));
```

`search` marks every matching element in the oracle it builds internally and
chooses the Grover iteration count from the marked-state ratio; it throws
`JQApiException("No element found ...")` when the
predicate matches nothing, and
`JQApiException("Grover search did not converge ...")` if the probabilistic
result fails classical verification after 10 attempts. Both overloads also
throw the unchecked `JQApiLimitException` if the list has fewer than 2
elements or needs more than `maxSearchQubits` qubits (12 by default, i.e. more
than 4,096 elements).

### `org.aitan.jqapi.utils` — helpers

**`Utils`** — static numeric and bit-manipulation helpers (non-instantiable).

| Method | Signature | Description |
|--------|-----------|-------------|
| `round` | `static double round(double value, int scale)` | Rounds to `scale` decimal places with `HALF_UP`; a result rounded to zero keeps the sign of `value`. |
| `toBinary` | `static String toBinary(int number, int length)` | Zero-padded binary string of `number` with `length` digits. |
| `bitAtIndex` | `static int bitAtIndex(int index, int number, int length)` | The bit (0/1) at position `index` of the `length`-digit binary representation of `number`, counting from the most significant bit. Throws `IllegalArgumentException` if `index` is outside `[0, length)`. |

**`Constants`** — public unitary matrices and label strings (`HADAMARD_MATRIX`,
`PAULI_X_MATRIX`, `CONTROLLED_NOT_MATRIX`, `TOFFOLI_MATRIX`, etc.) used to
build the gates, plus the parametric matrix factories `rotationXMatrix`,
`rotationYMatrix`, `rotationZMatrix`, `phaseMatrix` and `u3Matrix`. Referenced
when constructing custom `Oracle`/`GenericGate` matrices.

### `org.aitan.jqapi.exceptions` — errors

**`JQApiException extends Exception`** — checked exception thrown by
`Algorithm.search`. Constructor: `JQApiException(String message)`.

**`JQApiLimitException extends IllegalArgumentException`** — unchecked; thrown
when a size or limit violates the configured bounds (non-positive sizes, qubit
counts above `JQAPIConfig` limits, out-of-range qubit indexes, exceeded work or
step budgets). Constructor: `JQApiLimitException(String message)`.

**`UnsupportedSpecVersionException extends IllegalArgumentException`** —
unchecked; thrown by the `CircuitSpec` constructor and `CircuitSpecJson.fromJson`
for a well-formed but unsupported spec version (`"Unsupported spec version: N"`).
Constructor: `UnsupportedSpecVersionException(int version)`.

---

## Math types

The public API exposes jqapi's own linear-algebra types (no third-party
dependency):

- `org.aitan.jqapi.math.Complex` — the scalar amplitude type used throughout
  (`Complex.ONE`, `Complex.ZERO`, `Complex.I`).
- `ComplexVector` — dense complex vector backed by primitive `double[]`,
  exposing `getEntry`, `setEntry`, `getDimension`, `getData` and the
  tensor/inner/outer products.
- `ComplexMatrix` — dense complex matrix backed by primitive `double[]`, built
  via static factories, exposing `getEntry`, `getRowDimension`,
  `getColumnDimension`, `getData`, `operate` and the Kronecker product (no
  setter).

See [math.md](math.md) for details.

## Classical measurement and execution

See [Classical execution and CircuitSpec v2](classical-design.md) for addressed
measurement storage, guarded gate placements, independent-shot records, and
format/capability handling.
