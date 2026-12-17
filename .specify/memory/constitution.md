# jqapi Constitution

## Core Principles

**MUST** marks an obligation. **SHOULD** marks a recommendation that admits a reasoned
alternative. **MUST NOT** marks a prohibition.

### I. Preserve public behavior and module boundaries

- Changes MUST preserve supported Java entry points, bridge export signatures, JSON payloads
  and error codes, and the meaning of circuits that users can already load or share. Preserve
  qubit 0 as the most significant bit, declared gate operand order and non-adjacent targets.
  An intentional break MUST identify affected consumers, the migration path and the regression
  checks in the proposal, and document the accepted change in the API or manual and changelog.
- The root Maven JAR owns simulation and circuit semantics and MUST remain usable without
  runtime dependencies. The local simulator applies gates directly to the state vector.
  The separate `jqapi-wasm` build consumes the installed core and exposes it as TeaVM ES2015
  JavaScript. Studio MUST remain a client-side app and use the typed bridge and worker for
  simulation. Changes MUST NOT duplicate the engine in TypeScript or import web concerns into core.
- A plan MUST identify the existing implementation before adding a dependency or abstraction.
  Prefer the existing `CircuitSpecs` mapper and codecs, the typed bridge, or the React/Konva
  editor components as appropriate. A new dependency needs a concrete unmet requirement and
  an assessment of its effect on the consuming module, including TeaVM when reachable there.

### II. Extend existing behavior and contain technical debt

- Extend the owning implementation when it already models the requested behavior. Use a
  delegating overload or boundary adapter when an existing caller needs its original contract.
  A replacement MUST identify the limitation that prevents extension and demonstrate parity
  for supported callers. Unrelated package moves, rewrites and duplicate parsers MUST NOT be
  bundled into the change.
- Before changing a fragile path, use an existing test that distinguishes correct behavior or
  add a focused regression if none does. Examples include invalid operator targets leaving
  amplitudes intact, distinct measurement branches, and a failed import preserving the canvas.
  Keep unrelated debt out of the acceptance criteria. Record residual debt in the plan or PR
  when it affects the change, with its location and consequence.
- Both Java builds MUST retain `-XDstringConcat=inline`. The bridge MUST use the sequential
  configuration. Core or bridge changes MUST regenerate the vendored module through the build
  below. Contributors MUST NOT hand-edit `jqapi-web/src/wasm/jqapi.js`.

### III. Verify through the interfaces consumers use

- Every change MUST keep the applicable workflows passing. Run the relevant checks locally
  during development and use CI for the full PR matrix below. Reviews MUST distinguish passed,
  skipped and unexecuted checks. A skipped JVM/Node cross-check cannot establish bridge parity.
- A fix MUST exercise the failing behavior at the affected boundary. Use the existing consumer
  fixtures, CircuitSpec round-trips, exact ASCII output, scientific reference states or
  Playwright journeys as appropriate. A change crossing Java and JavaScript MUST be checked
  against the rebuilt engine. Tests MUST NOT relax tolerances, regenerate expected values from
  the implementation under test, or lower coverage thresholds merely to make a change pass.
- Performance claims SHOULD use the workloads and measurement protocol in
  `docs/benchmarks/README.md`. The recorded timings serve as baselines for comparison.

### IV. Bound untrusted input and preserve saved circuits

- Treat JSON files, shared URL fragments, QASM text and direct bridge arguments as untrusted.
  Each entry point MUST apply its size limits before parsing, validate versions, gate arity, index
  bounds and uniqueness, matrix dimensions and classical references before execution, and
  check budgets before expensive allocation or work. Studio MUST check that an import is
  representable before replacing the current circuit. It MUST NOT discard conditions or remap
  classical addresses to make an import succeed.
- Use `JQAPIConfig` for JVM limits (24 qubits and 12 search qubits by default, hard cap 30).
  Browser entry points MUST use `BrowserBudget` (8 qubits) and keep the Studio policy aligned
  with `capabilities()`. Preserve the separate input, work, result and trace limits and the
  worker deadline. UI checks alone cannot protect direct bridge callers.
- The persisted circuit contract is versioned CircuitSpec JSON. A format change MUST specify
  what each affected reader accepts and writer emits, test an existing saved payload and a new
  round-trip, and check rejection of unknown versions. Preserve v1 quantum-only meaning and v2
  classical semantics within each consumer's supported subset. For a migration, the plan MUST
  say how to recover the original input or keep using the previous writer, and what an older
  reader does with newly written data. A lossy conversion MUST NOT overwrite the original.
  The repository has no database migration pipeline.
