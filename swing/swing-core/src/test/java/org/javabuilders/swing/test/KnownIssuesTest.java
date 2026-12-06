package org.javabuilders.swing.test;

import static org.assertj.core.api.Assertions.assertThat;

import org.javabuilders.swing.SwingJavaBuilder;

import org.junit.jupiter.api.Test;

/**
 * Characterization tests: they pin the current behavior of the known issues listed in TODO2 section 8b,
 * as observed by running the code. They do not say this behavior is right: a fix of one of these issues
 * must change its test, in the same commit, so that the change of behavior is explicit.
 */
class KnownIssuesTest {

	/** 8b-6: adding a global variable twice does not fail: the second value replaces the first */
	@Test
	void duplicateGlobalVariableReplacesTheValue() {
		SwingJavaBuilder.getConfig().addGlobalVariable("$${knownIssuesDuplicate}", "first");
		SwingJavaBuilder.getConfig().addGlobalVariable("$${knownIssuesDuplicate}", "second");

		assertThat(SwingJavaBuilder.getConfig().getGlobalVariable("$${knownIssuesDuplicate}", String.class)).isEqualTo("second");
	}
}
