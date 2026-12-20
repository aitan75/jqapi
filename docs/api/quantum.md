# Quantum Core — `org.aitan.jqapi.quantum`

The core domain model: qubits, the multi-qubit register, and the circuit
structure that gates are organized into.

- [Back to API index](README.md)
- Related: [Gates](gates.md) · [Simulator](simulator.md) · [Math](math.md)

## Contents

- [Qubit](#qubit-abstract)
- [QubitZero](#qubitzero)
- [QubitOne](#qubitone)
- [QubitSuperposition](#qubitsuperposition)
- [QuantumRegister](#quantumregister)
- [Circuit](#circuit)
- [CircuitLevel](#circuitlevel)
- [Qft](#qft)
- [UnitaryOperation](#unitaryoperation)
- [TrotterEvolution](#trotterevolution)

> **Conventions.** Qubit `0` is the most significant bit of a state index; a
> register of `n` qubits holds a `2^n` amplitude vector. See the
> [index](README.md#conventions).

---

## `Qubit` (abstract)

Abstract single-qubit state, backed by a two-component complex amplitude vector
`[a, b]` representing `a|0> + b|1>`. Concrete subclasses are
[`QubitZero`](#qubitzero), [`QubitOne`](#qubitone) and
[`QubitSuperposition`](#qubitsuperposition).

Constructors are `protected` — instantiate one of the subclasses instead.

### Public methods

| Method | Returns | Description |
|--------|---------|-------------|
| `zeroProbability()` | `double` | Probability of measuring `\|0>` (abstract). |
| `oneProbability()` | `double` | Probability of measuring `\|1>` (abstract). |
| `getValue()` | `ComplexVector` | The 2-component complex amplitude vector. |
| `toString()` | `String` | Dirac-notation rendering, e.g. `\|ψ>=\|0>`. |
| `equals(Object)` | `boolean` | Compares amplitudes rounded to 4 decimal places; instances of different concrete classes are never equal. |
| `hashCode()` | `int` | Constant. |

> **Note on `equals`.** Two qubits are equal only if they are of the **same
> concrete class** *and* their amplitudes agree to 4 decimals. Consequently
> `new QubitZero().equals(new QubitSuperposition(1))` is `false` even though the
> states coincide. Measurement results are always `QubitZero`/`QubitOne`, so
> comparing a measured result against `new QubitZero()` / `new QubitOne()` is the
> idiomatic check.

```java
Qubit q = new QubitSuperposition(0.4);
q.oneProbability();  // 0.84
q.zeroProbability(); // 0.16
```

---

## `QubitZero`

The computational basis state `|0>` (amplitudes `[1, 0]`).

| Constructor | Description |
|-------------|-------------|
| `QubitZero()` | Creates the `\|0>` state. |

`zeroProbability()` returns `1.0`; `oneProbability()` returns `0.0`.

```java
Qubit zero = new QubitZero();
```

---

## `QubitOne`

The computational basis state `|1>` (amplitudes `[0, 1]`).

| Constructor | Description |
|-------------|-------------|
| `QubitOne()` | Creates the `\|1>` state. |

`zeroProbability()` returns `0.0`; `oneProbability()` returns `1.0`.

```java
Qubit one = new QubitOne();
```

---

## `QubitSuperposition`

An arbitrary normalized single-qubit state.

| Constructor | Parameters | Notes |
|-------------|------------|-------|
| `QubitSuperposition(double alpha)` | `alpha` = amplitude of `\|0>` | The `\|1>` amplitude is computed as `sqrt(1 - alpha^2)`. |
| `QubitSuperposition(Complex a)` | `a` = complex amplitude of `\|0>` | The `\|1>` amplitude is `a.sqrt1z()` (i.e. `sqrt(1 - a^2)`). |
| `QubitSuperposition(ComplexVector vector)` | 2-element amplitude vector | Validated on construction. |

### Throws

- `IllegalArgumentException` — from the `QubitSuperposition(ComplexVector)` constructor if the vector
  does not have dimension 2 (`"Qubit must have 2 complex value"`) or if the total
  probability (rounded to 2 decimals) is not `1.0`
  (`"Qubit must have total probability of 1"`).

`zeroProbability()` / `oneProbability()` return `|amplitude|^2` rounded to 4
decimals.

```java
// alpha is the |0> amplitude; here P(0) = 0.16, P(1) = 0.84
Qubit q = new QubitSuperposition(0.4);

// Equal superposition (|0> + |1>)/sqrt(2)
Qubit plus = new QubitSuperposition(1 / Math.sqrt(2));
```

---

## `QuantumRegister`

Holds the quantum state of `size` qubits as a `2^size` complex amplitude
vector. Supports full and partial measurement.

### Constructors

| Constructor | Description |
|-------------|-------------|
| `QuantumRegister(int size)` | Register of `size` qubits initialized to `\|0...0>`, using the default `JQAPIConfig`. |
| `QuantumRegister(int size, Qubit[] qubits)` | Initialized from explicit per-qubit states, using the default `JQAPIConfig`. |
| `QuantumRegister(int size, double... alphas)` | Initialized from `\|0>`-amplitude coefficients (each becomes a `QubitSuperposition(alpha)`), using the default `JQAPIConfig`. |
| `QuantumRegister(int size, JQAPIConfig config)` | Same as above, bounded by a per-instance `JQAPIConfig`. |
| `QuantumRegister(int size, JQAPIConfig config, Qubit[] qubits)` | Same as above, bounded by a per-instance `JQAPIConfig`. |
| `QuantumRegister(int size, JQAPIConfig config, double... alphas)` | Same as above, bounded by a per-instance `JQAPIConfig`. |
| `QuantumRegister(int size, JQAPIConfig config, DoubleSupplier random)` | Zero state with explicit measurement/reset randomness returning finite values in `[0, 1)`. |
| `QuantumRegister(int size, JQAPIConfig config, ComplexVector initialState, DoubleSupplier random)` | Copies a finite normalized full state vector of dimension `2^size`, in MSB order; supports entangled inputs. |

Config injection is uniform with [`Circuit`](#circuit): pass a `JQAPIConfig` to
any constructor to bound the register to a non-default size limit.

- **Throws** `JQApiLimitException` if `size <= 0` or `size > config.maxQubits()`.
- The full-state constructor throws `IllegalArgumentException` if the vector
  dimension is not `2^size` (`"Initial state dimension must equal 2^size"`) or
  its squared norm differs from 1 by more than `1e-9` or is not finite
  (`"Initial state must be finite and normalized"`), and
  `NullPointerException` for a null state or random source.

The static `forSimulation(int, JQAPIConfig)`, `forSimulation(int, JQAPIConfig,
Qubit[])` and `forSimulation(int, JQAPIConfig, double...)` factories are
**deprecated**; use the matching `JQAPIConfig` constructors instead.

Normally you do not construct a register directly — the
[`LocalSimulator`](simulator.md) creates one for you from the circuit. Use these
constructors only for manual state setup.

### Public methods

| Method | Returns | Description |
|--------|---------|-------------|
| `getSize()` | `int` | Number of qubits. |
| `getRegisterState()` | `ComplexVector` | A mutable defensive copy of the full `2^size` complex amplitude vector. |
| `applyOperator(ComplexMatrix, List<Integer>)` | `void` | Applies a gate matrix (operator) to the listed target qubits. |
| `applyOperator(ComplexMatrix, List<Integer>, boolean parallel)` | `void` | Applies the gate with the inline sequential loop (`false`) or the configured `OperatorExecutor` (`true`). |
| `applyPhaseOracle(boolean[])` | `void` | Negates amplitudes at marked basis-state indexes without creating an operator matrix. |
| `applyGroverDiffusion()` | `void` | Applies Grover's inversion-about-the-mean operator in place. |
| `setRegisterState(ComplexVector)` | `void` | **Deprecated.** Replaces the amplitude vector. Throws `IllegalArgumentException` on dimension mismatch. |
| `getInput()` | `Qubit[]` | The per-qubit states the register was initialized with. Throws `IllegalStateException` for full-vector initialization, which need not admit a per-qubit factorization. |
| `getResult()` | `Qubit[]` | The measured qubits; populated by `measure()` / `measureQubitAtIndexes(...)`. |
| `measure()` | `void` | Collapses the whole register to a basis state per current probabilities. |
| `measureQubitAtIndexes(List<Integer>)` | `void` | Measures only the listed qubits, renormalizing the residual state. |
| `reset(int qubitIndex)` | `void` | Forces one qubit to `\|0>` without recording a result. |
| `resetQubitAtIndexes(List<Integer>)` | `void` | Forces each listed qubit to `\|0>`; used by the `Reset` gate. |
| `getQubitRegisterState()` | `Qubit[]` | Reconstructs one qubit per position from its marginal probabilities, without collapsing the register. |

### `applyOperator(ComplexMatrix operator, List<Integer> targetQubits)`

Applies a $2^k \times 2^k$ matrix operator directly to the target qubits of the register state, in place. The amplitude manipulation is encapsulated entirely within this method, keeping the register's internal representation hidden.

- **Throws** `IllegalArgumentException` if the operator matrix is not
  `2^k x 2^k` for the `k` targets (`"Gate matrix of dimension RxC cannot be
  applied to k qubit(s)"`), if a target repeats, or if there are more targets
  than register qubits.
- **Throws** `JQApiLimitException` if a target index is outside `[0, size)`, and
  `NullPointerException` for a null operator, target list or target.

The overload `applyOperator(ComplexMatrix, List<Integer>, boolean parallel)`
validates inputs the same way and bypasses the automatic parallel enable flag and
size threshold. `false` uses the inline sequential loop. `true` delegates to the
configured `OperatorExecutor`, which runs sequentially with
`JQAPIConfig.sequential(...)`. Both paths produce bit-for-bit identical results.

### Grover state-vector operations

`applyPhaseOracle(boolean[] markedIndexes)` negates each marked amplitude; its
array must have one entry for every basis state. `applyGroverDiffusion()` maps
each amplitude to `2 * mean - amplitude`. Together they implement a Grover
iteration in `O(2^n)` time without a `2^n × 2^n` operator matrix.

### `measure()`

Samples a basis state according to `|amplitude|^2`, sets the state vector to
that basis state, and fills `getResult()` with `QubitZero`/`QubitOne` per bit.
After this call the state is a definite computational basis state.

By default, sampling uses a cryptographic `SecureRandom` shared by all
registers. The instance is thread-safe; the security audit (issue #103, finding
M-2) retained it after `SecureRandomContentionBenchmark` showed a measurement
draws once per `O(2^n)` state-vector scan, so the shared instance is not a
throughput bottleneck. Registers built with a `DoubleSupplier` (directly, or
through `LocalSimulator`, `CircuitSampler` and `ExpectationSampler` options)
use that source instead; seeded sources such as
`SamplingOptions.withSeed(long)` are for simulation reproducibility, not
cryptographic use.

### `measureQubitAtIndexes(List<Integer> indexes)`

Measures only the given qubit positions. If `indexes.size() >= size` it delegates
to `measure()`. Each measured qubit collapses to `QubitZero`/`QubitOne` in
`getResult()[index]`, and the surviving amplitudes are renormalized (dividing by
`sqrt(branch probability)`), which **preserves relative phases** of the residual
state.

- **Throws** `IllegalStateException` if a qubit collapses to a zero-probability
  branch (`"Qubit N collapsed to a zero-probability branch"`).
- **Throws** `JQApiLimitException` for a null or out-of-range index
  (`"Measurement index N out of range [0, size)"`), and `NullPointerException`
  for a null list.

### `reset(int qubitIndex)`

Forces the given qubit to `|0>`, regardless of its current state, by collapsing
it in the Z basis and applying `X` if the outcome was 1. Unlike
`measureQubitAtIndexes`, it does not record a result in `getResult()`.

- **Throws** `JQApiLimitException` if the index is outside `[0, size)`
  (`"Reset index N out of range [0, size)"`).

### `resetQubitAtIndexes(List<Integer> indexes)`

Resets each listed qubit to `|0>` with `reset(int)`. All indexes are checked
before any qubit is reset. The simulator calls this method for
[`Reset`](gates.md#reset) gates.

- **Throws** `JQApiLimitException` for a null or out-of-range index, and
  `NullPointerException` for a null list.

### `getQubitRegisterState()`

Reconstructs one `Qubit` per position from the probabilities of measuring that
qubit as `0` or `1`. It throws `IllegalStateException` if the joint basis
probabilities differ from the product of those marginals beyond the numerical
tolerance. Entangled states with independent basis probabilities can pass the
check. The reconstructed qubits omit relative phases. Use `getRegisterState()`
to inspect the full amplitudes without collapsing the register.

```java
// Read the raw state vector after execution
QuantumRegister qreg = simulator.getQuantumRegister();
ComplexVector state = qreg.getRegisterState();

// Full measurement, then inspect each qubit
qreg.measure();
Qubit q0 = qreg.getResult()[0];
boolean isZero = q0.equals(new QubitZero());

// Partial measurement of qubit 0 only
qreg.measureQubitAtIndexes(java.util.Arrays.asList(0));

// Reconstruct from marginals if the basis probabilities factorize
Qubit[] qubits = qreg.getQubitRegisterState();
```

---

## `Circuit`

A quantum circuit: an ordered sequence of [`CircuitLevel`](#circuitlevel)s
applied to a register of `inputSize` qubits, executed left to right by a
[simulator](simulator.md).

### Constructors

| Constructor | Parameter | Description |
|-------------|-----------|-------------|
| `Circuit(int inputSize)` | `inputSize` = number of qubits | Creates an empty circuit over `inputSize` qubits, using the default `JQAPIConfig`. |
| `Circuit(int inputSize, JQAPIConfig config)` | `config` = size limits | Same, bounded by a per-instance `JQAPIConfig`. |
| `Circuit(int inputSize, int numClassicalBits)` | `numClassicalBits` = classical register size | Adds a zero-initialized classical register, using the default `JQAPIConfig`. |
| `Circuit(int inputSize, int numClassicalBits, JQAPIConfig config)` | | Classical register and per-instance `JQAPIConfig`. |

- **Throws** `JQApiLimitException` if `inputSize <= 0` or
  `inputSize > config.maxQubits()`, or if `numClassicalBits` is negative or
  greater than `config.maxQubits()`; `NullPointerException` for a null config.

See [Classical execution](simulator.md#classical-execution) for the classical
register.

### Public methods

| Method | Returns | Description |
|--------|---------|-------------|
| `getInputSize()` | `int` | Number of qubits the circuit operates on. |
| `setInputSize(int)` | `void` | Sets the qubit count (validated like the constructor). |
| `getConfig()` | `JQAPIConfig` | The configuration bounding this circuit. |
| `getNumClassicalBits()` | `int` | Size of the classical register (`0` if none). |
| `getLevels()` | `List<CircuitLevel>` | The ordered levels. |
| `addLevel(CircuitLevel... levels)` | `void` | Appends one or more levels, in order. |
| `validateClassicalOperations()` | `void` | Rechecks classical references and same-level dependencies of every level, including after edits. |

### `addLevel(CircuitLevel...)`

Appends levels and **auto-fills** each level: every qubit not touched by a gate
in that level receives an implicit [`Identity`](gates.md#identity) gate, so all
qubits are accounted for at every time-step.

- **Throws** `IllegalArgumentException` if a gate in the level acts on more
  qubits than the circuit size, or references an index outside `[0, inputSize)`
  (`"Adding gate that affect more qubits than circuit size or qubits out of
  register indexes"`).
- **Throws** `IllegalArgumentException` for invalid classical operations in the
  level: `"Classical bit is outside register"`, `"Stored measurement needs one
  qubit"`, `"Repeated classical write within one level"` or `"Same-level
  classical read/write dependency"`.

```java
Circuit circuit = new Circuit(2);          // 2 qubits
CircuitLevel level1 = new CircuitLevel();
level1.addGate(new Hadamard(0));
CircuitLevel level2 = new CircuitLevel();
level2.addGate(new ControlledNot(0, 1));
circuit.addLevel(level1, level2);          // Bell-state circuit
```

---

## `CircuitLevel`

A single time-step of a [`Circuit`](#circuit): a set of gates applied in
parallel to **distinct** qubits.

### Constructor

| Constructor | Description |
|-------------|-------------|
| `CircuitLevel()` | Creates an empty level. |

### Public methods

| Method | Returns | Description |
|--------|---------|-------------|
| `addGate(Gate gate)` | `void` | Adds a gate to this level. |
| `getGates()` | `List<Gate>` | Gates applied during this level. |
| `setGates(List<Gate>)` | `void` | Replaces the gate list. |

### `addGate(Gate)`

- **Throws** `IllegalArgumentException` if the gate touches a qubit already used
  by another gate in the same level (`"Adding gate that affects a qubit already
  involved in this circuit level"`).

```java
CircuitLevel level = new CircuitLevel();
level.addGate(new Hadamard(0));
level.addGate(new PauliX(1));   // OK: different qubit
// level.addGate(new PauliZ(0)); // would throw: qubit 0 already used
```

---

## `Qft`

Static builder for the exact forward and inverse quantum Fourier transform
(QFT). It decomposes the transform into local `Hadamard`, controlled-phase,
and `Swap` gates, so execution remains compatible with jqapi's state-vector
simulator and does not materialize a full-system Fourier matrix.

The builder uses `O(n^2)` gates for an `n`-qubit transform. It provides exact
QFT only; approximate and measurement-based QFT variants are not included.

### Static methods

| Method | Returns | Description |
|--------|---------|-------------|
| `forward(int qubitCount)` | `Circuit` | Creates a new circuit with the forward QFT over all its qubits. |
| `inverse(int qubitCount)` | `Circuit` | Creates a new circuit with the inverse QFT over all its qubits. |
| `appendForward(Circuit circuit, int... targets)` | `void` | Appends a forward QFT to the requested sub-register. |
| `appendInverse(Circuit circuit, int... targets)` | `void` | Appends an inverse QFT to the requested sub-register. |

`targets` are ordered most-significant first, following jqapi's global qubit
ordering. They may be non-adjacent, but must be distinct, valid indexes in the
target circuit. Qubits outside the selected sub-register are untouched.

```java
// Standalone QFT over q0, q1, q2 (q0 is the MSB).
Circuit qft = Qft.forward(3);

// QFT followed by its inverse over the non-adjacent q3, q1 sub-register.
Circuit circuit = new Circuit(4);
Qft.appendForward(circuit, 3, 1);
Qft.appendInverse(circuit, 3, 1);
```

### Validation

`forward` and `inverse` create a `Circuit`, so their `qubitCount` is checked by
the circuit and its `JQAPIConfig` limit. `appendForward` and `appendInverse`
throw `NullPointerException` for a null circuit or target array, and
`IllegalArgumentException` when the target list is empty, has duplicate indexes,
or contains an index outside `[0, circuit.getInputSize())`.

---

## `UnitaryOperation`

Immutable, reusable unitary over `getQubitCount()` local qubits, stored as an
ordered list of small gate steps rather than a full-system matrix. Local qubit
`0` is the most significant bit. Each step is dense only over its own support
(controls + targets), capped at `MAX_DENSE_QUBITS` (8). Appending to a circuit
produces `GenericGate` and `MultiControlled` gates, so the simulator keeps
evolving the state vector locally.

### Factories

| Method | Description |
|--------|-------------|
| `of(int qubitCount, Gate... gates)` | Sequence of unitary gates with local indexes. Identity gates are dropped; a single-qubit gate with several indexes is applied to each one. |
| `fromCircuit(Circuit circuit)` | Every gate of a circuit, level by level. |
| `permutation(int... mapping)` | Reversible classical permutation `\|x> -> \|mapping[x]>` over `log2(mapping.length)` qubits. |

### Operations

| Method | Returns | Description |
|--------|---------|-------------|
| `then(UnitaryOperation next)` | `UnitaryOperation` | `next · this`; widths must match. |
| `adjoint()` | `UnitaryOperation` | Steps reversed, each conjugate-transposed. |
| `power(int exponent)` / `power(int exponent, long maxSteps)` | `UnitaryOperation` | `this` repeated `exponent >= 0` times. |
| `controlled()` | `UnitaryOperation` | Adds a control as the new local qubit `0`; other qubits shift by one. |
| `controlledPower(int exponent)` | `UnitaryOperation` | `power(exponent).controlled()`, e.g. the `C-U^(2^j)` blocks of phase estimation. |
| `on(int width, int... qubits)` | `UnitaryOperation` | Embeds into `width` qubits: local qubit `i` becomes `qubits[i]` (any order, non-adjacent allowed). |
| `appendTo(Circuit circuit, int... qubits)` | `void` | Remaps onto circuit qubits and appends one level per step. `appendTo(circuit)` uses qubits `0..n-1`. |
| `getQubitCount()` | `int` | Number of local qubits. |
| `getStepCount()` | `int` | Number of gate steps (the work a circuit run performs). |

Every step is controlled exactly, not up to a phase: a global phase of `U`
becomes the relative phase of the control's `|1>` branch in `controlled()`,
and the `|0>` branch is left unchanged.

```java
UnitaryOperation t = UnitaryOperation.of(1, new PauliT(0));
UnitaryOperation inc = UnitaryOperation.permutation(1, 2, 3, 0);  // +1 mod 4

Circuit circuit = new Circuit(5);
t.controlledPower(4).appendTo(circuit, 0, 3);      // control q0, target q3
inc.adjoint().controlled().appendTo(circuit, 1, 4, 2); // decrement (q4,q2) if q1
UnitaryOperation qftDagger = UnitaryOperation.fromCircuit(Qft.forward(2)).adjoint();
```

### Validation and budgets

- `IllegalArgumentException`: measurement, reset or conditional gates; a gate
  matrix that is not unitary (tolerance `1e-9`); indexes outside the width or
  repeated; mismatched widths in `then`; a permutation that is not a bijection
  of a power-of-two range; a negative exponent or budget.
- `JQApiLimitException`: width outside `[1, 30]`; a step wider than
  `MAX_DENSE_QUBITS`; an `of` or `then` result above `DEFAULT_MAX_STEPS`
  steps, or a `power` result above `maxSteps` (`DEFAULT_MAX_STEPS = 2^20`).
  Budgets are checked in `long` arithmetic before any step is built. Storage is matrix-free, but repetition is not free: the
  step count grows with the exponent, so exponential powers need an explicit
  budget.
- The circuit passed to `appendTo` still enforces its `JQAPIConfig.maxQubits()`.

For phase estimation, start the simulator from a normalized complex or
entangled target state with `new LocalSimulator(circuit, initialState, random)`;
it rejects vectors whose dimension is not `2^n` or whose norm is not 1.

---

## `TrotterEvolution`

Builds `UnitaryOperation` approximations to `exp(-i H t)` from the shared
[`PauliSum`](observables.md#paulisum) representation. No runtime dependency or
full-register operator matrix is needed. Qubit 0 remains the most significant
bit; active factors may be non-adjacent, and the returned operation can also be
remapped with `on(...)` or `appendTo(circuit, targets...)`.

| Method | Description |
|--------|-------------|
| `pauliExponential(PauliString p, double angle)` | Exact `exp(-i angle P)` using basis changes, parity CNOTs, `Rz(2 angle)` and uncomputation. Signed angles are allowed. |
| `firstOrder(PauliSum h, double time, int steps)` | Apply each term in stored order with angle `c_j time / steps`, then repeat the slice `steps` times. |
| `secondOrder(PauliSum h, double time, int steps)` | Apply terms in stored order and then reverse order, each with angle `c_j time / (2 steps)`, and repeat. |
| `firstOrder(h, time, steps, long maxGates)` / `secondOrder(h, time, steps, long maxGates)` | Same builders with an explicit total gate budget. |

### Ordering and phase

Stored order is **application order**: for terms A then B a first-order slice
is `exp(-i B dt) exp(-i A dt)` as a matrix acting on a column vector. Second
order applies A/2, B/2, B/2, A/2; neighboring equal terms are not merged.
For fixed Hamiltonian and time the global product-formula error is generally
`O(1/steps)` and `O(1/steps²)`, respectively. Commuting terms and single-term
Hamiltonians are exact up to floating-point error.

Every builder preserves **operator phase**, not just physical state up to a
global phase. An identity word contributes `exp(-i angle) I` through a scalar
2×2 gate on local qubit 0, regardless of the word's width. Consequently
`controlled()` and `controlledPower(k)` retain an identity energy shift as a
relative phase on the control's `|1>` branch. Use `adjoint()` for inverse
(negative-time) evolution.

### Validation, budgets and cost

- `NullPointerException`: null Pauli word or Hamiltonian.
- `IllegalArgumentException`: non-finite or negative time, non-positive slice
  count, negative gate budget, or a term angle/doubled angle outside finite
  `double` range. `PauliSum.Term` already rejects non-finite coefficients.
- `JQApiLimitException`: the estimated total gate count exceeds
  `min(maxGates, UnitaryOperation.DEFAULT_MAX_STEPS)`, or term visits per slice
  exceed `DEFAULT_MAX_STEPS` (2²⁰). Second order visits every term twice.
  All angles and the total repeated gate count are checked before gates are
  allocated. The input-work cap also applies to zero coefficients and zero time.
- Zero angles emit no gates. For a nonzero angle, an identity word costs one
  gate. A word with `k` active factors, `x` X factors and `y` Y factors costs
  `2x + 4y + 2(k−1) + 1` gates. Multiply the sum by the slice count, and by two
  for second order. Budgets count these gates, not just Trotter slices.
- Width is bounded by `PauliString`/`UnitaryOperation` to 1–30 qubits; adding a
  control also counts toward that limit. The destination circuit and simulator
  additionally enforce `JQAPIConfig.maxQubits()` (24 by default).
- Construction is linear in visited Pauli factors and emitted steps; each
  uncontrolled gate touches at most two qubits. Execution remains
  `O(gates × 2^n)` work with an `O(2^n)` state vector. A gate budget does not
  make large state vectors cheap.

The regression tests compare all basis columns for every Pauli word up to
three qubits with `cos(angle) I − i sin(angle) P`. For fixed one- and two-qubit
noncommuting Hamiltonians they compare against the independent closed form
for anticommuting Paulis at 2, 4, 8 and 16 slices. The metric is maximum column
L2 error **without phase alignment**; doubling the slices approximately halves
first-order error and quarters second-order error. These are empirical checks,
not a rigorous error bound for arbitrary Hamiltonians.

See the [worked example](../manual/examples.md#13-hamiltonian-time-evolution).
