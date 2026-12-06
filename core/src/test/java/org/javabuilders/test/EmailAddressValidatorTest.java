package org.javabuilders.test;

import static org.junit.Assert.*;

import org.javabuilders.BuildResult;
import org.javabuilders.NamedObjectProperty;
import org.javabuilders.handler.validation.ValidationMessageList;
import org.javabuilders.handler.validation.validator.EmailAddressValidator;
import org.junit.Test;

public class EmailAddressValidatorTest {

	private final EmailAddressValidator validator = new EmailAddressValidator(
			new NamedObjectProperty("email", "text"), "Email", "{0} is not a valid email address",
			new BuildResult(new TestBuilderConfig(), this));

	private ValidationMessageList validate(Object value) {
		ValidationMessageList list = new ValidationMessageList();
		validator.validate(value, list);
		return list;
	}

	@Test
	public void emptyValueIsNotValidated() {
		// an empty field is checked by the "mandatory" validator, not by this one
		assertTrue(validate("").isEmpty());
	}

	@Test
	public void validAddressPasses() {
		assertTrue(validate("john.doe@example.com").isEmpty());
	}

	@Test
	public void invalidAddressFails() {
		ValidationMessageList list = validate("john.doe");

		assertEquals(1, list.size());
		assertEquals("Email is not a valid email address", list.get(0).getMessage());
	}
}
