package org.javabuilders.swing.samples.test;

import java.awt.GraphicsEnvironment;

import org.javabuilders.swing.samples.SwingSamplesFrame;
import org.javabuilders.swing.verify.GuiVerifier;
import org.javabuilders.swing.verify.YamlValidator;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Builds every GUI of the samples with GuiVerifier, as an application would do in its own tests
 */
class SamplesVerifierTest {

	@BeforeAll
	static void configure() {
		SwingSamplesFrame.init(); // the same configuration as the samples application at startup
	}

	@Test
	void allSamplesBuild() {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(), "the samples include windows");
		GuiVerifier.Report report = new GuiVerifier().verifyPackage("org.javabuilders.swing.samples");
		report.assertNoProblems();
	}

	@Test
	void allSamplesPassTheYamlValidator() throws Exception {
		java.util.List<YamlValidator.FileResult> results = new YamlValidator()
				.validateFolder(java.nio.file.Path.of("src/main/java"), getClass().getClassLoader());
		org.assertj.core.api.Assertions.assertThat(results).hasSize(19);
		org.assertj.core.api.Assertions.assertThat(results).as(YamlValidator.report(results))
			.allSatisfy(r -> org.assertj.core.api.Assertions.assertThat(r.problems()).isEmpty());
	}
}
