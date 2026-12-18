package org.aitan.jqapi.wasm.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.aitan.jqapi.visualization.spec.CircuitSpecJson;
import org.aitan.jqapi.visualization.openqasm.OpenQasmParser;
import org.aitan.jqapi.wasm.JqapiBridge;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Cross-checks the TeaVM-compiled JavaScript bridge against the JVM: the same
 * Bell spec must yield the same state-vector amplitudes whether run through
 * {@link JqapiBridge#run(String)} on the JVM or through the compiled JS in
 * Node. Skipped (not failed) when Node is unavailable, so
 * the build stays runnable without a JS toolchain.
 *
 * @author Gaetano Ferrara
 */
public class BridgeCrossCheckTest {

    private static final String BELL =
            "{\"version\":1,\"numQubits\":2,\"levels\":["
            + "{\"gates\":[{\"kind\":\"H\",\"targets\":[0],\"controls\":[],\"params\":{}}]},"
            + "{\"gates\":[{\"kind\":\"CNOT\",\"targets\":[1],\"controls\":[0],\"params\":{}}]}"
            + "]}";

    private static final Pattern CELL = Pattern.compile("\"re\":(-?[0-9.eE+-]+),\"im\":(-?[0-9.eE+-]+)");

    private static List<double[]> parseAmplitudes(String json) {
        List<double[]> out = new ArrayList<>();
        Matcher m = CELL.matcher(json);
        while (m.find()) {
            out.add(new double[] {Double.parseDouble(m.group(1)), Double.parseDouble(m.group(2))});
        }
        return out;
    }

    @Test
    void compiledJs_matchesJvm_forBellCircuit() throws IOException, InterruptedException {
        String jvm = JqapiBridge.run(BELL);
        String node = runCompiledJs(BELL);
        List<double[]> jvmAmps = parseAmplitudes(jvm);
        List<double[]> jsAmps = parseAmplitudes(node);
        assertEquals(4, jvmAmps.size(), "Bell circuit must return four amplitudes");
        assertEquals(jvmAmps.size(), jsAmps.size(), "amplitude count mismatch; node output: " + node);
        for (int i = 0; i < jvmAmps.size(); i++) {
            assertEquals(jvmAmps.get(i)[0], jsAmps.get(i)[0], 1e-9, "re[" + i + "]");
            assertEquals(jvmAmps.get(i)[1], jsAmps.get(i)[1], 1e-9, "im[" + i + "]");
        }
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.MAX_VALUE, -Double.MAX_VALUE, 1e300})
    void compiledJs_extremeU3MatchesJvmDecomposition(double phi) throws IOException, InterruptedException {
        double lambda = phi == 1e300 ? 0.37 : phi;
        String prefix = "{\"version\":1,\"numQubits\":1,\"levels\":["
                + "{\"gates\":[{\"kind\":\"H\",\"targets\":[0],\"controls\":[]}]},";
        String u3 = prefix + "{\"gates\":[{\"kind\":\"U3\",\"targets\":[0],\"controls\":[],"
                + "\"params\":{\"theta\":0.73,\"phi\":" + phi + ",\"lambda\":" + lambda + "}}]}]}";
        String reference = prefix
                + "{\"gates\":[{\"kind\":\"PHASE\",\"targets\":[0],\"controls\":[],\"params\":{\"theta\":" + lambda + "}}]},"
                + "{\"gates\":[{\"kind\":\"RY\",\"targets\":[0],\"controls\":[],\"params\":{\"theta\":0.73}}]},"
                + "{\"gates\":[{\"kind\":\"PHASE\",\"targets\":[0],\"controls\":[],\"params\":{\"theta\":" + phi + "}}]}]}";
        List<double[]> expected = parseAmplitudes(JqapiBridge.run(reference));
        assertEquals(2, expected.size());
        for (String result : List.of(JqapiBridge.run(u3), runCompiledJs(u3))) {
            List<double[]> actual = parseAmplitudes(result);
            assertEquals(2, actual.size(), "Expected two finite amplitudes: " + result);
            double norm = 0;
            for (int i = 0; i < 2; i++) {
                for (int part = 0; part < 2; part++) {
                    assertTrue(Double.isFinite(actual.get(i)[part]));
                    assertEquals(expected.get(i)[part], actual.get(i)[part], 1e-12);
                    norm += actual.get(i)[part] * actual.get(i)[part];
                }
            }
            assertEquals(1.0, norm, 1e-12);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"+1", "01", "1.", ".1", "1e+"})
    void compiledJs_rejectsMalformedNumbersLikeJvm(String number) throws IOException, InterruptedException {
        String spec = BELL.replace("\"version\":1", "\"version\":" + number);
        String expected = "{\"ok\":false,\"error\":{\"code\":\"INVALID_CIRCUIT_SPEC\"}}";
        assertEquals(expected, JqapiBridge.run(spec));
        assertEquals(expected, runCompiledJs(spec));
    }

    private static String runCompiledJs(String spec) throws IOException, InterruptedException {
        return runCompiledJs("run", jsonString(spec.replace("\n", " ").replace("\r", " ")));
    }

    /** Calls a compiled export with JavaScript argument expressions and returns its output. */
    private static String runCompiledJs(String export, String... jsArgs) throws IOException, InterruptedException {
        Path js = Path.of("target", "js", "jqapi.js").toAbsolutePath();
        assertTrue(Files.isRegularFile(js), "TeaVM JS artifact missing (build under JDK 25 first)");

        String script = "import * as j from " + jsonString(js.toUri().toString()) + ";"
                + "process.stdout.write(j." + export + "(" + String.join(",", jsArgs) + "));";
        String node;
        Process p;
        try {
            p = new ProcessBuilder("node", "--input-type=module", "-e", script).redirectErrorStream(true).start();
        } catch (IOException e) {
            assumeTrue(false, "node not available: " + e.getMessage());
            return "";
        }
        node = new String(p.getInputStream().readAllBytes());
        int exit = p.waitFor();
        assertEquals(0, exit, "node exited non-zero: " + node);

        return node;
    }

    @Test
    void measurementWithDroppedOperandsIsRejectedLikeJvm() throws IOException, InterruptedException {
        String valid = "{\"version\":1,\"numQubits\":2,\"levels\":[{\"gates\":[{\"kind\":\"MEASUREMENT\",\"targets\":[0],\"controls\":[],\"params\":{}}]}]}";
        String controlled = valid.replace("\"controls\":[]", "\"controls\":[1]");
        assertTrue(JqapiBridge.run(valid).startsWith("{\"ok\":true"));
        assertTrue(runCompiledJs(valid).startsWith("{\"ok\":true"));
        String expected = "{\"ok\":false,\"error\":{\"code\":\"INVALID_CIRCUIT_SPEC\"}}";
        assertEquals(expected, JqapiBridge.run(controlled));
        assertEquals(expected, runCompiledJs(controlled));
    }

    @Test
    void invalidSpec_returnsStableErrorCode() {
        String invalid = "{\"version\":1,\"numQubits\":1,\"levels\":["
                + "{\"gates\":[{\"kind\":\"UNKNOWN\",\"targets\":[0],\"controls\":[],\"params\":{}}]}]}";

        assertEquals("{\"ok\":false,\"error\":{\"code\":\"INVALID_CIRCUIT_SPEC\"}}",
                JqapiBridge.run(invalid));
    }

    @Test
    void sample_returnsOneCountForEveryShotAndRejectsInvalidShotCounts() {
        String x = "{\"version\":1,\"numQubits\":1,\"levels\":["
                + "{\"gates\":[{\"kind\":\"X\",\"targets\":[0],\"controls\":[],\"params\":{}}]}]}";

        assertEquals("{\"ok\":true,\"shots\":3,\"counts\":[0,3]}", JqapiBridge.sample(x, 3));
        assertEquals("{\"ok\":false,\"error\":{\"code\":\"INVALID_SHOT_COUNT\"}}", JqapiBridge.sample(x, 0));
        assertEquals("{\"ok\":false,\"error\":{\"code\":\"INVALID_SHOT_COUNT\"}}", JqapiBridge.sample(x, JqapiBridge.MAX_SHOTS + 1));
    }

    @Test
    void sample_preservesInvalidSpecAndResourceLimitCodes() {
        assertEquals("{\"ok\":false,\"error\":{\"code\":\"INVALID_CIRCUIT_SPEC\"}}",
                JqapiBridge.sample("{}", 1));
        assertEquals("{\"ok\":false,\"error\":{\"code\":\"INPUT_LIMIT_EXCEEDED\"}}",
                JqapiBridge.sample("{\"version\":1,\"numQubits\":24,\"levels\":[]}", 10_000));
    }

    @Test
    void classicalCorrectionsAndRecordsMatchCompiledBackend() throws IOException, InterruptedException {
        String spec = """
            {"version":2,"numQubits":2,"numClassicalBits":1,"levels":[
              {"gates":[{"kind":"X","targets":[0],"controls":[]}]},
              {"gates":[{"kind":"MEASUREMENT","targets":[0],"controls":[],"classicalTarget":0}]},
              {"gates":[{"kind":"RESET","targets":[0],"controls":[]}]},
              {"gates":[{"kind":"X","targets":[1],"controls":[],"condition":{"bitIndex":0,"expected":1}}]}
            ]}
            """;
        String expected = "{\"ok\":true,\"amplitudes\":[{\"re\":0.0,\"im\":0.0},{\"re\":1.0,\"im\":0.0},{\"re\":0.0,\"im\":0.0},{\"re\":0.0,\"im\":0.0}],\"classicalRecords\":[1]}";
        assertEquals(expected, JqapiBridge.run(spec));
        assertEquals(expected, runCompiledJs(spec));
        assertEquals("{\"ok\":true,\"shots\":4,\"counts\":[0,4,0,0],\"classicalCounts\":[0,4]}", JqapiBridge.sample(spec, 4));
        String unknown = spec.replace("\"version\":2", "\"version\":99");
        assertEquals("{\"ok\":false,\"error\":{\"code\":\"UNSUPPORTED_SPEC_VERSION\"}}", runCompiledJs(unknown));
        assertEquals(JqapiBridge.run(unknown), JqapiBridge.sample(unknown, 1));
    }

    @Test
    void compiledJs_matchesJvm_forObservableExpectations() throws IOException, InterruptedException {
        String spec = "{\"version\":1,\"numQubits\":2,\"levels\":["
                + "{\"gates\":[{\"kind\":\"H\",\"targets\":[0],\"controls\":[],\"params\":{}},"
                + "{\"kind\":\"RX\",\"targets\":[1],\"controls\":[],\"params\":{\"theta\":0.7}}]},"
                + "{\"gates\":[{\"kind\":\"S\",\"targets\":[0],\"controls\":[],\"params\":{}}]},"
                + "{\"gates\":[{\"kind\":\"CNOT\",\"targets\":[1],\"controls\":[0],\"params\":{}}]}]}";
        String h = BridgeExpectationTest.observable(2, 0.5, "ZI", -0.8, "XY", 0.3, "YY", 1.1, "IX", 0.2, "II");
        String jvm = JqapiBridge.expectation(spec, h);
        String node = runCompiledJs("expectation", jsonString(spec), jsonString(h));
        for (int i = 0; i <= 5; i++) {
            assertEquals(BridgeExpectationTest.number(jvm, "value", i), BridgeExpectationTest.number(node, "value", i), 1e-9,
                    "value #" + i + "; node output: " + node);
        }

        String bell = BridgeExpectationTest.BELL;
        String zz = BridgeExpectationTest.observable(2, 1, "ZZ", 0.5, "II");
        assertEquals(JqapiBridge.sampleExpectation(bell, zz, 50), runCompiledJs("sampleExpectation", jsonString(bell), jsonString(zz), "50"));
        String measured = BridgeExpectationTest.MEASURED;
        String z = BridgeExpectationTest.observable(1, 1, "Z");
        assertEquals(JqapiBridge.expectation(measured, z), runCompiledJs("expectation", jsonString(measured), jsonString(z)));
        assertEquals(JqapiBridge.sampleExpectation(bell, "{}", 1), runCompiledJs("sampleExpectation", jsonString(bell), jsonString("{}"), "1"));
    }

    @Test
    void seededTracesMatchCompiledBackend() throws IOException, InterruptedException {
        String teleportation = """
            {"version":2,"numQubits":3,"numClassicalBits":3,"levels":[
              {"gates":[{"kind":"U3","targets":[0],"controls":[],"params":{"theta":1.1,"phi":0.7,"lambda":0}}]},
              {"gates":[{"kind":"H","targets":[1],"controls":[]}]},
              {"gates":[{"kind":"CNOT","targets":[2],"controls":[1]}]},
              {"gates":[{"kind":"CNOT","targets":[1],"controls":[0]}]},
              {"gates":[{"kind":"H","targets":[0],"controls":[]}]},
              {"gates":[{"kind":"MEASUREMENT","targets":[0],"controls":[],"classicalTarget":0}]},
              {"gates":[{"kind":"MEASUREMENT","targets":[1],"controls":[],"classicalTarget":1}]},
              {"gates":[{"kind":"X","targets":[2],"controls":[],"condition":{"bitIndex":1,"expected":1}}]},
              {"gates":[{"kind":"Z","targets":[2],"controls":[],"condition":{"bitIndex":0,"expected":1}}]}
            ]}
            """;
        for (String spec : List.of(BELL, teleportation)) {
            for (int seed : new int[] {0, 1, 4096, -1}) {
                String jvm = JqapiBridge.trace(spec, seed);
                String node = runCompiledJs("trace", jsonString(spec.replace("\n", " ")), Integer.toString(seed));
                var expected = parseAmplitudes(jvm);
                var actual = parseAmplitudes(node);
                assertEquals(spec.equals(BELL) ? 12 : 80, expected.size());
                assertEquals(expected.size(), actual.size());
                for (int i = 0; i < expected.size(); i++) {
                    assertEquals(expected.get(i)[0], actual.get(i)[0], 1e-12);
                    assertEquals(expected.get(i)[1], actual.get(i)[1], 1e-12);
                }
                assertEquals(CELL.matcher(jvm).replaceAll("amplitude"), CELL.matcher(node).replaceAll("amplitude"));
            }
        }
    }

    @Test
    void traceChecksBudgetBeforeAllocatingStateAndPreservesErrors() {
        assertTrue(JqapiBridge.trace("{\"version\":1,\"numQubits\":21,\"levels\":[]}", 0).contains("INPUT_LIMIT_EXCEEDED"));
        assertTrue(JqapiBridge.trace("{}", 0).contains("INVALID_CIRCUIT_SPEC"));
        assertTrue(JqapiBridge.trace(BELL.replace("\"version\":1", "\"version\":99"), 0).contains("UNSUPPORTED_SPEC_VERSION"));
        assertEquals(JqapiBridge.trace(BELL, 4), JqapiBridge.trace(BELL, 4));
    }

    @Test
    void qasmAndBrowserPolicyMatchCompiledBackend() throws IOException, InterruptedException {
        String source = "OPENQASM 2.0; include \"qelib1.inc\"; qreg q[3]; creg a[1]; creg b[1]; creg c[1]; "
                + "rx(pi/3) q[0]; cx q[0],q[2]; measure q[0] -> a[0]; if(a==1) z q[2];";
        assertEquals(JqapiBridge.capabilities(), runCompiledJs("capabilities", new String[0]));
        assertEquals(JqapiBridge.importQasm(source), runCompiledJs("importQasm", jsonString(source)));
        assertEquals(JqapiBridge.exportQasm(BELL), runCompiledJs("exportQasm", jsonString(BELL)));
        String unsupported = "OPENQASM 2.0; qreg q[1]; custom q[0];";
        assertEquals(JqapiBridge.importQasm(unsupported), runCompiledJs("importQasm", jsonString(unsupported)));
        String wide = "{\"version\":1,\"numQubits\":9,\"levels\":[]}";
        assertEquals(JqapiBridge.run(wide), runCompiledJs(wide));
    }

    @Test
    void lintMatchesCompiledBackend() throws IOException, InterruptedException {
        String redundant = "{\"version\":1,\"numQubits\":3,\"levels\":[{\"gates\":[{\"kind\":\"H\",\"targets\":[0],\"controls\":[],\"params\":{}}]},"
                + "{\"gates\":[{\"kind\":\"H\",\"targets\":[0],\"controls\":[],\"params\":{}}]}]}";
        assertEquals("{\"ok\":true,\"diagnostics\":[{\"rule\":\"QED001\",\"severity\":\"WARNING\",\"levels\":[0,1],\"qubits\":[0],\"locations\":[]},"
                + "{\"rule\":\"QED003\",\"severity\":\"WARNING\",\"levels\":[],\"qubits\":[1,2],\"locations\":[]}]}", JqapiBridge.lint(redundant, ""));
        assertEquals(JqapiBridge.lint(redundant, ""), runCompiledJs("lint", jsonString(redundant), "\"\""));
        assertEquals("{\"ok\":true,\"diagnostics\":[]}", JqapiBridge.lint(BELL, ""));
        String wide = "{\"version\":1,\"numQubits\":9,\"levels\":[]}";
        assertEquals(JqapiBridge.lint(wide, ""), runCompiledJs("lint", jsonString(wide), "\"\""));
        String withoutH = JqapiBridge.lint(redundant, "QED001, QED002");
        assertTrue(!withoutH.contains("QED001"), withoutH);
        assertEquals(withoutH, runCompiledJs("lint", jsonString(redundant), "\"QED001, QED002\""));
    }

    @Test
    void qasmLintReportsSourceLinesAndRegisterNames() throws IOException, InterruptedException {
        String source = "OPENQASM 2.0;\ninclude \"qelib1.inc\";\nqreg a[1]; qreg b[1];\nh a[0];\n  h a[0];";
        assertEquals("{\"ok\":true,\"diagnostics\":[{\"rule\":\"QED001\",\"severity\":\"WARNING\",\"levels\":[0,1],\"qubits\":[0],"
                + "\"locations\":[{\"line\":4,\"column\":1},{\"line\":5,\"column\":3}]},"
                + "{\"rule\":\"QED003\",\"severity\":\"WARNING\",\"levels\":[],\"qubits\":[1],\"locations\":[]}],"
                + "\"qubitNames\":[\"a[0]\",\"b[0]\"],\"spec\":" + CircuitSpecJson.toJson(OpenQasmParser.parse(source)) + "}",
                JqapiBridge.lintQasm(source, ""));
        assertEquals(JqapiBridge.lintQasm(source, ""), runCompiledJs("lintQasm", jsonString(source).replace("\n", "\\n"), "\"\""));
        assertTrue(JqapiBridge.lintQasm("OPENQASM 2.0; qreg q[1]; custom q[0];", "").contains("\"code\":\"INVALID_QASM\""));
    }

    /** Minimal JSON string literal for embedding a value in the node script. */
    private static String jsonString(String s) {
        return '"' + s.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }
}
