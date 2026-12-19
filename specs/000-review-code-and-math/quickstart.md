# Validate a review candidate

Start in the repository root with JDK 25, Maven 3.9+, Node 22 and npm. Keep review evidence under `specs/000-review-code-and-math/evidence/<revision>/` in the review checkout, where `<revision>` is the full commit SHA from `git rev-parse HEAD`, and link it from `review.md`, so reviewers can reach the declaration snapshot and raw benchmark records. When measuring from another checkout, set `EVIDENCE` to the review checkout's `specs/000-review-code-and-math/evidence` directory. Use the same tool versions on baseline and candidate. Playwright needs Chromium. The committed scientific fixtures run with Maven alone. Use Python 3.12 and the pinned OpenQASM requirements for the separate interop job.

## 1. Check the inventory

Build the baseline and capture its compiled declarations. Run these commands in Bash.

```bash
mvn -B clean test-compile
review_dir="${EVIDENCE:-$PWD/specs/000-review-code-and-math/evidence}/$(git rev-parse HEAD)"
mkdir -p "$review_dir"
find target/classes/org/aitan/jqapi -name '*.class' -print0 |
  xargs -0 javap -public > "$review_dir/core-public.txt"
```

Compare public types, their constructors, methods, interface members and numerical constants with the inventory. Check inherited members at their declaring types and list gate wrappers that share the same implementation. Inspect source dispatch and callers for every group. Reconcile excluded non-mathematical members explicitly. Check browser exports against `jqapi-web/src/wasm/jqapi.d.ts`, worker requests against `protocol.ts`, and the corresponding Studio model and display paths. Success means every in-scope member has an owning entry, an execution path, a reference and an outcome. [Review data model](data-model.md)

## 2. Establish the scientific and default-policy baseline

For a register candidate, begin with the single relative-phase check, then run the relevant focused suites.

```bash
mvn -B test -Dtest='ScientificReferenceTest#analyticComplexBellStateAndNonAdjacentQubitOrder'
mvn -B test -Dtest='QuantumRegisterTest,QuantumRegisterOperatorValidationTest,QuantumRegisterParallelTest'
```

Expect amplitudes 1/√2 at index 0 and i/√2 at index 5 of the three-qubit Bell reference, with zero elsewhere. For a touched operator, first cover the default two-argument call described in the contract. Verify a successful H and snapshot the amplitudes before a duplicate-target rejection. For other candidates select the corresponding focused reference, such as the following checks for complex products and independent shots.

```bash
mvn -B test -Dtest='Issue108InnerProductTest#innerProductDistinguishesHermitianFromBilinear'
mvn -B test -Dtest='Issue110IndependentShotsTest,ScientificReferenceTest#biasedMeasurementMatchesIndependentQuantumAndClassicalDistributions'
```

Record the pre-change result. If fixing a defect, first observe the focused regression fail for that defect. Apply the smallest change, rerun the same check, refactor and run the affected suites. Expected values, seed policies and tolerances are specified in the [consumer contracts](contracts/consumer-behavior.md).

## 3. Exercise the rebuilt bridge and editor

For each revision with a shared-core or bridge change, install its own core and rebuild the module before checking Studio. Review the bridge Surefire results to confirm the Node cross-checks executed.

```bash
mvn -B -DskipTests install
mvn -f jqapi-wasm/pom.xml -B clean package
cp jqapi-wasm/target/js/jqapi.js jqapi-web/src/wasm/jqapi.js
cd jqapi-web
npm ci --ignore-scripts
node --input-type=module <<'JS'
import assert from 'node:assert/strict';
import { run } from './src/wasm/jqapi.js';
const execute = numQubits => JSON.parse(run(JSON.stringify({version: 1, numQubits, levels: []})));
const valid = execute(1);
assert.equal(valid.ok, true);
assert.deepEqual(valid.amplitudes, [{re: 1, im: 0}, {re: 0, im: 0}]);
const wide = execute(9);
assert.equal(wide.ok, false);
assert.equal(wide.error.code, 'INPUT_LIMIT_EXCEEDED');
JS
npm run test -- src/wasm/client.test.ts src/wasm/bridge.test.ts src/model/budget.test.ts src/model/qasm.test.ts
npx playwright install chromium
npm run test:e2e -- e2e/qasm-budget.spec.ts e2e/observable.spec.ts e2e/teleportation.spec.ts
cd ..
```

Expected observations include a stale reply ignored after cancellation, an edit surviving a pending import, a rejected import retaining the canvas, and stale observable results clearing on edit. The client unit test delivers a late reply. The existing pending-import journey uses an unresponsive worker. When changing the editor's result-commit logic, exercise an actual delayed success at that boundary as well. Check the supported v2 save/load path and the affected localized error display.

