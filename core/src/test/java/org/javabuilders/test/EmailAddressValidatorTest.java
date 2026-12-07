package org.javabuilders.test;

import static org.assertj.core.api.Assertions.assertThat;

import org.javabuilders.BuildResult;
import org.javabuilders.NamedObjectProperty;
import org.javabuilders.handler.validation.ValidationMessageList;
import org.javabuilders.handler.validation.validator.EmailAddressValidator;
import org.junit.jupiter.api.Test;

class EmailAddressValidatorTest {

	private final EmailAddressValidator validator = new EmailAddressValidator(
			new NamedObjectProperty("email", "text"), "Email", "{0} is not a valid email address",
			new BuildResult(new TestBuilderConfig(), this));

	private ValidationMessageList validate(Object value) {
		ValidationMessageList list = new ValidationMessageList();
		validator.validate(value, list);
		return list;
	}

	@Test
	void emptyValueIsNotValidated() {
		// an empty field is checked by the "mandatory" validator, not by this one
		assertThat(validate("")).isEmpty();
	}

	@Test
	void validAddressPasses() {
		assertThat(validate("john.doe@example.com")).isEmpty();
	}

	@Test
	void invalidAddressFails() {
		ValidationMessageList list = validate("john.doe");

		assertThat(list).hasSize(1);
		assertThat(list.get(0).getMessage()).isEqualTo("Email is not a valid email address");
	}
}
