package org.javabuilders.swing.docs;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.GraphicsEnvironment;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Checks docs/hidpi.md: each case runs HiDpiProbe in a new JVM, since the Java scale is read when AWT starts.
 * The test runs with MigLayout 3.7.1 (test) and 11 (testMigLayoutNext).
 */
class DocsHiDpiTest {

	/** The output of the probe and the standard error of the JVM */
	record Probe(double javaScale, double flatLafScale, int font, int field, int gap, int buttonHeight, String stderr) {
	}

	private static final boolean LINUX = System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("linux");
	private static final boolean MIGLAYOUT_NEXT = System.getProperty("java.class.path").contains("miglayout-core");

	@BeforeEach
	void needsDisplay() {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
	}

	/**
	 * @param env environment variables of the new JVM
	 * @param jvmOptions options of the new JVM
	 * @param fontSize size of the default font, or null
	 */
	private static Probe probe(Map<String, String> env, List<String> jvmOptions, Integer fontSize) throws Exception {
		List<String> command = new ArrayList<>();
		command.add(System.getProperty("java.home") + File.separator + "bin" + File.separator + "java");
		command.addAll(jvmOptions);
		command.add("-cp");
		command.add(System.getProperty("java.class.path"));
		command.add(HiDpiProbe.class.getName());
		if (fontSize != null) {
			command.add(fontSize.toString());
		}
		ProcessBuilder builder = new ProcessBuilder(command);
		builder.environment().remove("JAVA_TOOL_OPTIONS");
		builder.environment().remove("GDK_SCALE");
		builder.environment().putAll(env);
		Process process = builder.start();
		String out = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
		String err = new String(process.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
		assertThat(process.waitFor(60, TimeUnit.SECONDS)).isTrue();
		assertThat(process.exitValue()).as(err).isZero();
		Map<String, String> values = new HashMap<>();
		for (String pair : out.trim().split(" ")) {
			String[] kv = pair.split("=");
			values.put(kv[0], kv[1]);
		}
		return new Probe(Double.parseDouble(values.get("javaScale")), Double.parseDouble(values.get("flatLafScale")),
				Integer.parseInt(values.get("font")), Integer.parseInt(values.get("field")),
				Integer.parseInt(values.get("gap")), Integer.parseInt(values.get("button").split("x")[1]), err);
	}

	private static Probe probe(String... jvmOptions) throws Exception {
		return probe(Map.of(), List.of(jvmOptions), null);
	}

	@Test
	void javaScaleKeepsTheLogicalSizes() throws Exception {
		Probe normal = probe("-Dsun.java2d.uiScale=1");
		Probe twice = probe("-Dsun.java2d.uiScale=2");

		assertThat(normal.javaScale()).isEqualTo(1.0);
		assertThat(twice.javaScale()).isEqualTo(2.0);
		assertThat(twice.flatLafScale()).as("FlatLaf does not scale again").isEqualTo(1.0);
		// the same sizes in logical pixels: painted twice as big, in proportion, with both MigLayout versions
		assertThat(twice).usingRecursiveComparison().ignoringFields("javaScale", "stderr").isEqualTo(normal);
		assertThat(twice.field()).isEqualTo(200);
	}

	@Test
	void javaScaleOnLinux() throws Exception {
		Assumptions.assumeTrue(LINUX);
		assertThat(probe("-Dsun.java2d.uiScale=1.5").javaScale()).as("fractions are ignored on Linux").isEqualTo(1.0);
		assertThat(probe(Map.of("GDK_SCALE", "2"), List.of(), null).javaScale()).isEqualTo(2.0);
	}

	@Test
	void javaToolOptionsEnvironmentVariable() throws Exception {
		Probe probe = probe(Map.of("JAVA_TOOL_OPTIONS", "-Dsun.java2d.uiScale=2"), List.of(), null);
		assertThat(probe.javaScale()).isEqualTo(2.0);
		assertThat(probe.stderr()).contains("Picked up JAVA_TOOL_OPTIONS: -Dsun.java2d.uiScale=2");
	}

	@Test
	void flatLafScale() throws Exception {
		Probe normal = probe("-Dsun.java2d.uiScale=1");
		Probe flat = probe("-Dsun.java2d.uiScale=1", "-Dflatlaf.uiScale=1.5");

		assertThat(flat.javaScale()).isEqualTo(1.0);
		assertThat(flat.flatLafScale()).isEqualTo(1.5);
		assertThat(flat.font()).as("bigger fonts").isGreaterThan(normal.font());
		assertThat(flat.buttonHeight()).as("bigger components painted by FlatLaf").isGreaterThan(normal.buttonHeight());
		if (MIGLAYOUT_NEXT) {
			assertThat(flat.field()).as("MigLayout 11 scales the column").isEqualTo(300);
			assertThat(flat.gap()).isEqualTo(normal.gap() * 3 / 2);
		} else {
			assertThat(flat.field()).as("MigLayout 3.7.1 keeps the column").isEqualTo(200);
			assertThat(flat.gap()).isEqualTo(normal.gap());
		}
	}

	@Test
	void javaAndFlatLafScalesMultiply() throws Exception {
		Probe both = probe("-Dsun.java2d.uiScale=2", "-Dflatlaf.uiScale=1.5");
		assertThat(both.javaScale()).isEqualTo(2.0);
		assertThat(both.flatLafScale()).isEqualTo(1.5);
	}

	@Test
	void biggerDefaultFont() throws Exception {
		Probe normal = probe("-Dsun.java2d.uiScale=1");
		Probe big = probe(Map.of(), List.of("-Dsun.java2d.uiScale=1"), 20);

		assertThat(big.font()).isEqualTo(20);
		assertThat(big.buttonHeight()).isGreaterThan(normal.buttonHeight());
		if (MIGLAYOUT_NEXT) {
			assertThat(big.field()).as("MigLayout 11 widens the column, less than the font").isEqualTo(250);
			assertThat(big.gap()).isGreaterThan(normal.gap());
		} else {
			assertThat(big.field()).as("MigLayout 3.7.1 keeps the column").isEqualTo(200);
			assertThat(big.gap()).isEqualTo(normal.gap());
		}
	}
}
