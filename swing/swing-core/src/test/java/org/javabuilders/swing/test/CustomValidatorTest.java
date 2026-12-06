package org.javabuilders.swing.test;

import static org.junit.Assert.*;

import javax.swing.JTextField;

import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.handler.validation.ValidationMessage;
import org.javabuilders.handler.validation.ValidationMessageList;
import org.javabuilders.swing.SwingJavaBuilder;
import org.junit.Test;

/**
 * Custom validators added from Java code, as shown in the documentation ("Adding custom validators")
 */
public class CustomValidatorTest {

	private static final String YAML =
		"JPanel(name=panel): \n" +
		"    - JTextField(name=password)\n" +
		"    - JTextField(name=confirm)\n" +
		"validate: \n" +
		"    - password.text: {label: Password, mandatory: true}\n";

	@Test
	public void lambdaCustomValidator() {
		BuildResult result = Builder.buildFromString(SwingJavaBuilder.getConfig(), this, YAML);
		JTextField password = (JTextField) result.get("password");
		JTextField confirm = (JTextField) result.get("confirm");

		// same code as in the documentation
		result.getValidators().add(list -> {
			if (!password.getText().equals(confirm.getText())) {
				list.add(new ValidationMessage("The two passwords do not match"));
			}
		});

		password.setText("secret");
		confirm.setText("other");
		ValidationMessageList list = result.getValidationMessages();
		assertEquals(1, list.size());
		assertEquals("The two passwords do not match", list.get(0).getMessage());

		confirm.setText("secret");
		assertEquals(0, result.getValidationMessages().size());
	}

	@Test
	public void customValidatorsRunAfterThePropertyValidators() {
		BuildResult result = Builder.buildFromString(SwingJavaBuilder.getConfig(), this, YAML);
		result.getValidators().add(list -> list.add(new ValidationMessage("custom")));

		ValidationMessageList list = result.getValidationMessages();
		assertEquals(2, list.size());
		assertTrue(list.get(0).getMessage().contains("Password"));
		assertEquals("custom", list.get(1).getMessage());
	}
}
