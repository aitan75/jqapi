# Visualization — `org.aitan.jqapi.visualization`

A serializable, lossless description of a circuit (`CircuitSpec`), a
bidirectional mapper to/from the runtime [`Circuit`](quantum.md#circuit)
(`CircuitSpecs`), and a deterministic ASCII/Unicode renderer
(`AsciiCircuitRenderer`). Entirely in the core library (`org.aitan:jqapi`), no
runtime dependency.

- [Back to API index](README.md)
- Related: [Quantum core](quantum.md) · [Gates](gates.md) · [Simulator](simulator.md) · [OpenQASM 2](openqasm.md)

## Contents

- [Why a DTO](#why-a-dto)
- [The spec model (`.spec`)](#the-spec-model-spec)
- [CircuitSpecs — mapper](#circuitspecs--mapper)
- [CircuitSpecJson — JSON serialization](#circuitspecjson--json-serialization)
- [AsciiCircuitRenderer](#asciicircuitrenderer)
- [CircuitSpec v2 classical operations](#circuitspec-v2-classical-operations)

---

## Why a DTO

The runtime `Circuit`/`Gate` model is **lossy**: parametric gates discard their
angle, `MultiControlled` discards its control count, and nothing is
serializable. So the runtime circuit cannot be the source of truth for a
visualization or a save/load format. `CircuitSpec` is the canonical,
immutable, lossless representation the renderer, the Studio editor and JSON
save/load are built on.

---

## The spec model (`.spec`)

All records, immutable, primitive-typed (no dependency on the runtime `Complex`).

| Type | Shape | Purpose |
|------|-------|---------|
| `GateKind` (enum) | `H, X, Y, Z, S, T, CNOT, CZ, CY, SWAP, CSWAP, TOFFOLI, RX, RY, RZ, PHASE, U3, MULTI_CONTROLLED, ORACLE, GENERIC, MEASUREMENT, RESET, IDENTITY` | Unambiguous discriminator — the layer never depends on runtime `getType()` strings. |
| `CircuitSpec` | `(int version, int numQubits, List<LevelSpec> levels, int numClassicalBits)` | The whole circuit. The three-argument constructor uses zero classical bits. `CircuitSpec.of(numQubits, levels)` and `CircuitSpec.of(numQubits, levels, numClassicalBits)` stamp `CURRENT_VERSION` (2); `VERSION_1` is 1. A version other than 1 or 2 throws `UnsupportedSpecVersionException`; `numClassicalBits` outside `[0, 30]` throws `IllegalArgumentException`. |
| `LevelSpec` | `(List<GateSpec> gates)` | One time-step; idle wires need not be listed. |
| `GateSpec` | `(GateKind kind, List<Integer> targets, List<Integer> controls, Map<String,Double> params, List<List<ComplexCell>> matrix, Integer classicalTarget, Condition condition)` | One gate placement (all components immutable, so equal specs compare equal). The five-argument constructor creates a placement without classical metadata; `withClassical(classicalTarget, condition)` returns a copy with it. `GateSpec.of(kind, targets…)` is the uncontrolled, non-parametric shortcut. `MEASUREMENT` and `RESET` need at least one target and no controls, parameters or matrix; otherwise the constructor throws `IllegalArgumentException`, and the bridge returns `INVALID_CIRCUIT_SPEC` (`INVALID_QASM` from `exportQasm`). |
| `ComplexCell` | `(double re, double im)` | One matrix entry, carried as primitives. |

The runtime index order puts `controls` before `targets`, with controls as the
most-significant qubits. The `params` map carries `theta`/`phi`/`lambda` for
`RX`/`RY`/`RZ`/`PHASE`/`U3`. In a canonical placement, `matrix` holds the
base unitary for `GENERIC`, `ORACLE` or `MULTI_CONTROLLED` and is null for
other kinds.

```java
CircuitSpec bell = CircuitSpec.of(2, List.of(
        new LevelSpec(List.of(GateSpec.of(GateKind.H, 0))),
        new LevelSpec(List.of(
                new GateSpec(GateKind.CNOT, List.of(1), List.of(0), Map.of(), null)))));
```

---

## `CircuitSpecs` — mapper

Static, non-instantiable. Bridges the spec model and the runtime circuit.

| Method | Returns | Description |
|--------|---------|-------------|
| `toCircuit(CircuitSpec)` | `Circuit` | **Lossless** build: the spec carries angles, control counts and matrices explicitly, so every kind reconstructs its concrete gate. Unconditioned `IDENTITY` gates are omitted (`Circuit` auto-pads idle wires); conditioned placements become `ConditionalGate`s. |
| `toCircuit(CircuitSpec, JQAPIConfig)` | `Circuit` | As above, bound to an explicit configuration (for example `JQAPIConfig.sequential(n)`). |
| `toSpec(Circuit)` | `CircuitSpec` | **Best-effort** reflect-back — see below. |

`toSpec` maps the runtime `getType()` label to a `GateKind` and splits
`getIndexes()` into controls/targets by the kind's known arity. It is
best-effort because the runtime model is lossy:

- Fixed-arity gates (single-qubit, `CNOT`/`CY`/`CZ`, `Swap`, `CSwap`,
  `Toffoli`, `Oracle`) reflect back exactly.
- Parametric gates and `MultiControlled` are emitted as `GENERIC` with the
  runtime matrix and all gate indexes as targets. The original angles or
  control count are lost. A parametric gate applied independently to multiple
  targets yields a 2×2 matrix for all its targets. The JVM JSON reader rejects
  that placement, and executing a circuit rebuilt from the in-memory spec
  also throws `IllegalArgumentException`. For parameterized templates, use
  [`bindToSpec` for save/load](parametric-circuit.md#serialization-contract).
- Idle `Identity` wires are dropped.

---

## `CircuitSpecJson` — JSON serialization

Zero-dependency, deterministic JSON for `CircuitSpec` — the shared format
between the Java simulator and the browser editor (and for save/load and
URL-sharing).

| Method | Returns | Description |
|--------|---------|-------------|
| `toJson(CircuitSpec)` | `String` | Compact, deterministic JSON (fixed key order; param keys sorted). Throws on non-finite numbers. |
| `fromJson(String)` | `CircuitSpec` | Parses and **validates at the boundary**: input at most `MAX_JSON_LENGTH` (16,777,216 UTF-16 code units, measured by `String.length()`) and `MAX_JSON_DEPTH` (200) nesting levels, `version` 1 or 2, `numQubits` in `1..maxQubits`, `numClassicalBits` in `0..maxQubits` (v2 only), indexes in range and unique, controls/targets disjoint, matrix `2^k × 2^k`, at most `MAX_GATES` (100,000) gates and `MAX_LEVELS` (100,000) levels, finite numbers, known `GateKind`. String escapes are decoded to Unicode scalar values, so lone UTF-16 surrogates (raw or `\uXXXX`-escaped) are rejected per RFC 8259 §8.2. Throws `IllegalArgumentException`/`JQApiLimitException` on bad input; an unknown `version` throws `UnsupportedSpecVersionException` (an `IllegalArgumentException`, mapped by the bridge to `UNSUPPORTED_SPEC_VERSION`). |
| `fromJson(String, JQAPIConfig)` | `CircuitSpec` | As above, bounding `numQubits` and `numClassicalBits` by the given configuration's `maxQubits`. |

```json
{"version":1,"numQubits":2,"levels":[
  {"gates":[{"kind":"H","targets":[0],"controls":[],"params":{}}]},
  {"gates":[{"kind":"CNOT","targets":[1],"controls":[0],"params":{}}]}
]}
```

A `matrix` field uses nested arrays of `{"re":…,"im":…}` cells. The JVM reader
checks the matrix dimensions against the target count. It can retain a correctly
sized matrix on a built-in gate such as `H`. `CircuitSpecs.toCircuit` still
applies the built-in Hadamard matrix for that placement. `MEASUREMENT` and
`RESET` reject explicit matrices in the `GateSpec` constructor.

---

## `AsciiCircuitRenderer`

Deterministic text drawing of a circuit. Output uses `\n` separators and a
fixed left-to-right level order, so it is stable enough for golden-master tests.
The `draw` and `print` overloads throw `IllegalArgumentException` if the
circuit declares one or more classical bits.

| Method | Description |
|--------|-------------|
| `new AsciiCircuitRenderer()` | Unicode renderer. |
| `new AsciiCircuitRenderer(boolean asciiOnly)` | `true` → pure-ASCII fallback (`● → *`, `⊕ → (+)`, `× → X`). |
| `draw(CircuitSpec)` | The drawing as a `String`. |
| `draw(Circuit)` | Convenience — routes through `toSpec` first. |
| `print(CircuitSpec)` / `print(Circuit)` | Prints to stdout, newline-terminated. |

Glyphs: single-qubit gates are boxed (`[H]`); a control is `●`, a
CNOT/Toffoli target `⊕`, a Swap target `×`; vertical connectors are `│` and
wire crossings `┼`; idle wires are plain (`──`).

```java
System.out.println(new AsciiCircuitRenderer().draw(bell));
// q0: ─[H]──●─
//           │
// q1: ──────⊕─
```


## CircuitSpec v2 classical operations

The full circuit constructor is `(version, numQubits, levels, numClassicalBits)`;
the three-argument constructor uses zero classical bits. `GateSpec` has optional
`classicalTarget` and `condition` fields; the five-argument constructor creates a
quantum-only placement. Conditions contain `bitIndex` and `expected`, not a
captured outcome. Classical placement metadata survives JSON and Circuit
conversions, including guards on identity gates.

v1 is readable with its original semantics. `CircuitSpec.migrateV1` produces
an equivalent v2 spec. Unknown versions (`UnsupportedSpecVersionException`), v1
with classical fields, and top-level `measurementRecords`/`conditions` keys are
rejected. The ASCII renderer rejects circuits with classical bits rather than
drawing an unconditional circuit.

See [Classical execution and CircuitSpec v2](classical-design.md) for the complete
schema, ordering rules, resource bounds, and capability policy.
