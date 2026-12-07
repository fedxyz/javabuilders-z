package org.javabuilders.swing.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.util.Arrays;

import org.javabuilders.swing.verify.GuiVerifier;
import org.junit.jupiter.api.Test;

import com.example.verify.BrokenPanel;
import com.example.verify.GoodPanel;
import com.example.verify.ServicePanel;

class GuiVerifierTest {

	@Test
	void verifiesAllTheGuisOfAPackage() {
		GuiVerifier.Report report = new GuiVerifier().verifyPackage("com.example.verify");

		assertThat(report.getVerified()).contains("com.example.verify.GoodPanel", "com.example.verify.Outer$InnerPanel",
				"com.example.verify.sub.SubPanel");
		if (!GraphicsEnvironment.isHeadless()) {
			assertThat(report.getVerified()).contains("com.example.verify.GoodDialog");
		}
		assertThat(report.getProblems()).hasSize(1);
		assertThat(report.getProblems().get(0).getController()).isEqualTo("com.example.verify.BrokenPanel");
		assertThat(report.getProblems().get(0).getMessage()).contains("Unable to find method to call for name \"save\"");
		assertThat(report.getSkipped()).containsKey("com.example.verify.ServicePanel");
		assertThat(report.getSkipped().get("com.example.verify.ServicePanel"))
				.contains("factory(ServicePanel.class, () -> new ServicePanel(...))");
		assertThat(report.getSkipped()).containsKey("com/example/verify/Shared.yml");
		assertThat(report.isOk()).isFalse();
	}

	@Test
	void factoryForConstructorsWithArguments() {
		GuiVerifier.Report report = new GuiVerifier()
				.factory(ServicePanel.class, () -> new ServicePanel("fake service"))
				.verify(ServicePanel.class, GoodPanel.class);

		assertThat(report.getVerified()).containsExactly("com.example.verify.ServicePanel", "com.example.verify.GoodPanel");
		report.assertNoProblems();
	}

	@Test
	void assertNoProblemsReportsEveryProblem() {
		assertThatExceptionOfType(AssertionError.class)
			.isThrownBy(() -> new GuiVerifier().verify(GoodPanel.class, BrokenPanel.class).assertNoProblems())
			.withMessageContaining("1 verified, 1 with problems, 0 skipped")
			.withMessageContaining("PROBLEM com.example.verify.BrokenPanel");
	}

	@Test
	void windowsAreDisposed() {
		long before = Arrays.stream(Window.getWindows()).filter(Window::isDisplayable).count();
		new GuiVerifier().verifyPackage("com.example.verify");
		long after = Arrays.stream(Window.getWindows()).filter(Window::isDisplayable).count();
		assertThat(after).isEqualTo(before);
	}

	public static boolean setupCalled;

	public static void setup() {
		setupCalled = true;
	}

	@Test
	void commandLine() throws Exception {
		java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
		java.io.PrintStream out = new java.io.PrintStream(bytes, true, java.nio.charset.StandardCharsets.UTF_8);

		assertThat(GuiVerifier.run(new String[] { "--setup", GuiVerifierTest.class.getName() + ".setup",
				"com.example.verify.sub" }, out)).isZero();
		assertThat(setupCalled).isTrue();
		assertThat(GuiVerifier.run(new String[] { "com.example.verify" }, out)).isEqualTo(1);
		assertThat(GuiVerifier.run(new String[] {}, out)).isEqualTo(2);
		assertThat(bytes.toString(java.nio.charset.StandardCharsets.UTF_8))
				.contains("== com.example.verify.sub: 1 verified, 0 with problems, 0 skipped")
				.contains("PROBLEM com.example.verify.BrokenPanel");
	}
}