The 1-qubit and 9-qubit calls above cover only the browser qubit cap. For each row of the [boundary control register](plan.md#boundary-control-register) that a change touches, run that row's valid and negative case at its enforcing entry point, before and after the edit.

## 4. Measure the candidate on the path it changes

Use separate baseline and candidate checkouts. Commit the candidate, on a local branch if needed, before measuring it: evidence is filed by commit SHA, so an uncommitted patch would share the baseline's directory. The `tree` field marks a dirty measurement, which is not a valid side of a comparison. It ignores `specs/000-review-code-and-math/`, which holds review documents and evidence rather than measured code. Run the same harness against each revision on the same idle machine. Repeat each side in fresh processes, alternating revisions where practical. From each root, the following commands capture one bounded JVM session. Each run writes a new session directory, so repeated sessions do not overwrite each other.

```bash
mvn -B test-compile
revision=$(git rev-parse HEAD)
results="${EVIDENCE:-$PWD/specs/000-review-code-and-math/evidence}/$revision/session-$(date -u +%Y%m%dT%H%M%SZ)"
mkdir -p "$results"
tree=clean
if [ -n "$(git status --porcelain -- . ':!specs/000-review-code-and-math')" ]; then tree=dirty; fi
machine=$(node -p "const os = require('node:os'); [os.cpus()[0].model, os.cpus().length, os.totalmem()].join('/')")
(
for harness in MemoryLimitBenchmark QuantumRegisterHotLoopBenchmark; do
  java -Xms256m -Xmx1g "-Dbenchmark.commit=$revision" "-Dbenchmark.tree=$tree" \
    "-Dbenchmark.machine=$machine" -cp target/classes:target/test-classes \
    "org.aitan.jqapi.benchmark.$harness" --baseline > "$results/$harness.txt" || exit 1
done
)
```

Both outputs should contain metadata, workload sizes, raw samples and timing spread. The gate benchmark times an existing sequential register. The workload harness includes construction plus gates, search and per-shot execution. For construction-specific allocation or default JVM scheduling claims, measure that path in a matched harness on both revisions. Use per-thread allocation data only for work on the measured thread. Measure parallel execution separately if affected. The sum of heap-pool high-water marks and the theoretical state-vector lower bound each have different meanings. Record the precise quantity and units for every memory claim.

With that revision's rebuilt and copied module, capture the Chromium measurements in the same results directory.

```bash
(cd jqapi-web && npm run --silent benchmark:studio) > "$results/studio.json"
(cd jqapi-web && npm run --silent benchmark:browser) > "$results/bridge.json"
```

Studio records 3 warmups and 7 measured repetitions with a fresh worker per job. It checks trace frames, counts and observable outcomes for its benchmark inputs. Its timings exclude React rendering. The direct bridge run measures module calls and JSON and reports only a sampled heap estimate. If the candidate is absent from the bundled cases, add the same focused consumer workload on both revisions. Compare each runtime to its own baseline. Retain the raw outputs and payload hashes, report variation and regressions, and apply the decision rules in the [plan](plan.md). [Benchmark protocol](../../docs/benchmarks/README.md)

## 5. Verify the decision

Run `mvn -B verify` for the core. JaCoCo checks 80% separately for instructions, branches, lines and methods. Check the rebuilt bridge, OpenQASM interoperability and full Studio matrix for the PR. In `jqapi-web/`, run `npm run lint`, `npm run test`, `npm run build` and `npm run test:e2e` with Chromium installed. Use the repo's [build workflow](../../.github/workflows/build.yml) and [web workflow](../../.github/workflows/web.yml) for exact CI setup.

The repository has no Javadoc build, so check the documentation of touched members with the JDK tool on both revisions:

```bash
evidence="${EVIDENCE:-$PWD/specs/000-review-code-and-math/evidence}/$(git rev-parse HEAD)"
mkdir -p "$evidence"
javadoc -quiet -Xmaxwarns 100000 -Xdoclint:all -d "$(mktemp -d)" -sourcepath src/main/java -subpackages org.aitan.jqapi > "$evidence/javadoc.txt" 2>&1
```

The command must exit with 0. Members a change adds or modifies must not appear among the warnings. Without `-Xmaxwarns`, `javadoc` stops at 100 warnings; the baseline reports 361. Those elsewhere are residual debt.

Link comparison outputs and correctness results to the finding. Record any new CodeQL, Gitleaks or OSV findings and their dispositions, plus applicable conditional or advisory checks. Report skipped and unexecuted checks explicitly. Close with the measured effects, what was retained, and remaining candidates in priority order. [Constitution and repository checks](../../.specify/memory/constitution.md)
