# Browser bridge and Studio policy

`JqapiBridge` is compiled to the vendored TeaVM ES2015 module with **JDK 25**.
Copy `jqapi-wasm/target/js/jqapi.js` into the web project after rebuilding; never
edit generated code. The JVM core retains its independent larger defaults and
has no additional runtime dependency.

| Export | JSON success payload |
| --- | --- |
| `capabilities()` | Numeric policy limits, without an `ok` envelope |
| `importQasm(source)` | `{ok:true,spec:CircuitSpec}` |
| `exportQasm(specJson)` | `{ok:true,source:string}` |
| `lint(specJson, disabledRules)` | `{ok:true,diagnostics:[{rule,severity,levels,qubits,locations:[]}]}`; no simulation, texts localized by rule ID in the web layer |
| `lintQasm(source, disabledRules)` | `{ok:true,diagnostics:[{rule,severity,levels,qubits,locations:[{line,column}]}],qubitNames:["reg[i]",…],spec:CircuitSpec}`. Locations use 1-based line and column numbers. Syntax errors return `INVALID_QASM` |
| `run(specJson)` | Amplitudes and optional classical records |
| `trace(specJson,seed)` | Initial and post-operation frames, including skipped conditions |
| `sample(specJson,shots)` | Shots, quantum counts and optional classical counts |
| `expectation(specJson,observableJson)` | Exact value and per-term values |
| `sampleExpectation(specJson,observableJson,shots)` | Estimate, standard error, total shots and per-term statistics |

For both lint exports, pass a comma-separated string of rule IDs as
`disabledRules` (for example `"QED001,QED003"`), or `""` to enable all rules.
The linter skips disabled rules before enforcing its 100-diagnostic cap.

Errors have shape `{ok:false,error:{code,detail?}}`. Only `INVALID_QASM` carries
`detail` (a parser/serializer diagnostic); no error returns partial data.

| Code | Returned by | Cause |
| --- | --- | --- |
| `INVALID_CIRCUIT_SPEC` | `lint`, `run`, `trace`, `sample`, `expectation`, `sampleExpectation` | Malformed or invalid `CircuitSpec` JSON |
| `UNSUPPORTED_SPEC_VERSION` | All exports that read a spec | `version` other than 1 or 2 (`UnsupportedSpecVersionException`) |
| `INVALID_QASM` | `importQasm`, `lintQasm`, `exportQasm` | Unsupported or malformed OpenQASM; for `exportQasm`, also invalid spec JSON or a gate that cannot be exported |
| `INVALID_SHOT_COUNT` | `sample`, `sampleExpectation` | Shots outside 1–10,000 (`sample`) or 2–10,000 (`sampleExpectation`) |
| `INVALID_OBSERVABLE` | `expectation`, `sampleExpectation` | Malformed observable, or its `numQubits` differs from the circuit |
| `NON_UNITARY_CIRCUIT` | `expectation` | Circuit contains measurement, reset or conditions; sampling can still succeed |
| `INPUT_LIMIT_EXCEEDED` | All exports except `capabilities` | A `BrowserBudget` or core limit is exceeded |
| `SIMULATION_FAILED` | All exports except `capabilities`; web wrappers | Any other failure, including an unreadable bridge response |
| `CANCELLED`, `TIMEOUT` | Web client `startJob` only | See below |

`BrowserBudget` is the policy source; a compiled TeaVM/web test compares its
`capabilities()` against UI limits. The bridge accepts at most **8 qubits and 8
classical bits** for every consumer, not only Studio.

| Resource | Limit | Enforcement |
| --- | --- | --- |
| Quantum/classical bits | 8 each | Before vector/histogram allocation |
| Shots | 1–10,000; estimates need 2+ | Bridge entry points and UI |
| Depth/gates | 256 levels / 1,024 gates | Before gate construction; grid dimensions before allocation |
| Dense storage | 4,096 complex cells total | Sum explicit matrix cells before constructing gates |
| Input | 1,000,000 characters per input | Before parsing; uploaded files also capped at 1,000,000 bytes |
| Observable terms | 64 | Bridge and observable editor |
| Work | 20,000,000 estimated amplitude visits per call | Before simulator execution |
| Trace | 65,536 amplitudes across all frames | Before tracing/serialization |
| Result | 8 MiB UTF-8 per bridge response | Before returning success |
| Elapsed | 5 seconds per worker job | Host terminates the worker, including startup time |

Work is `trajectories * 2^qubits * (1 + gatePasses + extraPasses)`. Structured
gates contribute at least one pass or their target count; explicit matrices
contribute their row count. Exact observables add two passes per term. Sampled
observables multiply trajectories by non-identity terms and include two basis
change passes per qubit. Identity-only observables need no sampling trajectories.
These are conservative admission units, not wall-clock predictions. Core
simulation budgets also remain active.

Preflight output bounds complement the final byte guard: at most 256 quantum
or classical bins, 64 observable terms, and 65,536 trace amplitudes. Dense cells
represent a 64 KiB numeric lower bound, not a heap ceiling. JSON, object storage,
temporary allocations, worker messaging and rendering add overhead.

The web client's `startJob` owns one worker per request. `cancel()` terminates it
and resolves with `CANCELLED`; the deadline resolves with `TIMEOUT`. Worker
startup/message failures resolve with `SIMULATION_FAILED`. All outcomes release
the worker; late replies are ignored. Counts and both observable evaluations
share one job deadline. Direct synchronous exports need a worker host to enforce
elapsed time, while input/work/output guards always apply.

After QASM parsing, Studio converts a v2 spec with zero or omitted classical
bits to v1 before applying its editor checks, preserving operations and
parameters. Direct JSON imports and shared links apply those checks to the
original spec. A v2 spec on those paths requires one classical bit per qubit.
Classical addresses are never remapped.
Studio imports `MULTI_CONTROLLED` only with an X base matrix or a single-control
phase matrix; other base matrices are rejected rather than reconstructed as
controlled X. The core and bridge accept any valid base matrix. Failed imports
preserve the current model.
See [Studio usage](../manual/studio.md), the
[September 28 baseline](../benchmarks/2026-09-28/README.md) and
[September 30 measurements](../benchmarks/2026-09-30/README.md).
