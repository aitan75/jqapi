# jqapi-web — quantum circuit editor

**jqapi studio** is a zero-backend Vite + React + TypeScript quantum circuit
editor. Circuits run in Web Workers on the TeaVM-generated ES2015 JavaScript
build of the jqapi simulator (`src/wasm/jqapi.js`), under a fixed browser budget.

## Develop

Studio runs on Node 20.19+ within Node 20, or Node 22.12+.
For the full development suite, use Node 20.19–20.x, 22.12–22.x, or 24+. CI
uses Node 22.

```bash
npm ci --ignore-scripts
npm run dev      # dev server
npm run lint     # oxlint
npm run test     # vitest unit tests
npm run build    # type-check + production build
npm run preview  # serve the production build
npm run test:e2e # Playwright end-to-end tests
npm run benchmark:browser  # bridge benchmark, see docs/benchmarks
npm run benchmark:studio   # Studio worker benchmark, see docs/benchmarks
```

## Languages

The editor supports English and Italian. Select the language from the header.
The browser saves the choice locally. The `src/i18n.ts` catalog supplies gate
labels, tooltips, preset descriptions, result messages and translations for
browser bridge error codes.

Some editor diagnostics appear in English, including errors for invalid matrix
input, QFT registers wider than the available wires, and attempts to move a gate
onto an occupied position. For QASM conversion errors, the original Java
diagnostic appears in a collapsed **Technical details (English)** section.

## Vendored TeaVM JavaScript bridge

`src/wasm/jqapi.js` is the ES2015 JavaScript output of the `jqapi-wasm` module, committed
here; npm does not invoke Maven. It exposes
`run(specJson) -> resultJson` and `sample(specJson, shots) -> resultJson`; sampling returns measured outcome counts for 1–10,000 independent shots. `expectation(specJson, observableJson)` and `sampleExpectation(specJson, observableJson, shots)` return exact and shot-based ⟨H⟩ for a Pauli-sum observable ([format and error codes](../docs/api/simulator.md#browser-bridge-expectation-exports)). It also exports `trace(specJson, seed)`, `capabilities()`, `importQasm` / `exportQasm` and `lint` / `lintQasm` — see the [browser bridge reference](../docs/api/browser-bridge.md). `src/wasm/bridge.ts` is the typed wrapper; `src/wasm/jqapi.d.ts` declares the exports by hand.

Regenerate it when the bridge or core changes (requires JDK 25 — TeaVM 0.15
runs under JDK 25 only):

```bash
# from the repository root, with JAVA_HOME set to JDK 25
mvn -DskipTests install
mvn -f jqapi-wasm/pom.xml -B clean package
cp jqapi-wasm/target/js/jqapi.js jqapi-web/src/wasm/jqapi.js
```

## Editor features

The multi-qubit palette includes an exact forward QFT macro. Select its contiguous register width, then drop it on that register's most-significant wire. The editor inserts the Hadamard, controlled-phase, and swap decomposition and shifts later gates to preserve circuit order.

The palette supports single-qubit, parametric (`RX`, `RY`, `RZ`, `PHASE`, `U3`),
controlled, swap, multi-control, measurement/reset, oracle and generic 2×2
matrix gates. Drag a palette gate onto the grid to place it; dragging a placed
gate moves every component of that operation together, while dropping it outside
the grid removes it. Circuits support dynamic wires and columns, undo/redo,
zoom/pan, JSON and OpenQASM file save/load, and opening shared
`#circuit=<base64 CircuitSpec>` URL fragments. Results show
theoretical probabilities, complete complex amplitudes, magnitude/phase/Bloch details, and observed counts with empirical probabilities for the selected number of shots.

The editor also provides:

- an editable OpenQASM panel with import/export and lint hints, plus a circuit
  lint panel;
- live state views: a Bloch sphere for any qubit, a probability/phase heatmap and
  an execution timeline;
- a guided teleportation walkthrough with fidelity against the input state;
- shot-budget hints, a **Capabilities and resource limits** panel and **Cancel**:
  simulation and QASM conversion run in Web Workers with a five-second deadline.

See the [Studio manual](../docs/manual/studio.md) for QASM rules, observables and
execution limits.

The **Observable ⟨H⟩** panel evaluates a Hamiltonian inside **Run**. Enter one
term per line, `[coefficient] LABEL`, with one Pauli letter (`I`, `X`, `Y`, `Z`)
per qubit and q0 first, e.g. `0.5 ZZ`; at most 64 terms (browser budget). The panel shows the
exact value, the sampled value ± standard error with the total shots, and a
per-term table. Parse errors appear inline with their line number and never
block the circuit run; an empty panel leaves Run unchanged. Each value can fail
independently: circuits with measurement or reset have no exact value, a single
shot has no sampled estimate, and engine limits are reported in the panel rather
than in the global banner. Editing the circuit or the observable clears the
result. The observable is an execution input and is not saved in JSON or shared
links.

`npm run test:e2e` runs the Playwright end-to-end suite (Bell, observable,
QASM/budget and teleportation flows; install Chromium once with
`npx playwright install chromium`). CI rebuilds the TeaVM asset from source and
runs lint, unit, build and end-to-end checks against the rebuilt bridge; it does
not diff it against the committed copy.
The gate palette is grouped by arity (single, two, three, and multi-qubit, plus
an "other" group for oracle/generic matrices and erase), while the algorithms are in a separate menu. Both menu structures support English and Italian.
The desktop editor keeps those menus in a left sidebar, with the circuit, actions, and results in the central workspace; the footer displays the current system time.

## Security hardening

The 2026-09-16 audit (issue #103) hardened the editor's untrusted-input paths:

- **Shared-circuit URL fragments.** A decoded `#circuit=…` payload is passed
  through `isCircuitSpec` (`src/model/circuit.ts`) before it can build a
  `CircuitModel`. The same structural guard validates loaded JSON files, so a
  malformed or out-of-range spec is ignored and never reaches the browser bridge as
  a trusted `CircuitSpec`. The guard checks the format version, shape, qubit
  bounds, unique and disjoint indexes, gate kinds, per-kind arity, `2^n × 2^n`
  matrices, at most one multi-qubit gate per editor type in a level, valid
  one-bit conditions (CircuitSpec v2), and the level/gate limits
  (`MAX_LEVELS`/`MAX_GATES`). A controlled X and a single-control phase gate
  can share a level on disjoint wires. They are distinct editor types that
  both use `MULTI_CONTROLLED` in JSON.
  Unsupported versions or metadata are reported instead of loaded.
- **Content-Security-Policy.** `index.html` keeps `'unsafe-inline'` for
  `style-src`. The editor relies on dynamic inline style attributes (gate-menu
  position and result-bar widths), which CSP nonces/hashes cannot cover because
  they apply to `<style>` elements rather than to style attributes. Removing it
  would require rendering those overlays with class-only styling; that refactor
  is the recorded follow-up for audit finding L-1.
