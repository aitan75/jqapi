# Classical execution and CircuitSpec v2

Classical data is attached to individual gate placements: a measurement names its
destination bit and a unitary gate names the bit that guards it. Top-level lists
of values or conditions (`measurementRecords`, `conditions`, from an unreleased
prototype) carry no measurement destinations or gate references, so such JSON is
rejected rather than assigned an ambiguous execution meaning.

## Contract

- A circuit declares `numClassicalBits`, from zero to its configuration's
  `maxQubits`. Each simulator owns a fresh, zero-initialized classical register.
- `Measurement.into(qubit, classicalBit)` measures one physical qubit and stores
  the outcome immediately. `new Measurement(qubits…)` measures without recording.
- `ConditionalGate(gate, new Condition(classicalBit, expected))` executes a
  unitary gate when the current classical bit equals zero or one. It can wrap
  X, Z, or another unitary gate; it cannot wrap measurement, reset, or another
  conditional gate. Conditions belong to individual gate placements.
- Levels execute in order. Gates within a level must have disjoint qubits;
  writing a classical bit twice, or reading and writing it in the same level,
  is rejected, independently of insertion order. Multiple reads are allowed.
- Writes in later levels overwrite earlier values. Reading an unwritten bit
  returns zero. Quantum reset leaves classical bits unchanged. A new simulator
  or sampling shot starts with new classical state. Repeated `execute()` calls
  on one simulator continue its quantum and classical state.
- All classical references are validated before execution. Qubit zero and the
  first selected classical bit are the most significant bits of their respective
  output indexes. Sampling can aggregate selected classical bits separately from
  the final quantum measurements; those final measurements do not overwrite the
  classical register.

## Types

| Type | Package | Contract |
| --- | --- | --- |
| `Condition(int bitIndex, int expected)` | `org.aitan.jqapi.quantum.classical` | `bitIndex` in `[0, 30)` and `expected` 0 or 1, otherwise `IllegalArgumentException`. The register size is checked when the circuit or spec is validated. |
| `ClassicalRecord(int bit)` | `org.aitan.jqapi.quantum.classical` | Immutable snapshot of one classical bit (0 or 1). `LocalSimulator.extractClassicalRecords()` returns one per bit, in address order. |
| `UnsupportedSpecVersionException` | `org.aitan.jqapi.exceptions` | An `IllegalArgumentException` thrown by the `CircuitSpec` constructor and `CircuitSpecJson.fromJson` for a `version` other than 1 or 2. The browser bridge maps it to `UNSUPPORTED_SPEC_VERSION`. |

## Serialization and capabilities

Version 1 retains its original quantum-only meaning. Version 2 adds the top-level
`numClassicalBits` (default zero), optional `classicalTarget` on a single-qubit
MEASUREMENT, and optional `condition: {"bitIndex": 0, "expected": 1}` on a unitary
gate. Outcomes are execution results, never circuit input metadata. v1 carrying
classical fields and unknown versions are rejected. Migration from v1 adds a
zero-length classical register without changing gates.

The Java core and the TeaVM bridge execute v2. Studio edits a classical subset:
one classical bit per qubit (`numClassicalBits == numQubits`), each measurement
writing the bit with its qubit's index, and conditions on H, X, Y, Z, S, T, RX,
RY, RZ, PHASE or U3. It rejects other layouts on import rather than discarding or
remapping them; see [Studio usage](../manual/studio.md). The ASCII renderer
rejects circuits with classical bits.

No loops or general classical computation are supported.