- Credentials MUST come from GitHub Actions secrets or the local environment when needed.
  Real credentials MUST NOT appear in repository files, fixtures, logs, shared circuits or
  browser bundles. Keep workflow permissions scoped to the job. Preserve pinned Actions,
  npm's lockfile and disabled install scripts, and Maven's trusted SHA-256 checksums. Review
  relevant lockfile changes with dependency updates as described in `docs/manual/build-integrity.md`.

### V. Ground specs, plans and tasks in repository evidence

- **Spec.** Identify the requested outcome, affected consumer and observable acceptance criteria.
  Check the current entry point, tests and docs. If they disagree, cite both and distinguish
  observed behavior from intended behavior. For example, the original classical design describes
  a grid that rejects classical circuits. Today's Studio accepts a restricted v2 subset, covered
  by the model and teleportation tests. The old limitation alone cannot justify removing support.
- **Plan.** At the Constitution Check before research and again after design, identify the
  owning paths, reused APIs, compatibility or data impacts and applicable checks. Mark an
  inapplicable concern with the reason. When a discrepancy changes scope, a public contract or
  the meaning of stored data, ask a focused question and defer the dependent decision. Continue
  independent work. For a reversible implementation choice, state the assumption and proceed.
- **Tasks.** Trace each task to an accepted criterion or a necessary prerequisite. Name the file
  or module and the check that demonstrates completion. Agents MUST NOT turn historical plans,
  template examples, speculative improvements or unresolved assumptions into requirements.

## Repository checks

| Scope | Existing command or workflow and expected result |
| --- | --- |
| JVM core, every PR | From the root, `mvn -B verify` runs JUnit Jupiter 6 and JaCoCo. Bundle coverage MUST reach 80% separately for instructions, branches, lines and methods. Committed scientific fixtures run in this suite. |
| OpenQASM, every PR | The `openqasm-interop` job runs `mvn -B test -Dtest='OpenQasm*'`, then `src/test/python/openqasm_interop.py` with Python 3.12 and `requirements-openqasm.txt` to validate the Java exports. |
| Bridge, every PR | With JDK 25 exactly and Node available, run `mvn -B -DskipTests install`, then `mvn -f jqapi-wasm/pom.xml -B clean package` from the root. The latter runs bridge tests. Copy `jqapi-wasm/target/js/jqapi.js` to `jqapi-web/src/wasm/jqapi.js` before web checks. CI tests the rebuilt module. Synthetic names can vary by platform. |
| Studio, every PR | In `jqapi-web/`, CI uses Node 22 and `npm ci --ignore-scripts`. Run `npm run lint` (oxlint), `npm run test` (Vitest), `npm run build` (TypeScript and Vite), then `npx playwright install --with-deps chromium` and `npm run test:e2e`. |
| Security and workflow changes | PR workflows run Java CodeQL, Gitleaks and OSV on the npm lockfile. Changes to `.github/workflows/**` also run actionlint and zizmor. SonarCloud and Socket run when their tokens are available. OWASP Dependency-Check is explicitly advisory. The NVD cache warmer runs on schedule or dispatch. |

## Build and merge policy

- Use Maven 3.9+ for the documented build and its trusted-checksum resolver. The root
  Enforcer rule accepts Maven 3.8.1+.
- The repository checks above describe workflow behavior. Verify the target branch's GitHub
  protection settings before listing individual jobs as required merge checks.

## Governance

Propose amendments through a PR with the rule being changed, repository evidence, effects
on existing users and checks, and any migration. Follow the README contribution guide for
major changes by discussing them in an issue first. Reviewers MUST verify the applicable
principles and CI results before accepting a change. A proposed exception that conflicts with
a MUST or MUST NOT requires an explicit amendment and maintainer acceptance.

Version this document independently of the library. Increment MAJOR for incompatible rule
changes or removals, MINOR for new principles or materially expanded guidance, and PATCH for
clarifications that preserve obligations. Keep the original ratification date and update the
amendment date when the text changes.

**Version**: 1.0.0 | **Ratified**: 2026-12-17 | **Last Amended**: 2026-12-17
