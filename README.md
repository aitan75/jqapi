# Java Quantum API [![Build](https://github.com/aitan75/jqapi/actions/workflows/build.yml/badge.svg)](https://github.com/aitan75/jqapi/actions/workflows/build.yml) [![Coverage](https://sonarcloud.io/api/project_badges/measure?project=aitan75_jqapi&metric=coverage)](https://sonarcloud.io/summary/new_code?id=aitan75_jqapi)

_**jqapi**_ is a pure-Java quantum computing toolkit: a state-vector simulator
library for the JVM, the same engine compiled to JavaScript for the browser, and
**jqapi studio**, a visual circuit editor that runs entirely client-side.

<p align="center"><img src="docs/assets/studio-ghz.png" alt="jqapi studio running a 3-qubit GHZ circuit: the gate grid with H and two CNOTs, the shot counter and Run button, and the full 8-state vector with 50 percent probability on 000 and 111." width="640"></p>

**Bell state in 20 seconds:** drag `H` onto qubit 0, add a `CNOT` from qubit 0
to qubit 1, set 1000 shots and run. Studio shows the exact 50/50
probabilities for `|00⟩` and `|11⟩` next to the counts observed over 1000 shots.

![Animated walkthrough of jqapi studio: it places H on qubit 0 and a CNOT from qubit 0 to qubit 1, sets 1000 shots, runs the circuit, and shows 50 percent probability for 00 and 11 alongside observed counts of about 500 each.](docs/assets/visual-editor-bell-demo.gif)

## What's inside

