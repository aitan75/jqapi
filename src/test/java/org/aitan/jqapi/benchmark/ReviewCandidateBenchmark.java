package org.aitan.jqapi.benchmark;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;
import org.aitan.jqapi.JQAPIConfig;
import org.aitan.jqapi.quantum.Circuit;
import org.aitan.jqapi.quantum.CircuitLevel;
import org.aitan.jqapi.quantum.QuantumRegister;
import org.aitan.jqapi.quantum.gates.Hadamard;
import org.aitan.jqapi.quantum.gates.PauliX;
import org.aitan.jqapi.quantum.simulator.CircuitSampler;
import org.aitan.jqapi.quantum.simulator.LocalSimulator;
import org.aitan.jqapi.quantum.simulator.SamplingOptions;
import org.aitan.jqapi.utils.Constants;

/**
 * Spec 000, task T010: baseline cost of the two historical candidates in docs/java-25-review.md
 * (zero-register initialization and per-group operator scratch). Unlike the existing baselines,
 * it isolates construction, reports bytes allocated per operation by all threads, and runs both
 * the sequential configuration and the default configuration, whose scheduling switches to the
 * executor at 65,536 amplitudes.
 *
 * <p>System properties: {@code benchmark.warmup}, {@code benchmark.repetitions},
 * {@code benchmark.qubits}, {@code benchmark.sampleQubits}, {@code benchmark.shots}, plus the
 * {@code benchmark.commit/tree/machine} metadata read by {@link BenchmarkSupport}.
 */
public final class ReviewCandidateBenchmark {
    private static volatile Object sink;

    private ReviewCandidateBenchmark() { }

    public static void main(String[] args) {
        int warmup = BenchmarkSupport.integer("warmup", 20, 1, 1000);
        int repetitions = BenchmarkSupport.integer("repetitions", 30, 1, 1000);
        int qubits = BenchmarkSupport.integer("qubits", 20, 2, 24);
        int sampleQubits = BenchmarkSupport.integer("sampleQubits", 8, 2, 12);
        int shots = BenchmarkSupport.integer("shots", 1000, 1, SamplingOptions.MAX_SHOTS);
        BenchmarkSupport.checkMemory(qubits);
        BenchmarkSupport.environment(warmup, repetitions);
        System.out.println("allocationMetric=bytes allocated by all Java threads during one operation"
                + " (ThreadMXBean.getTotalThreadAllocatedBytes), median over repetitions");
        System.out.println("samplingSeed=112; shots=" + shots);
        System.out.println("workload,config,qubits,minMs,medianMs,maxMs,medianAllocatedBytes,stateVectorBytes,samplesMs");
        for (var entry : List.of(
                new Named("sequential", JQAPIConfig.sequential(24)),
                new Named("default", JQAPIConfig.getDefault()))) {
            JQAPIConfig config = entry.config();
            measure("zero-register-construction", entry.name(), qubits, warmup, repetitions,
                    () -> sink = new QuantumRegister(qubits, config));
            QuantumRegister register = new QuantumRegister(qubits, config);
            measure("H-q0-existing-register", entry.name(), qubits, warmup, repetitions,
                    () -> register.applyOperator(Constants.HADAMARD_MATRIX, List.of(0)));
            measure("CNOT-q0-qLast-existing-register", entry.name(), qubits, warmup, repetitions,
                    () -> register.applyOperator(Constants.CONTROLLED_NOT_MATRIX, List.of(0, qubits - 1)));
            measure("H-all-X-H-all-including-construction", entry.name(), qubits, warmup, repetitions,
                    () -> executeCircuit(qubits, config));
            Circuit sampled = hadamardAll(sampleQubits, config);
            SamplingOptions options = new SamplingOptions(shots).withSeed(112);
            measure("sample-H-all-shots-" + shots, entry.name(), sampleQubits, warmup, repetitions, () -> {
                int total = Arrays.stream(CircuitSampler.sample(sampled, options).counts()).sum();
                if (total != shots) throw new IllegalStateException("Incorrect shot count");
            });
        }
    }

    private record Named(String name, JQAPIConfig config) { }

    private static Circuit hadamardAll(int n, JQAPIConfig config) {
        Circuit circuit = new Circuit(n, config);
        CircuitLevel level = new CircuitLevel();
        level.addGate(new Hadamard(IntStream.range(0, n).boxed().toArray(Integer[]::new)));
        circuit.addLevel(level);
        return circuit;
    }

    private static void executeCircuit(int n, JQAPIConfig config) {
        Circuit circuit = new Circuit(n, config);
        Integer[] all = IntStream.range(0, n).boxed().toArray(Integer[]::new);
        CircuitLevel first = new CircuitLevel();
        first.addGate(new Hadamard(all));
        CircuitLevel flip = new CircuitLevel();
        flip.addGate(new PauliX(0));
        CircuitLevel second = new CircuitLevel();
        second.addGate(new Hadamard(all));
        circuit.addLevel(first, flip, second);
        new LocalSimulator(circuit).execute();
    }

    private static void measure(String name, String config, int qubits, int warmup, int repetitions,
            Runnable operation) {
        var threads = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        for (int i = 0; i < warmup; i++) operation.run();
        double[] millis = new double[repetitions];
        long[] bytes = new long[repetitions];
        for (int i = 0; i < repetitions; i++) {
            long allocated = threads.getTotalThreadAllocatedBytes();
            long start = System.nanoTime();
            operation.run();
            millis[i] = (System.nanoTime() - start) / 1e6;
            bytes[i] = threads.getTotalThreadAllocatedBytes() - allocated;
        }
        double[] sortedMillis = millis.clone();
        long[] sortedBytes = bytes.clone();
        Arrays.sort(sortedMillis);
        Arrays.sort(sortedBytes);
        double median = (sortedMillis[(repetitions - 1) / 2] + sortedMillis[repetitions / 2]) / 2;
        System.out.printf(Locale.ROOT, "%s,%s,%d,%.6f,%.6f,%.6f,%d,%d,\"%s\"%n", name, config, qubits,
                sortedMillis[0], median, sortedMillis[repetitions - 1], sortedBytes[repetitions / 2],
                16L * (1L << qubits), Arrays.toString(millis));
    }
}
