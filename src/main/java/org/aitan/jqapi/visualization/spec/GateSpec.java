package org.aitan.jqapi.visualization.spec;

import java.util.List;
import java.util.Map;

/**
 * Serializable, lossless description of a single gate placement.
 *
 * <p>All components are held as immutable value types (the {@code matrix} is a
 * nested {@code List} rather than an array) so that two structurally-equal
 * specs compare equal — which the save/load round-trip in a later phase relies
 * on.
 *
 * @param kind     the canonical gate kind
 * @param targets  the target qubit indexes (the wires the gate acts on)
 * @param controls the control qubit indexes (empty if uncontrolled); controls
 *                 are the most-significant qubits, so the runtime
 *                 {@code getIndexes()} order is {@code controls} then {@code targets}
 * @param params   named continuous parameters (e.g. {@code theta}/{@code phi}/{@code lambda}
 *                 for RX/RY/RZ/PHASE/U3); empty for non-parametric gates. A {@code MEASUREMENT}
 *                 or {@code RESET} must have at least one target and no controls, parameters or matrix
 * @param matrix   the base unitary (row-major) for {@code GENERIC}/{@code ORACLE}/{@code MULTI_CONTROLLED};
 *                 {@code null} otherwise
 * @param classicalTarget the classical bit a single-qubit measurement writes, in {@code [0, 30)};
 *                 {@code null} when the outcome is not recorded
 * @param condition the classical condition guarding a unitary gate; {@code null} if unconditional
 *
 * @author Gaetano Ferrara
 */
public record GateSpec(
        GateKind kind,
        List<Integer> targets,
        List<Integer> controls,
        Map<String, Double> params,
        List<List<ComplexCell>> matrix,
        Integer classicalTarget,
        org.aitan.jqapi.quantum.classical.Condition condition) {

    /**
     * Validates classical metadata and defensively copies every component into an immutable form.
     *
     * @throws IllegalArgumentException if a classical destination is not on a single-qubit,
     *         uncontrolled measurement or is outside {@code [0, 30)}; if a measurement or reset
     *         has a condition; or if a measurement or reset has no target, or has controls,
     *         parameters or a matrix, which execution would otherwise ignore
     */
    public GateSpec {
        java.util.Objects.requireNonNull(kind, "kind");
        if ((kind == GateKind.MEASUREMENT || kind == GateKind.RESET)
                && (targets.isEmpty() || !controls.isEmpty() || !params.isEmpty() || matrix != null)) {
            throw new IllegalArgumentException(kind + " needs at least one target and no controls, parameters or matrix");
        }
        if (classicalTarget != null && (classicalTarget < 0 || classicalTarget >= 30
                || kind != GateKind.MEASUREMENT || targets.size() != 1 || !controls.isEmpty())) {
            throw new IllegalArgumentException("Classical destination requires a single-qubit measurement and index in [0, 30)");
        }
        if (condition != null && (kind == GateKind.MEASUREMENT || kind == GateKind.RESET)) {
            throw new IllegalArgumentException("Conditions require a unitary gate");
        }
        targets = List.copyOf(targets);
        controls = List.copyOf(controls);
        params = Map.copyOf(params);
        matrix = matrix == null ? null : matrix.stream().map(List::copyOf).toList();
    }

    public GateSpec(GateKind kind, List<Integer> targets, List<Integer> controls,
                    Map<String, Double> params, List<List<ComplexCell>> matrix) {
        this(kind, targets, controls, params, matrix, null, null);
    }

    /** Returns this placement with classical execution metadata. */
    public GateSpec withClassical(Integer destination, org.aitan.jqapi.quantum.classical.Condition predicate) {
        return new GateSpec(kind, targets, controls, params, matrix, destination, predicate);
    }

    /** Convenience for the common uncontrolled, non-parametric single-family gate. */
    public static GateSpec of(GateKind kind, Integer... targets) {
        return new GateSpec(kind, List.of(targets), List.of(), Map.of(), null);
    }
}
