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

### VI. Practice test-driven development throughout delivery

- **Spec and plan.** For each new or changed behavior, the spec MUST give an observable
  acceptance example. The plan MUST identify the consumer entry point, the expected result
  and the smallest suite that can distinguish success from failure. Numerical changes MUST
  identify an analytic value, independent fixture or existing invariant before implementation.
- **Tasks.** Each behavior change MUST have a test task that precedes and gates its production
  code task, followed by refactoring and verification. This constitution explicitly requires
  these tasks wherever Spec Kit templates label test tasks optional.
- **Red, green, refactor.** Before changing production behavior, contributors MUST run a
  focused test and observe it fail for the intended reason. An existing failing regression
  test qualifies. Make the smallest change that passes, rerun the test, then refactor with
  it green and run the affected suites. For example, a test for rejecting an invalid import
  must exercise rejection and preservation of the current circuit.
- **Existing behavior.** For a behavior-preserving refactor or optimization, contributors MUST
  first run the tests that characterize the affected behavior, adding coverage for any gap.
  Run them again after the change. Performance claims also require the benchmark evidence in
  principle III. Documentation-only changes MUST verify the affected examples, links or
  instructions as applicable.
- **Review.** The PR MUST link each changed behavior to its test and summarize the observed
  failure and passing result, or the characterization baseline for preserved behavior.
  Reviewers MUST check this evidence and the applicable CI results before accepting the change.

### VII. Design for security and verify safe defaults

- **Spec and design.** For each changed trust boundary, the spec MUST state what input or
  resource needs protection and what a caller observes on rejection. At the Constitution
  Check, the plan MUST identify the entry point, who controls the input, the enforcing
  component, its default policy and a negative test. For a change that touches no security
  boundary or control, a brief explanation in the plan is sufficient.
- **Implementation.** Protections MUST be active on a fresh install and on direct API calls
  with omitted configuration. Reuse the owning layer's validation, budgets and safe fallback
  or rejection behavior from principle IV. For example, a direct browser bridge call with
  an oversized circuit MUST fail within its browser budget even when Studio is bypassed.
  New privileges or broader limits MUST require explicit configuration and a documented need.
- **Testing.** Tasks touching a security control MUST include tests under default settings
  for valid use and for the relevant malformed, unsupported or over-budget case. Exercise
  the enforcing boundary directly. Verify the expected failure and any protected state.
  A security fix follows the test-first cycle in principle VI.
- **Review and CI.** The reviewer MUST check the changed code against the stated control
  and examine applicable scan results in the repository checks below. For dependency or
  workflow changes, also inspect lockfiles, integrity checks, permissions and secret use
  as applicable. A finding introduced by the change MUST be corrected or have an explicit,
  evidence-backed disposition in the PR before acceptance. Contributors MUST NOT disable a
  check or broaden an allowlist merely to obtain a passing result.

### VIII. Mandatory and Synchronized Documentation (jqapi Project)

Every change to code, configuration, architecture, APIs, public contracts, or operational
workflows MUST include corresponding updates to relevant documentation, including Javadoc
where applicable, before the feature closes or the PR merges.

- **README.** Update `README.md` whenever a change affects installation, startup, environment
  variables, CLI commands, dependencies, user-facing features, or default behavior.
- **Javadoc.** Add or update Javadoc for every new or modified public or protected class,
  interface, record, enum, constructor, and method. Document relevant parameters, return
  values, and exceptions. For removed members, update the remaining Javadoc that describes
  or references them. Verify that Javadoc remains accurate and builds without warnings.
- **Related documentation.** Update the affected documentation in `docs/`, `CHANGELOG.md`,
  `CONTRIBUTING.md`, Spec Kit specs or plans, architecture decision records, OpenAPI or other
  schemas, and sample configurations as applicable.
- **Compatibility and migration.** When behavior changes, document what remains compatible,
  any breaking changes, and the migration steps for existing jqapi users. Document
  deprecations with `@deprecated` and guidance on the replacement.
- **Accuracy.** Verify that documentation matches the resulting implementation. Check
  `@param`, `@return`, and `@throws` tags, remove references to obsolete flags or endpoints,
  and verify affected commands and examples.
- **Exceptions.** Strictly internal changes with no external or API impact, such as trivial
  formatting or isolated test adjustments, may omit README or Javadoc updates. Record why
  the documentation updates are unnecessary in the commit, PR, or spec.
- **Definition of done.** A jqapi task or spec is complete only after reviewers verify that
  the README, Javadoc, and related documentation are synchronized or that the documented
  exception applies.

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

**Version**: 1.2.0 | **Ratified**: 2026-12-17 | **Last Amended**: 2026-12-18
