# Linear Algebra — `org.aitan.jqapi.math`

Complex-valued scalar, vector and matrix types underpinning quantum states and
gate operators. These are jqapi's own types with **no third-party
dependency**: they are backed by primitive `double[]` arrays in an interleaved
`(re, im)` layout.

- [Back to API index](README.md)
- Related: [Quantum core](quantum.md) · [Gates](gates.md) · [Simulator](simulator.md)

## Contents

- [Complex](#complex)
- [ComplexVector](#complexvector)
- [ComplexMatrix](#complexmatrix)

---

## `Complex`

`final class` — immutable complex number backed by two `double` fields.

### Constructor & constants

| Member | Description |
|--------|-------------|
| `Complex(double re, double im)` | Builds `re + im·i`. |
| `Complex.ZERO` | `0 + 0i`. |
| `Complex.ONE` | `1 + 0i`. |
| `Complex.I` | `0 + 1i`. |

### Methods

| Method | Returns | Description |
|--------|---------|-------------|
| `getReal()` / `getImaginary()` | `double` | Real / imaginary part. |
| `add(Complex)` / `add(double)` | `Complex` | Addition. |
| `subtract(Complex)` | `Complex` | Subtraction. |
| `multiply(Complex)` / `multiply(double)` | `Complex` | Multiplication. |
| `expI(double theta)` *(static)* | `Complex` | `e^(iθ) = (cos θ, sin θ)`. |
| `abs()` | `double` | Modulus (`Math.hypot`). |
| `conjugate()` | `Complex` | Complex conjugate `re − im·i`. |
| `sqrt()` | `Complex` | Principal square root (finite inputs). |
| `sqrt1z()` | `Complex` | Principal square root of `1 - this²`. |
| `equals` / `hashCode` | | Exact `==` comparison on real/imaginary parts (matches the previous behavior; `-0.0` equals `0.0`). |
| `toString()` | `String` | `(real, imaginary)`, e.g. `(1.0, 0.0)`. |

> **Behavioral caveat.** `sqrt()`/`sqrt1z()` implement the principal square root
> for **finite** inputs only — the sole case that occurs in this codebase, where
> amplitudes are always finite. General-purpose NaN/Infinity hardening is
> intentionally not replicated.

---

## `ComplexVector`

A complex vector used for qubit amplitudes and register states, backed by a
primitive `double[]` (interleaved `(re, im)`).

### Constructors

| Constructor | Description |
|-------------|-------------|
| `ComplexVector(int size)` | Zero vector of the given size. |
| `ComplexVector(Complex[] values)` | Vector copying the given amplitudes. |

### Methods

| Method | Returns | Description |
|--------|---------|-------------|
| `getEntry(int i)` | `Complex` | Amplitude at index `i`. |
| `setEntry(int i, Complex v)` | `void` | Sets the amplitude at index `i`. |
| `getDimension()` | `int` | Number of complex entries. |
| `getData()` | `Complex[]` | Boxed copy of the amplitudes. |
| `dotProduct(ComplexVector v)` | `Complex` | Non-conjugated (bilinear) dot product `Σ this[i]·v[i]`. |
| `innerProduct(ComplexVector v)` | `Complex` | Hermitian inner product `Σ conj(this[i])·v[i]`; throws `IllegalArgumentException` on a dimension mismatch. |
| `outerProduct(ComplexVector v)` | `ComplexMatrix` | Outer product, entry `(i,j) = this[i]·v[j]`. |
| `tensorProduct(ComplexVector v)` | `ComplexVector` | Tensor (Kronecker) product `v ⊗ this`: the argument is the most significant factor. |
| `factorize(ComplexVector v)` *(static)* | `ComplexVector[]` | Reconstructs `n` single-qubit vectors in qubit order from the marginal measurement probabilities of a `2^n` state vector. |
| `equals` / `hashCode` | | Element-wise equality (same `==` semantics as `Complex`). |
| `toString()` | `String` | e.g. `ComplexVector{[(1.0, 0.0), (0.0, 0.0)]}`. |

> **Bilinear vs Hermitian.** For `ψ = (|0> + i|1>)/√2`, `ψ.dotProduct(ψ)` is `0`
> while `ψ.innerProduct(ψ)` is the norm `1`. Use `innerProduct` (or
> [`Expectation.overlap`/`fidelity`](observables.md#expectation), which also
> reject non-finite amplitudes) for quantum overlaps; `dotProduct` keeps its
> original bilinear meaning for existing callers. Both propagate NaN/Infinity.

> **Note on `factorize`.** The returned vectors contain the square roots of
> each qubit's probabilities of measuring `0` and `1`. This retains the
> marginals and discards relative phases and correlations.
> [`QuantumRegister.getQubitRegisterState`](quantum.md#getqubitregisterstate)
> also checks whether the joint basis probabilities factorize. An entangled
> state with independent basis probabilities can pass that check.

```java
import org.aitan.jqapi.math.ComplexVector;
import org.aitan.jqapi.quantum.QubitOne;
import org.aitan.jqapi.quantum.QubitZero;

// Tensor product of |1> and |0>  ->  |10>  = [0, 0, 1, 0]
ComplexVector one  = new QubitOne().getValue();
ComplexVector zero = new QubitZero().getValue();
ComplexVector product = zero.tensorProduct(one);

// Reconstruct the two basis-state marginals in qubit order
ComplexVector[] parts = ComplexVector.factorize(product);
```

---

## `ComplexMatrix`

A complex matrix used for gate operators, backed by a flat primitive `double[]`
(row-major, interleaved `(re, im)`). Constructed via static factories
(constructors are private).

### Static factory methods

| Method | Returns | Description |
|--------|---------|-------------|
| `createIdentityMatrix(int size)` | `ComplexMatrix` | `size x size` identity. |
| `createMatrixWithData(Complex[][] data)` | `ComplexMatrix` | Matrix from a 2-D complex array. |
| `createGateMatrix(Gate g)` | `ComplexMatrix` | Convenience: returns `g.getMatrix()`. |
| `kroneckerProduct(List<ComplexMatrix> matrices)` | `ComplexMatrix` | Kronecker product of the matrices, in order. |
| `multiControlledMatrix(ComplexMatrix u, int numControls)` | `ComplexMatrix` | Controlled-`u` operator with `numControls` most-significant controls: identity except for `u` in the bottom-right block. Throws `IllegalArgumentException` if `numControls < 1` or `u` is not square with a power-of-two dimension `>= 2`. |

### Instance methods

| Method | Returns | Description |
|--------|---------|-------------|
| `getEntry(int r, int c)` | `Complex` | Entry at row `r`, column `c`. |
| `getRowDimension()` / `getColumnDimension()` | `int` | Dimensions. |
| `getData()` | `Complex[][]` | Boxed row-major copy of the entries. |
| `operate(ComplexVector v)` | `ComplexVector` | Matrix-vector product `M·v`. Throws `IllegalArgumentException` if `v.getDimension()` differs from the column count. |
| `equals` / `hashCode` | | Element-wise equality (same `==` semantics as `Complex`). |
| `toString()` | `String` | e.g. `ComplexMatrix{[(1.0, 0.0), (0.0, 0.0)], [...]}`. |

### `kroneckerProduct(List<ComplexMatrix>)`

- **Throws** `IllegalArgumentException` if the list is `null` or empty
  (`"No input matrices"`).
- Returns the single element unchanged when the list has size 1.

```java
import java.util.List;
import org.aitan.jqapi.math.Complex;
import org.aitan.jqapi.math.ComplexMatrix;
import org.aitan.jqapi.quantum.gates.Identity;
import org.aitan.jqapi.quantum.gates.PauliX;

// I ⊗ X  (a 4x4 operator)
ComplexMatrix i = ComplexMatrix.createGateMatrix(new Identity());
ComplexMatrix x = ComplexMatrix.createGateMatrix(new PauliX(0));
ComplexMatrix ix = ComplexMatrix.kroneckerProduct(List.of(i, x));

// Custom matrix from raw data (e.g. for an Oracle)
Complex[][] data = { {Complex.ONE, Complex.ZERO}, {Complex.ZERO, Complex.ONE} };
ComplexMatrix custom = ComplexMatrix.createMatrixWithData(data);
```

Custom matrices built here can be wrapped in an
[`Oracle`](gates.md#oracle) or [`GenericGate`](gates.md#genericgate).
