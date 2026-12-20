# jqapi User Manual

**jqapi** (Java Quantum API) is a Java library for experimenting with
quantum-computing concepts. You build a quantum circuit out of gates and run it
on a bundled local state-vector simulator — no quantum hardware or cloud account
required.

This manual is task-oriented and assumes you know Java but **not** quantum
computing. It builds up the concepts progressively and ends with worked
examples adapted from the library's own test suite.

## Manual contents

1. [What jqapi is](#what-jqapi-is)
2. [Requirements](#requirements)
3. [Installation & build](#installation--build)
4. [Your first program: a quantum coin flip](#your-first-program-a-quantum-coin-flip)
5. [Core concepts](concepts.md) — qubits, gates, circuits, levels, registers, the simulator, measurement
6. [Worked examples](examples.md) — Bell state, two-coin flip, quantum teleportation, Deutsch–Jozsa, Grover search, QFT, [reproducible shot sampling](examples.md#9-reproducible-shot-sampling), [classical feed-forward](examples.md#10-classical-feed-forward), [Hamiltonian expectation values](examples.md#11-expectation-values-of-a-hamiltonian), [phase estimation with composable unitaries](examples.md#12-phase-estimation-with-composable-unitaries), [Hamiltonian time evolution](examples.md#13-hamiltonian-time-evolution)
7. [OpenQASM 2 import/export](openqasm.md) — load and save circuits as OpenQASM 2, classical conditions, [educational circuit hints](openqasm.md#educational-circuit-hints)
   - [Studio](studio.md) — editable QASM, [observables](examples.md#observables-in-jqapi-studio), [live state views](../../jqapi-web/README.md#editor-features), [guided teleportation](examples.md#step-by-step-in-the-web-editor), cancellation and [browser budgets](../api/browser-bridge.md#browser-bridge-and-studio-policy)
8. [Reusable parameterized circuits](parametric-circuits.md) — named bindings, concrete JSON and reuse measurements
9. [Reference](#reference)

For the class-by-class API, see the [API Reference](../api/README.md).

---

## What jqapi is

At its heart jqapi lets you:

1. Declare a **circuit** over a fixed number of **qubits**.
2. Add **gates** (Hadamard, Pauli, CNOT, Toffoli, custom oracles, ...),
   organized into **levels** that run left to right.
3. **Simulate** the circuit with `LocalSimulator`, which evolves the quantum
   state vector.
4. **Measure** the resulting **quantum register** to obtain classical bits.

The simulator applies each gate directly to the amplitude vector, so it never
builds the full `2^n x 2^n` operator of a circuit level. This keeps memory at
`O(2^n)` and lets gates act on arbitrary, non-adjacent qubits (e.g. a CNOT
between qubit 0 and qubit 2). Circuits with 16+ qubits are practical.

The library also ships a few ready-made algorithms in the
[`Algorithm`](../api/README.md#orgaitanjqapi--algorithms) class
(`randomBit`, Grover `search`).

---

## Requirements

- **Java 25+**
- **Maven 3.9+**
- For the browser editor only: **Node.js 20.19+ within Node 20, or Node 22.12+** and npm
- To rebuild the TeaVM JavaScript engine: **JDK 25** exactly

jqapi has no third-party runtime dependencies — it relies only on the Java 25
standard library. (JUnit is used for tests only.)

---

## Installation & build

jqapi ships in layers — install what your use case needs. This manual covers the
**library**; the full-product (browser editor) path is summarised at the end.

### The library (JVM projects)

Clone and build with Maven:

```bash
mvn clean package
```

The build produces `target/jqapi-1.1.1.jar`.

To use jqapi from another Maven project, install it to your local repository:

```bash
mvn clean install
```

then add the dependency:

```xml
<dependency>
    <groupId>org.aitan</groupId>
    <artifactId>jqapi</artifactId>
    <version>1.1.1</version>
</dependency>
```

> The `groupId`/`artifactId` above reflect the project coordinates
> (`org.aitan:jqapi:1.1.1`). jqapi is not published to Maven Central, so build
> and install it locally first.

### The full product (browser circuit editor)

If instead you want the interactive web editor, it lives in `jqapi-web/` and
bundles a pre-compiled copy of the simulator, so it runs with only Node.js —
no JVM:

```bash
cd jqapi-web
npm ci --ignore-scripts
npm run dev       # http://localhost:5173
```

See the [Installation section of the top-level README](../../README.md#installation)
for all three layers (library, full product, and rebuilding the TeaVM JavaScript engine under
JDK 25).

---

## Your first program: a quantum coin flip

The simplest interesting circuit is a single Hadamard gate on one qubit. Starting
from `|0>`, Hadamard produces an equal superposition; measuring it yields `0` or
`1` with 50/50 probability — a fair quantum coin.

```java
import org.aitan.jqapi.quantum.*;
import org.aitan.jqapi.quantum.gates.Hadamard;
import org.aitan.jqapi.quantum.simulator.LocalSimulator;
import org.aitan.jqapi.quantum.simulator.QuantumSimulator;

public class CoinFlip {
    public static void main(String[] args) {
        final int COUNT = 10_000;

        // 1. Build a 1-qubit circuit with a single Hadamard gate.
        Circuit circuit = new Circuit(1);
        CircuitLevel level = new CircuitLevel();
        level.addGate(new Hadamard(0));
        circuit.addLevel(level);

        // 2. Run it many times and tally the outcomes.
        int zeros = 0, ones = 0;
        Qubit zeroState = new QubitZero();
        for (int i = 0; i < COUNT; i++) {
            QuantumSimulator simulator = new LocalSimulator(circuit); // starts at |0>
            simulator.execute();
            QuantumRegister qreg = simulator.getQuantumRegister();
            qreg.measure();
            if (qreg.getResult()[0].equals(zeroState)) {
                zeros++;
            } else {
                ones++;
            }
        }
        System.out.printf("Hadamard on |0> over %d runs: %d zeros, %d ones%n",
                COUNT, zeros, ones);
    }
}
```

You should see roughly `5000 zeros, 5000 ones`. The measurement is genuinely
random on each run (the register uses `SecureRandom` internally), so a fresh
simulator is created for every shot.

The identical logic is available as a one-liner:

```java
int bit = org.aitan.jqapi.Algorithm.randomBit(); // 0 or 1
```

Next, read the [core concepts](concepts.md), then work through the
[examples](examples.md).

---

## Reference

- [API Reference index](../api/README.md)
- [Quantum core](../api/quantum.md) — `Qubit`, `QuantumRegister`, `Circuit`, `CircuitLevel`
- [Gates](../api/gates.md)
- [Simulator](../api/simulator.md)
- [Math](../api/math.md)
- [CircuitSpec JSON](../api/visualization.md#circuitspecjson--json-serialization)
- [ASCII circuit rendering](../api/visualization.md#asciicircuitrenderer)
- [Build integrity](build-integrity.md) — how the build verifies Maven artifact checksums

Runnable, verified examples live in the test suite under
`src/test/java/org/aitan/jqapi/test/`.

## Scientific validation and resource measurements

See [Scientific validation](scientific-validation.md) for independent fixture generation,
comparison contracts and requirements for new algorithm/noise references, and the
[benchmark protocol](../benchmarks/README.md) for reproducible JVM/browser measurements.
