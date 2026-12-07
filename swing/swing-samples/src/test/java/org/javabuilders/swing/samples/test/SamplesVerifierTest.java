package org.javabuilders.swing.samples.test;

import java.awt.GraphicsEnvironment;

import org.javabuilders.swing.samples.SwingSamplesFrame;
import org.javabuilders.swing.verify.GuiVerifier;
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
}
