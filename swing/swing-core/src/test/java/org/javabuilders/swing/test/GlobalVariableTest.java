package org.javabuilders.swing.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import org.javabuilders.BuildException;
import org.javabuilders.swing.SwingJavaBuilder;
import org.junit.jupiter.api.Test;

/**
 * A global variable is registered once: registering the same name again is an error (it used to replace
 * the value silently, because the duplicate check compared the map with itself)
 */
class GlobalVariableTest {

	@Test
	void duplicateNameIsAnError() {
		SwingJavaBuilder.getConfig().addGlobalVariable("$${globalVariableTestDuplicate}", "first");

		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> SwingJavaBuilder.getConfig().addGlobalVariable("$${globalVariableTestDuplicate}", "second"))
			.withMessage("A global variable $${globalVariableTestDuplicate} already exists");
		assertThat(SwingJavaBuilder.getConfig().getGlobalVariable("$${globalVariableTestDuplicate}", String.class))
			.isEqualTo("first");
	}

	@Test
	void nameMustHaveTheGlobalVariableFormat() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> SwingJavaBuilder.getConfig().addGlobalVariable("dateFormat", "x"))
			.withMessageContaining("is not a valid global variable");
	}
}