| | |
|---|---|
| **[Simulator library](docs/api/simulator.md)** (`org.aitan:jqapi`) | State-vector simulation with a default 24-qubit configuration limit and no runtime dependencies. See [size limits](#size-limits) for allocation constraints. Gates on arbitrary non-adjacent qubits, parametric rotations, multi-controlled gates, mid-circuit measurement, reset and classically conditioned gates. |
| **jqapi studio** ([`jqapi-web/`](jqapi-web/)) | Drag-and-drop circuit editor with a gate palette grouped by arity, algorithm presets, a QFT macro, undo/redo, JSON and OpenQASM save/load, and shared `#circuit=` links. Shows amplitudes, probabilities and repeated-shot counts, plus [live state views](jqapi-web/README.md#editor-features), Pauli observables, lint hints and a [guided teleportation walkthrough](docs/manual/examples.md#step-by-step-in-the-web-editor). Runs in Web Workers under a [fixed browser budget](docs/api/browser-bridge.md#browser-bridge-and-studio-policy) (8 qubits, cancellable, 5-second deadline). English and Italian. No backend. |
| **OpenQASM 2** | Import and export `.qasm` circuits, including measurement, reset and `if` conditions — [guide](docs/manual/openqasm.md). |
| **[Sampling](docs/api/simulator.md#circuitsampler)** | `CircuitSampler` runs many shots with an optional seed, so counts are reproducible. |
| **Observables** | Pauli strings and sums with exact and shot-based expectation values ⟨H⟩ — [reference](docs/api/observables.md). |
| **[Parametric circuits](docs/api/parametric-circuit.md)** | `ParametricCircuit` templates with named parameters, bound to runnable circuits or `CircuitSpec`. |
| **Composable unitaries** | [`UnitaryOperation`](docs/api/quantum.md#unitaryoperation) composes, inverts, repeats and controls reusable unitaries. [`TrotterEvolution`](docs/api/quantum.md#trotterevolution) builds matrix-free Hamiltonian evolution from a Pauli sum. |
| **[Circuit lint](docs/manual/openqasm.md#educational-circuit-hints)** | `CircuitLinter` gives educational, non-blocking hints for circuits and OpenQASM sources (also exposed by the bridge as `lint` / `lintQasm`). |
| **Algorithms** | [Grover search and random bits](docs/api/README.md#orgaitanjqapi--algorithms), [QFT and inverse QFT](docs/api/quantum.md#qft), and [Trotter evolution](docs/api/quantum.md#trotterevolution) in the library. Bell/GHZ, teleportation and Deutsch-Jozsa are runnable examples in the tests. Studio adds presets such as superdense coding and guided teleportation. |
| **[CircuitSpec](docs/api/visualization.md#the-spec-model-spec)** | A lossless, versioned JSON format for circuits, shared by the library, the browser bridge and Studio. |
| **[ASCII renderer](docs/api/visualization.md#asciicircuitrenderer)** | Deterministic text diagrams for terminals, tests and bug reports. |

### Quick start

```bash
# Start Studio with Node 20.19+ within Node 20 or Node 22.12+
cd jqapi-web && npm ci --ignore-scripts && npm run dev   # http://localhost:5173
```

Install the library from the repository root with Java 25+ and Maven 3.9+.

```bash
mvn -DskipTests install
```

## Documentation

- **User Manual** — start here: [overview & first program](docs/manual/README.md), [core concepts](docs/manual/concepts.md), [worked examples](docs/manual/examples.md), [parametric circuits](docs/manual/parametric-circuits.md)
- **API Reference** — [index](docs/api/README.md): [quantum](docs/api/quantum.md), [gates](docs/api/gates.md), [simulator](docs/api/simulator.md), [math](docs/api/math.md), [visualization](docs/api/visualization.md), [observables](docs/api/observables.md), [parametric circuits](docs/api/parametric-circuit.md), [classical execution](docs/api/classical-design.md), [browser bridge](docs/api/browser-bridge.md)
- **OpenQASM 2** — [import/export guide](docs/manual/openqasm.md), [supported subset and limits](docs/api/openqasm.md). Includes measurement, reset, and one-bit classical conditions.
- **Studio** — [QASM, observables and execution limits](docs/manual/studio.md)
- **Build integrity** — [Maven artifact checksum verification](docs/manual/build-integrity.md)
- **Wiki** — [project wiki](https://github.com/aitan75/jqapi/wiki) for a guided overview, architecture notes, CI/quality explainer, and FAQ

***

## Installation

jqapi ships in layers — install only what your use case needs.

| Use case | What you install | Toolchain |
|----------|------------------|-----------|
| Embed the quantum simulator in a JVM application | the **library** (`org.aitan:jqapi`) | Java 25+, Maven 3.9+ |
| Start or build the browser **circuit editor** | the **full product** (`jqapi-web`, with the TeaVM JavaScript simulator bundled) | Node.js 20.19+ within Node 20 or Node 22.12+, npm |
| Rebuild the browser engine after changing the core or bridge | the **engine build** (`jqapi-wasm`) | JDK **25** (exactly), Maven 3.9+, Node.js |

For the full development suite, use Node 20.19–20.x, 22.12–22.x, or 24+. CI
uses Node 22. The [Studio README](jqapi-web/README.md) lists the development commands.

### 1. The library only (JVM projects)

The library is not yet published to a public Maven repository, so install it into
your local repository first:

```bash
git clone https://github.com/aitan75/jqapi.git
cd jqapi
mvn -DskipTests install     # installs org.aitan:jqapi:1.1.1 into ~/.m2
```

Building from `main` installs the changes listed under *Unreleased* in the
[CHANGELOG](CHANGELOG.md) under the current pom version.

Then depend on it from your project:

```xml
<dependency>
    <groupId>org.aitan</groupId>
    <artifactId>jqapi</artifactId>
    <version>1.1.1</version>
</dependency>
```

See [Getting Started](#getting-started) for a first program.

### 2. The full product (browser circuit editor)

The editor in [`jqapi-web/`](jqapi-web/) bundles the simulator in
`src/wasm/jqapi.js`. Use Node 20.19+ within Node 20 or Node 22.12+ to start
Studio or build the production bundle.

```bash
cd jqapi-web
npm ci --ignore-scripts
npm run dev       # dev server at http://localhost:5173
npm run build     # production bundle in jqapi-web/dist/ (static files)
```

The studio works on 1–8 qubits and exposes most of the library's gates (see
[Supported gates](#supported-gates)), grouped by arity, plus algorithm presets and
a QFT macro. The palette omits Identity and offers MC-X for placing
multi-controlled gates. Matrix gates use single-qubit 2×2 matrices. Studio also imports
[single-control phase gates](docs/manual/studio.md) from CircuitSpec JSON.
See the [`jqapi-web` README](jqapi-web/README.md) for the complete feature list.

### 3. Rebuilding the browser engine after core or bridge changes

`jqapi-web` runs the ES2015 JavaScript that TeaVM generates from the
`jqapi-wasm` module. Regenerate it when you modify the core library
(`org.aitan:jqapi`) or the bridge. **TeaVM 0.15 requires JDK 25 exactly**
for the engine build.
Set `JAVA_HOME` to your JDK 25 installation before running these commands from
the repository root.

```bash
mvn -DskipTests install                              # install the current core into ~/.m2
mvn -f jqapi-wasm/pom.xml -B clean package
cp jqapi-wasm/target/js/jqapi.js jqapi-web/src/wasm/jqapi.js
```

***

## Requirements

- Java 25+
- Maven 3.9+

## Build

```bash
mvn clean package
```

The build produces `target/jqapi-1.1.1.jar`.

## Test coverage

`mvn verify` runs the test suite instrumented with [JaCoCo](https://www.jacoco.org/jacoco/), producing:

- `target/site/jacoco/index.html` — human-readable line/branch coverage report
- `target/site/jacoco/jacoco.xml` — machine-readable report, ingested by SonarCloud

CI runs `mvn -B verify` before the SonarCloud scan (`.github/workflows/build.yml`), so builds on `main` and pull requests that have access to the SonarCloud token update the coverage badge above and the [SonarCloud dashboard](https://sonarcloud.io/summary/new_code?id=aitan75_jqapi). The build fails if instruction, branch, line or method coverage drops below 80%.

Other workflows run OpenQASM interoperability checks against an external parser,
CodeQL, gitleaks, workflow linting, dependency scanning (OWASP Dependency-Check,
OSV-Scanner) and the web editor checks (`.github/workflows/web.yml`, Node 22).

## Getting Started

Build a Bell state and sample it 1,000 times with a fixed seed:

```java
Circuit circuit = new Circuit(2);
CircuitLevel level1 = new CircuitLevel();
CircuitLevel level2 = new CircuitLevel();
level1.addGate(new Hadamard(0));
level2.addGate(new ControlledNot(0, 1));
circuit.addLevel(level1, level2);

SamplingResult result = CircuitSampler.sample(circuit, new SamplingOptions(1000).withSeed(42L));
System.out.println(Arrays.toString(result.counts())); // [465, 0, 0, 535] — only |00⟩ and |11⟩
```

The [user manual](docs/manual/README.md) walks through single runs with
`LocalSimulator`, measurement, and the [worked examples](docs/manual/examples.md).

## Simulator notes

The local simulator applies each gate directly to the state vector, so the full 2^n x 2^n operator of a circuit level is never built. This allows simulating circuits with many qubits (see the [2026-09-28 baseline](docs/benchmarks/2026-09-28/README.md) for measured 20-qubit workloads) and gates can act on arbitrary, non adjacent qubits:

```
Circuit circuit = new Circuit(3);
CircuitLevel level = new CircuitLevel();
level.addGate(new ControlledNot(0, 2)); // control on qubit 0, target on qubit 2
circuit.addLevel(level);
```

Conventions: qubit 0 is the most significant bit of the state index; in multi-qubit gates the first declared qubit is the most significant one (e.g. the control in `ControlledNot(control, target)`).

## Visualizing a circuit

Draw a circuit with zero classical bits as a deterministic ASCII diagram for
terminals, tests and bug reports. `AsciiCircuitRenderer` throws
`IllegalArgumentException` when the circuit declares classical bits.

```java
Circuit circuit = new Circuit(2);
CircuitLevel level1 = new CircuitLevel();
CircuitLevel level2 = new CircuitLevel();
level1.addGate(new Hadamard(0));
level2.addGate(new ControlledNot(0, 1));
circuit.addLevel(level1, level2);

AsciiCircuitRenderer renderer = new AsciiCircuitRenderer();
System.out.println(renderer.draw(circuit)); // or renderer.print(circuit);
```

```
q0: ─[H]──●─
          │
q1: ──────⊕─
```

Single-qubit gates are boxed (`[H]`), controls are `●`, CNOT targets `⊕`, Swap
targets `×`, and non-adjacent wires are crossed with `┼`. A pure-ASCII fallback
(`● → *`, `⊕ → (+)`, `× → X`) is available via `new AsciiCircuitRenderer(true)`
for terminals without Unicode.

Under the hood the renderer works on `CircuitSpec`, a lossless, serializable
description of a circuit. `CircuitSpecs.toCircuit(spec)` builds a runnable
`Circuit` from a spec and `CircuitSpecs.toSpec(circuit)` reflects one back — the
same format the studio saves, loads and shares. See the
[visualization reference](docs/api/visualization.md) for details.

## Size limits

State vectors grow as 2^n, so registers, circuits and searches are bounded by `JQAPIConfig` to protect against resource exhaustion:

- `maxQubits` defaults to 24 and `maxSearchQubits` defaults to 12. Both settings
  have a configuration ceiling of 30 (`ABSOLUTE_MAX_QUBITS`). A 30-qubit
  state has `2^30` amplitudes, which fits in a signed Java `int`. The simulator
  stores two doubles per amplitude. At 30 qubits, the required `2^31` array
  length exceeds the signed `int` range, so zero-state register construction
  throws `NegativeArraySizeException`. Smaller allocations still depend on the
  available JVM heap.
- override at JVM startup with `-Djqapi.max.qubits=N` / `-Djqapi.max.search.qubits=N` (read once at class initialization; invalid or out-of-range values fall back to the defaults, and later `System.setProperty` calls have no effect)
- per-instance: build a config with `JQAPIConfig.of(maxQubits, maxSearchQubits)` and pass it to `new Circuit(size, config)` or `Algorithm.search(list, filter, config)`
- exceeding a configured limit throws the unchecked `JQApiLimitException`
- `-Djqapi.parallel.enabled` (default `true`) and `-Djqapi.parallel.threshold` (default 2^16 amplitudes, i.e. 16 qubits) control multi-threaded gate application
- The Java browser bridge enforces fixed admission limits, including 8 qubits
  and 8 classical bits, 256 levels, 1,024 gates, 64 observable terms and
  10,000 shots. The Studio worker client enforces a separate five-second
  deadline per job. See the [browser bridge reference](docs/api/browser-bridge.md#browser-bridge-and-studio-policy).

### Scientific validation and measured workloads

[Scientific reference fixtures](docs/manual/scientific-validation.md) cover analytic
states, independently generated unitary operators, MSB ordering, measurement and
classical distributions. They run in normal Maven verification without an external
simulator dependency.

The [reproducible benchmark protocol](docs/benchmarks/README.md) and
[2026-09-28 JVM/browser baseline](docs/benchmarks/2026-09-28/README.md) record
post-#15 Grover, representative gates and sampling, with environment, warmup,
repetitions, memory qualifications and browser payload sizes. These observations
supersede the old dense-oracle search numbers for current-workload guidance;
configured limits are not demonstrated device capacities. The
[2026-09-30 Studio baseline](docs/benchmarks/2026-09-30/README.md) records the
worker-based studio execution policy.

## Supported gates

Identity, Pauli X/Y/Z, Pauli S, Pauli T, Hadamard, parametric rotations
Rx/Ry/Rz, phase shift P, universal U3, Swap, Controlled-NOT, Controlled-Y,
Controlled-Z, Controlled-Swap, Toffoli, generic multi-controlled Cᵐ(U), generic
matrix gate, Oracle, classically conditioned gates, Measurement, Reset.
`UnitaryOperation` builds composite unitaries and controlled powers from these gates.

## Supported algorithms & examples

Bell state, GHZ state, quantum teleportation, Deutsch-Jozsa,
Grover search, function search, quantum Fourier transform and its inverse
(`Qft`), random bit generation, Trotterized Hamiltonian evolution
(`TrotterEvolution`), parametric circuits (`ParametricCircuit`) and Pauli
expectation values. See the tests under
`src/test/java/org/aitan/jqapi/test/` for runnable examples.

## Contributing
Pull requests are welcome. For major changes, please open an issue first to discuss what you would like to change.
Please make sure to update tests as appropriate.

### Opening issues

We accept issues that are **properly documented**: state the issue type and use the matching **title prefix** and **label**.

| Type | Title prefix | Label | Use for |
|------|--------------|-------|---------|
| Feature | `[FEATURE] - ` | `enhancement` | New functionality or capability |
| Bug | `[BUG] - ` | `bug` | Defects and robustness/edge-case fixes |
| Security | `[SECURITY] - ` | `security` | Security hardening / DevSecOps |

A good issue includes: a short **Summary**, the **Motivation** (or the findings/steps to reproduce), a **Proposed solution**, **Acceptance criteria** (checklist), and **References** to affected code (`file:line`). Use the tables above to choose the right type, prefix, and label; the issue body should follow the same structure.

## License
[MIT](LICENSE)
