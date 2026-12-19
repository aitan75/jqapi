package org.aitan.jqapi.test;

import java.util.Collections;
import java.util.Arrays;
import org.aitan.jqapi.math.ComplexMatrix;
import org.aitan.jqapi.math.ComplexVector;
import org.aitan.jqapi.JQAPIConfig;
import org.aitan.jqapi.quantum.Qubit;
import org.aitan.jqapi.quantum.QubitSuperposition;
import org.aitan.jqapi.quantum.QubitZero;
import org.aitan.jqapi.quantum.QuantumRegister;
import org.aitan.jqapi.quantum.gates.Hadamard;
import org.aitan.jqapi.math.Complex;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Direct unit tests for the QuantumRegister class.
 */
public class QuantumRegisterTest {

    private static final double EPS = 1e-9;

    @Test
    public void testApplyOperatorDirect() {
        // Create a 2-qubit register initialized to |00>
        QuantumRegister qreg = new QuantumRegister(2);
        
        // H gate matrix
        ComplexMatrix hMatrix = new Hadamard(0).getMatrix();
        
        // Apply H to qubit 0: (|00> + |10>) / sqrt(2)
        qreg.applyOperator(hMatrix, Collections.singletonList(0));
        
        ComplexVector state = qreg.getRegisterState();
        double invSqrt2 = 1.0 / Math.sqrt(2.0);
        
        assertEquals(invSqrt2, state.getEntry(0).getReal(), EPS); // |00>
        assertEquals(invSqrt2, state.getEntry(2).getReal(), EPS); // |10>
        assertEquals(0.0, state.getEntry(1).getReal(), EPS);      // |01>
        assertEquals(0.0, state.getEntry(3).getReal(), EPS);      // |11>
    }

    @Test
    public void testApplyOperatorInvalidDimension() {
        QuantumRegister qreg = new QuantumRegister(2);
        
        // Hadamard is 2x2, but we pass it as target for 2 qubits (which requires 4x4 matrix)
        ComplexMatrix hMatrix = new Hadamard(0).getMatrix();
        
        assertThrows(IllegalArgumentException.class, () -> {
            qreg.applyOperator(hMatrix, Arrays.asList(0, 1));
        });
    }

    @Test
    public void testGetRegisterStateReturnsDefensiveCopy() {
        QuantumRegister qreg = new QuantumRegister(2);
        ComplexVector state1 = qreg.getRegisterState();
        
        // Mutate the returned vector
        state1.setEntry(0, Complex.ZERO);
        
        // Get the state again
        ComplexVector state2 = qreg.getRegisterState();
        
        // The original state should not be affected by the mutation of state1
        assertEquals(Complex.ONE, state2.getEntry(0));
    }

    @Test
    public void testGroverStateVectorOperations() {
        QuantumRegister qreg = new QuantumRegister(2);
        ComplexMatrix hMatrix = new Hadamard(0).getMatrix();
        qreg.applyOperator(hMatrix, Collections.singletonList(0));
        qreg.applyOperator(hMatrix, Collections.singletonList(1));

        qreg.applyPhaseOracle(new boolean[]{false, false, true, false});
        qreg.applyGroverDiffusion();

        ComplexVector state = qreg.getRegisterState();
        assertEquals(0.0, state.getEntry(0).getReal(), EPS);
        assertEquals(0.0, state.getEntry(1).getReal(), EPS);
        assertEquals(1.0, state.getEntry(2).getReal(), EPS);
        assertEquals(0.0, state.getEntry(3).getReal(), EPS);
    }

    @Test
    void zeroRegisterIsExactlyBasisZeroWithZeroInputs() {
        for (int n : new int[]{1, 3, 10}) {
            QuantumRegister register = new QuantumRegister(n, JQAPIConfig.sequential(n));
            ComplexVector state = register.getRegisterState();
            assertEquals(1 << n, state.getDimension());
            assertEquals(new Complex(1, 0), state.getEntry(0));
            for (int i = 1; i < state.getDimension(); i++) {
                assertEquals(Complex.ZERO, state.getEntry(i), "amplitude " + i);
            }
            Qubit[] input = register.getInput();
            assertEquals(n, input.length);
            for (Qubit qubit : input) {
                assertInstanceOf(QubitZero.class, qubit);
            }
        }
    }

    @Test
    void asymmetricComplexProductPutsQubitZeroInTheMostSignificantBit() {
        double h = Math.sqrt(0.5);
        Qubit q0 = new QubitSuperposition(new ComplexVector(new Complex[]{new Complex(h, 0), new Complex(0, h)}));
        Qubit q1 = new QubitSuperposition(new ComplexVector(new Complex[]{new Complex(0.6, 0), new Complex(0.8, 0)}));
        QuantumRegister register = new QuantumRegister(2, JQAPIConfig.sequential(2), new Qubit[]{q0, q1});
        Complex[] expected = {new Complex(0.6 * h, 0), new Complex(0.8 * h, 0),
            new Complex(0, 0.6 * h), new Complex(0, 0.8 * h)};
        ComplexVector state = register.getRegisterState();
        for (int i = 0; i < 4; i++) {
            assertEquals(expected[i].getReal(), state.getEntry(i).getReal(), 1e-12, "re " + i);
            assertEquals(expected[i].getImaginary(), state.getEntry(i).getImaginary(), 1e-12, "im " + i);
        }
        assertSame(q0, register.getInput()[0]);
        assertSame(q1, register.getInput()[1]);
    }

    @Test
    void fullVectorIsCopiedAndHasNoPerQubitInput() {
        double h = Math.sqrt(0.5);
        ComplexVector source = new ComplexVector(new Complex[]{new Complex(h, 0), new Complex(0, h)});
        QuantumRegister register = new QuantumRegister(1, JQAPIConfig.sequential(1), source, () -> 0.5);
        source.setEntry(0, Complex.ZERO);
        assertEquals(h, register.getRegisterState().getEntry(0).getReal(), 0.0);
        assertThrows(IllegalStateException.class, register::getInput);
    }
}
