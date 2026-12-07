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

	/** A component with an overloaded setter: getMethods() returns the two in no particular order */
	public static class OverloadedPanel extends javax.swing.JPanel {
		private Object value;

		public void setValue(String... texts) {
			value = texts;
		}

		public void setValue(java.text.DateFormat... formats) {
			value = formats;
		}

		public Object getValue() {
			return value;
		}
	}

	@Test
	void overloadedSetterUsesTheOneThatAcceptsTheValue() {
		String[] texts = { "a" };
		java.text.DateFormat[] formats = { new java.text.SimpleDateFormat("dd/MM/yyyy") };
		SwingJavaBuilder.getConfig().addGlobalVariable("$${globalVariableTestTexts}", texts);
		SwingJavaBuilder.getConfig().addGlobalVariable("$${globalVariableTestFormats}", formats);
		if (!SwingJavaBuilder.getConfig().getTypeAliases().containsKey("OverloadedPanel")) {
			SwingJavaBuilder.getConfig().addType(OverloadedPanel.class);
		}

		for (Object[] c : new Object[][] { { "$${globalVariableTestTexts}", texts }, { "$${globalVariableTestFormats}", formats } }) {
			OverloadedPanel panel = (OverloadedPanel) org.javabuilders.Builder.buildFromString(SwingJavaBuilder.getConfig(),
					this, "JPanel:\n    - OverloadedPanel(name=p, value=" + c[0] + ")\n").get("p");
			assertThat(panel.getValue()).isSameAs(c[1]);
		}
	}
}
