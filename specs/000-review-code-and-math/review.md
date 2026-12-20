# Review — code quality and the mathematical core

Implementation record for [spec 000](spec.md), following the [plan](plan.md), [tasks](tasks.md) and the [review data model](data-model.md). Raw evidence is stored under [`evidence/`](evidence/), filed by full commit SHA.

## 1. Baseline and reproduction (T001)

| Item | Value |
| --- | --- |
| Baseline revision | `982aa7271a81c519611cc47f6fe6339dc1e8514c` (`main` after #164–#166), clean tree, no local source patch |
| Review branch | `feature/000-review-code-and-math` |
| JDK | Oracle JDK 25.0.3 (build 25.0.3+9-LTS-195), matches CI `java-version: '25'` |
| Maven | 3.10.3 (plan requires 3.9+; Enforcer accepts 3.8.1+) |
| Node / npm | Node 24.14.1, npm 11.13.0. **Deviation:** CI uses Node 22. Record Node 24 on every browser measurement and confirm browser results on Node 22 or in CI before relying on them. |
| Python | 3.9.1. **Deviation:** the OpenQASM interop job needs Python 3.12; run that job in CI. |
| Playwright / Chromium | `@playwright/test` 1.63.0 with Chrome for Testing and its headless shell 153.0.8010.12 (Playwright build 1243), installed with the maintainer's approval for the Studio measurements in 7.3. |
| Machine | Apple M2, 8 cores, 24 GiB RAM, macOS 27.3 |

Reproduction commands are those of the [validation quickstart](quickstart.md), run from the repository root of this worktree.

## 2. Public declarations (T002)

Snapshot: [`evidence/982aa72…/core-public.txt`](evidence/982aa7271a81c519611cc47f6fe6339dc1e8514c/core-public.txt), produced by `mvn -B clean test-compile` and `javap -public` over every class under `target/classes/org/aitan/jqapi`, sorted by path.

| Source | Lists to reconcile |
| --- | --- |
| Core JAR | 85 public types and 390 public members with a parameter list (constructors and methods). Note: `javap -public` also prints headers of the 9 non-public classes passed by file (e.g. `OpenQasmGates`, `UnitaryOperation$Step`); their members are not public API and are excluded from the count across `math`, `quantum` (including `gates`, `simulator`, `classical`), `observable`, `utils`, root, `exceptions` and `visualization` |
| Bridge exports (`jqapi-web/src/wasm/jqapi.d.ts`) | `run`, `sample`, `trace`, `expectation`, `sampleExpectation`, `capabilities`, `importQasm`, `exportQasm`, `lint`, `lintQasm`, `main` |
| Worker operations (`jqapi-web/src/wasm/protocol.ts`) | `trace`, `counts` (sample plus optional exact and sampled expectation), `importQasm`, `exportQasm`, `lint`, `lintQasm` |

## 3. Correctness baseline (T004)

Run at the baseline with `mvn -B test -Dtest='Issue108InnerProductTest#innerProductDistinguishesHermitianFromBilinear,ScientificReferenceTest#analyticComplexBellStateAndNonAdjacentQubitOrder'`: 2 tests, 0 failures.

| Correctness reference | Public invocation | Input or fixture | Expected result | Comparison rule and tolerance | Applicable test | Observed |
| --- | --- | --- | --- | --- | --- | --- |
| Bilinear vs Hermitian product | `ComplexVector.dotProduct`, `ComplexVector.innerProduct` | v = (1, i)/√2 built in the test | `v·v = 0`; `⟨v,v⟩ = 1` | `|v·v| ≤ 1e-12`; `Re⟨v,v⟩` within 1e-12 of 1 | `Issue108InnerProductTest#innerProductDistinguishesHermitianFromBilinear` | Pass: bilinear zero, Hermitian one |
| Complex Bell state, non-adjacent order | `LocalSimulator` over `Circuit` with H(0), CNOT(0→2), P(π/2) on q2 | three qubits from \|000⟩ | 1/√2 at index 0, i/√2 at index 5 (q0 MSB), 0 elsewhere | Exact phase (no global-phase freedom), per-amplitude and squared-norm error ≤ 1e-12 (`EPSILON`) | `ScientificReferenceTest#analyticComplexBellStateAndNonAdjacentQubitOrder` | Pass: relative phase i at index 5 |

## 4. Inventory (T005–T009)

Inventory of every public member at baseline `982aa72`, per [data-model.md](data-model.md) `Inventory entry`. Each entry records the review area, member signatures with declaring type, owner, internal paths and dispatch conditions, callers and runtime (JVM, bridge, Studio), the correctness reference (public invocation, input or fixture, expected result or rejection, comparison rule and tolerance, applicable test) and the outcome. Areas T005–T008 were inspected read-only by four parallel reviewers; every cited test name was grep-verified, and the highest-priority claims (F-R7, F-O1, F-O2, F-M3 upstream check) were re-checked against the source before recording.

### Reconciliation against the declaration snapshot

Counted from `evidence/982aa7271a81c519611cc47f6fe6339dc1e8514c/core-public.txt`, members (constructors, methods, fields and enum constants) inside type blocks whose header starts with `public`. The 9 non-public headers that `javap -public` also prints are excluded.

| Scope | Public members | Entries | Exclusions |
| --- | ---: | --- | --- |
| `math` + `utils.Utils` (4.1) | 49 | M1–M35 (46) | 3 `toString` |
| State preparation and execution (4.2) | 80 | R1–R12 (74) | 6 readout members, inventoried in 4.3 |
| Readout and observables (4.3) | 92 + the 6 above | O1–O12 (98) | none |
| Gates, circuits, algorithms (4.4) | 129 | G1–G13 (129) | none |
| `visualization` (4.5) | 132 | V1–V4 | linter, renderer, parse metadata (see 4.5) |
| `exceptions` (4.5) | 3 | none | error types |
| `utils.JsonParser` (4.5) | 6 | U1 | none |
| **Total** | **491** | | |

49 + 80 + 92 + 129 + 132 + 3 + 6 = 491. Every member maps to exactly one entry or one explained exclusion. Source-to-snapshot checks in each area found no public declaration missing from the snapshot and no snapshot line without a declaration (the only compiler-generated member is `SequentialOperatorExecutor()`, entry R9).

Studio-only numerical code (`jqapi-web/src/model/results.ts`) has no Java signature; it is inventoried as S1–S4 in 4.3.

### 4.1 Complex math and `utils.Utils` (T005)

Entry IDs: M.

##### B. Inventory

Paths are short: C = math/Complex.java, CM = math/ComplexMatrix.java, CV = math/ComplexVector.java, U = utils/Utils.java, QR = quantum/QuantumRegister.java, JB = jqapi-wasm/.../JqapiBridge.java.

Runtime labels:
- **SvB** = reaches Studio through the bridge.
- **JVM** = no caller on the bridge path, so JVM-only.

| ID | Members | Owner | Internal paths / dispatch | Callers / runtime | Correctness reference | Outcome |
|---|---|---|---|---|---|---|
| M1 | Complex(double,double), getReal(), getImaginary() | C:29-42 | Field store and read, no validation; NaN/Inf stored as given | Everywhere; JB:292-293 serialises amplitudes. SvB | `new Complex(1,-2)` reads back exactly. ScientificReferenceTest#analyticComplexBellStateAndNonAdjacentQubitOrder, 1e-12 | Retained: plain value object |
| M2 | ZERO, ONE, I | C:16-20 | Static singletons; `ComplexMatrix`/`ComplexVector` boxing returns them for exact 0 and 1 (CM:251, CV:216) | Constants, QR:241, applyOperator QR:333. SvB | I·I = −1 exact. Issue108InnerProductTest#innerProductDistinguishesHermitianFromBilinear | Retained |
| M3 | add(Complex) | C:48 | Component-wise | innerProduct CV:118, then Expectation.java:141, then JB:379. SvB | (1+2i)+(3−i)=4+i exact. Coverage gap: only indirect tests | Retained |
| M4 | add(double) | C:56 | Adds to real part only | factorize CV:160. JVM | (1+2i)+3 = 4+2i. Coverage gap: no direct test | Retained |
| M5 | subtract(Complex) | C:64 | Component-wise | Only sqrt1z C:120. JVM | (1+2i)−(3−i) = −2+3i. Coverage gap: no test | Retained |
| M6 | multiply(Complex) | C:72-75 | Textbook 4-multiply formula; overflow/NaN propagate | Constants.java:161-164 (U3), innerProduct. SvB | U3NumericalStabilityTest#finiteExtremeAnglesProduceFiniteUnitaryMatrices (U†U = I with complex phases) | Retained: cross terms exercised |
| M7 | multiply(double) | C:81 | Scales both parts | Constants.java:58,64,113,118. SvB | (1+2i)·(−0.5) = −0.5−i. Coverage gap: only through Constants self-comparisons | Retained |
| M8 | expI(double) | C:89 | (cos, sin) | Constants.java:143-160 (parametric gates). SvB | QuantumParametricGateTest#expI_returnsUnitCirclePoints | Retained |
| M9 | abs() | C:94-96 | `Math.hypot`, no intermediate overflow; (MAX,MAX) gives +Inf because the true modulus exceeds MAX | QR:622-623, QubitSuperposition.java:28-40, CV:160. JVM | ComplexBranchTests#complexAbs ((3,4)→5). Gap: (1e300,1e300) → 1.41421e300, rel 1e-15 | Retained |
| M10 | sqrt() | C:103-114 | Zero branch; `real>=0` branch; negative branch uses `copySign(imag)` (C99-style cut, −0.0 → lower half) | sqrt1z, factorize CV:164-165. JVM | ComplexBranchTests#complexSqrtNegative only asserts non-null. Gap: √(−1)=i, √(2i)=1+i, √(−4−0i)=−2i, √MAX≈1.34e154 | Finding F-M4 |
| M11 | sqrt1z() | C:119-121 | √(1−z²) through M5/M6/M10 | Qubit.java:32, from public QubitSuperposition(Complex) at QubitSuperposition.java:17. JVM | Coverage gap: no test | Finding F-M5 (caller misuse) |
| M12 | Complex.equals(Object), hashCode() | C:128-145 | Primitive `==` (−0.0 == 0.0, NaN ≠ NaN); hash maps −0.0 to 0.0 | Operator sparsity QR:333, QR:241. SvB | ComplexBranchTests#complexEqualsHashCode; QubitCoverageTest#qubitEqualsHashCode | Retained: contract consistent |
| M13 | conjugate() | C:148 | Negates imaginary part | CV:118, Expectation.java:52, UnitaryOperation.java:334,352. SvB | Issue108InnerProductTest#innerProductDistinguishesHermitianFromBilinear | Retained |
| M14 | createIdentityMatrix(int) | CM:36-44 | Boxed `Complex[][]`, then private constructor | Identity/Measurement/Reset gates. SvB | LinearAlgebraTest#testIdentityMatrix | Finding F-M3 (size 0 → AIOOBE) |
| M15 | createMatrixWithData(Complex[][]) | CM:50, constructor CM:19-30 | Copies into flat interleaved storage; cols taken from `values[0].length`; no shape, null or finite check | CircuitSpecs.java:152 (user JSON), Constants, UnitaryOperation, Trotter. SvB | Copy check (probe: mutating the source has no effect). Gap: jagged input rejection | Finding F-M3 |
| M16 | createGateMatrix(Gate) | CM:58 | Forwards to `g.getMatrix()` | No production caller. JVM | LinearAlgebraTest#testKroneckerProduct | Retained |
| M17 | kroneckerProduct(List) | CM:69-81, kron CM:121-138 | Standard row index i·bRows+p, folded left to right; a size-1 list returns the same (immutable) instance; boxed through getData | No production caller (tests only). JVM | LinearAlgebraTest#testKroneckerProduct (I⊗X on \|00⟩ → \|01⟩, catches operand swap). Complex phase not covered | Retained; allocation flagged |
| M18 | multiControlledMatrix(ComplexMatrix,int) | CM:93-119 | Dense d×d boxed identity with U in the bottom-right block (controls are the MSB) | MultiControlled.java:19, from CircuitSpecs.java:116. SvB (budget ≤ 8 qubits) | QuantumMultiControlledGateTest#c2x_equals_toffoli, #factory_rejectsInvalidInput; ScientificReferenceTest#controlledBasePhaseBecomesRelativeAndMustNotBeDiscarded. Gap: C-S entry (3,3) = i exact | Finding F-M9 |
| M19 | ComplexMatrix.getEntry(int,int), getRowDimension(), getColumnDimension() | CM:145-158 | Flat index r·cols+c, no bounds check, boxing | applyOperator QR:303,332; CircuitSpecs.java:240-246. SvB | Gap: getEntry(0,2) on a 2×2 should throw | Finding F-M10 |
| M20 | ComplexMatrix.getData() | CM:161-170 | Fresh boxed copy | Oracle.java:13 (via CircuitSpecs.java:117), kron. SvB | Probe: mutating the copy leaves the matrix unchanged. No dedicated test (gap) | Retained |
| M21 | operate(ComplexVector) | CM:178-192 | Checks dimension; boxed sum, about 3 objects per entry | No production caller. JVM | LinearAlgebraTest#testKroneckerProduct (real only). Gap: Pauli-Y·(1,0) = (0,i) (probe OK); 2×2 on dim 3 → IAE | Retained; allocation flagged |
| M22 | ComplexMatrix.equals(Object), hashCode() | CM:199-226 | Element-wise `==` on flat data; −0.0 normalised in hash | No production caller. JVM | LinearAlgebraTest#testIdentityMatrix; QuantumMultiControlledGateTest#c1x_equals_controlledNot | Retained |
| M23 | ComplexVector(int) | CV:21-23 | Zero-filled `double[2n]` | operate, tensorProduct CV:131 (zero-state init), factorize. SvB | QuantumRegisterTest#testApplyOperatorDirect | Retained |
| M24 | ComplexVector(Complex[]) | CV:30-36 | Copies (no aliasing); null entry → NPE | QR:672 (getRegisterState, JB:204,377), Qubit.java:22-33. SvB | QuantumRegisterTest#testGetRegisterStateReturnsDefensiveCopy | Retained |
| M25 | ComplexVector.getEntry(int), setEntry(int,Complex), getDimension() | CV:42-58 | Interleaved access; getEntry boxes (canonicalises ±0 to ZERO); setEntry writes in place | JB:290-292, Expectation.java:118-119, QR:184. SvB | ScientificReferenceTest#analyticComplexBellStateAndNonAdjacentQubitOrder | Finding F-M11 (sign of zero) |
| M26 | ComplexVector.getData() | CV:61-68 | Fresh boxed copy | QR:642 (register init), factorize. SvB | QuantumRegisterTest#testGetRegisterStateReturnsDefensiveCopy (indirect) | Retained |
| M27 | outerProduct(ComplexVector) | CV:75-86 | this[i]·v[j], **not conjugated** (documented as vᵀ) | Only tensorProduct CV:128. SvB | Gap: (1,i)(1,i)ᵀ = [[1,i],[i,−1]] (probe OK); the \|a⟩⟨b\| form would give [[1,−i],[i,1]] | Retained: bilinear, as documented |
| M28 | dotProduct(ComplexVector) | CV:95-102 | Bilinear; **no dimension check** | No production caller. JVM | Issue108InnerProductTest#innerProductDistinguishesHermitianFromBilinear (v·v = 0, 1e-12) | Finding F-M2 |
| M29 | innerProduct(ComplexVector) | CV:112-121 | Conjugates the first argument; checks dimension; NaN propagates | Expectation.java:32,141, from JB:379. SvB | #innerProductDistinguishesHermitianFromBilinear (⟨v,v⟩ = 1, 1e-12), #validationErrors, #conjugateSymmetryOverlapFidelity | Retained |
| M30 | tensorProduct(ComplexVector) | CV:127-138 | Builds the outer product, then flattens **column-first**: `output.setEntry(c * rows + r, …)` returns **v ⊗ this** | QR:524,535,546 (all product/zero-state init). SvB | JavaQuantumAPITest#testTwoQubitTensor pins the reversed order. Probe: (1,0).tensorProduct((0,1)) = (0,0,1,0) | Finding F-M1 |
| M31 | factorize(ComplexVector) | CV:147-169 | size = ⌈ln n / ln 2⌉; sums \|a\|² per bit through string-based bitAtIndex; √ of marginals (drops phase) | Only QR:237 (getQubitRegisterState). JVM | LinearAlgebraTest#testKroneckerProduct. Gap: n = 2^29 → size 29; n = 0 → IAE | Finding F-M6 |
| M32 | ComplexVector.equals(Object), hashCode() | CV:176-203 | As M22 | No production caller. JVM | JavaQuantumAPITest#testTwoQubitTensor | Retained |
| M33 | Utils.round(double,int) | U:23-28 | BigDecimal(Double.toString) with HALF_UP; a zero result keeps the input's sign | Qubit.java:70-77 (equals), QubitSuperposition.java:28-40. JVM | Probe: round(−1e-5,2) = −0.0. Gap: round(2.675,2) = 2.68 (decimal-string semantics); NaN → NFE | Finding F-M8 |
| M34 | Utils.toBinary(int,int) | U:30-41 | MSB-first string; `1 << i` wraps when i ≥ 32 | Only bitAtIndex. JVM | Gap: toBinary(1,33) should not equal "1…01" | Finding F-M7 |
| M35 | Utils.bitAtIndex(int,int,int) | U:43-51 | Validates index, then substring of toBinary | factorize CV:159. JVM | UtilsTest#bitAtIndexInRangeReturnsExpectedBit; BitExtractionEquivalenceTest#shiftMask_matchesUtilsBitAtIndex_acrossAllInRangeInputs | Finding F-M7 |

##### D. Non-mathematical exclusions

- `Complex.toString()` (C:154)
- `ComplexMatrix.toString()` (CM:229-245)
- `ComplexVector.toString()` (CV:206-208)

All three only format for diagnostics. No production or bridge consumer parses them: JB:288-296 serialises amplitudes through getReal/getImaginary, not toString.

Studio note for the Studio inventory: jqapi-web/src/model/results.ts:9-13 computes magnitude and phase independently with `Math.hypot`/`Math.atan2`. None of the members above is used for that display.

### 4.2 State preparation and gate execution (T006)

Entry IDs: R.

##### B. Inventory

**R1: zero register**
- **Members:** `QuantumRegister(int)`, `(int,JQAPIConfig)`, `(int,JQAPIConfig,DoubleSupplier)`, deprecated `forSimulation(int,JQAPIConfig)`.
- **Owner:** QR.
- **Internal paths:**
  - Delegation runs 45 → 69 → 157, and 114 → 69. Validation is `validateSize` (205-212) plus a null check on `random` (159).
  - `initializeQuantumRegister()` (520-528) creates a new `QubitZero` per qubit and builds the state with `acc = q.tensorProduct(acc)`. `CV.tensorProduct` (127-138) builds an outer product (CV:75-86, a `new Complex` per entry) and flattens it column first. That yields acc⊗q, so qubit 0 ends up as the most significant bit.
  - `toInterleaved` (641-649) then boxes everything through `getData()` and copies.
  - `getInput()` returns n `QubitZero`.
- **Callers/runtime:**
  - LS:72 and LS:51.
  - CS:59 once per shot.
  - ALG:81 once per attempt (up to 10); `randomBit` at ALG:29.
  - Bridge (sequential config, 8 qubits): JB:202/247/375, sampling at JB:324 and expectation at JB:414. Studio reaches it through the bridge.
- **Correctness reference:** `new QuantumRegister(n, cfg)`. Expected: amplitude 0 = 1+0i, every other amplitude exactly 0, `getInput()` all |0⟩, sizes 0 and >max rejected with `JQApiLimitException`. Comparison is exact equality. Tests: `QuantumRegisterOperatorValidationTest#invalidTargetsAreRejectedBeforeChangingState` (checks the 2-qubit zero state exactly), `ConfigLimitsTest#sizeZeroRejectedOneAccepted`, `#aboveDefaultMaxRejected`, `#deprecatedForSimulationStillWorks`. **Gap:** no exact full-vector check for a large n.
- **Outcome:** Finding F-R1.

**R2: explicit product qubits**
- **Members:** `QuantumRegister(int,Qubit[])`, `(int,JQAPIConfig,Qubit[])`, deprecated `forSimulation(int,JQAPIConfig,Qubit[])`.
- **Owner:** QR.
- **Internal paths:** 53 → 78-86 → 530-539. Same tensor-and-flatten path as R1. The caller's Qubit references are stored (532, 536). Only the size is validated: there is no check on array length, null elements, norm or finiteness.
- **Callers/runtime:** JVM only. `LS(Circuit,Qubit...)` at LS:77-86 checks the array length at LS:79.
- **Correctness reference:** an asymmetric complex product, q0 = (1,i)/√2 and q1 = (0.6,0.8). Expected amplitude[b0b1] = q0[b0]·q1[b1], so index 1 = 0.6·(1/√2), index 2 = i·0.6/√2. Rule: max complex error ≤ 1e-12. `getInput()` returns the same objects.
  - Existing tests: `QftTest#forwardThenInverse_recoversComplexProductState` is self-referential, so an operand reversal cancels out. `ConfigLimitsTest#configConstructorWithQubitsArray` checks size only. `JavaQuantumAPITest#testTwoQubitTensor` checks the helper only.
  - **Gap:** no direct check against an analytic asymmetric complex product.
- **Outcome:** Finding F-R3. Shares the F-R1 path.

**R3: real-alpha overloads**
- **Members:** `QuantumRegister(int,double...)`, `(int,JQAPIConfig,double...)`, deprecated `forSimulation(int,JQAPIConfig,double...)`.
- **Owner:** QR.
- **Internal paths:** 61 → 93-101 → 541-550. A new `QubitSuperposition(alpha)` is built twice for qubit 0 (542-543). Then `Qubit(double)` sets β = √(1−α²) (QB:26-29). The tensor path is the same as R1.
- **Callers/runtime:** JVM only, through `LS(Circuit,double...)` at LS:90-99, which checks the count at LS:92.
- **Correctness reference:** α = (0.5, 0.8). Expected amplitudes are products of (α, √(1−α²)). `getInput()` returns `QubitSuperposition` objects. Tolerance 1e-12.
  - Existing tests: `JavaQuantumAPITest#testSwapGate` and `#testToffoliGate` compare marginals after rounding to 4 decimals. `ConfigLimitsTest#configConstructorWithAlphas` checks size only.
  - **Gap:** no direct amplitude check, and no rejection test for |α|>1 or a wrong count.
- **Outcome:** Finding F-R3.

**R4: copied normalized full vector**
- **Members:** `QuantumRegister(int,JQAPIConfig,ComplexVector,DoubleSupplier)`.
- **Owner:** QR.
- **Internal paths:** 175-195. Validates size, nulls (177-178, 184), dimension = 2^n (179) and a finite norm within 1e-9 (182-189). Then copies directly with `toInterleaved` (194). Sets `input = null`, so `getInput()` throws `IllegalStateException` (509-511).
- **Callers/runtime:** JVM only.
  - `LS(Circuit,ComplexVector,DoubleSupplier)` at LS:60-65.
  - CS:60 once per shot.
  - ExpectationSampler:73, for validation only.
  - The bridge never passes an initial state.
- **Correctness reference:** state (1, i)/√2 with S then H gives all counts in bin 1. The source vector is not changed afterwards. `getInput` throws. Wrong dimension, NaN, ∞ and non-normalized inputs throw `IllegalArgumentException`. Tests: `CircuitSamplerTest#everyShotStartsFromSpecifiedComplexStateAndDoesNotMutateIt`, `#invalidStateAndRandomValuesAreRejected`, `#entangledInitialStateSupportsMarginalSampling`, `Issue110IndependentShotsTest#selectedClassicalOrderAndInitialStateHaveIndependentMeaning`.
- **Outcome:** Retained for correctness. Finding F-R4 (cost).

**R5: state access**
- **Members:** `getSize`, `getRegisterState`, `getQubitRegisterState`, deprecated `setRegisterState(ComplexVector)`, `getInput`.
- **Owner:** QR.
- **Internal paths:**
  - `getRegisterState` returns a fresh boxed copy (220-222 → 658-673).
  - `getQubitRegisterState`: `CV.factorize`, then a separability check at 1e-9 (616-638), then classification by exact equality with ONE/ZERO (241). Phases are lost, as documented at 229-231.
  - `setRegisterState` checks the dimension only (249-254).
  - `getInput` returns the internal array (508-513).
- **Callers/runtime:** JVM and bridge. `getRegisterState` is called at JB:204/278/377.
- **Correctness reference:**
  - `QuantumRegisterTest#testGetRegisterStateReturnsDefensiveCopy`.
  - `QuantumMeasurementTest#testEntangledStateFactorizationRejected` (Bell state throws `IllegalStateException`) and `#testSeparableStateFactorizationStillWorks`.
  - `JavaQuantumAPITest#testSwapGate`.
  - **Gap:** `setRegisterState` has no test.
- **Outcome:** Retained, except `setRegisterState`, which is Finding F-R5.

**R6: gate execution**
- **Members:** `applyOperator(ComplexMatrix,List<Integer>)`, `applyOperator(ComplexMatrix,List<Integer>,boolean)`.
- **Owner:** QR.
- **Internal paths:**
  - The two-argument overload goes parallel when `parallelEnabled && dim ≥ parallelThreshold` (266-268). The default threshold is 65,536 (CFG:44).
  - The three-argument overload validates, in order: nulls (284-285), arity k ≤ n (287), range with `JQApiLimitException` (293-295), duplicates via a bit mask (296-300), and a square 2^k matrix (302-307).
  - It then builds `offsets` (313-322) and flattens the operator (327-338).
  - With `parallel=true` it calls `config.operatorExecutor().applyGroups` (349-350). Otherwise it runs an inline loop (352-356).
  - Each group goes through `applyOperatorGroup` (407-430).
- **Callers/runtime:**
  - LS:157 (once per index of a single-qubit gate), LS:159.
  - `reset` at QR:486.
  - CS once per shot through LS.
  - Algorithm.search only for its initial H layer, through LS.
  - Bridge through LS with the sequential config, so always the inline loop.
  - The executor path is JVM only.
- **Correctness reference:**
  - Default two-argument H on q0 of a 2-qubit zero register gives indices 0 and 2 = 1/√2, within 1e-9: `QuantumRegisterTest#testApplyOperatorDirect`.
  - Wrong dimension: `#testApplyOperatorInvalidDimension`.
  - Invalid targets, including [0,0], and rectangular matrices are rejected with the state unchanged, on the explicit three-argument overload with a sequential config: `QuantumRegisterOperatorValidationTest` (both methods).
  - Sequential and parallel results match exactly: `QuantumRegisterParallelTest#parallel_matchesSequential_hadamard`, `_cnotNonAdjacent`, `_rotationZ`, `#autoPath_largeRegister_hadamardIsCorrect`, `#register_customExecutor_producesCorrectResults`.
  - Phase and qubit order: `ScientificReferenceTest#analyticComplexBellStateAndNonAdjacentQubitOrder`, `#controlledBasePhaseBecomesRelativeAndMustNotBeDiscarded`, `#independentControlledOperatorMatchesEveryColumnWithExactPhase`, all at 1e-12.
  - **Gaps:** the default two-argument overload has no duplicate-target `[0,0]` test that also checks the state is preserved. There is no test of concurrent invocations on disjoint registers.
- **Outcome:** Findings F-R2 and F-R6.

**R7: Grover primitives**
- **Members:** `applyPhaseOracle(boolean[])`, `applyGroverDiffusion()`.
- **Owner:** QR.
- **Internal paths:** both work in place on the primitive array with no allocation. The oracle is at 367-380 and checks the marker length. Diffusion is at 386-400 and uses the complex mean.
- **Callers/runtime:** ALG:85-86, JVM only. Search itself belongs to T008.
- **Correctness reference:** `QuantumRegisterTest#testGroverStateVectorOperations`, `ConfigLimitsTest#largeSearchAvoidsDenseOperatorMatrices`, `QuantumAlgorithmTest#testGroverSearchAlgorithm`.
- **Outcome:** Retained. The path is already primitive, O(2^n) and allocation-free.

**R8: configuration**
- **Members:** all 20 JQAPIConfig members: 9 constants, `of`, `getDefault`, `sequential`, 4 accessors, `operatorExecutor`, `parallelExecutor`, `withParallel`, `withExecutor`.
- **Owner:** CFG.
- **Internal paths:** properties are frozen when the class initializes (50-53, 63-67). Validation is at 82-96. `sequential` uses `SequentialOperatorExecutor` with parallel disabled (150-153). `of` uses `ParallelOperatorExecutor(null)` (75-78).
- **Callers/runtime:** JVM. The bridge uses `sequential(8)` (BrowserBudget.java:22).
- **Correctness reference:** `ConfigLimitsTest` (for example `#getDefaultFrozenAgainstRuntimePropertyChanges`, `#limitsAboveHardCapRejected`), `JQAPIConfigCoverageTest` (6 methods), `QuantumRegisterParallelTest#config_parallelDefaults`, `#config_rejectsNonPositiveThreshold`, `#register_parallelDisabled_ignoresExecutor`.
- **Outcome:** Retained.

**R9: executors**
- **Members:** `OperatorExecutor.applyGroups`, `ParallelOperatorExecutor(ForkJoinPool)`, `.pool()`, `.applyGroups`, `SequentialOperatorExecutor()`, `.applyGroups`.
- **Owners:** POE, SOE.
- **Internal paths:** POE:31-40 runs a parallel `IntStream` over all `dimension` indices and filters by mask. It uses the common pool, or submits and joins on the supplied pool. SOE:15-19 is a plain loop.
- **Callers/runtime:** QR:349. The bridge's sequential config never reaches this.
- **Correctness reference:** `OperatorExecutorTest#sequentialAndParallel_visitTheSameLeaderIndexes`, `QuantumRegisterParallelTest#register_customExecutorIsUsed_shutdownPoolRejects`.
- **Outcome:** Retained. The full-index scan is noted under F-R2.

**R10: simulator constructors**
- **Members:** `LocalSimulator(Circuit)`, `(Circuit,DoubleSupplier)`, `(Circuit,ComplexVector,DoubleSupplier)`, `(Circuit,Qubit...)`, `(Circuit,double...)`.
- **Owner:** LS.
- **Internal paths:** LS:47-99 delegates to R1/R1/R4/R2/R3. The array overloads check the length first (79, 92).
- **Callers/runtime:** CS, ALG, ExpectationSampler, bridge.
- **Correctness reference:** the R1–R4 references, plus `ConfigLimitsTest#simulatorHonoursCircuitConfig` and `ScientificReferenceTest`.
- **Outcome:** Retained. Construction cost is covered by F-R1 and F-R4.

**R11: execution**
- **Members:** `execute()`, `execute(OperationListener)`, `getQuantumRegister()`, `OperationListener.onOperation`, `QuantumSimulator.execute`, `QuantumSimulator.getQuantumRegister`.
- **Owner:** LS.
- **Internal paths:** LS:118-162. Identity gates are skipped (134). Conditional gates are checked (142-143). Measurement and reset go to T007. A single-qubit gate on several indices calls `applyOperator` once per index with a new `singletonList` (157).
- **Callers/runtime:** all of the above. The bridge trace uses the listener at JB:247.
- **Correctness reference:** `LocalSimulatorListenerTest#reportsOperationsInOrderSkippingIdentityPadding`, `#metConditionIsReportedAsApplied`, `#listenerExecutionMatchesPlainExecution`.
- **Outcome:** Retained.

**R12: qubit types**
- **Members:** Qubit (6), QubitOne (3), QubitZero (3), QubitSuperposition (5).
- **Owners:** QB, QS.
- **Internal paths:**
  - `Qubit(Complex a)` sets b = `a.sqrt1z()` = √(1−a²) (QB:31-34; Complex.java:119-121).
  - `QS(ComplexVector)` checks dimension and norm rounded to 2 decimals (QS:36-44), and stores the vector by reference (23).
  - `QS.zeroProbability` and `oneProbability` round to 4 decimals (28, 33).
  - `equals` rounds to 4 decimals (QB:70-79). `hashCode` is constant 7 (QB:54-57).
- **Callers/runtime:** R2, R3, `getQubitRegisterState`. `equals` is used by CS:71 and ALG:91 for basis results.
- **Correctness reference:** `QubitCoverageTest#qubitBaseProbabilities`, `#qubitEqualsHashCode`, `#qubitGetValue`, `QubitBranchTests#superposition` (real `Complex(0.7071,0)` only), `JavaQuantumAPITest#testQubitProbabilities`. **Gap:** no non-real `Complex` input, and no rejection test for |α|>1.
- **Outcome:** Finding F-R7.

##### D. Exclusions

These six members are outside my scope and belong to the T007 inventory (measurement, reset, classical records):
- `QuantumRegister.measure()`, `measureQubitAtIndexes(List)`, `reset(int)`, `resetQubitAtIndexes(List)`, `getResult()`.
- `LocalSimulator.extractClassicalRecords()`.

`reset` still reaches R6 (QR:486), as cross-referenced above.

The following are not counted:
- `JQAPIConfig$Default`: package-private, no members.
- The other 8 non-public javap headers: outside these types.
- Qubit's protected constructors: not public API.
- CircuitSampler, ExpectationSampler, Circuit, `Algorithm.search` and gate classes: inventoried by T007/T008. They are cited here only as callers.

### 4.3 Readout, observables and Studio results (T007)

Entry IDs: O, S.

##### B. Inventory

| ID | Members | Owner | Internal paths / dispatch | Callers | Correctness reference | Outcome |
|---|---|---|---|---|---|---|
| O1 | `QuantumRegister.measure()`, `getResult()` | `quantum/QuantumRegister.java:434-446,516-518,552-563` | One random draw and a cumulative subtraction scan (556-561). The state collapses to a basis vector and one Qubit is allocated per qubit in MSB order (442-445). Also reached from `measureQubitAtIndexes` when `indexes.size() >= size` (458,466) and from the final readout of every sampler shot (`CircuitSampler.java:68-73`). | JVM; bridge `sample` → Studio counts (`jqapi-web/src/wasm/engine.worker.ts:12`) | Fixture `src/test/resources/scientific/biased-measurement.{qasm,probabilities}`: 10,000 shots, seed 112, absolute per-bin error ≤ 0.03, impossible bins = 0, counts sum to shots. Tests: `ScientificReferenceTest#biasedMeasurementMatchesIndependentQuantumAndClassicalDistributions`, `CircuitSamplerTest#basisCountsUseMsbAndDefaultSecureSource`. Gap: no draw near 1. | Finding F-O1, F-O7 |
| O2 | `measureQubitAtIndexes(List)` | `QuantumRegister.java:451-469,565-609` | Indexes are range-checked (`JQApiLimitException`). For each index: one draw, a zero-probability pass, a branch-probability pass and a renormalisation pass dividing by √p, which keeps phase. A zero-probability branch throws `IllegalStateException`. `LocalSimulator.step` owns the classical write from `getResult()[first]` (`simulator/LocalSimulator.java:144-148`). | JVM; `Measurement` gates via bridge run/trace/sample | `ScientificReferenceTest#measurementCollapseAndStoredBitsFollowBornBranchesBeforeReset` (draws 0.25 and 0.75, exact state 1e-12); `QuantumMeasurementTest#testPartialMeasurementPreservesPhase`, `#testPartialMeasurementRenormalizationNonUniform`, `#zeroRandomDrawNeverSelectsImpossiblePartialMeasurementBranch`. Gap: duplicate indexes. | Finding F-O1, F-O2 |
| O3 | `reset(int)`, `resetQubitAtIndexes(List)` | `QuantumRegister.java:479-503` | All indexes are validated before any mutation (497-501). Then collapse, renormalise and apply X with the default two-argument `applyOperator` (486). `result` is left untouched. Dispatched by `LocalSimulator.java:151-153`. | JVM, bridge, Studio | `QuantumResetGateTest#reset_entangledQubit_zeroesMarginal_keepsNorm`, `#reset_superposition_isDeterministicallyKet0`, `QuantumMeasurementTest#resetWithZeroRandomDrawResetsExcitedQubit`, `CircuitSamplerTest#resetOfEntangledQubitPreservesPartnersDistributionAcrossShots` | Retained as reviewed: MSB shift and validation are sound. It shares the F-O1 edge through `calculateCollapsedIndex(q)`. |
| O4 | ClassicalRecord (5), Condition (6), ConditionPredicate (2), `LocalSimulator.extractClassicalRecords` | `quantum/classical/*`; `LocalSimulator.java:39,142-148,165-169`; `quantum/Circuit.java:57-79` | The bit address is the array index in `LocalSimulator.classicalBits`, which `LocalSimulator` owns. Conditions are evaluated inline (142-143), not through `ConditionPredicate`. `Circuit.validateClassicalOperations` owns range checks, the one-qubit rule for stored measurements and same-level read/write rejection. | JVM; bridge run (209), trace (280), sample classical counts (`CircuitSampler.java:62-66`) | `Issue110ClassicalDependenciesTest#unwrittenBitsAreZeroAndLaterWritesReplaceEarlierValues`, `Issue110ConditionalCircuitTest#predicateUsesSnapshotAndRejectsInvalidInputs`, `BellTeleportationClassicalTest#arbitraryComplexInputTeleportsForAllFourMeasurementBranches`, `BridgeCrossCheckTest#classicalCorrectionsAndRecordsMatchCompiledBackend` | Finding F-O3, F-O6 |
| O5 | SamplingOptions (10) | `simulator/SamplingOptions.java` | Immutable, with cloned arrays. Indexes are bounded at 30 when built and by circuit size at execution (64-67,101-109). `withSeed` creates a fresh `java.util.Random` per call (71-73). The default factory is SecureRandom (27). | JVM, bridge sample and sampleExpectation | `CircuitSamplerTest#optionsAndResultsDefensivelyCopyIndexesAndCounts`, `#invalidPublicInputsAreRejected`, `#randomFactoryCreatesAFreshStreamForEachExecution` | Retained; minor F-O6 |
| O6 | `CircuitSampler.sample` ×2 | `simulator/CircuitSampler.java:23-88` | Work preflight is shots·2ⁿ·passes (47-50), plus a histogram budget (52-53). One stream per call (51). Each shot gets a fresh `LocalSimulator`: zero state or full vector (58-60). The full-vector path re-validates the norm and copies on every shot (`QuantumRegister.java:175-195`). Classical outcomes and selected qubits are packed first-selected-as-MSB (65,71-73). | JVM, ExpectationSampler, bridge `sample` (`jqapi-wasm/src/main/java/org/aitan/jqapi/wasm/JqapiBridge.java:324`) → Studio | `Issue110IndependentShotsTest#shotsStartWithZeroRecordsAndAggregateStoredOutcomesBeforeFinalReadout`, `#selectedClassicalOrderAndInitialStateHaveIndependentMeaning`, `CircuitSamplerTest#everyShotStartsFromSpecifiedComplexStateAndDoesNotMutateIt`, `#workBudgetRejectsBeforeRandomFactoryOrRegisterAllocationAndHandlesLargeProducts`, `#bellSeedReproducesCountsAcrossCallsAndIgnoresOtherSimulations`; the biased fixture; `BridgeCrossCheckTest#sample_returnsOneCountForEveryShotAndRejectsInvalidShotCounts` | Retained for correctness; performance flagged as F-O4 |
| O7 | SamplingResult (6) | `simulator/SamplingResult.java` | Copies on construction and on every read. `marginal` extracts bits MSB-first (61) and keeps shots and classical counts. | JVM, bridge | `CircuitSamplerTest#selectedQubitsAndMarginalsRespectRequestedPhysicalOrder`, `#entangledInitialStateSupportsMarginalSampling` | Retained |
| O8 | `Expectation.overlap`, `fidelity` | `observable/Expectation.java:29-53` | Delegates to `ComplexVector.innerProduct` (math inventory), which conjugates the first argument. A non-finite result is rejected. Fidelity also checks both norms within 1e-9 (140-145). | JVM only | v = (1, i)/√2 gives overlap 1 within 1e-12. Tests: `Issue108InnerProductTest#overlapConjugatesTheFirstArgument`, `#fidelityOfZeroAndPlusIsOneHalf`, `#fidelityOrthogonalAndPhaseInvariant`, `#overlapRejectsNonFiniteAmplitudes` | Retained |
| O9 | `Expectation.of` ×3, `requireWithinBudget`, `DEFAULT_MAX_WORK` | `Expectation.java:60-138` | Budget check from the observable alone (terms<<n), then dimension check, then a normalisation pass, then one mask pass per term with an iⁿʸ phase switch (132-137). `of(state, PauliString)` wraps a one-term sum. | JVM; bridge `expectation` (373-385) → Studio observable panel | `Issue108ExactExpectationTest#pauliSumsMatchDenseReferenceOnComplexStates`, `#qubitZeroIsTheMostSignificantBit`, `#enforcesTheAmplitudeVisitBudget` (1e-12); `BridgeCrossCheckTest#compiledJs_matchesJvm_forObservableExpectations`; e2e `observable.spec.ts` "computes exact and sampled Bell correlations inside Run" | Retained; performance flagged as F-O4 |
| O10 | Pauli (6), PauliString (11), PauliSum.Term (6), PauliSum (8) | `observable/Pauli*.java` | Qubit q maps to bit n−1−q (`PauliString.java:38,73`). Coefficients must be finite; all terms must have the same size; the term list is copied (`PauliSum.java:22-33`). | JVM, bridge | `Issue108PauliRepresentationTest#labelCharZeroIsQubitZeroAndTheMostSignificantBit`, `#sparseFormEqualsLabelForm`, `#rejectsInvalidTermsAndSums`, `#sumIsImmutableAndComparable` | Retained |
| O11 | PauliSumJson (4) | `observable/PauliSumJson.java` | Length, term, depth and maxQubits limits; exact field sets; the label length must equal numQubits (82). | JVM; bridge `parseObservable` (`JqapiBridge.java:438-451`) | `Issue108PauliSumJsonTest#roundTripsWithDeterministicOutput`, `#enforcesResourceLimits`, `#rejectsMalformedOrInvalidObservables` | Retained |
| O12 | `ExpectationSampler.estimate` ×2, SampledExpectation (8), TermEstimate (9) | `simulator/ExpectationSampler.java`, `SampledExpectation.java` | A throwaway register is built only to validate the initial state (73). The aggregate budget is checked before any shot (78-91). One stream is shared in term order (93-94). Basis change is S† then H (141-154). Each shot's value is the parity of its measured bits (122-126). Var = (1−m²)/(N−1) (129); SE is combined with hypot (107). Identity terms are exact (101-102). | JVM; bridge `sampleExpectation` (414) → Studio | `Issue108SampledExpectationTest#convergesToTheExactValueOnAComplexState` (10,000 shots, seed 2026, \|v−exact\| ≤ 4·SE), `#standardErrorFollowsTheDocumentedEstimator` (1e-15), `#equalSeedsReproduceAndTermsShareOneStream`, `#workBudgetCoversAllTermsBeforeAnyShot`; `BridgeExpectationTest#sampledExpectationIsDeterministicOnEigenstates` | Retained; performance flagged as F-O4 |
| S1 | `probabilities`, `amplitudeMagnitude`, `phaseRadians`, `formatAmplitude`, `basisLabel` | `jqapi-web/src/model/results.ts:4-35` | Probability is re²+im². Phase is a raw `atan2` with no global-phase normalisation; it is null when \|c\| < 1e-12. Labels are big-endian, matching Java MSB. Count bars come from Java counts, so impossible bins come straight from Java (`ResultsPanel.tsx:75-82`). | `App.tsx:97` → `ResultsPanel.tsx:47-66`, `StateHeatmap.tsx:6-13` | Vitest `results.test.ts`: "computes probabilities as re^2 + im^2", "labels basis states big-endian", "derives magnitude, phase, and the one-qubit Bloch vector"; e2e `bell.spec.ts` "shows amplitude magnitude and phase on hover, with a reduced Bloch sphere" | Retained |
| S2 | `reducedBloch`, `blochVector`, `outcomeProbability` | `results.ts:23-26,38-56` | Independent partial trace with no Java counterpart. x = 2Re ρ01 and y = −2Im ρ01 (45-46) were checked correct; the mask uses q0 as MSB (40). | `BlochSphere.tsx:14`, `Timeline.tsx:18-19`, `TeleportationGuide.tsx:7` | `live-state.test.ts`: "recovers the axis state theta=%s phi=%s" (±x, ±y, ±z to 12 digits), "reduces a Bell pair to the maximally mixed state", "uses q0 as MSB and validates dimensions". Gap: no check on a complex, entangled, non-adjacent state against Java `Expectation.of` with single-qubit X/Y/Z (exact identity, 1e-12). | Retained with coverage gap |
| S3 | `blochFromAngles`, `fidelityPure` | `results.ts:58-64` | (1 + r·s)/2, clamped. Valid because the input state is pure. | `TeleportationGuide.tsx:6-14` | `live-state.test.ts` "teleports theta=%s phi=%s through all four branches" (> 1−1e-9 over 64 seeds); e2e `teleportation.spec.ts` "refreshes angles automatically and recovers the input on all four branches" | Retained |
| S4 | Timeline measurement display and seeding | `jqapi-web/src/components/Timeline.tsx:16-19`; `App.tsx:196,237` | The outcome is taken from the classical record, or from post-frame z when there is no classical target. The probability is computed from the previous frame. Trace is seeded with `java.util.Random(seed)` (`JqapiBridge.java:247`). Counts are unseeded SecureRandom (`JqapiBridge.java:318`), so they are not repeatable by design. | Studio | `live-state.test.ts` teleportation test (pre-measurement p = 0.5, post p = 1, `trace(spec,123)` equality); `BridgeCrossCheckTest#seededTracesMatchCompiledBackend`; e2e `teleportation.spec.ts` "live teleportation follows one trajectory through discrete measurement frames" | Retained; minor F-S1 |

**Who owns what:**
- **Collapse:** `QuantumRegister` (`QuantumRegister.java:434-609`).
- **Classical bit addressing:** `LocalSimulator` (`LocalSimulator.java:142-148`). Output ordering belongs to `CircuitSampler` and `SamplingResult`.
- **Error reporting:** core exceptions (`JQApiLimitException`, `IllegalArgumentException`, `IllegalStateException`). The bridge maps them to codes in `JqapiBridge.java:462-468`; `run` and `sample` do the same mapping inline at 217-225 and 344-352.

##### D. Exclusions

- **To the state-preparation and gate inventory:** `QuantumRegister` constructors and `forSimulation`, `getSize`, `getRegisterState`, `getQubitRegisterState`, `setRegisterState`, `applyOperator` ×2, `applyPhaseOracle`, `applyGroverDiffusion` and `getInput`. `getInput`'s failure for full-vector registers is covered under O6 by `CircuitSamplerTest#everyShotStartsFromSpecifiedComplexStateAndDoesNotMutateIt`.
- **To the gate-execution inventory:** `LocalSimulator` constructors ×5, `execute()`, `execute(OperationListener)`, `getQuantumRegister`, `OperationListener#onOperation`, `QuantumSimulator` ×2, `ConditionalGate` and `Qubit.zeroProbability/oneProbability`. Their measurement, reset and conditional branches (`LocalSimulator.java:141-154`) were reviewed here as internal paths of O2–O4.
- **Not core public members:** the `JqapiBridge` exports. They are traced as consumers only.
- **Record-generated `toString/hashCode/equals`:** counted in their entries. They have only standard record semantics and need no numerical reference.

### 4.4 Gates, circuits and algorithms (T008)

Entry IDs: G.

##### B. Inventory table

**G1: Gate base accessors**
- **Members:** `Gate.getMatrix()`, `getIndexes()`, `getType()`, `getNumberQubits()`, `getSize()`. Every wrapper inherits these.
- **Owner:** `quantum/gates/Gate.java:14-63`
- **Internal paths:**
  - The protected constructor checks only that indexes are distinct (`:59-61`). It wraps the caller's varargs array with `Arrays.asList` (`:28`) without copying it.
  - `getIndexes()` returns that live view (`:39-41`).
  - Arity is not checked against the index count.
  - `size` is `Math.pow(2, n)` (`:30`).
- **Callers/runtime:** all gate consumers. `LocalSimulator.step` dispatches on `getNumberQubits()==1` (`LocalSimulator.java:155-160`).
- **Correctness reference:**
  - Invocation: `new Swap(0,0)` must throw IAE.
  - Getters must return the constructor values.
  - Tests: `GateCoverageTest#gateVerifyDuplicateIndexes`, `#gateGetters`.
  - Gap: no test covers mutating indexes after validation.
- **Outcome:** Finding F-G1.

**G2: Fixed one-qubit gates**
- **Members:** constructors of `Hadamard`, `PauliX`, `PauliY`, `PauliZ`, `PauliS` and `PauliT` (each `Integer...`), plus `Identity(Integer...)`. Constants `HADAMARD_MATRIX`, `PAULI_{X,Y,Z,S,T}_MATRIX`, `HALF_COMPLEX`, `HALF_NEGATIVE_COMPLEX`.
- **Owner:** gate files, `:11-13`; `Constants.java:16-18,96-118`
- **Internal paths:**
  - All share the immutable static matrices (`ComplexMatrix.java:15` holds a `private final double[]`, so sharing is safe).
  - A gate with several indexes is applied once per index (`LocalSimulator.java:155-157`).
  - `Identity` allocates a new 2×2 matrix on every construction (`Identity.java:13`) and is skipped by its type string (`LocalSimulator.java:134`).
- **Callers/runtime:**
  - `Qft` uses H.
  - `TrotterEvolution` uses H (`:197`).
  - `Algorithm` uses H (`:68`).
  - Bridge and Studio reach these through `CircuitSpecs.java:96-102`, called from `JqapiBridge.java:201,246,317,369,410`.
- **Correctness reference:**
  - Example: `Y|0>=i|1>`, compared per amplitude at 1e-9.
  - Tests: `QuantumRegisterGoldenMasterTest#testPauliYOnOneQubitRegister`, `#testPauliTOnTargetQubitOfTwoQubitRegister`. Fixture `scientific/` with `ScientificReferenceTest#analyticComplexBellStateAndNonAdjacentQubitOrder` at 1e-12.
  - Gap: Y, S and T have only hand-written analytic expectations; no independent fixture covers them.
- **Outcome:** Retained. The matrices are standard and the analytic checks cover their phases.

**G3: Fixed multi-qubit gates**
- **Members:** `ControlledNot`, `ControlledY`, `ControlledZ` and `Swap` (each `(Integer,Integer)`); `ControlledSwap` and `Toffoli` (each `(Integer,Integer,Integer)`); the 6 matching `Constants.*_MATRIX`.
- **Owner:** `Constants.java:46-94`; gate files `:11-14`
- **Internal paths:** the first index is the control and the MSB of the local block. The dense 4×4 or 8×8 matrix is applied through `applyOperator(matrix, indexes)` (`LocalSimulator.java:159`).
- **Callers/runtime:**
  - Trotter uses CNOT (`:208,212`).
  - Qft uses Swap (`:136`).
  - Bridge and Studio reach these through `CircuitSpecs.java:110-115`.
- **Correctness reference:**
  - Fixture `scientific/controlled-operator.*` (cy, cz, cx), compared column by column with exact phase at 1e-12: `ScientificReferenceTest#independentControlledOperatorMatchesEveryColumnWithExactPhase`.
  - Fixture `asymmetric-unitary.*` (cx, cy, swap), up to one global phase: `ScientificReferenceTest#independentAsymmetricStateMatchesUpToOneGlobalPhase`.
  - `QuantumRegisterGoldenMasterTest#testControlledSwapOnThreeQubitRegister` and `JavaQuantumAPITest#testToffoliWithNonAdjacentControls`.
  - Gap: CSWAP and Toffoli have no independent fixture.
- **Outcome:** Retained. CY's relative phase is pinned by the independent fixture.

**G4: Parametric one-qubit gates**
- **Members:** `Rx`, `Ry`, `Rz` and `Phase` (each `(double, Integer...)`); `U3(double,double,double,Integer...)`; `Constants.rotationXMatrix`, `rotationYMatrix`, `rotationZMatrix`, `phaseMatrix` (each `double`); `u3Matrix(double,double,double)`.
- **Owner:** `Constants.java:121-168`
- **Internal paths:**
  - A new matrix is built for every constructor call.
  - `Rz = diag(e^{-iθ/2}, e^{iθ/2})` (`:141-145`).
  - `P = diag(1, e^{iθ})` (`:148-152`).
  - U3 computes `m11` from the product `e^{iφ}·e^{iλ}` (`:164`).
- **Callers/runtime:**
  - Qft uses `phaseMatrix` (`Qft.java:124`).
  - Trotter uses Rz and Phase (`:199,210,220`).
  - `ParametricCircuit` reaches these through its spec.
  - Bridge and Studio reach these through `CircuitSpecs.java:105-109`.
- **Correctness reference:**
  - Tests at 1e-9: `QuantumParametricGateTest#rotationX_matchesFormula`, `#u3_knownEquivalences`, `#unitarity_UtimesUDagger_isIdentity`, `#rz_isPhaseUpToGlobalPhase`.
  - `U3NumericalStabilityTest#finiteExtremeAnglesProduceFiniteUnitaryMatrices`.
  - The asymmetric fixture covers ry, rx and rz.
  - Gap: no test pins controlled Rz against controlled P. They differ by a relative phase once controlled.
- **Outcome:** Retained. The matrix construction is cheap (2×2), so I flag no optimization.

**G5: Gates built from a supplied matrix**
- **Members:** `GenericGate(ComplexMatrix,int,Integer...)`, `Oracle(ComplexMatrix,Integer...)`, `MultiControlled(ComplexMatrix,int,Integer...)`
- **Owner:** `GenericGate.java:12-13`, `Oracle.java:12-13`, `MultiControlled.java:17-32`
- **Internal paths:**
  - None of them checks that the matrix is unitary.
  - `GenericGate`'s `size` is not checked against the matrix dimension.
  - `Oracle` infers its arity as `log(getData().length)/log 2`. `getData()` copies the whole matrix just to read its row count, and a dimension that is not a power of two is silently truncated.
  - `MultiControlled` builds a dense `2^(c+t)` matrix (`ComplexMatrix.java:93-119`) with no cap on `c`.
- **Callers/runtime:**
  - `UnitaryOperation.appendTo` (`:271-273`), `Qft` (`:124`) and `Trotter` (`:188`).
  - Bridge and Studio: `CircuitSpecs.java:116-118,138-152`. Studio's GENERIC/ORACLE input checks only that the matrix is 2×2 with finite entries (`App.tsx:26-32`).
- **Correctness reference:**
  - `QuantumMultiControlledGateTest#c2x_nonAdjacent_controls0and2_target1`, `#gate_rejectsWrongIndexCount`, `#factory_rejectsInvalidInput`.
  - `ScientificReferenceTest#controlledBasePhaseBecomesRelativeAndMustNotBeDiscarded`: with P(π) as the base, expect amplitudes ±1/√2 at indices 1 and 5, at 1e-12.
  - `JavaQuantumAPITest#testOracle`.
  - Gap: no test rejects a non-unitary or wrongly sized matrix on the circuit path.
- **Outcome:** Findings F-G2 and F-G5.

**G6: Non-unitary and classical wrappers**
- **Members:** `Measurement(Integer...)`, `Measurement.into(int,int)`, `classicalTarget()`, `Reset(Integer...)`, `ConditionalGate(Gate,Condition)`, `gate()`, `condition()`
- **Owner:** `Measurement.java:10-28`, `Reset.java:15-17`, `ConditionalGate.java:12-24`
- **Internal paths:**
  - The identity matrix is a placeholder and execution dispatches by type string (`LocalSimulator.java:142-153`).
  - `into` hard-codes the bound 30 (`:21`) instead of using the config.
  - `ConditionalGate` rejects nested conditions, measurement and reset (`:15-18`).
  - `UnitaryOperation` rejects all three (`:305`).
- **Callers/runtime:** bridge and Studio, through `CircuitSpecs.java:103-104,120`.
- **Correctness reference:**
  - `ScientificReferenceTest#measurementCollapseAndStoredBitsFollowBornBranchesBeforeReset`.
  - `Issue110ClassicalDependenciesTest#sameLevelReadWriteAndRepeatedWritesAreRejectedInEitherOrder`.
  - `QuantumResetGateTest#resetGate_exposesType`.
- **Outcome:** Construction retained. Execution semantics are Deferred to T007.

**G7: Type labels**
- **Members:** the 26 `Constants` String fields (`ZERO_QUANTUM` … `MULTI_CONTROLLED`)
- **Owner:** `Constants.java:19-44`
- **Internal paths:** these labels drive dispatch in `LocalSimulator.java:134,144,151` and `UnitaryOperation.java:70,302-305`, and the `CircuitSpecs` mapping from type to kind.
- **Callers/runtime:** simulator, serializers, `Qubit.toString`.
- **Correctness reference:** `GateTypeTest#gateTypeLabelsAreUnique`, `#everyGateTypeComesFromItsConstant`.
- **Outcome:** Retained. The labels are unique and tested.

**G8: Circuit and CircuitLevel**
- **Members:**
  - `Circuit(int)`, `(int,JQAPIConfig)`, `(int,int)`, `(int,int,JQAPIConfig)`, `getNumClassicalBits`, `validateClassicalOperations`, `getInputSize`, `getConfig`, `setInputSize(int)`, `getLevels`, `addLevel(CircuitLevel...)`
  - `CircuitLevel()`, `addGate(Gate)`, `getGates`, `setGates(List)`
- **Owner:** `Circuit.java:27-137`, `CircuitLevel.java:18-61`
- **Internal paths:**
  - `addLevel` validates the indexes, then pads every idle qubit with a new `Identity` (`:126-137`), which mutates the caller's level.
  - `getLevels`, `getGates` and `setGates` expose mutable lists that bypass validation (`Circuit.java:113-115`, `CircuitLevel.java:40-47`).
  - `setInputSize` can shrink the circuit below indexes already in use (`:98-101`).
- **Callers/runtime:** all builders, `CircuitSpecs`, the bridge.
- **Correctness reference:**
  - `ConfigLimitsTest$CircuitTests#aboveDefaultMaxRejected`, `#setInputSizeValidates`.
  - `Issue110ClassicalDependenciesTest#invalidReferencesAndBudgetAreRejectedEvenAfterMutableEdits`.
  - Gap: I found no `assertThrows` around `addGate` or `addLevel`, so the overlap check and the out-of-range check are untested.
- **Outcome:** Findings F-G1 and F-G3.

**G9: UnitaryOperation**
- **Members:** `MAX_DENSE_QUBITS`, `DEFAULT_MAX_STEPS`, `of(int,Gate...)`, `fromCircuit(Circuit)`, `permutation(int...)`, `getQubitCount`, `getStepCount`, `then`, `adjoint`, `power(int)`, `power(int,long)`, `controlled`, `controlledPower(int)`, `on(int,int...)`, `appendTo(Circuit,int...)`, `appendTo(Circuit)`
- **Owner:** `UnitaryOperation.java:30-407`
- **Internal paths:**
  - Steps are local, with support of at most 8 qubits (`:33,382-387`). The step budget is 2^20, checked before any work (`:390-398`).
  - `of` checks unitarity in O(d³) at 1e-9 (`:324-345`).
  - `controlled` adds an exact control on the new local qubit 0, so a global phase becomes a relative phase (`:204-216`).
  - `adjoint` builds a new conjugate transpose for every step, including repeated ones (`:157-164`).
  - `appendTo` creates one level per step and a dense `MultiControlled` for each controlled step (`:264-276`).
- **Callers/runtime:** `TrotterEvolution` only (`:53,154-155`). It runs on the JVM only; no bridge or Studio caller exists.
- **Correctness reference:** tests at 1e-9:
  - `UnitaryOperationTest#composition_matchesAnalyticProduct_andAdjointInverts`
  - `#remapping_placesLocalQubitsOnNonAdjacentReversedIndexes`
  - `#controlledPower_matchesReference_andKeepsGlobalPhaseAsRelativePhase`
  - `#controlled_leavesInactiveBranchUnchanged_andAppliesUOnActiveBranch`
  - `#rejectsNonUnitaryInputs`
  - `#limitsAreCheckedBeforeWork`
  - `#factoriesEnforceStepBudgetAndSnapshotValidatedIndexes`
- **Outcome:** The mathematics is retained. Cost is flagged in F-G3.

**G10: Qft**
- **Members:** `forward(int)`, `inverse(int)`, `appendForward(Circuit,int...)`, `appendInverse(Circuit,int...)`
- **Owner:** `Qft.java:31-141`
- **Internal paths:**
  - The angle is π/2^d (`:119-121`), applied as a controlled P with positive sign; the bit-reversal swaps come last (`:58-69`).
  - The inverse runs in the mirrored order with negated angles (`:78-89`).
  - Every gate gets its own level, giving O(n²) levels (`:127-131`).
  - Targets are validated before the circuit changes.
  - `forward` and `inverse` use the default config.
- **Callers/runtime:** JVM only. `fromCircuit` reuses it in tests.
- **Correctness reference:**
  - `QftTest#forwardQft_matchesAnalyticDft_forOneToFourQubits`: expected value `e^{+2πi·x·y/N}/√N` for every basis input with n from 1 to 4, at 1e-9.
  - `#qft_usesDeclaredOrderForNonAdjacentTargets_andLeavesOtherQubitsUntouched`, `#rejectsInvalidTargetsBeforeChangingCircuit`, `#honorsCircuitQubitLimit`.
- **Outcome:** Retained. The sign and swap convention are pinned analytically.

**G11: TrotterEvolution**
- **Members:** `pauliExponential(PauliString,double)`, `firstOrder(PauliSum,double,int)`, `firstOrder(…,long)`, `secondOrder(PauliSum,double,int)`, `secondOrder(…,long)`
- **Owner:** `TrotterEvolution.java:48-225`
- **Internal paths:**
  - Basis change: H for X; for Y, `P(-π/2)` then H, i.e. V = H·S†, which I checked gives V†ZV = Y.
  - Then a CNOT parity ladder and `Rz(2a)`, which equals `exp(-iaZ)`, then uncomputation (`:181-225`).
  - An identity word becomes a scalar `GenericGate` on qubit 0, which keeps the phase (`:185-191`).
  - The second-order step uses the forward plus reversed lists at `c·t/(2·steps)` (`:148-153`).
  - The gate count is preflighted (`:133-143`), then one slice is built and passed to `.power(steps)` (`:154-155`).
  - Only matrices up to 2×2 or 4×4 are built.
- **Callers/runtime:** JVM only.
- **Correctness reference:** tests at 1e-11:
  - `TrotterEvolutionTest#pauliExponentials_matchEveryBasisColumn_forAllWordsUpToThreeQubits`
  - `#singleTerm_matchesClosedForm_forSeveralStepCounts`
  - `#noncommutingHamiltonians_convergeAtExpectedOrder`
  - `#controlledPowers_preserveIdentityPhase_andBothControlBranches`
  - `#budgets_areCheckedBeforeBuildingTheCircuit`
- **Outcome:** Retained.

**G12: ParametricCircuit**
- **Members:** `ParametricGate(String,int[],String...)`, `kind()`, `indexes()`, `params()`; `ParametricCircuit(int,JQAPIConfig,List)`, `bind(Map)`, `bindToSpec(Map)`
- **Owner:** `ParametricCircuit.java:36-134`
- **Internal paths:**
  - Arrays are copied defensively (`:53-54,76-77`).
  - Binding requires exactly the declared keys with finite values (`:112-120`).
  - `bind` goes through `CircuitSpecs.toCircuit`, so each bind rebuilds the spec and then the gates (`:100-102`).
- **Callers/runtime:** JVM only. The spec output can feed the bridge.
- **Correctness reference:** at 1e-12:
  - `ParametricCircuitTest#allGateBindingsMatchExplicitMatricesTopologyAndState`
  - `#missingExtraAndWrongKeysAreRejectedByBothBindingPaths`
  - `#nullAndNonFiniteValuesAreRejectedByBothBindingPaths`
  - `#inputAndAccessorArraysAndGateListCannotMutateTemplate`
- **Outcome:** Retained. The spec round-trip on every bind is an optimization flag: its cost is unknown. To measure it, time `bind` in a loop against `bind` followed by execution.

**G13: Algorithm**
- **Members:** `Algorithm()`, `randomBit()`, `search(List,Function)`, `search(List,Function,JQAPIConfig)`
- **Owner:** `Algorithm.java:22-120`
- **Internal paths:**
  - Qubit count is `32 - nlz(size-1)`, checked against `maxSearchQubits` (`:60-63`).
  - The marked set is computed classically (`:101-113`).
  - Iterations are `round(π/(4θ) - 0.5)` (`:115-119`).
  - Each iteration calls the matrix-free `applyPhaseOracle` and `applyGroverDiffusion`, owned by T006.
  - Up to 10 attempts are made, with an unseeded `SecureRandom` (`QuantumRegister.java:33,69-71`).
- **Callers/runtime:** JVM only. Cost is O(N^1.5) amplitude work per attempt.
- **Correctness reference:**
  - `ConfigLimitsTest$SearchTests#listExceedingSearchQubitsRejected`, `#largeSearchAvoidsDenseOperatorMatrices`.
  - `AlgorithmCoverageTests$SearchEdgeCases#searchSmallValidList`.
  - `QuantumAlgorithmTest#testGroverSearchAlgorithm`.
  - `QuantumAlgorithmTest#testRandomBit`: 10,000 draws, ±2.5 percentage points.
- **Outcome:** Finding F-G4.

##### D. Exclusions
- **`UnitaryOperation$Step`** (6 javap lines) and **`TrotterEvolution$1`** (0 lines): both are non-public types, `UnitaryOperation.java:40` and a synthetic switch map.
- **`PauliString`, `PauliSum`, `Pauli`, `PauliSumJson`** (`observable/`): these are T007's observable types. Trotter only reads `xMask`, `zMask`, `get`, `terms` and `coeff`.
- **`QuantumRegister.applyOperator`, `applyPhaseOracle`, `applyGroverDiffusion` and the `LocalSimulator` dispatch:** these belong to T006 (state preparation and operator application). I cite them only as execution paths.
- **`ComplexMatrix.multiControlledMatrix`, `createIdentityMatrix`, `getData`:** these belong to the complex-math inventory and are cross-referenced from G5 and F-G5.
- **`CircuitSpecs`, `GateKind`, `GateSpec`, `OpenQasmGates`:** these are serialization types. I cite them only to show how the bridge reaches the gates.
- **`JQAPIConfig`:** limits only; it is covered by `ConfigLimitsTest`.

### 4.5 Interchange, JSON and error types (T009)

Entry IDs: V, U.

#### Interchange and mapping into simulation

| Entry | Members | Owner | Internal paths and dispatch conditions | Callers/runtime | Correctness reference | Outcome and reason |
| --- | --- | --- | --- | --- | --- | --- |
| V1 | `CircuitSpecs.toCircuit(CircuitSpec)`, `toCircuit(CircuitSpec, JQAPIConfig)`, `toSpec(Circuit)` | `visualization/CircuitSpecs.java` | One `switch` over `GateKind` (28 cases) builds the gate objects; identity is auto-padded unless conditioned; dense `matrix` cells become a `ComplexMatrix`; config overload carries limits | JVM; bridge `run`/`sample`/`trace`/`expectation` via `JqapiBridge`; Studio via worker | Invocation: `toCircuit` then simulate; input: Bell and parametric specs; expected: same state as the API-built circuit, same angle; rule: amplitude equality at 1e-12; tests `CircuitSpecsToCircuitTest#toCircuit_bell_matchesApiBuilt`, `#toCircuit_parametric_preservesAngle`, `CircuitSpecsToSpecTest` (10 cases), `CircuitSpecRoundTripV2Test#fullValueEqualityAndExecutionSurviveEveryRoundTrip` | Retained as reviewed: mapping is table-driven and covered by golden round-trips; no numerical work beyond copying cells |
| V2 | `CircuitSpec` (constructors, `of`, `migrateV1`, accessors), `LevelSpec`, `GateSpec` (constructors, `of`, `withClassical`, accessors), `ComplexCell`, `GateKind` | `visualization/spec/` | Records with constructor validation (indexes, arity, version); `migrateV1` lifts v1 to v2 without changing meaning | JVM, bridge, Studio (mirrored types in `jqapi-web/src/wasm/types.ts`) | `CircuitSpecRoundTripV2Test#legacySpecsAndMigrationKeepMeaning`, `#rejectsInvalidVersionsReferencesValuesAndPrototypeFields`; rule: value equality and rejection | Retained as reviewed: data carriers; numerical content is copied, not computed |
| V3 | `CircuitSpecJson.toJson`, `fromJson(String)`, `fromJson(String, JQAPIConfig)` | `visualization/spec/CircuitSpecJson.java` | Incremental writer and bounded parser; doubles for parameters and matrix cells | JVM, bridge (every JSON export), Studio save/load and share links | `CircuitSpecJsonTest` (39 cases incl. number grammar and surrogates); rule: exact round-trip of doubles and rejection of invalid grammar | Retained as reviewed: allocation was already reduced in the Java 25 review; no numerical transformation |
| V4 | `OpenQasmParser.parse(String)`, `parse(String, JQAPIConfig)`, `parseProgram(String, JQAPIConfig)`, `OpenQasmSerializer.serialize(CircuitSpec)`, `serialize(CircuitSpec, JQAPIConfig)` | `visualization/openqasm/` | Parser evaluates angle expressions (`pi`, `sin`, `cos`, `tan`, `exp`, `ln`, `sqrt`; `OpenQasmParser.java:254-265`); `OpenQasmGates` maps `u2`, `sdg`, `tdg` to fixed angles (`OpenQasmGates.java:60-62`); serializer reverses the mapping | JVM; bridge `importQasm`, `exportQasm`, `lintQasm`; Studio QASM editor | `OpenQasmInteropTest#importsIndependentStateReferencesAndExportsEquivalentCircuits` (pinned external references, Python 3.12 job), `OpenQasmParserTest#roundTripPreservesSimpleCircuit`, `U3NumericalStabilityTest#boundAndSerializedU3MatchesDecomposition`; rule: state equality at 1e-12 against independent references | Retained as reviewed: angle evaluation is the only numerical logic and is covered by independent references |

#### Shared JSON reader

| Entry | Members | Owner | Internal paths and dispatch conditions | Callers/runtime | Correctness reference | Outcome and reason |
| --- | --- | --- | --- | --- | --- | --- |
| U1 | `JsonParser.parse(String,int)`, `asObject`, `asArray`, `asString`, `asDouble`, `asInt` | `utils/JsonParser.java` | Recursive descent with a nesting limit (`maxDepth`, lines 115, 147); `asDouble` rejects non-finite values (72); `asInt` rejects non-integral or out-of-range values (81-87) | `CircuitSpecJson`, `PauliSumJson`; so every bridge JSON input and Studio load | `CircuitSpecJsonTest` (39 cases incl. `fromJson_invalidNumberGrammar_rejected`), `Issue108PauliSumJsonTest#enforcesResourceLimits`, `#rejectsMalformedOrInvalidObservables`; rule: exact values and typed rejection | Retained as reviewed. Upstream of F-M3: `CircuitSpecJson.mapMatrix` (lines 320-337) already requires a square 2^k matrix with complete rows, so jagged input never reaches `ComplexMatrix` from JSON |

#### Non-mathematical exclusions

| Members | Reason |
| --- | --- |
| `CircuitLinter.lint(...)` (3 overloads), `format`, `CircuitLinter$Diagnostic` and `$Severity` with their accessors | Static diagnostics over circuit structure; no amplitude or matrix arithmetic. Behaviour covered by `CircuitLinterTest` (10 cases). |
| `AsciiCircuitRenderer` (2 constructors, `draw` ×2, `print` ×2) | Text rendering; covered by exact golden output in `AsciiCircuitRendererTest`. |
| `OpenQasmParser$Location`, `$Barrier`, `$Program` accessors and record methods; `OpenQasmParser` lint metadata records | Source positions and parse metadata, not numerical results. |
| `JQApiException`, `JQApiLimitException`, `UnsupportedSpecVersionException` constructors | Error types; their use is checked at each enforcing boundary (plan, boundary control register). |
| Record-generated `toString`, `hashCode`, `equals`, enum `values`/`valueOf` across all packages | Generated by the language; no review content. |

#### Bridge exports and worker operations

| Export / worker op | Core entries reached | Notes |
| --- | --- | --- |
| `run` | V1 → T006 register preparation and gate execution | Budget checks before allocation (`BrowserBudget.check`) |
| `sample`, worker `counts` | V1 → T007 sampling | Work budget scales with shots |
| `trace`, worker `trace` | V1 → `LocalSimulator.execute(OperationListener)` (T007) | Trace-amplitude limit 65,536 |
| `expectation`, `sampleExpectation`, worker `counts` with observable | T007 exact and sampled expectation | Observable term limit 64 |
| `importQasm`, `exportQasm`, `lintQasm`, `lint` | V4, linter (excluded) | Input-size limit before parsing |
| `capabilities`, `main` | none | Policy constants and TeaVM entry point; not mathematical |


## 5. Findings

Each finding follows `Finding` in the data model: ID, entry or Studio journey, source location, callers, observed behavior, concrete impact, evidence, priority and rationale, disposition. One finding may list every affected caller.

Priority scale: **P1** a scientific-correctness defect on a public API; **P2** a correctness or boundary risk with reach, or a performance candidate with broad reach whose cost is still unmeasured; **P3** narrow reach or maintainability. Measured cost is unknown for every finding until section 6. Dispositions are assigned in section 8; until then each finding is `Open`.

| ID | Entry | Summary | Layer reach | Priority | Evidence needed | Disposition |
| --- | --- | --- | --- | --- | --- | --- |
| F-R7 (= F-M5) | R12, M11 | `Qubit(Complex a)` sets β = √(1−a²) instead of √(1−\|a\|²); `new QubitSuperposition(new Complex(0, 0.6))` has squared norm 1.72; the product-state register path accepts it without a norm check. Confirmed in `Qubit.java:31-34` | JVM | P1 | Failing analytic test: norm 1 within 1e-12 | Open |
| F-G2 | G5 | `GenericGate`/`Oracle` and `CircuitSpecs` accept non-unitary matrices; JSON checks shape and finiteness only, so Studio can run `[[1,1],[0,0]]` and get an unnormalized state | JVM, bridge, Studio | P2 | Bridge and JVM run recording the probability total | Open |
| F-O1 | O1–O3 | A draw above the total probability selects the last basis state even when its probability is zero; on the single-qubit path it throws `IllegalStateException` (bridge `SIMULATION_FAILED`). Reachable with a full-vector state normalized only within the accepted 1e-9. Confirmed in `QuantumRegister.java:552-579` | JVM, bridge, Studio | P2 | Deterministic failing test with a draw of `Math.nextDown(1.0)`; rerun the seeded biased fixture | Open |
| F-O2 | O2 | `measureQubitAtIndexes([0,0])` on 2 qubits measures the whole register (`indexes.size() >= size`). Confirmed in `QuantumRegister.java:458` | JVM (gates reject duplicates) | P2 | Test expecting rejection or qubit 1 left in superposition | Open |
| F-R3 | R2, R3 | Product-state constructors do not check array length, nulls or \|α\| ≤ 1 (NaN state for \|α\| > 1); caller's qubits are aliased | JVM | P2 | Characterization tests | Open |
| F-G5 (= F-M9) | G5, M18 | `MultiControlled` builds a dense 2^(c+t) matrix before any limit: `OutOfMemoryError` instead of `JQApiLimitException`, shift overflow at c ≥ 31; `BrowserBudget.work` counts base rows, undercounting up to 128× | JVM, bridge | P2 | Heap use and exception type for c = 10–14; budget comparison. Touches the boundary control register (depth/gates/dense cells, work) | Open |
| F-M1 | M30 | `ComplexVector.tensorProduct` returns `v ⊗ this` against its Javadoc; register code compensates, `JavaQuantumAPITest#testTwoQubitTensor` pins the reversed order | JVM (public API); init path reaches all | P2 | Asymmetric complex pair test | Open |
| F-R1 | R1–R3, M30 | **Historical candidate 1.** Zero, product and real-alpha initialization build n−1 boxed outer products and several O(2^n) arrays; repeated per shot and per Grover attempt | JVM, bridge, Studio | P2 | Section 6: construction time and allocation | Changed (section 8) |
| F-R2 | R6, R9 | **Historical candidate 2.** Two scratch arrays per group in `applyOperatorGroup`; both loops scan every index to find group leaders | JVM, bridge, Studio | P2 | Section 6: per-gate time and allocation, sequential and default | Changed (section 8) |
| F-O4 | O6, O9, O12 | Sampler and expectation costs: per-shot simulator rebuild (overlaps F-R1, F-R4), sampled expectation runs shots × trajectory per term, three passes per partial measurement, boxed exact expectation, bridge evaluates terms twice | JVM, bridge, Studio | P2 | Section 6: sampling workload; Studio counts and observable journey | Open |
| F-G3 | G8–G10 | Per-step dense controlled matrices and per-level `Identity` padding; controlled matrices applied to every group | JVM | P2 | Trotter + `controlled().appendTo` time and allocation, separate from execution | Open |
| F-R4 | R4 | Full-vector initial state is boxed twice and revalidated on every shot | JVM | P3 | Sampling with an initial state, allocation per shot | Open |
| F-R6 | R6 | Per-call setup (offsets, flattened operator, boxed reads, singleton lists) | JVM, bridge | P3 | Same gate harness at n = 4–8 | Open |
| F-R8 | R1–R4, JVM qubit caps | `JQAPIConfig` accepts up to 30 qubits, but the interleaved state needs 2^(n+1) doubles: at 30 qubits the length overflows `int` and construction fails with `NegativeArraySizeException` instead of `JQApiLimitException`. Present before and after F-R1 (`ComplexVector(int)` overflows the same way). Found while implementing F-R1 | JVM, configured above the default 24 | P3 | Test at 30 qubits with an explicit config; decide whether the hard cap is 29 | Open |
| F-R5 | R5 | Deprecated `setRegisterState` checks dimension only (no finite or norm check), unlike R4; untested | JVM | P3 | Characterization test | Open |
| F-G1 | G1, G8 | Validated gate indexes and circuit lists stay mutable after validation | JVM | P3 | Characterization test | Open |
| F-G4 | G13 | With exactly half the items marked, every Grover iteration succeeds with probability 1/2; `searchSmallValidList` fails about once per 1,000 runs (2^-10) | JVM, CI | P3 | Analytic success probability; repeat count | Open |
| F-O3 | O4 | `ConditionPredicate` duplicates the runtime condition check in `LocalSimulator` | JVM | P3 | Existing Issue110 tests | Open |
| F-O5 | bridge | `run` and `sample` repeat the exception-to-code mapping instead of `errorFor` | bridge | P3 | `BridgeCrossCheckTest` codes | Open |
| F-O6 | O4, O5 | Literal 30 repeated instead of `JQAPIConfig.ABSOLUTE_MAX_QUBITS`; misleading classical-bit message; selection cannot be cleared | JVM, bridge | P3 | Existing tests | Open |
| F-O7 | O1 | `getResult()` returns the live internal array | JVM | P3 | Characterization test | Open |
| F-S1 | S4 | Timeline shows only the first target's outcome for multi-target measurements | Studio | P3 | Vitest or e2e on a 2-target measurement | Open |
| F-M2 | M28 | `dotProduct` has no dimension check (silent truncation or AIOOBE) | JVM, no production caller | P3 | Rejection test | Open |
| F-M3 | M14, M15 | `ComplexMatrix` construction does not validate shape; reduced from medium after confirming the JSON reader validates shape (U1) | JVM | P3 | Rejection test for direct Java calls | Open |
| F-M4 | M10 | `Complex.sqrt` overflows for extreme finite inputs | JVM | P3 | √(MAX) relative 1e-15 | Open |
| F-M6 | M31 | `factorize` uses floating log2 and string bit extraction | JVM | P3 | Exact bit-count test; allocation profile | Open |
| F-M7 | M34, M35 | `toBinary` mask wraps beyond 32 bits; string-based bit extraction | JVM | P3 | Existing equivalence test | Open |
| F-M8 | M33 | `Utils.round` throws on NaN/∞ and allocates a `BigDecimal` per call | JVM | P3 | Decide non-finite behaviour; test | Open |
| F-M10 | M19 | `ComplexMatrix.getEntry` has no bounds check; out-of-range column aliases the next row | JVM | P3 | Rejection test | Open |
| F-M11 | M25 | Boxing reads back −0.0 as +0.0, which changes `sqrt` branch selection | JVM | P3 | Document or round-trip test | Open |
| F-S2 | S2, S3 (T019) | "Re-run trajectory" called `stopWork` and bumped the `revision` that also guards counts, so a reseed silently dropped a pending Run or QASM import/export; Re-run stays enabled during a Run | Studio | P2 | e2e: Run, then Re-run, then counts must appear | Fixed (section 8) |
| F-S3 | S1, V2 (T019) | `isCircuitSpec` accepted a level with two multi-qubit gates of one kind; the canvas drew every gate but `toSpec` kept only the first pair per kind, so simulation, export and save silently dropped or merged gates | Studio | P1 | Vitest: such a level is rejected; mixed kinds round-trip | Fixed (section 8) |
| F-V1 | V2, V3 (T020) | `GateSpec` accepted a `MEASUREMENT` or `RESET` with controls, parameters, a matrix or no target; `CircuitSpecs.build` dropped them, so the bridge measured unconditionally while `exportQasm` refused the same spec | JVM, bridge | P2 | Java and bridge regression with a controlled measurement | Fixed (section 8) |
| F-V4 | V2, V3 (T020) | The same silent drop for controls on single-qubit kinds (H, X, …) and parameters on non-parametric kinds; Studio's own guard rejects them, direct bridge and Java callers do not | JVM, bridge | P2 | Bridge regression with `H` plus a control | Open (outside the selection) |
| F-S4 | S1 (T019) | Malformed JSON shows the browser's raw `SyntaxError` text instead of a localized message (`App.tsx` `loadFile` catch) | Studio | P3 | e2e in Italian loading `not json` | Open |
| F-S5 | S2 (T019) | Re-run then Cancel keeps the previous trajectory on screen while the seed label shows the new seed (`cancelWork` does not clear `live`) | Studio | P3 | e2e | Open |
| F-S6 | S1–S3 (T019) | The global `error` stores an already localized string, so switching language leaves the current alert in the old language; `liveError` already stores a code | Studio | P3 | e2e: trigger an error, switch language | Open |
| F-O8 | O1, O2 (T020) | `calculateCollapsedIndex(int)` returns a 0/1 outcome, not an index (private; its overload does return an index) | JVM | P3 | Rename only; `QuantumMeasurementTest` covers behaviour | Open |
| F-O9 | O2 (T020) | `measureQubitAtIndexes` switches to a full-register `measure()` when every qubit is listed: one draw instead of n, so seeded traces differ between one gate measuring all qubits and n single measurements (distributions equal) | JVM, bridge, Studio | P3 | Seeded trace comparison | Open |
| F-O10 | O1–O3 (T020) | `getResult()` is documented as available after `measure()`, but partial measurements also write it, `reset` and gates never clear it, and it returns the internal array | JVM | P3 | Unit test after `reset` | Open |
| F-V2 | V1 (T020) | `Circuit.java:68` ("Stored measurement needs one qubit") is unreachable: a classical destination exists only through `Measurement.into`, which builds one index | JVM | P3 | None needed | Open (harmless) |

### Finding details

The detail cards below are the reviewers' records, kept verbatim apart from heading levels; where the index above revises a priority (F-M3, F-O1, F-O2) the index governs.

#### From Complex math and `utils.Utils` (T005)

##### C. Candidate findings

Measured cost is **unknown** for every finding: no benchmark was run.

**F-M1 (M30). tensorProduct reverses operand order. Priority: medium.**
- **Location:** CV:132-136.
- **Callers:** QR:524, 535, 546 (zero-state init reaches Studio through the bridge via LocalSimulator.java:51/72).
- **Observed:** `output.setEntry(c * rows + r, outer.getEntry(r, c))`, so `a.tensorProduct(b) = b ⊗ a`. The Javadoc (CV:125) says "tensor product of this vector with vector". `kroneckerProduct` uses the natural order (CM:132).
- **Impact:**
  - QR compensates by calling `q_i.tensorProduct(acc)`, so the register keeps q0 as MSB and simulation is correct.
  - A direct JVM caller silently gets reversed qubit order, which is a correctness risk.
  - JavaQuantumAPITest#testTwoQubitTensor locks the reversed behaviour in.
  - Each call allocates a dense boxed outer product (`Complex[rows][cols]`, a flat `double[]`, plus boxing in getEntry) before copying. That runs n−1 times per register init, the allocation candidate from research §2.
- **Evidence needed:** an asymmetric complex pair test, e.g. (1,0)⊗(1/√2, i/√2) → index 1 = i/√2 (1e-12). Then measure register-init allocation per research §2.
- **Rationale for medium:** the public method misleads callers and sits on every register-init path.

**F-M2 (M28). dotProduct does not check dimensions. Priority: low.**
- **Location:** CV:95-101.
- **Callers:** none in production (tests only).
- **Observed:** a shorter `this` silently truncates (probe: [1]·[1,1] = 1). A longer `this` throws AIOOBE rather than IAE. `innerProduct` does check (CV:113-114).
- **Impact:** a silently wrong result for direct JVM callers.
- **Evidence needed:** a test that dimension mismatch throws IAE.
- **Rationale for low:** JVM-only, and there is no production caller.

**F-M3 (M14/M15). The private ComplexMatrix constructor does not validate shape. Priority: medium.**
- **Location:** CM:19-30.
- **Callers:** CircuitSpecs.java:138-152 (user JSON through the bridge), Constants, UnitaryOperation, TrotterEvolution, gates.
- **Observed:** `this.cols = values[0].length`.
  - Jagged rows longer than row 0 are silently truncated (probe: {{1},{1,i}} → 2×1, the i is dropped).
  - Shorter rows, an empty array, or createIdentityMatrix(0) throw AIOOBE.
  - Null entries throw NPE. There is no finite-value check.
  - The Javadoc says "wrapping" (CM:48), but the method copies.
- **Impact:** data can be lost silently, and malformed input fails with untyped exceptions at an input boundary that Studio reaches.
- **Evidence needed:** whether the CircuitSpec JSON reader already rejects jagged, empty or non-finite matrices. That is outside this scope, so this is **Deferred** until checked.
- **Rationale for medium:** it sits on the bridge input boundary. Drop to low if the upstream reader validates.

**F-M4 (M10). sqrt overflows for extreme finite inputs. Priority: low.**
- **Location:** C:107.
- **Callers:** sqrt1z, factorize (inputs in [0,1]).
- **Observed:** `(Math.abs(real) + abs()) / 2.0` overflows. Probe: √(MAX + 0i) = (Infinity, 0), where about 1.34e154 is expected. The Javadoc (C:6-9) restricts the method to finite inputs, and this input is finite.
- **Impact:** wrong results only for extreme direct calls.
- **Evidence needed:** analytic test √(MAX) relative 1e-15. Halving each term first is the usual fix.
- **Rationale for low:** current callers stay in [0,1].

**F-M5 (M11, cross-reference to the quantum inventory). Qubit(Complex) uses sqrt1z for normalisation, which is only right for real a. Priority: medium.**
- **Location:** Qubit.java:31-33.
- **Callers:** public QubitSuperposition(Complex) (QubitSuperposition.java:17), which can feed QuantumRegister(size, Qubit[]). That path has no norm check, unlike the full-vector constructor at QR:184-188.
- **Observed:** `b = a.sqrt1z()` computes √(1−a²) rather than √(1−|a|²). Probe: a = 0.5+0.5i gives |a|²+|b|² = 1.618.
- **Impact:** a public constructor silently produces an unnormalised state.
- **Evidence needed:** test QubitSuperposition(new Complex(0, 1/√2)) → norm 1 within 1e-12 (expected to fail now). Then confirm the register path accepts the unnormalised qubit.
- **Rationale for medium:** wrong physics from a public API, though JVM-only.

**F-M6 (M31). factorize: log2 rounding, empty input, and string-based cost. Priority: low.**
- **Location:** CV:149, 159.
- **Callers:** QR:237 (getQubitRegisterState), JVM-only.
- **Observed:**
  - `(int) Math.ceil(Math.log(n)/Math.log(2))` gives 30 for n = 2^29 (probe: 29.000000000000004), which adds a phantom qubit and shifts the bit mapping.
  - n = 0 throws NegativeArraySizeException.
  - Non-power-of-two input is accepted.
  - Every amplitude and qubit allocates a String (O(2^n·n²) character work), plus boxing in getEntry/add/setEntry, plus a full getData copy.
- **Impact:** a wrong qubit count is only reachable if maxQubits is raised to 29 or more, which is memory-impractical. Allocation is heavy on a JVM accessor.
- **Evidence needed:** test with exact `Integer.numberOfTrailingZeros`, plus an allocation profile of getQubitRegisterState at 20 qubits.
- **Rationale for low:** not on the simulation or bridge path.

**F-M7 (M34/M35). Utils.toBinary mask wraps and bit extraction goes through strings. Priority: low.**
- **Location:** U:36, U:48-50.
- **Callers:** only factorize.
- **Observed:** for length > 32, `1 << i` wraps (probe: toBinary(1,33) = "1000…0001"). A negative length gives "". bitAtIndex builds a String just to read one bit. BitExtractionEquivalenceTest already shows a shift-mask equivalent.
- **Impact:** wrong bits only beyond 32, which is unreachable (cap 30). The main cost is allocation, through F-M6.
- **Evidence needed:** the existing equivalence test is enough for a replacement.
- **Rationale for low:** single internal caller.

**F-M8 (M33). Utils.round rejects NaN/Inf and allocates a BigDecimal per call. Priority: low.**
- **Location:** U:24.
- **Callers:** Qubit.equals (eight calls per comparison), QubitSuperposition probabilities.
- **Observed:** `new BigDecimal(Double.toString(value))` throws NumberFormatException for NaN or ±Inf (probe).
- **Impact:** Qubit.equals or the probability getters throw on non-finite amplitudes. There is also per-call allocation.
- **Evidence needed:** decide the intended non-finite behaviour, and add a test with a NaN amplitude.
- **Rationale for low:** JVM-only convenience path.

**F-M9 (M18). multiControlledMatrix has an unchecked shift and no upper bound. Priority: low.**
- **Location:** CM:105-111.
- **Callers:** MultiControlled, reached from CircuitSpecs, so it reaches Studio through the bridge.
- **Observed:**
  - `int d = (1 << numControls) * uDim` wraps for numControls ≥ 31 (probe: AIOOBE instead of IAE).
  - A null `u` throws NPE.
  - It builds a dense boxed d×d matrix, which is then flattened.
- **Impact:** an untyped failure, and O(d²) allocation for large control counts. The bridge budget of ≤ 8 qubits bounds d to 256.
- **Evidence needed:** a test that numControls = 31 throws IAE, plus a test with a complex U (S gate).
- **Rationale for low:** input is bounded upstream on the bridge.

**F-M10 (M19). ComplexMatrix.getEntry has no bounds check and aliases rows. Priority: low.**
- **Location:** CM:146-147.
- **Callers:** applyOperator, CircuitSpecs, UnitaryOperation (all in range).
- **Observed:** with `flat = row * cols + column`, getEntry(0,2) on a 2×2 returns entry (1,0) (probe: returned i).
- **Impact:** a direct caller with an out-of-range column silently reads the wrong element.
- **Evidence needed:** a test that an out-of-range column throws.
- **Rationale for low:** no production caller passes out-of-range indexes.

**F-M11 (M25, M20, M26). Boxing drops the sign of zero. Priority: low.**
- **Location:** CV:216-223 and CM:251-258 (the same logic in QR:665-668).
- **Observed:** `re == 0.0 && im == 0.0` returns Complex.ZERO, so stored (−0.0, 0) reads back as +0.0 (probe). sqrt's branch depends on the sign of the imaginary zero: √(−4−0i) = −2i but √(−4+0i) = 2i.
- **Impact:** the stored and read-back values differ, which is not documented. No production consumer is affected.
- **Evidence needed:** document the behaviour, or add a test that setEntry/getEntry round-trips the sign.
- **Rationale for low:** no production consumer depends on the sign of zero.

**Allocation flags (no finding opened, no production hot path):** operate (CM:187), kron (CM:76-80), innerProduct and dotProduct (boxing per element, CV:99/118). Of these, only innerProduct reaches Studio through the bridge, once per norm check in Expectation.java:141.

#### From State preparation and gate execution (T006)

##### C. Candidate findings

All measured costs below are **unknown**. Every finding still needs a baseline measurement.

**F-R1 (R1, R2, R3; historical candidate 1): zero, product and real-alpha initialization builds intermediate tensor vectors**
- **Location:** QR:520-528 for zero, and QR:530-550 for product and real-alpha.
- **Callers:** every zero-state simulator construction: CS per shot, `Algorithm.search` per attempt, all bridge runs.
- **Observed:**
  ```java
  registerStateToUpdate = new QubitZero().getValue().tensorProduct(registerStateToUpdate);
  ```
  Each step allocates an outer product of boxed `Complex[rows][cols]`, filled with `new Complex` via multiply (CV:78-82). It is copied into a matrix array (ComplexMatrix:19-25), then into an output vector (CV:131). Finally `toInterleaved` builds a boxed `Complex[2^n]` and the final array (QR:641-649).
- **Impact:** a primitive state of 2^(n+1) doubles is reached through about 2^(n+1) transient `Complex` objects and several O(2^n) arrays. Peak heap at large n is a multiple of the final state, an estimate from reading the code, not a measurement. The cost repeats on every shot.
- **Evidence needed:**
  - Allocated bytes per operation and time for `new QuantumRegister(n, JQAPIConfig.sequential(n))` at n = 8, 16, 20, 24, measured in isolation.
  - `CircuitSampler.sample` on a small circuit with many shots.
  - The bridge `sample` export at 8 qubits.
- **Guardrails:** a direct initializer must keep `getInput()` semantics, and the product and alpha paths need separate characterization. The R2 analytic test should be added first.
- **Suggested priority:** P2. It sits on the hot per-shot path, but at the bridge's 8 qubits the size is small.

**F-R2 (R6/R9; historical candidate 2): scratch arrays allocated per group**
- **Location:** QR:409-410, `double[] localRe = new double[localDimension]; double[] localIm = new double[localDimension];`.
- **Reach:** every group of every `applyOperator` call, on the inline loop (354) and through executor callbacks (349-350). That covers LocalSimulator.step, CircuitSampler shots (× shots), the bridge, `reset`'s X gate and the initial H layer of `Algorithm.search`.
- **Bypasses:** `applyPhaseOracle`, `applyGroverDiffusion`, measurement.
- **Impact:** 2^(n−k) pairs of small arrays per gate. Because the array length is not a compile-time constant, escape analysis may not remove them.
- **Related:** both loops scan all `dimension` indices only to find the 2^(n−k) group leaders (QR:352-356, POE:31-35, SOE:15-19).
- **Evidence needed:**
  - Gate-only harness on an existing register: H on q0 and non-adjacent CNOT(0, n−1), at n = 16 and 20.
  - Run with the sequential path, the default auto-threshold path, and an explicit pool.
  - Report allocated bytes per gate and time, then repeat with a LocalSimulator workload.
- **Guardrails:** a candidate may hoist the scratch arrays only on the sequential path. Executor tasks need their own buffers. Keep bit-for-bit equality, as checked by `QuantumRegisterParallelTest`.
- **Suggested priority:** P2, pending measurement.

**F-R3 (R2, R3): no validation of product-state input**
- **Location:** QR:78-86, 93-101, 530-550; QB:27.
- **Observed:** for the `Qubit[]` overload there is no check of `qubits.length` against size. A shorter array throws `ArrayIndexOutOfBoundsException` and extra entries are silently ignored. A null array or null element throws `NullPointerException`. The register keeps the caller's mutable Qubit objects (532), and `getInput` exposes the internal array (512). For the alpha overloads, |α|>1 gives β = NaN (`Math.sqrt(1-Math.pow(alpha, 2))`), so the register silently holds NaN.
- **Impact:** direct Java callers get a NaN or wrong-size state, or a non-domain exception. LocalSimulator only guards the length.
- **Evidence needed:** characterization tests only; no performance workload.
- **Suggested priority:** P2. This is a correctness risk at a public boundary.

**F-R4 (R4): full-vector path boxes and revalidates on every shot**
- **Location:** QR:183-186 (`initialState.getEntry(i)` boxes), QR:642 (`getData()` boxes again), CS:58-60.
- **Observed:** CircuitSampler rebuilds the simulator each shot, so norm validation and two boxing passes repeat `shots` times for an input that never changes.
- **Evidence needed:** `CircuitSampler.sample(circuit, options, state)` at n = 10–16 with 1,000 or more shots, measuring allocated bytes and time per shot.
- **Guardrails:** the input must still be copied independently for each shot, and rejection behavior must not change.
- **Suggested priority:** P3, JVM only.

**F-R5 (R5): deprecated `setRegisterState` bypasses the R4 safeguards**
- **Location:** QR:249-254.
- **Observed:** checks the dimension only. There is no null, finite or norm check, so a non-normalized or NaN state is accepted. There is no test.
- **Impact:** inconsistent with R4 (1e-9 norm check) on a public setter that is deprecated but still callable.
- **Evidence needed:** a characterization test.
- **Suggested priority:** P3.

**F-R6 (R6): per-call setup cost**
- **Location:**
  - `offsets`, `opRe`, `opIm`, `opNonZero` (QR:313, 327-329).
  - Boxed `getEntry` per matrix entry (QR:332).
  - On the parallel path, a lambda plus a stream and a `ForkJoinTask` (QR:349, POE:31-37).
  - A new `singletonList` per index (LS:157).
- **Impact:** about O(4^k) per call, likely negligible beside O(2^n) work, but it repeats per gate per shot at small n (bridge).
- **Evidence needed:** separate it from F-R2 in the same gate harness at n = 4–8.
- **Suggested priority:** P3, likely Retained after measurement.

**F-R7 (R12): `QubitSuperposition(Complex)` produces non-normalized states for non-real input**
- **Location:** QB:31-34. `b = a.sqrt1z()` computes √(1−a²), not √(1−|a|²).
- **Observed:** for a = 0.6i, |a|²+|b|² = 0.36 + 1.36 = 1.72. There is no validation, and R2 propagates the state into the register without a norm check, which biases sampling.
- **Related:** the `QS(ComplexVector)` norm tolerance is about 5e-3 (QS:40), against 1e-9 in R4. `equals` is based on rounding and `hashCode` is constant (QB:54-79).
- **Evidence needed:** analytic test, `new QubitSuperposition(new Complex(0, 0.6))` should have norm 1 within 1e-12. It fails today, by reading the code.
- **Suggested priority:** P1. This is a scientific-correctness defect on a public constructor.

#### From Readout, observables and Studio results (T007)

##### C. Candidate findings (measured cost unknown for all)

**F-O1 (O1, O2, O3): a random draw just below 1 can pick an impossible outcome or crash.**
- **Where:** `QuantumRegister.java:556-562`, `:578`, `:594-596`.
- **Callers:** every measurement and reset path, the samplers, bridge run/trace/sample.
- **Behaviour:** the full-register scan keeps going "while (random >= 0 && j < lastIndex)", so a draw above the total probability lands on the last index even when that bin has zero probability. In the single-qubit path, `random < zeroProbability ? 0 : 1` picks the empty branch, which then throws "collapsed to a zero-probability branch".
- **Reproducer:** a 1-qubit full-vector state with amplitude √(1−5e-10) passes validation (tolerance 1e-9, `QuantumRegister.java:187`). Add `withRandomSource(() -> () -> Math.nextDown(1.0))`. `CircuitSampler.sample` then counts every shot in impossible bin 1. On 2 qubits, a partial measurement throws `IllegalStateException`, which the bridge reports as `SIMULATION_FAILED`.
- **Impact:** breaks the contract that impossible bins have zero counts. With real random sources the per-shot rate is about the norm deficit (≤ 1e-9).
- **Evidence and workload:** a failing regression test for both paths; then rerun the biased fixture with seed 112 to confirm the seeded counts do not change.
- **Priority:** low–medium. It is reproducible deterministically, but rare in practice.

**F-O2 (O2): duplicate indexes measure the whole register.**
- **Where:** `QuantumRegister.java:458`.
- **Callers:** direct JVM calls only. The gate path is protected because `Gate` rejects duplicate indexes (`quantum/gates/Gate.java:23-24,60`).
- **Behaviour:** `measureQubitAtIndexes(List.of(0,0))` on a 2-qubit register meets `indexes.size() >= size` and calls `measure()`, collapsing qubit 1 as well.
- **Impact:** a silently wrong post-measurement state.
- **Evidence:** a test on (|00⟩+|01⟩)/√2 expecting rejection, or qubit 1 left in superposition.
- **Priority:** low–medium (correctness issue, JVM-only reach).

**F-O3 (O4): two implementations of condition evaluation.**
- **Where:** `classical/ConditionPredicate.java:12-16` duplicates `LocalSimulator.java:142-143`.
- **Callers:** `ConditionPredicate` is used only by `Issue110ConditionalCircuitTest.java:52`.
- **Impact:** the public predicate and the runtime can drift apart.
- **Evidence:** characterise with the existing Issue110 tests.
- **Priority:** low (maintainability).

**F-O4 (O6, O9, O12, O2): performance candidates. Flagged only; not decided.**
- **(a) Per-shot work in the sampler:** each shot builds a new simulator, rebuilds the zero state through a chain of tensor products (`QuantumRegister.java:520-528`) or re-validates and copies the full vector (`QuantumRegister.java:175-195`), and allocates n Qubit objects then compares them with `equals` (`QuantumRegister.java:442-445`, `CircuitSampler.java:69-72`).
- **(b) Sampled expectation:** each term runs shots × a full trajectory (`ExpectationSampler.java:99-104`), and a throwaway register is built just to validate the initial state (`ExpectationSampler.java:73`).
- **(c) Partial measurement:** three O(2ⁿ) passes per measured qubit (`QuantumRegister.java:565-609`).
- **(d) Exact expectation:** two boxed `Complex` objects per amplitude per term (`Expectation.java:118-119`, via `math/ComplexVector.java:42-43`), plus the bridge evaluates every term twice (`JqapiBridge.java:378-386`).
- **What would measure them:** allocation profiling (JFR or `-prof gc`) on the bounded independent-shots workload (`docs/benchmarks/README.md`) at 10,000 shots for n = 2, 12 and 20; scaling with the number of terms; the Studio counts-plus-observable run in `jqapi-web/benchmarks/studio.mjs`.
- **Priority:** (a) has the widest reach (JVM sampling, Studio counts, sampled expectation); the rest are unknown until measured. This overlaps the register-initialisation candidate in `research.md` §2.

**F-O5 (bridge): duplicated error mapping.** `run` and `sample` repeat the exception-to-code mapping inline (`JqapiBridge.java:217-225`, `344-352`) instead of using `errorFor` (`JqapiBridge.java:462-468`). Evidence: `BridgeCrossCheckTest#sample_preservesInvalidSpecAndResourceLimitCodes`. Priority: low.

**F-O6 (O4, O5): hard-coded limit and a misleading message.**
- The value 30 is repeated at `classical/Condition.java:6`, `gates/Measurement.java:21`, `SamplingOptions.java:53,60` and `SamplingResult.java:47` instead of using `JQAPIConfig.ABSOLUTE_MAX_QUBITS` (`JQAPIConfig.java:47`).
- An invalid classical-bit selection reports "Measured qubits must be nonempty…" (`SamplingOptions.java:117`).
- `withClassicalBits()` cannot clear an existing selection, because an empty array is rejected.
- Priority: low.

**F-O7 (O1): `getResult()` hands out the internal array.**
- `QuantumRegister.java:516-518` returns the live mutable array. Its entries are null until a measurement, and stale after a reset or later gates.
- `LocalSimulator.java:147` and `CircuitSampler.java:69` depend on its contents.
- By contrast, `SamplingResult` copies its arrays.
- Priority: low.

**F-S1 (S4): multi-qubit measurements show one outcome.** For a legacy measurement on several qubits, the Timeline reports the outcome and probability of `targets[0]` only (`Timeline.tsx:17-19`), although line 30 lists all targets. Evidence: a Vitest or e2e test on a 2-target measurement. Priority: low (display only).

#### From Gates, circuits and algorithms (T008)

##### C. Candidate findings

**F-G1 (G1, G8): validated gate and circuit state stays mutable**
- **Location:** `Gate.java:28,39-41`; `Circuit.java:98-101,113-115`; `CircuitLevel.java:40-47`.
- **Callers:** all Java builders.
- **Observed:** `this.indexes = Arrays.asList(idxs)` aliases the caller's array. `getIndexes().set(...)` is allowed: `UnitaryOperationTest.java:223` does it, and `UnitaryOperation.java:290` notes "Gate.getIndexes() is a mutable list".
- **Impact:** edits after validation break the rule that no qubit is used twice in a level, and they also reach the renderers. Register target checks (`QuantumRegister.java:288-298`) still stop corruption, but only mid-run, after earlier gates have already changed the state.
- **Evidence needed:** a characterization test that mutates indexes after `addLevel`, then executes and exports. No performance workload applies.
- **Priority:** P3. This is a maintainability issue with no numerical error.

**F-G2 (G5): matrix-supplied gates are not checked for unitarity or arity**
- **Location:** `GenericGate.java:12-13`, `Oracle.java:12-13`, `CircuitSpecs.java:138-152`.
- **Callers:** the bridge `run` path (`JqapiBridge.java:201` and others) and Studio's GENERIC/ORACLE (`App.tsx:46`).
- **Observed:** the docs promise a unitary ("Every gate wraps a unitary", `docs/api/gates.md:3`). Only `UnitaryOperation.of` enforces it (`:311`). A wrongly sized matrix surfaces only at execution (`QuantumRegister.java:303-304`).
- **Impact:** a Studio user can enter `[[1,1],[0,0]]` and get an unnormalized state. How measurement behaves on such a state is T007's to characterize.
- **Evidence needed:** a bridge call and a JVM `LocalSimulator` run with that matrix, recording the probability total. Correctness only.
- **Priority:** P2. Users can reach it directly from the browser.

**F-G3 (G8, G9, G10): appending and padding allocate per step**
- **Location:** `UnitaryOperation.java:264-276`; `MultiControlled.java:19`; `Circuit.java:134-135`; `Identity.java:13`; `LocalSimulator.java:159`.
- **Callers:** Trotter consumers, phase estimation (`docs/manual/examples.md:494`, `UnitaryOperationTest#phaseEstimation_acceptsEntangledComplexEigenstate`), Qft.
- **Observed:**
  - Every controlled step rebuilds its dense `2^(c+t)` matrix, even when `power` repeated the same `u` (`:189-191`).
  - Every idle qubit on every level gets a new `Identity` with its own new matrix.
  - The dense controlled matrix is then applied to every group of amplitudes, rather than only to the branch where the control is active.
  - Up to 2^20 steps are allowed, with supports up to 256×256.
- **Impact:** potentially large allocation and wasted work for long evolutions on wide circuits. **Measured cost: unknown.**
- **Workload to measure:** on the JVM, default and sequential configs. Time and allocation for `TrotterEvolution.firstOrder` (transverse Ising, n = 12–20, steps = 100–1000) followed by `.controlled().appendTo`, measured separately from `LocalSimulator.execute`; and the same for `controlledPower(2^j)` with j ≤ 10.
- **Priority:** P2, pending measurement.

**F-G4 (G13): Grover search can fail when exactly half the states are marked**
- **Location:** `Algorithm.java:73,78-98,115-119`.
- **Callers:** public `search`.
- **Observed:** when the marked fraction is exactly 1/2, θ = π/4, so `sin²((2r+1)π/4) = 1/2` for every iteration count. Ten attempts then fail with probability 2^-10 ≈ 9.8e-4, and the method throws "did not converge", even though the marked indexes are already known (`:69`).
- **Impact:** `AlgorithmCoverageTests$SearchEdgeCases#searchSmallValidList` (`:80-85`: two elements, one match, unseeded randomness) should fail about once in 1,000 CI runs. The behaviour matches the documented `@throws` (`:51`), but callers will find it surprising.
- **Evidence needed:** the analytic success probability per marked fraction, plus a repeat-run count of that test. Not a performance issue.
- **Priority:** P3.

**F-G5 (G5): `MultiControlled` has no size limit**
- **Location:** `ComplexMatrix.java:105-106`; `MultiControlled.java:17-22`.
- **Callers:** Java API, `CircuitSpecs.java:116`.
- **Observed:** `int d = (1 << numControls) * uDim; new Complex[d][d]` runs before any `JQAPIConfig` limit. On the JVM, 23 controls under the default `maxQubits` of 24 needs 2^48 entries. The result is an `OutOfMemoryError` instead of `JQApiLimitException`, and `1 << c` overflows when c ≥ 31.
- **Bridge:** bounded by `MAX_QUBITS=8`, but `BrowserBudget.work` counts the base `u` rows rather than the `2^(c+t)` dense rows (`BrowserBudget.java:49`), so it undercounts this work by up to 128×.
- **Evidence needed:** construct `MultiControlled(PAULI_X, c, …)` for c = 10–14 and record heap use and the exception type. **Measured cost: unknown.**
- **Priority:** P2. This is a resource-safety gap at a public boundary.

### Caller traces (T019–T021)

**Studio edit, import and late reply (T019).**
- *Stale success.* One worker per job (`client.ts:7-35`) with a `settled` latch that ignores replies after cancel or deadline (`client.ts:16-19`). App tokens guard publication: `revision` for the trace (`App.tsx:193,199`), job identity for counts (`App.tsx:301` after F-S2), `transferRevision` for import and export, a `current` flag plus `version` for lint. Every edit and successful import runs `syncModel` → `stopWork`, which cancels trace, counts and transfer jobs and invalidates every token. No path lets a late success replace a newer circuit or its results; the defect was the reverse, F-S2.
- *Owners.* Cancellation: `App` (`stopWork`, effect cleanups). Deadline: the client (`client.ts:31`, 5,000 ms, `TIMEOUT`). Display publication: `App` (`live`, `sampled`, `observableOutcome`); panels only render. Localized messages: `App` (`liveError` keeps a code; the global `error` keeps a localized string, F-S6).
- *Import.* File import checks size (`App.tsx:340`), then QASM through the worker (Java parser and `BrowserBudget`) or JSON through `isUnsupportedCircuitSpec` and `isCircuitSpec` (`App.tsx:357-358`); `CircuitModel.fromSpec` repeats both guards (`circuit.ts:195-196`). A failed import leaves canvas, jobs and results unchanged (`qasm-budget.spec.ts`, `bell.spec.ts:140`). Shared links are read once on mount and ignored when invalid (`specFromHash`, `App.tsx:51-62`), a documented choice (`App.tsx:178`), not a finding.
- *Repeated decisions.* Representability runs at three entry points (`specFromHash`, `loadFile`, `editableQasmSpec`) through the same two guards: one policy, no change. The QASM size cap runs in `App` (`:340`, early feedback) and in `BrowserBudget.input` (the control for direct bridge callers): both stay.
- *Found.* F-S2 and F-S3 (defects), F-S4 to F-S6 (minor).

**Bridge measurement (T020).**
- *Path.* `JqapiBridge.run`/`trace`/`sample` → `parseSpec` → `BrowserBudget.input` → `CircuitSpecJson.fromJson` (`mapGate`, `mapIndexes`: range and duplicates) → `GateSpec`, `CircuitSpec` → `BrowserBudget.check` → `CircuitSpecs.toCircuit` (`Measurement` or `Measurement.into`) → `LocalSimulator.execute` → `QuantumRegister.measureQubitAtIndexes` → classical write at `LocalSimulator.java:147`. `sample` reruns the circuit per shot (`CircuitSampler.java:58-61`) and folds q0 and c0 as most significant (`:65`, `:71-73`). The MSB convention agrees across bridge JSON, `CircuitSpec`, `LocalSimulator` and `QuantumRegister`.
- *Repeated checks, classified.* Classical-bit range and count (`GateSpec`, `CircuitSpec`, `Circuit`), duplicate targets (`CircuitSpecJson`, `Gate`, `CircuitLevel`), qubit range (`CircuitSpecJson`, `Circuit`, `QuantumRegister`) and classical re-validation (`LocalSimulator` constructors and `execute`, `CircuitSampler`) protect independent public Java entry points and stay. Bridge-specific: shot counts (`INVALID_SHOT_COUNT`), `BrowserBudget.work`, and the classical-bit bound in `BrowserBudget.check`, unreachable today because the bridge's 8-qubit configuration rejects first; kept as a cheap guard. Direct bridge callers keep every protection. Because every `Gate` rejects duplicate indexes, F-O2 is reachable only through direct `measureQubitAtIndexes` calls.
- *Not a finding.* `isUnitary` treats every `ConditionalGate`, a conditional identity included, as non-unitary, so `expectation` returns `NON_UNITARY_CIRCUIT`; this is the documented rule that exact expectation rejects classical control.
- *Found.* F-V1 (defect) and its wider form F-V4; F-O8 to F-O10 and F-V2 (names, paths, dead branch).

**Selection (T021).** On 2026-12-18 the maintainer chose to fix the three defects in this review: F-S2, F-S3 and F-V1. Each names its caller, its owner before and after, the benefit and the distinguishing test in section 8. The other findings keep the dispositions in the index. Register rows touched: F-S3, *Studio import representability*; F-V1, *Measurement and reset shape* (row added to the plan before the edit); F-S2, none, explained under [Changes that touch no control](plan.md#changes-that-touch-no-control).

## 6. Baseline measurements and ranking (T010)

**Measured revision.** `0769e87741acfe831836b567345e21d6a1ce75a2`: baseline `982aa72` plus the test-only harness `ReviewCandidateBenchmark`. `git diff 982aa72 0769e87 -- src/main jqapi-wasm/src/main` is empty, so the measured production code is the baseline. Working tree `clean` (spec folder excluded, per the quickstart).

**Harnesses.** The existing `MemoryLimitBenchmark --baseline` and `QuantumRegisterHotLoopBenchmark --baseline`, plus [`ReviewCandidateBenchmark`](../../src/test/java/org/aitan/jqapi/benchmark/ReviewCandidateBenchmark.java), added because the existing harnesses omit the constructor in isolation, an allocation metric and the default (parallel above 65,536 amplitudes) configuration. It reports the median bytes allocated by all Java threads per operation (`ThreadMXBean.getTotalThreadAllocatedBytes`), 20 warmups, 30 repetitions. Its output repeats the shared CSV header from `BenchmarkSupport.environment` before its own header; the second header describes the rows.

**Environment.** JDK 25.0.3, `-Xms256m -Xmx1g`, Apple M2 8 cores 24 GiB, macOS 27.3, two sessions in fresh processes, run back to back on an idle machine.

**Raw output.** [`session-20261218T141148Z`](evidence/0769e87741acfe831836b567345e21d6a1ce75a2/session-20261218T141148Z/) and [`session-20261218T141224Z`](evidence/0769e87741acfe831836b567345e21d6a1ce75a2/session-20261218T141224Z/), one file per harness with metadata and every sample.

### Results (medians, session 1 / session 2)

| Workload (20 qubits unless noted) | Config | Median ms | Allocated per operation | State vector |
| --- | --- | --- | --- | --- |
| Zero-register construction | sequential | 30.7 / 33.1 | 163,587,200 B (9.75× state) | 16,777,216 B |
| Zero-register construction | default | 29.7 / 27.5 | 163,583,040 B | 16,777,216 B |
| H on q0, existing register | sequential | 6.39 / 6.64 | 33,554,728 B (2.0× state) | 16,777,216 B |
| H on q0, existing register | default | 2.08 / 2.12 | 33,557,256 B | 16,777,216 B |
| CNOT(0, 19), existing register | sequential | 6.05 / 5.62 | 25,166,200 B (1.5× state) | 16,777,216 B |
| CNOT(0, 19), existing register | default | 1.87 / 2.05 | 25,168,728 B | 16,777,216 B |
| H-all, X, H-all including construction | sequential | 292.8 / 278.2 | 1,539,386,832 B | 16,777,216 B |
| H-all, X, H-all including construction | default | 138.7 / 145.8 | 1,539,483,672 B | 16,777,216 B |
| Sample H-all, 1,000 shots, 8 qubits, seed 112 | sequential | 18.5 / 20.3 | 114,528,376 B (114.5 KB per shot) | 4,096 B |
| Sample H-all, 1,000 shots, 8 qubits, seed 112 | default | 18.6 / 18.9 | 114,528,376 B | 4,096 B |

Existing harnesses, same sessions: H on q0 sequential 7.15 / 6.99 ms; CNOT 6.14 / 5.77 ms; `MemoryLimitBenchmark` H-all-X-H-all 137.3 / 128.4 ms; Grover 12 qubits 1.08 / 1.04 ms; sampling 1,000 shots at 8 qubits 13.1 / 12.3 ms. Heap-pool peak sums are in the raw files; they are not a live peak and are not used below.

**Interpretation.**

- **Allocation is exact and explained.** H allocates 2^19 groups × two `double[2]` scratch arrays × 32 B = 33,554,432 B; CNOT allocates 2^18 × two `double[4]` × 48 B = 25,165,824 B. The circuit's 1.54 GB is 41 gates (40 H, 1 X) × 33.55 MB = 1.376 GB plus one construction (163.6 MB): per-group scratch is **89 %** of the circuit's allocation and construction 11 %. Escape analysis does not remove the scratch arrays on JDK 25.
- **Construction costs about five sequential gates.** 28–33 ms against 6.4 ms per H at 20 qubits, and is not parallelized under the default configuration.
- **Sampling at the bridge's size repeats both costs per shot.** At 8 qubits each shot allocates about 114.5 KB for a 4 KB state: construction plus eight H gates' scratch.
- **Uncertainty.** Timing medians differ by up to 8 % between sessions; allocation is identical. The sequential H-all-X-H-all median in `ReviewCandidateBenchmark` (278–293 ms) is about twice `MemoryLimitBenchmark`'s (128–137 ms) for the same work and configuration; the cause (warmup count, GC under 1.5 GB per operation in a 1 GiB heap, or ordering in the process) is not established, so that row's time is not used for ranking. Gate-level times agree across both harnesses.
- **Studio (measured later).** After the browser install, `benchmark:studio` and `benchmark:browser` were run on `0cced11`, whose module is byte-identical to the baseline's (SHA-256 prefix `060b53bcdead`), as the baseline side of section 7.3; its numbers are there.

### Ranking

Correctness findings rank by risk; performance findings by measured consumer cost and reach. Studio cost was unmeasured when this ranking was made; section 7.3 later measured it for F-R1 and F-R2.

| Rank | Finding | Basis |
| --- | --- | --- |
| 1 | F-R7 | P1 scientific-correctness defect on a public constructor; no measurement needed |
| 2 | F-R2 (historical candidate 2) | Measured: 2× state-size allocation per one-qubit gate, 89 % of circuit allocation; every runtime. Time effect of removing it is unknown until a candidate is compared |
| 3 | F-R1 (historical candidate 1) | Measured: 9.75× state-size allocation and about five gates' time per construction; repeated per shot and per Grover attempt; every runtime |
| 4 | F-O4(a) | Measured through the sampling workload: 114.5 KB per shot at 8 qubits, the sum of F-R1 and F-R2 per shot; Studio counts reach it through the bridge |
| 5 | F-G2, F-O1, F-G5, F-O2, F-R3, F-M1 | P2 correctness or boundary risks; characterization tests, not timing |
| 6 | Remaining P3 findings | Narrow reach or maintainability |

### Deferred new findings

| Finding | Why deferred | Missing evidence |
| --- | --- | --- |
| F-G3 | JVM only, no bridge or Studio caller | Trotter `firstOrder` + `controlled().appendTo` workload at 12–20 qubits, time and allocation separate from execution |
| F-O4(b–d) | Secondary to F-O4(a), which shares F-R1 and F-R2 | Sampled-expectation scaling with terms; exact-expectation boxing at 20 qubits; Studio observable journey |
| F-R4 | JVM only (the bridge never passes an initial state) | Sampling with an initial state, allocation per shot |
| F-R6 | Expected O(4^k) beside O(2^n) work | Same gate harness at 4–8 qubits |
| F-M6, F-M7, F-M8 | Allocation on JVM accessors off the simulation path | Allocation profile of `getQubitRegisterState` at 20 qubits |
| F-G5 | A resource-safety defect, fixed by a limit rather than optimized | Heap and exception type at 10–14 controls (characterization, section 8) |

### Entry outcomes

Every inventory entry in section 4 carries its outcome and reason: retained as reviewed, a linked finding, or deferred with the missing evidence above.


## 7. Comparisons (T014–T017)

Candidates are taken one at a time, in ranked order, from the findings measured in section 6 (T011). Correctness findings (F-R7, F-G2, F-O1 and the other P2 defects) are not optimization candidates: they change behaviour, so they are left for the ranked remaining work in section 9 rather than fixed inside this review.

### 7.1 F-R2 — per-group operator scratch (historical candidate 2)

**Frozen workload (T011)**, per [data-model.md](data-model.md) `Workload`:

| Field | Value |
| --- | --- |
| Consumer entry point | `QuantumRegister.applyOperator(ComplexMatrix, List<Integer>)`, the default two-argument call used by `LocalSimulator` for every gate, and through it `LocalSimulator.execute()` and `CircuitSampler.sample` |
| Fixture/parameters and size | H on q0 and CNOT(0, 19) on an existing 20-qubit register; H-all, X, H-all on 20 qubits including construction; H-all on 8 qubits sampled 1,000 times with seed 112 |
| Execution mode | `JQAPIConfig.sequential(24)` (the bridge's mode and the default below 65,536 amplitudes) and `JQAPIConfig.getDefault()` (executor at 20 qubits) as the control that must not change |
| Setup included or excluded | Gate rows exclude construction; circuit and sampling rows include it |
| Metric and units | Median elapsed ms per operation; median bytes allocated by all Java threads per operation |

**Independent reference.** `ScientificReferenceTest#analyticComplexBellStateAndNonAdjacentQubitOrder` (1e-12) and exact sequential/parallel parity in `QuantumRegisterParallelTest`.

**Characterization added first (T012–T013, commit `0cced11`)**, passing on the baseline before the edit:
- `QuantumRegisterOperatorValidationTest#defaultCallAppliesValidTargetsAndRejectsDuplicatesWithoutChangingState`: the default call applies H on q0 (amplitudes 0 and 2 equal √½ within 1e-15) and rejects targets `[0, 0]` leaving every amplitude bit-identical.
- `QuantumRegisterParallelTest#simultaneousSequentialCallsOnIndependentRegistersMatchTheReference`: eight registers driven concurrently on four threads match a single-threaded reference exactly.

**Boundary controls touched (principle VII).** Row *Operator targets* of the [boundary control register](plan.md#boundary-control-register): the change sits in the method that enforces it, after validation. Valid case (H on q0) and negative case (duplicate targets with an unchanged snapshot) pass on the baseline `0cced11` and on the candidate `4c0d973`. No other row applies: the change allocates less and adds no input, limit or policy.

**Candidate (T015, commit `4c0d973`).** The sequential loop allocates one scratch pair per call and passes it to every group; the executor path still allocates a pair per group, because its groups can run concurrently. Validation, operator flattening, arithmetic order and the executor contract are unchanged. Full core suite on the candidate: 543 tests, 0 failures.

**Comparison (T014, T016–T017)**, per [data-model.md](data-model.md) `Comparison`:

| Field | Value |
| --- | --- |
| Finding and workload | F-R2; the frozen workload above, plus the compiled bridge in Node |
| Baseline and candidate revisions | `0cced117e8fa8911ebc07c67b7a8c054e5d970be` and `4c0d973c0ba0e9c32f7f308dcf83b13415424dba` |
| Patch identity | `git diff 0cced11 4c0d973`: `QuantumRegister.java` only, 11 insertions and 7 deletions |
| Harness identity | `ReviewCandidateBenchmark`, `QuantumRegisterHotLoopBenchmark --baseline`, `MemoryLimitBenchmark --baseline` at the same test sources (the two revisions differ only in production code); bridge: a Node script importing each revision's TeaVM `jqapi.js` and timing `run` and `sample` on an 8-qubit H, CNOT ladder, H circuit |
| Runtime/tool versions | JDK 25.0.3; TeaVM 0.15 (JDK 25); Node v24.14.1 |
| Machine | Apple M2, 8 cores, 24 GiB, macOS 27.3, idle |
| Heap/flags | `-Xms256m -Xmx1g`; Node defaults |
| Warmup/repetitions | Harness defaults (20/30, 50/200, 3/7); bridge 20/30 |
| Random policy | JVM sampling seed 112; bridge `sample` uses the bridge's unseeded source (timing only) |
| Raw samples per process | Three alternating rounds per revision in fresh processes: `evidence/<revision>/session-*-round{1,2,3}/`, one file per harness plus `bridge-node.json` (module SHA-256 recorded in the file) |
| Linked correctness check | Full core suite 543/543; the T012–T013 cases above; `ScientificReferenceTest` (1e-12); exact sequential/parallel parity; bridge module 30/30 tests including `BridgeCrossCheckTest` (compiled JS against the JVM) and `BridgeBudgetQasmTest`; Studio Vitest 76/76 with the rebuilt module |

Results: median per round, baseline → candidate (three rounds each).

| Workload | Config | Median ms | Allocated per operation |
| --- | --- | --- | --- |
| H on q0, 20 qubits (`ReviewCandidateBenchmark`) | sequential | 6.75, 6.41, 6.35 → 5.77, 5.30, 5.88 | 33,554,728 B → 360 B |
| H on q0, 20 qubits (`QuantumRegisterHotLoopBenchmark`) | sequential | 6.41, 6.65, 6.81 → 5.45, 5.82, 5.82 | not measured by this harness |
| CNOT(0, 19), 20 qubits (`ReviewCandidateBenchmark`) | sequential | 5.77, 6.26, 5.63 → 5.73, 5.66, 5.85 | 25,166,200 B → 472 B |
| CNOT(0, 19), 20 qubits (`QuantumRegisterHotLoopBenchmark`) | sequential | 6.90, 5.89, 5.81 → 5.37, 5.80, 5.80 | not measured |
| H-all, X, H-all incl. construction (`ReviewCandidateBenchmark`) | sequential | 298.1, 300.5, 278.7 → 234.4, 235.3, 228.6 | 1,539,386,832 B → 163,657,744 B |
| H-all, X, H-all incl. construction (`MemoryLimitBenchmark`) | sequential | 123.9, 121.7, 124.3 → 115.5, 127.4, 123.8 | not measured |
| Sample 8 qubits, 1,000 shots (`ReviewCandidateBenchmark`) | sequential | 18.8, 20.2, 18.4 → 15.3, 16.4, 17.2 | 114,528,376 B → 49,504,376 B |
| Sample 8 qubits, 1,000 shots (`ReviewCandidateBenchmark`) | default | 18.0, 18.5, 18.8 → 14.9, 16.1, 15.1 | 114,528,376 B → 49,504,376 B |
| Sample 8 qubits, 1,000 shots (`MemoryLimitBenchmark`) | sequential | 11.7, 10.9, 11.2 → 11.4, 11.4, 15.7 | not measured |
| H on q0, 20 qubits (control: executor path) | default | 2.44, 2.18, 2.62 → 2.27, 2.22, 2.50 | 33,557,256 B → 33,557,256 B |
| Zero-register construction (control: unchanged code) | sequential | 28.6, 28.1, 28.4 → 32.2, 31.6, 29.6 | 163,587,200 B → 163,587,200 B |
| Bridge `run`, 8 qubits (Node) | sequential (bridge) | 1.061, 1.099, 0.994 → 0.845, 0.755, 0.816 | not available in Node |
| Bridge `sample`, 8 qubits, 1,000 shots (Node) | sequential (bridge) | 388.1, 364.0, 363.6 → 130.4, 121.0, 124.5 | not available in Node |

**Effect.**
- *Allocation (deterministic):* per sequential gate from 2× the state size to under 500 B; the 20-qubit circuit from 1.54 GB to 164 MB (what remains is construction, F-R1); sampling at 8 qubits from 114.5 KB to 49.5 KB per shot.
- *JVM time:* H on q0 improves about 10–15 % with non-overlapping round ranges in two harnesses. CNOT, the circuit and sampling under `MemoryLimitBenchmark` are within variation; `ReviewCandidateBenchmark` shows the circuit −20 % and sampling −15 to −17 %.
- *Bridge (Node):* `run` −23 %, `sample` about 3× faster, with non-overlapping rounds. JavaScript pays far more per small typed array than the JVM.
- *Executor path:* unchanged allocation and time within variation, as intended.

**Uncertainty.** The unchanged construction row moved +4 to +13 % between revisions, which bounds the process-to-process drift on this machine. That drift slowed the candidate side, against every claimed gain, so it can hide a gain but not create one: the H gain of 10–15 % is a conservative estimate. A JVM time effect in the same direction as the drift and below its size is not claimed. The two harnesses still disagree on absolute circuit and sampling times for the same work (section 6); only within-harness pairs are compared. The bridge rows were measured in Node, not in Chromium, and attribute the bridge only.

**Studio.** Measured in Chromium in section 7.3: the heavier Studio counts jobs improve about 33–35 % and direct bridge sampling about 25 %, beyond the same-module control; the 1,000-shot job's gain is inside it.

### 7.2 F-R1 — zero-register initialization (historical candidate 1)

**Frozen workload (T011).** Consumer entry point: `new QuantumRegister(int, JQAPIConfig)` and its delegates, reached by `LocalSimulator(Circuit)` for every run, by `CircuitSampler.sample` once per shot and by `Algorithm.search` once per attempt. Fixture: construction alone at 20 qubits (setup is the workload); the 20-qubit H-all, X, H-all circuit including construction; 8-qubit sampling, 1,000 shots, seed 112. Execution modes: sequential and default. Metrics: median ms and median bytes allocated per operation. Independent reference: the exact zero state and the analytic asymmetric product below.

**Characterization added first (T012, commit `609aa84`)**, passing on the baseline before the edit, in `QuantumRegisterTest`:
- `#zeroRegisterIsExactlyBasisZeroWithZeroInputs`: at 1, 3 and 10 qubits amplitude 0 is exactly 1, every other amplitude exactly 0, and `getInput()` returns one `QubitZero` per qubit.
- `#asymmetricComplexProductPutsQubitZeroInTheMostSignificantBit`: q0 = (1, i)/√2 and q1 = (0.6, 0.8) give the analytic amplitudes within 1e-12, and `getInput()` returns the caller's qubits.
- `#fullVectorIsCopiedAndHasNoPerQubitInput`: mutating the source after construction leaves the register unchanged, and `getInput()` throws.

**Boundary controls touched.** Row *JVM qubit caps*: the change runs after `validateSize` in the constructors that enforce it. Valid case (registers of 1 to 10 qubits; `ConfigLimitsTest` small sizes) and negative cases (one qubit above the default, a configured value above the hard cap, size 0 and negative sizes; `ConfigLimitsTest`, 39 cases) pass on `609aa84` and `6101b11`. The overflow at 30 qubits is pre-existing and recorded as F-R8.

**Candidate (T015, commit `6101b11`).** `initializeQuantumRegister()` allocates `double[2 << size]` and sets amplitude 0 to 1.0, then stores one `QubitZero` per qubit as before. The product and real-alpha paths, the full-vector path and validation are unchanged. Full core suite: 546 tests, 0 failures.

**Comparison (T014, T016–T017).** Same fields as 7.1, except: baseline `609aa8468faee32178577964926712241d9fa694`, candidate `6101b115e27a97195056f7af4480fb0fc5cfb5d2`; patch `git diff 609aa84 6101b11` touches `QuantumRegister.java` only (4 insertions, 5 deletions); bridge modules SHA-256 prefixes `9cc3cccfdedd36c2` (baseline, identical to the 7.1 candidate) and `9225e56dd691b36b`; bridge module 30/30 tests and Studio Vitest 76/76 with the rebuilt module. Raw data: `evidence/<revision>/session-*-round{1,2,3}/`.

| Workload | Config | Median ms (three rounds each) | Allocated per operation |
| --- | --- | --- | --- |
| Zero-register construction, 20 qubits | sequential | 34.46, 32.20, 31.85 → 0.21, 0.24, 0.21 | 163,587,200 B → 16,781,160 B |
| Zero-register construction, 20 qubits | default | 30.74, 29.67, 30.62 → 0.21, 0.23, 0.20 | 163,583,040 B → 16,779,400 B |
| H-all, X, H-all incl. construction (`ReviewCandidateBenchmark`) | sequential | 229.4, 236.0, 215.9 → 231.6, 197.5, 202.1 | 163,657,744 B → 16,851,704 B |
| H-all, X, H-all incl. construction (`ReviewCandidateBenchmark`) | default | 145.7, 150.3, 148.9 → 111.1, 101.5, 103.0 | 1,539,483,672 B → 1,392,684,008 B |
| H-all, X, H-all incl. construction (`MemoryLimitBenchmark`) | sequential | 123.4, 131.9, 124.2 → 137.1, 138.6, 119.2 | not measured |
| Sample 8 qubits, 1,000 shots (`ReviewCandidateBenchmark`) | sequential | 16.01, 15.74, 14.89 → 12.61, 11.81, 10.80 | 49,504,376 B → 13,000,680 B |
| Sample 8 qubits, 1,000 shots (`ReviewCandidateBenchmark`) | default | 15.76, 15.30, 15.90 → 12.21, 12.39, 11.50 | 49,504,376 B → 11,976,680 B |
| Sample 8 qubits, 1,000 shots (`MemoryLimitBenchmark`) | sequential | 11.37, 10.97, 12.53 → 11.47, 8.47, 9.10 | not measured |
| Grover, 12 qubits (`MemoryLimitBenchmark`) | sequential | 1.20, 0.90, 1.00 → 0.95, 0.84, 0.83 | not measured |
| H on q0, existing register (control) | sequential | 5.58, 5.75, 5.71 → 5.60, 5.81, 5.46 | 360 B → 360 B |
| Bridge `run`, 8 qubits (Node) | bridge | 0.75, 0.73, 0.74 → 0.79, 0.67, 0.74 | not available |
| Bridge `sample`, 8 qubits, 1,000 shots (Node) | bridge | 120.7, 120.4, 122.6 → 97.6, 98.6, 101.0 | not available |

**Effect.** Construction is about 150 times faster and allocates its state size plus the input qubits instead of 9.75 times the state. Sampling at the bridge's size improves about 22 % on the JVM and 18 % in the compiled bridge, with non-overlapping rounds; per-shot allocation drops from 49.5 KB to 12–13 KB. The 20-qubit circuit improves 30 % under the default configuration; under the sequential configuration both harnesses show overlapping rounds, so no time effect is claimed there. Gate rows are unchanged, as expected.

**Uncertainty.** As in 7.1; the median allocation for sampling differs by 1 KB per shot between configurations within the same revision, which is GC and TLAB noise, not a scheduling effect. **Studio:** section 7.3; in Chromium the F-R1 effect alone is not separable from run-to-run variation.

### 7.3 Studio journey in Chromium (both candidates)

**Comparison (T014, T016–T017).** Same fields as 7.1, except:

| Field | Value |
| --- | --- |
| Revisions (each with its committed module and a clean tree) | `0cced117e8fa8911ebc07c67b7a8c054e5d970be` (module `060b53bcdead`, identical to baseline `982aa72`); `f1d2ff75e37632c5a6699f5eb8b115803981edd7` (F-R2: production code of `4c0d973` plus its rebuilt module `9cc3cccfdedd`); `609aa8468faee32178577964926712241d9fa694` (F-R1 baseline, same module bytes as `f1d2ff7`, so the pair is also a same-module control); `b9a1b6457834599ff899644562b91cdaa118ed68` (F-R1: production code of `6101b11` plus its module `9225e56dd691`) |
| Why documentation commits | The rebuilt module was committed with each disposition, so `4c0d973` and `6101b11` still carry the previous module. `git diff 4c0d973 f1d2ff7` and `git diff 6101b11 b9a1b64` are empty under `src/` and `jqapi-wasm/src/` |
| Harness identity | `npm run benchmark:studio` (the actual Studio worker client served by Vite, a fresh module worker per job; includes worker start, module load, TeaVM, JSON and structured clone; excludes React rendering) and `npm run benchmark:browser` (direct module calls in a page) |
| Runtime/tool versions | Chrome for Testing headless shell 153.0.8010.12 (Playwright 1.63.0); Node v24.14.1 |
| Warmup/repetitions | 3/7 per job, the harness defaults |
| Order | Three rounds; within each round the four revisions in the order above, each in a fresh browser |
| Raw samples | `evidence/<revision>/studio-*-round{1,2,3}/studio.json` and `bridge.json`; each records the commit, `workingTree: clean` and the module SHA-256 |
| Linked correctness check | Each sample fails the run unless the job succeeds; trace jobs check the frame count. Studio Vitest 76/76 on both module rebuilds (7.1, 7.2) |

Results: median ms per round (three rounds per revision).

| Workload | `0cced11` | `f1d2ff7` (F-R2) | `609aa84` (control) | `b9a1b64` (F-R1) |
| --- | --- | --- | --- | --- |
| Studio trace, 8 qubits, 9 gates | 45, 63, 49 | 51, 60, 54 | 58, 92, 47 | 68, 44, 52 |
| Studio trace, 255 gates (output boundary) | 93, 124, 112 | 122, 121, 100 | 103, 96, 99 | 116, 92, 120 |
| Studio counts, 8 qubits, 1,000 shots | 261, 276, 275 | 235, 253, 190 | 200, 189, 188 | 198, 186, 189 |
| Studio counts, exact plus sampled | 431, 385, 406 | 275, 280, 250 | 287, 261, 253 | 252, 235, 258 |
| Studio counts near the work budget | 1378, 1268, 1320 | 883, 918, 822 | 862, 856, 894 | 850, 765, 773 |
| Bridge `run`, 8 qubits (browser) | 3.1, 2.8, 2.6 | 3.6, 3.0, 3.4 | 2.8, 3.0, 2.6 | 2.9, 2.9, 2.6 |
| Bridge `sample`, 8 qubits, 1,000 shots (browser) | 139.6, 144.9, 134.4 | 97.1, 107.9, 119.9 | 94.0, 88.2, 93.7 | 82.6, 79.9, 86.1 |

**Effect.**
- *F-R2* (`0cced11` → `f1d2ff7`): the counting jobs, which rebuild and sample a register per shot, improve with non-overlapping rounds and beyond the same-module control below: exact plus sampled by about 35 %, near the work budget by about 33 %; direct bridge sampling by about 25 %. The 1,000-shot job also has non-overlapping rounds, but its gain of about 15 % is inside the control's spread and is not claimed. Trace jobs and bridge `run` are within variation.
- *Same-module control* (`f1d2ff7` and `609aa84`, identical module bytes): rows differ by up to about 20 % (bridge sampling 97–120 against 88–94 ms; the 9-gate trace up to 92 ms). This bounds browser drift on this machine; smaller effects are not claimed.
- *F-R1* (`609aa84` → `b9a1b64`): counting and sampling rows move 5–10 %, inside the control's spread, so no Studio effect is claimed for F-R1 alone. Its evidence remains the JVM and Node rows in 7.2. No row regresses beyond variation.
- *Both* (`0cced11` → `b9a1b64`): Studio counting jobs finish about 30–40 % faster and direct bridge sampling about 40 % faster.

**Uncertainty.** One machine; headless shell; timings include worker start and module load, which neither candidate touches. The browser bridge reports a sampled heap estimate only (`performance.memory`), whose differences are within its noise; no browser memory claim is made.

## 8. Dispositions (T018, T024)

### F-R2 — Changed

| Field | Value |
| --- | --- |
| Decision | **Changed** |
| Rationale | The finding's cost is allocation, and the reduction is deterministic and reproducible on every run (2× state size per sequential gate to under 500 B). Time is neutral to better on the JVM and markedly better in the compiled bridge. Scientific, parity, isolation and boundary checks pass; the executor path is untouched, so the default JVM configuration above 65,536 amplitudes behaves exactly as before |
| Supporting checks/comparisons | Section 7.1 comparison and correctness list; Studio in Chromium (7.3); boundary row *Operator targets* valid and negative cases on both revisions |
| Resulting owner or revision | `QuantumRegister.applyOperator` (sequential branch) and `applyOperatorGroup`, commit `4c0d973`; rebuilt `jqapi-web/src/wasm/jqapi.js` from that revision |
| Remaining limitation and priority | Executor tasks still allocate per group (P3; measure separately if parallel allocation matters) |

**Documentation (principle VIII).** No public or protected member was added, changed or removed: the edited method is private, and its comment now states the scratch contract. README triggers: none (no installation, CLI, dependency or default-behaviour change). Updated: `CHANGELOG.md` (user-visible speed-up in Studio sampling), `docs/java-25-review.md` (outcome of historical candidate 2) and `docs/benchmarks/README.md` (the harness added in T010). Javadoc check on `4c0d973`: exit 0, 361 warnings, identical to the baseline; the four in `QuantumRegister.java` (lines 214, 219, 509, 519) are on getters the change does not touch ([output](evidence/4c0d973c0ba0e9c32f7f308dcf83b13415424dba/javadoc.txt)). An earlier record of 100 warnings was the `javadoc` default cap (`-Xmaxwarns`); the evidence now holds the uncapped output.


### F-R1 — Changed (zero state)

| Field | Value |
| --- | --- |
| Decision | **Changed** |
| Rationale | Reproducible reductions far beyond variation in the finding's cost (construction time and allocation), carried through to sampling on the JVM and in the bridge. The exact zero state and per-qubit inputs are unchanged; limits are enforced before the new allocation |
| Supporting checks/comparisons | Sections 7.2 and 7.3 (Studio effect within browser variation, no regression); `QuantumRegisterTest` initialization cases; `ConfigLimitsTest` (row *JVM qubit caps*) on both revisions |
| Resulting owner or revision | `QuantumRegister.initializeQuantumRegister()`, commit `6101b11`; rebuilt `jqapi-web/src/wasm/jqapi.js` from that revision |
| Remaining limitation and priority | Product and real-alpha constructors keep the boxed tensor path (P3; they are JVM-only and carry F-R3 and F-M1, which should be settled before optimizing them). 30-qubit overflow, F-R8 (P3) |

**Documentation (principle VIII).** No public or protected member changed. README triggers: none. Updated `CHANGELOG.md` (one entry now covers both register changes), `docs/java-25-review.md` (outcome of historical candidate 1). Javadoc check on `6101b11`: exit 0, 361 warnings, identical to the baseline, none on the changed member ([output](evidence/6101b115e27a97195056f7af4480fb0fc5cfb5d2/javadoc.txt)).

### F-S2 — Changed (Re-run keeps other work)

| Field | Value |
| --- | --- |
| Decision | **Changed**, commit `358c753` |
| Responsibility before | `rerun` called `stopWork`, cancelling trace, counts and transfers, and bumped `revision`, which the counts guard also read. A reseed during a Run or a QASM import dropped it with no message, and Re-run stayed enabled during a Run |
| Responsibility after | `rerun` bumps `revision` and the seed only; the trace effect's cleanup cancels the old trace. Counts are guarded by job identity (`countsJob.current !== job`), and `stopWork` clears `countsJob`, so edits, imports and Cancel still drop late counts. Counts do not depend on the seed, so keeping them is correct |
| Regression observed | e2e `qasm-budget.spec.ts` "re-running the trajectory keeps a pending Run and publishes its counts" failed before the fix (Run re-enabled, no counts, no alert) and passes after Convergence T028 adds "editing during a pending Run drops its counts and keeps the edited circuit", which exercises the job-identity guard that replaced the `revision` check: it passes, and fails (a `CANCELLED` alert from the obsolete job) when `stopWork` no longer clears `countsJob` |
| Supporting checks | Studio lint (the 3 earlier warnings), Vitest 76/76, e2e 29/29: cancellation, deadline recovery, pending-import cancellation, failed imports, localized errors and v2 save/load included |
| Boundary rows | None; see [Changes that touch no control](plan.md#changes-that-touch-no-control). The *Studio deadline* row (`client.test.ts`) passed in Vitest before and after |
| Remaining limitation | F-S5 (seed label after Re-run and Cancel), P3 |

**Documentation.** `CHANGELOG.md` (Fixed). No Java member changed; README triggers: none, because documented features and defaults are unchanged.

### F-S3 — Changed (reject levels one editor column cannot hold)

| Field | Value |
| --- | --- |
| Decision | **Changed**, commit `65e38e6` |
| Responsibility before | `isCircuitSpec` accepted a level holding two multi-qubit gates of one kind. `placeGate` drew every cell, but `toSpec` emits one control and target pair per kind and column, so simulation, export and save dropped gates, and two MCX gates merged their controls |
| Responsibility after | `isCircuitSpec`, the shared import guard, rejects such a level (`MULTI_CONTROLLED` with a phase matrix counts as its own kind, as on the canvas). File import, shared links, `CircuitModel.fromSpec` and the QASM editable check inherit the rule; the user sees `INVALID_CIRCUIT_SPEC` and the canvas is unchanged |
| Regression observed | `circuit.test.ts` "rejects a level with two multi-qubit gates of one kind…" failed before (`expected true to be false`) and passes after; it also checks that different kinds share a column and round-trip |
| Supporting checks | Vitest 77/77, build, e2e 29/29 |
| Boundary rows | *Studio import representability*: valid supported v2 load and round-trips (`bell.spec.ts`, `live-state.test.ts`) and negative invalid or over-budget imports (`qasm-budget.spec.ts`, `bell.spec.ts:140`), before and after. The policy narrows; nothing broadens |
| Compatibility | Studio never saves such a level, and QASM import puts one gate per level. Only hand-written or third-party JSON is affected, and it was already being altered silently |
| Remaining limitation | Splitting such gates across columns instead of rejecting them (P3, if a need appears) |

**Documentation.** `CHANGELOG.md` (Fixed); the guard's comment lists the new rule. README triggers: none.

### F-V1 — Changed (measurement and reset shape)

| Field | Value |
| --- | --- |
| Decision | **Changed**, commit `1be4bf1` |
| Responsibility before | `GateSpec` forbade controls only together with a classical destination. Controls, parameters and matrices on `MEASUREMENT` or `RESET` were dropped by `CircuitSpecs.build`, so `{"kind":"MEASUREMENT","targets":[0],"controls":[1]}` measured q0 unconditionally, `trace` echoed the controls, and only `exportQasm` refused the spec. An empty target list built a no-op |
| Responsibility after | The `GateSpec` compact constructor, the shape owner shared by Java, JSON and bridge callers, rejects them. The bridge returns `INVALID_CIRCUIT_SPEC`, and `run` and `exportQasm` agree |
| Regression observed | `CircuitSpecRoundTripV2Test#measurementAndResetRejectOperandsTheyWouldSilentlyDrop` failed before ("MEASUREMENT controls ==> Expected IllegalArgumentException"); `BridgeCrossCheckTest#measurementWithDroppedOperandsIsRejectedLikeJvm` failed before on the JVM bridge (`ok:true` with amplitudes). Both pass after, the bridge test also on the compiled module in Node |
| Supporting checks | Core 547/547 with the JaCoCo check; bridge 31/31 on the rebuilt module; Studio Vitest 77/77, build and e2e 29/29 with the copied module |
| Boundary rows | *Measurement and reset shape* (new): valid single-target measurement succeeds and the negative controlled measurement returns `INVALID_CIRCUIT_SPEC`, on the JVM bridge and compiled module. The other bridge rows (`BridgeBudgetQasmTest`, 5/5) passed before and after |
| Compatibility | `CircuitSpecs.toSpec`, Studio's `toSpec` and the QASM parser never emit such operands; multi-target measurements remain valid |
| Remaining limitation | F-V4, the same silent drop on single-qubit and non-parametric kinds (P2) |

**Documentation.** Javadoc of the `GateSpec` record (now documents `classicalTarget` and `condition`) and of its compact constructor (`@throws`); `docs/api/visualization.md` (`GateSpec` row); `CHANGELOG.md` (Fixed). README triggers: none. Javadoc check on `1be4bf1`: exit 0, 359 warnings against 361 at the baseline; none on the touched members, and 7 remain on untouched `GateSpec` members ([output](evidence/1be4bf1edfcf4ec28e5a9a83e3ee71605419fbb3/javadoc.txt)).


## 9. Verification (T025–T027)

### 9.1 Verification matrix (T025)

Revision `61e0e7df0142475798a119653cfcb48648bc5e49`, the last commit with code or test changes; later commits touch only this folder. Local run on the machine in section 1, following [build.yml](../../.github/workflows/build.yml) and [web.yml](../../.github/workflows/web.yml). Summary and raw replay: [`evidence/61e0e7d…/final-verification/`](evidence/61e0e7df0142475798a119653cfcb48648bc5e49/final-verification/summary.txt).

| Command or CI job | Affected boundary | Default configuration | Expected and observed outcome | Status |
| --- | --- | --- | --- | --- |
| `mvn -B clean install` (CI `build`: `mvn -B verify`) | Operator targets, JVM qubit caps, Measurement and reset shape (Java side) | Library defaults; tests set their own `JQAPIConfig` where a row needs it | All tests pass and the four JaCoCo gates hold at 80 %: 547 tests, 0 failures, 0 skipped; instructions 96.4 %, branches 91.2 %, lines 96.0 %, methods 96.2 % | Passed |
| OpenQASM interop, Java side (CI `openqasm-interop`: `mvn -B test -Dtest='OpenQasm*'`) | QASM import and export | Defaults | `OpenQasmInteropTest` 4, `OpenQasmValidationTest` 38, `OpenQasmRegressionTest` 55, `OpenQasmParserTest` 5: all pass (inside the run above) | Passed |
| OpenQASM external parser validation (CI `openqasm-interop`: `src/test/python/openqasm_interop.py`) | QASM export | — | Needs the Python packages in `requirements-openqasm.txt`, not installed locally; downloading them was not requested | Unexecuted locally (runs in the PR's CI) |
| CircuitSpec round-trips and renderer fixtures (inside the core run) | Interchange paths touched by F-V1 | Defaults | `CircuitSpecRoundTripV2Test` 6, `CircuitSpecJsonTest` 60, `CircuitSpecDtoTest` 5, `CircuitSpecsToCircuitTest` 2, `AsciiCircuitRendererTest` 7, `QuantumRegisterGoldenMasterTest` 24, `ScientificReferenceTest` 7: all pass, fixtures exact | Passed |
| `mvn -f jqapi-wasm/pom.xml -B clean package` on JDK 25 (CI `web`, bridge step) | Browser qubits and classical bits, input size, depth, work, observables, Measurement and reset shape (bridge side) | `BrowserBudget` defaults | 31 tests, 0 skipped, so the Node cross-checks ran (`BridgeCrossCheckTest` 20, `BridgeBudgetQasmTest` 5, `BridgeExpectationTest` 6). The rebuilt `jqapi.js` is byte-identical to the committed module | Passed |
| `npm run lint` (CI `web`) | — | — | Exit 0 with the 3 warnings present at the baseline (`App.tsx`: two ref reads in render, one `setState` in an effect) | Passed |
| `npm run test` (CI `web`) | Studio deadline, Studio import representability | Studio defaults | 77 tests in 10 files pass | Passed |
| `npm run build` (CI `web`) | — | — | Exit 0; the existing chunk-size notice only | Passed |
| `npm run test:e2e`, Chromium 153 headless (CI `web`) | Studio deadline, Studio import representability, job publication | Studio defaults | 29 tests pass, including cancellation, deadline recovery, failed imports, localized errors, v2 save/load and the F-S2 regression | Passed |

### 9.2 Scans and per-change links (T026)

No dependency manifest, lockfile or workflow changed between `982aa72` and this branch (`pom.xml`, `jqapi-wasm/pom.xml`, `jqapi-web/package*.json`, `.github/`). Results that depend only on them therefore equal `main`'s. CodeQL, Gitleaks, OSV-Scanner, Socket, OWASP Dependency-Check, SonarCloud, actionlint and zizmor run only in GitHub Actions; none is installed locally.

| Scan | Applies because | Local result | PR |
| --- | --- | --- | --- |
| CodeQL (Java) | Java production code changed (`QuantumRegister`, `GateSpec`) | Not run locally | Pending the PR's run; any new alert must be resolved or dispositioned here before merge |
| Gitleaks | Every commit | Not run locally; the evidence was checked for local paths and personal data before each commit | Pending |
| OSV-Scanner, Socket, OWASP Dependency-Check | Lockfile and POMs | Unchanged inputs; `main` was green after PR #166 | Pending (expected unchanged) |
| SonarCloud | Conditional on the token | — | Advisory |
| actionlint, zizmor | Workflow changes only | No workflow changed | Not applicable |

Each delivered change, with its checks before and after:

| Change | Before the change | After the change | CI jobs that cover it |
| --- | --- | --- | --- |
| F-R2, `4c0d973` | Characterization `0cced11` passes; baseline sessions in `evidence/0cced11…` | Section 7.1; suites green on `4c0d973` | `build`, `web` |
| F-R1, `6101b11` | Characterization `609aa84` passes | Section 7.2; suites green on `6101b11` | `build`, `web` |
| F-S2, `358c753` | Regression e2e fails (Run re-enabled, no counts) | Passes; e2e 29/29 | `web` |
| F-S3, `65e38e6` | Regression Vitest fails (`expected true to be false`) | Passes; Vitest 77/77, e2e 29/29 | `web` |
| F-V1, `1be4bf1` | Java and bridge regressions fail (no exception; `ok:true`) | Both pass; core 547, bridge 31 | `build`, `web`, `openqasm-interop` |

**Failed checks:** none at the final revision. The only failures observed were the intended pre-change regressions above. **Skipped:** none; every suite reports 0 skipped. **Unexecuted locally:** the external OpenQASM parser validation and all scanners in the table, which run in the PR's CI.

### 9.3 Final reconciliation (T027)

- **Declarations.** `javap -public` over the final classes is identical to the T002 snapshot, apart from the `Compiled from` lines: no public type or member was added, removed or re-signed. `jqapi.d.ts` and `protocol.ts` are unchanged, so the inventory in section 4 still describes the final code; F-V1 narrows the accepted inputs of an existing constructor without changing its signature.
- **Evidence links.** Every `evidence/…` path and every relative document link in this file resolves.
- **Reproduction replay.** `ReviewCandidateBenchmark` rerun on the final revision with the quickstart command: zero-register construction 16,781,160 B, H on an existing register 360 B and the 20-qubit circuit 16,851,704 B, all exactly as in 7.1 and 7.2. Times sit inside the recorded round ranges (construction 0.21 ms, H 5.54 ms, sampling 11.3 ms). [Output](evidence/61e0e7df0142475798a119653cfcb48648bc5e49/final-verification/ReviewCandidateBenchmark.txt).
- **Documentation (principle VIII).** F-R2 and F-R1 changed private code only: `CHANGELOG.md`, `docs/java-25-review.md` and `docs/benchmarks/README.md`. F-S2 and F-S3: `CHANGELOG.md`, with no Java member involved. F-V1: `GateSpec` Javadoc, `docs/api/visualization.md` and `CHANGELOG.md`. README triggers: none of installation, startup, environment, CLI, dependencies or defaults changed. Javadoc on the final production code (identical to `1be4bf1`): exit 0, 359 warnings against 361 at the baseline, none on a touched member ([output](evidence/1be4bf1edfcf4ec28e5a9a83e3ee71605419fbb3/javadoc.txt)).

### 9.4 Outcome (FR-006, SC-001–SC-004)

**Areas and layers (SC-001).** All 491 public members have an owner, a path, a reference and an outcome (section 4).

| Area | JVM | Bridge | Studio |
| --- | --- | --- | --- |
| Math (`math`, `Utils`) | Reviewed; F-M1–F-M11 open, none changed | Reached only through the register and gates | No own numerical path beyond `results.ts` (S1–S4, reviewed) |
| State preparation (register) | **Changed**: F-R1, F-R2; F-R7 (P1) open | Changed through the rebuilt module; cross-checks pass | Counting jobs 30–40 % faster (7.3) |
| Readout and observables | Reviewed; F-O1, F-O2, F-O4, F-O8–F-O10 open | Measurement path traced (T020) | Results publication traced (T019) |
| Gates | Reviewed; F-G2, F-G3, F-G5 open | — | — |
| Interchange (`CircuitSpec`, JSON, QASM) | **Changed**: F-V1; F-V4 open | **Changed**: F-V1 (`INVALID_CIRCUIT_SPEC`) | — |
| Studio editor | — | — | **Changed**: F-S2, F-S3; F-S1, F-S4–F-S6 open |

**Delivered changes and measured effects (SC-002, SC-003).**
- *F-R2*: per-gate scratch allocation goes from twice the state size to under 500 B. Sequential H is 10–15 % faster on the JVM, compiled sampling about 3× faster in Node, and the heavier Studio counting jobs about 33–35 % faster in Chromium.
- *F-R1*: zero-state construction is about 150× faster and allocates its state size only. Sampling is about 22 % faster on the JVM; its Studio effect alone is within browser variation.
- *F-S2*: Re-run owns only the trajectory, and a Run or import survives a reseed.
- *F-S3*: the import guard owns column representability, so no gate is silently dropped.
- *F-V1*: `GateSpec` owns the shape of measurement and reset, so the bridge and QASM export agree.
- *Trade-offs*: rejecting the F-S3 and F-V1 inputs narrows what loads. Only hand-written or third-party files are affected, and those were already being altered silently. F-R2 keeps per-group allocation on the executor path, because its groups run concurrently.

**Rejected or deferred candidates.** The product and real-alpha constructor paths stay boxed (P3; settle F-R3 and F-M1 first). The executor-path scratch is unchanged (P3; measure parallel allocation first). Splitting F-S3 levels across columns was deferred (P3). The cleanups judged not worthwhile in section 5 were not made: the unreachable `BrowserBudget` classical bound, the repeated classical re-validation and the `INPUT_LIMIT_EXCEEDED` mapping for out-of-range indexes.

**Remaining work in priority order (SC-004).**

| Rank | Finding | Priority | Why next |
| --- | --- | --- | --- |
| 1 | F-R7 | P1 | Public constructor builds a non-normalized qubit from a complex amplitude |
| 2 | F-V4 | P2 | Same silent drop as F-V1 for other kinds; the fix pattern and tests now exist |
| 3 | F-G2 | P2 | Non-unitary matrices reach Studio and produce unnormalized states |
| 4 | F-O1 | P2 | A draw just below 1 can select a zero-probability outcome or throw |
| 5 | F-G5 | P2 | `MultiControlled` allocates before any limit (`OutOfMemoryError`) |
| 6 | F-R3, F-M1 | P2 | Product-state input checks and `tensorProduct` order against its Javadoc; prerequisites for optimizing the remaining constructors |
| 7 | F-O2 | P2 | Duplicate indexes measure the whole register; reachable only by direct calls (section 5 traces) |
| 8 | F-O4, F-G3 | P2 | Measured-cost candidates left: per-shot rebuild in sampling and expectation, dense controlled matrices |
| 9 | F-R8 | P3 | 30-qubit configured cap fails with the wrong exception |
| 10 | Remaining P3 | P3 | F-S1, F-S4–F-S6, F-O3, F-O5–F-O10, F-R4–F-R6, F-G1, F-G4, F-M2–F-M4, F-M6–F-M8, F-M10, F-M11, F-V2 |

### 9.5 Convergence (T028–T031)

`$speckit-converge` on 2026-12-19 found four partial gaps and appended Phase 7 to [tasks](tasks.md).

| Task | Change | Check | Status |
| --- | --- | --- | --- |
| T028 | e2e `qasm-budget.spec.ts` "editing during a pending Run drops its counts and keeps the edited circuit": a stub worker holds the Run, `+ step` edits, then no counts and no alert appear and the next Run publishes counts | Passes on the F-S2 code; fails with one `CANCELLED` alert when `countsJob.current = null` is removed from `stopWork` (mutation reverted). `qasm-budget.spec.ts` 9/9, lint unchanged (3 baseline warnings) | Passed |
| T029 | Branch pushed and PR opened so the CI-only checks run: `openqasm-interop` Python validation, the `web` job on Node 22, CodeQL, Gitleaks, OSV | [PR #167](https://github.com/aitan75/jqapi/pull/167) at `0f074eaacdaa9e8d870abbbd3de9ca0754c9e000`, all checks completed: `build` passed (`mvn -B verify` with the JaCoCo gates; OWASP Dependency-Check, advisory, passed; SonarCloud skipped, no token); `openqasm-interop` passed, including the external parser validation on Python 3.12; `web` passed on Node 22 (bridge rebuilt from source, lint, Vitest, build and the full Chromium e2e suite; Socket skipped, no token); CodeQL `analyze (java-kotlin)` passed and reports "No new alerts in code changed by this pull request"; Gitleaks (2 runs), `osv-scanner` and `osv / osv-scan` passed. No new finding, so no disposition is needed. This supersedes the *Pending* entries in 9.2 and confirms on Node 22 the results first measured on Node 24 (section 1) | Passed (Socket and SonarCloud skipped: token-conditional) |
| T030 | F-S3 migration in `docs/manual/studio.md` (JSON compatibility) and `CHANGELOG.md`: move each extra gate of a kind to its own level | `circuit.test.ts` now also loads and round-trips the split form; Vitest file 21/21 | Passed |
| T031 | F-V1 migration in `CHANGELOG.md` and `docs/api/visualization.md`: remove the ignored operands, delete a target-less measurement or reset. A controlled gate before a measurement is not equivalent to what ran, so it is not suggested | `CircuitSpecRoundTripV2Test#measurementAndResetRejectOperandsTheyWouldSilentlyDrop` already accepts the migrated form (`GateSpec.of(kind, 0, 1)`) | Passed |

Documentation-only and test-only changes: no Java member, limit or default changed, so README and Javadoc need no update (constitution VIII exception).
