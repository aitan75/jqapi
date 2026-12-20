# Gates — `org.aitan.jqapi.quantum.gates`

The gate library. Every gate wraps a unitary [`ComplexMatrix`](math.md) and the
list of qubit indexes it acts on.

- [Back to API index](README.md)
- Related: [Quantum core](quantum.md) · [Simulator](simulator.md) · [Math](math.md)

## Contents

- [Gate (abstract base)](#gate-abstract)
- [Single-qubit gates](#single-qubit-gates)
- [Parametric single-qubit gates](#parametric-single-qubit-gates)
- [Multi-qubit gates](#multi-qubit-gates)
- [Multi-controlled Cᵐ(U)](#multicontrolled)
- [Custom-matrix gates](#custom-matrix-gates)
- [Measurement](#measurement)
- [Reset](#reset)
- [Gate summary table](#gate-summary-table)
- [Stored measurement and classical guards (`ConditionalGate`)](#stored-measurement-and-classical-guards)

> **Convention.** In a multi-qubit gate the **first declared qubit is the most
> significant** bit of the gate matrix. See the [index](README.md#conventions).

---

## `Gate` (abstract)

Base class for all gates. Concrete gates call the `protected` constructor with a
fixed matrix and label; you construct concrete subclasses, not `Gate` itself.

### Public methods

| Method | Returns | Description |
|--------|---------|-------------|
| `getMatrix()` | `ComplexMatrix` | The unitary matrix representing this gate. |
| `getIndexes()` | `List<Integer>` | The qubit indexes this gate acts on, in declaration order. |
| `getType()` | `String` | Human-readable gate label (e.g. `"H"`, `"CNot"`). |
| `getNumberQubits()` | `int` | Number of qubits the gate acts on. |
| `getSize()` | `int` | Matrix dimension, `2^numberQubits`. |

### Construction contract

- **Throws** `IllegalArgumentException` if any gate declared with more than one
  index repeats an index, including single-qubit varargs such as
  `new Hadamard(0, 0)` (`"Creating gate that affects 2 or more qubits with the same
  index"`).

Single-qubit gate constructors accept a **varargs** of indexes: passing several
indexes applies the same gate to each of them (see the simulator's handling in
[simulator.md](simulator.md)).

---

## Single-qubit gates

All single-qubit gates share the signature `new XXX(Integer... qubitIndex)`.
Passing multiple indexes replicates the gate onto each listed qubit.

### `Identity`

`new Identity(Integer... qubitIndex)` — the `2x2` identity. A no-op during
simulation. Used internally by [`Circuit.addLevel`](quantum.md#addlevelcircuitlevel)
to pad untouched qubits.

### `Hadamard`

`new Hadamard(Integer... qubitIndex)` — creates an equal superposition. Matrix:

```
1/sqrt(2) * [ 1   1 ]
            [ 1  -1 ]
```

```java
level.addGate(new Hadamard(0));                 // one qubit
level.addGate(new Hadamard(0, 1, 2));           // same gate on qubits 0,1,2
```

### `PauliX`

`new PauliX(Integer... indexes)` — bit flip (NOT). Matrix `[[0,1],[1,0]]`.

### `PauliY`

`new PauliY(Integer... indexes)` — Pauli-Y. Matrix `[[0,-i],[i,0]]`.

### `PauliZ`

`new PauliZ(Integer... indexes)` — phase flip. Matrix `[[1,0],[0,-1]]`.

### `PauliS`

`new PauliS(Integer... indexes)` — S (phase) gate. Matrix `[[1,0],[0,i]]`.

### `PauliT`

`new PauliT(Integer... indexes)` — T (π/8) gate. Matrix `[[1,0],[0,e^{iπ/4}]]`.

---

## Parametric single-qubit gates

Their 2×2 unitary is computed from the constructor parameters (angles in radians).
Each takes varargs qubit indexes, like the fixed single-qubit gates. Used by
OpenQASM import/export (`rx`/`ry`/`rz`/`p`/`u`) and `ParametricCircuit`.

### `Rx`
`new Rx(double theta, Integer... indexes)` — rotation about X:
`[[cos(θ/2), −i·sin(θ/2)], [−i·sin(θ/2), cos(θ/2)]]`.

### `Ry`
`new Ry(double theta, Integer... indexes)` — rotation about Y:
`[[cos(θ/2), −sin(θ/2)], [sin(θ/2), cos(θ/2)]]`.

### `Rz`
`new Rz(double theta, Integer... indexes)` — rotation about Z:
`diag(e^(−iθ/2), e^(iθ/2))`.

### `Phase`
`new Phase(double theta, Integer... indexes)` — phase shift P(θ): `diag(1, e^(iθ))`.

### `U3`
`new U3(double theta, double phi, double lambda, Integer... indexes)` — universal
single-qubit rotation:
`[[cos(θ/2), −e^(iλ)·sin(θ/2)], [e^(iφ)·sin(θ/2), e^(i(φ+λ))·cos(θ/2)]]`.
Note `U3(π,0,π) = X`, `U3(π/2,0,π) = H`, `U3(0,0,λ) = P(λ)`.

The combined phase is evaluated as `exp(iφ) * exp(iλ)`, avoiding overflow
and loss of the smaller angle when adding large finite angles. This keeps
the matrix consistent with `P(φ) Ry(θ) P(λ)` within floating-point tolerance.

## Multi-qubit gates

### `ControlledNot`

`new ControlledNot(Integer controlQubit, Integer targetQubit)` — flips the
target when the control is `|1>`. `controlQubit` is the most significant qubit
of the gate.

```java
level.addGate(new ControlledNot(0, 2)); // control=0, target=2 (may be non-adjacent)
```

### `ControlledY`

`new ControlledY(Integer controlQubit, Integer targetQubit)` — applies Pauli-Y
to the target when the control is `|1>`.

### `ControlledZ`

`new ControlledZ(Integer controlQubit, Integer targetQubit)` — applies a phase
flip to `|11>`.

### `Swap`

`new Swap(Integer firstQubit, Integer secondQubit)` — exchanges the states of
two qubits.

```java
level.addGate(new Swap(0, 2)); // swap qubits 0 and 2
```

### `ControlledSwap`

`new ControlledSwap(Integer firstQubit, Integer secondQubit, Integer thirdQubit)`
— Fredkin gate: swaps the second and third qubits when the first (control) is
`|1>`.

### `Toffoli`

`new Toffoli(Integer firstQubit, Integer secondQubit, Integer thirdQubit)` —
CCNOT: flips the third qubit when the first two are both `|1>`.

```java
level.addGate(new Toffoli(0, 2, 1)); // controls 0 and 2, target 1
```

All multi-qubit gates work on **arbitrary, non-adjacent** qubits — the ordering
of declared indexes determines their significance in the gate matrix (first =
most significant).

---

### `MultiControlled`

`new MultiControlled(ComplexMatrix u, int numControls, Integer... indexes)` — the
generic multi-controlled gate Cᵐ(U). Applies `u` (a `2^t × 2^t` unitary) to the
target qubits when all `numControls` control qubits are `|1>`. Indexes are
declared **controls first, then targets** (controls are the most significant
qubits). Generalizes `Toffoli`: `new MultiControlled(Constants.PAULI_X_MATRIX, 2,
c1, c2, target)` equals `new Toffoli(c1, c2, target)`.

- **Throws** `IllegalArgumentException` if the number of indexes is not
  `numControls + log2(u.getRowDimension())`, if `numControls < 1`, or if `u` is
  not square with a power-of-two dimension `>= 2`.

```java
// C³(X): flip qubit 3 only when qubits 0, 1, 2 are all |1>
level.addGate(new MultiControlled(Constants.PAULI_X_MATRIX, 3, 0, 1, 2, 3));
```

## Custom-matrix gates

These wrap a user-supplied unitary matrix.

### `Oracle`

`new Oracle(ComplexMatrix matrix, Integer... indexes)` — a black-box operator
defined by `matrix`. The number of qubits is inferred as
`log2(matrix.getRowDimension())`, so the matrix must be `2^k x 2^k` and
`indexes.length` must equal `k`. The index count is not validated at
construction: a mismatch for `k >= 2` fails at execution with an
`IllegalArgumentException` from `QuantumRegister.applyOperator`, while a
single-qubit oracle with several indexes is applied to each of them.

```java
// A CNOT reused as an oracle over qubits 0 and 1
ComplexMatrix m = new ControlledNot(0, 1).getMatrix();
level.addGate(new Oracle(m, 0, 1));
```

### `GenericGate`

`new GenericGate(ComplexMatrix matrix, int size, Integer... qubitIndex)` — an
explicitly-sized custom gate. `size` is the number of qubits (matrix must be
`2^size x 2^size`). This is not validated at construction; a mismatch fails at
execution with an `IllegalArgumentException` from `QuantumRegister.applyOperator`.
`UnitaryOperation.appendTo` emits `GenericGate`s for its uncontrolled steps.

```java
level.addGate(new GenericGate(matrix, nQubits, qubitIndexes));
```

---

## Measurement

### `Measurement`

`new Measurement(Integer... indexes)` — a mid-circuit measurement gate. Its
matrix is the identity; when the [simulator](simulator.md) encounters it, it
calls [`QuantumRegister.measureQubitAtIndexes`](quantum.md#measurequbitatindexeslistinteger-indexes)
on the listed qubits, collapsing them and renormalizing the residual state.

```java
level.addGate(new Measurement(0, 1)); // measure qubits 0 and 1 mid-circuit
```

---

## Reset

### `Reset`

`new Reset(Integer... indexes)` — a mid-circuit reset that forces each listed
qubit to `|0>`, regardless of its current state. Like `Measurement`, it is
non-unitary: its matrix is the identity and the [simulator](simulator.md)
special-cases it by type, calling
[`QuantumRegister.resetQubitAtIndexes`](quantum.md#resetqubitatindexeslistinteger-indexes).
Reset works by collapsing the qubit in the Z basis and applying `X` if the
outcome was 1, so the result is deterministically `|0>` (it does **not** record a
measurement result in `getResult()`).

```java
level.addGate(new Reset(0, 1)); // reset qubits 0 and 1 to |0> mid-circuit
```

---

## Gate summary table

| Gate | Constructor | Qubits | Label (`getType()`) |
|------|-------------|:------:|---------------------|
| `Identity` | `Identity(Integer...)` | 1 | `I` |
| `Hadamard` | `Hadamard(Integer...)` | 1 | `H` |
| `PauliX` | `PauliX(Integer...)` | 1 | `X` |
| `PauliY` | `PauliY(Integer...)` | 1 | `Y` |
| `PauliZ` | `PauliZ(Integer...)` | 1 | `Z` |
| `PauliS` | `PauliS(Integer...)` | 1 | `S` |
| `PauliT` | `PauliT(Integer...)` | 1 | `T` |
| `Rx` | `Rx(double theta, Integer...)` | 1 | `Rx` |
| `Ry` | `Ry(double theta, Integer...)` | 1 | `Ry` |
| `Rz` | `Rz(double theta, Integer...)` | 1 | `Rz` |
| `Phase` | `Phase(double theta, Integer...)` | 1 | `P` |
| `U3` | `U3(double theta, double phi, double lambda, Integer...)` | 1 | `U3` |
| `Measurement` | `Measurement(Integer...)` | 1 (per index) | `M` |
| `Reset` | `Reset(Integer...)` | 1 (per index) | `RST` |
| `ControlledNot` | `ControlledNot(control, target)` | 2 | `CNot` |
| `ControlledY` | `ControlledY(control, target)` | 2 | `CY` |
| `ControlledZ` | `ControlledZ(control, target)` | 2 | `CZ` |
| `Swap` | `Swap(first, second)` | 2 | `Swap` |
| `ControlledSwap` | `ControlledSwap(first, second, third)` | 3 | `CSwap` |
| `Toffoli` | `Toffoli(first, second, third)` | 3 | `TOFF` |
| `MultiControlled` | `MultiControlled(ComplexMatrix u, int numControls, Integer...)` | `numControls + log2(u)` | `MC` |
| `Oracle` | `Oracle(ComplexMatrix, Integer...)` | inferred | `Oracle` |
| `GenericGate` | `GenericGate(ComplexMatrix, int, Integer...)` | `size` | `Generic Gate` |
| `ConditionalGate` | `ConditionalGate(Gate, Condition)` | as wrapped gate | label of the wrapped gate |

The matrices backing the built-in gates are defined as public constants in
`org.aitan.jqapi.utils.Constants` (e.g. `HADAMARD_MATRIX`, `PAULI_X_MATRIX`,
`CONTROLLED_NOT_MATRIX`, `TOFFOLI_MATRIX`).


## Stored measurement and classical guards

`Measurement.into(qubit, classicalBit)` stores a single measurement outcome; it
throws `IllegalArgumentException` unless both indexes are in `[0, 30)`.
`classicalTarget()` returns the classical destination, or `null` for a
measurement without one.
`new ConditionalGate(unitaryGate, new Condition(classicalBit, expected))` applies
that placement only if its addressed bit equals `expected` (0 or 1). `Condition`
throws `IllegalArgumentException` unless `bitIndex` is in `[0, 30)` and
`expected` is 0 or 1. The condition and classical destination are immutable.
A guard cannot wrap measurement, reset, or another guard. Register bounds and same-level dependencies are validated by
`Circuit` and rechecked before simulation. See the
[classical contract](classical-design.md) and [example](../manual/examples.md#10-classical-feed-forward).

### `ConditionalGate`

`new ConditionalGate(Gate gate, Condition condition)` — a unitary gate placement
guarded by a classical equality predicate. It reuses the wrapped gate's matrix,
indexes, qubit count and label (`getType()`).

| Method | Returns | Description |
|--------|---------|-------------|
| `gate()` | `Gate` | The wrapped unitary gate. |
| `condition()` | `Condition` | The classical predicate (`bitIndex()`, `expected()`). |

- **Throws** `IllegalArgumentException` if `gate` is a measurement, a reset or
  another `ConditionalGate` (`"Conditions require a non-nested unitary gate"`),
  and `NullPointerException` for a null gate or condition.
