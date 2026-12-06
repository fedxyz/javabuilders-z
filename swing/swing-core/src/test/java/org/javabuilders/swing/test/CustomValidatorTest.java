package org.javabuilders.swing.test;

import static org.assertj.core.api.Assertions.assertThat;

import javax.swing.JTextField;

import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.handler.validation.ValidationMessage;
import org.javabuilders.handler.validation.ValidationMessageList;
import org.javabuilders.swing.SwingJavaBuilder;
import org.junit.jupiter.api.Test;

/**
 * Custom validators added from Java code, as shown in the documentation ("Adding custom validators")
 */
class CustomValidatorTest {

	private static final String YAML =
		"JPanel(name=panel): \n" +
		"    - JTextField(name=password)\n" +
		"    - JTextField(name=confirm)\n" +
		"validate: \n" +
		"    - password.text: {label: Password, mandatory: true}\n";

	@Test
	void lambdaCustomValidator() {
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
		assertThat(list).hasSize(1);
		assertThat(list.get(0).getMessage()).isEqualTo("The two passwords do not match");

		confirm.setText("secret");
		assertThat(result.getValidationMessages()).hasSize(0);
	}

	@Test
	void customValidatorsRunAfterThePropertyValidators() {
		BuildResult result = Builder.buildFromString(SwingJavaBuilder.getConfig(), this, YAML);
		result.getValidators().add(list -> list.add(new ValidationMessage("custom")));

		ValidationMessageList list = result.getValidationMessages();
		assertThat(list).hasSize(2);
		assertThat(list.get(0).getMessage()).contains("Password");
		assertThat(list.get(1).getMessage()).isEqualTo("custom");
	}
}
