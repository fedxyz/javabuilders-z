package org.javabuilders.swing.docs;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.ListResourceBundle;

import javax.swing.JTextField;

import org.javabuilders.BuildException;
import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.handler.validation.ValidationMessageList;
import org.javabuilders.swing.SwingJavaBuilder;
import org.junit.jupiter.api.Test;

/**
 * Checks the statements of docs/validation.md
 */
class DocsValidationTest {

	public static class Messages extends ListResourceBundle {
		@Override
		protected Object[][] getContents() {
			return new Object[][] {
				{ "label.quantity", "Quantity" },
				{ "message.error.mandatory", "{0} cannot be empty" },
			};
		}
	}

	private BuildResult build(String fields, String validate, java.util.ResourceBundle... bundles) {
		return Builder.buildFromString(SwingJavaBuilder.getConfig(), this, "JPanel:\n" + fields + "validate:\n" + validate, bundles);
	}

	private static void set(BuildResult r, String name, String text) {
		((JTextField) r.get(name)).setText(text);
	}

	private static String messages(BuildResult r) {
		StringBuilder b = new StringBuilder();
		r.getValidationMessages().forEach(m -> b.append(m.getMessage()).append('|'));
		return b.toString();
	}

	@Test
	void pageExample() {
		BuildResult r = build(
			"""
			    - JTextField(name=txtCode)
			    - JTextField(name=txtEmail)
			    - JTextField(name=txtQuantity)
			    - JTextField(name=txtFrom)
			    - JTextField(name=txtTo)
			""",
			"""
			    - txtCode.text: {label: Code, mandatory: true, regex: "[A-Z]-[0-9]+", regexMessage: "''{0}'' must be like A-123"}
			    - txtEmail.text: {label: Email, email: true}
			    - txtQuantity.text: {label: Quantity, type: int, minValue: 1, maxValue: 999}
			    - txtFrom.text: {label: From, dateFormat: dd/MM/yyyy}
			    - txtTo.text: {label: To, dateFormat: dd/MM/yyyy, greaterOrEqual: txtFrom.text}
			""");
		// mandatory and empty: only the mandatory message, the other checks of the field don't run
		assertThat(messages(r)).isEqualTo("\"Code\" is a required field.|");
		assertThat(r.validate(false)).isFalse();

		set(r, "txtCode", "x");
		set(r, "txtEmail", "no");
		set(r, "txtQuantity", "0");
		set(r, "txtFrom", "02/01/2026");
		set(r, "txtTo", "01/01/2026");
		assertThat(messages(r)).isEqualTo("""
				'Code' must be like A-123|"Email" must be a valid email address.|\
				"Quantity" cannot be less than 1.|"To" cannot be less than "From".|""");

		set(r, "txtCode", "A-1");
		set(r, "txtEmail", "a@b.it");
		set(r, "txtQuantity", "5");
		set(r, "txtTo", "03/01/2026");
		assertThat(messages(r)).isEmpty();
		assertThat(r.validate(false)).isTrue();
	}

	@Test
	void emptyFieldsAreCheckedOnlyByMandatory() {
		BuildResult r = build("    - JTextField(name=txtEmail)\n", "    - txtEmail.text: {label: Email, email: true, minLength: 5}\n");
		assertThat(messages(r)).isEmpty();
	}

	@Test
	void typeValidator() {
		BuildResult r = build("    - JTextField(name=txtQty)\n", "    - txtQty.text: {label: Quantity, type: int}\n");
		set(r, "txtQty", "1.5");
		assertThat(messages(r)).isEqualTo("\"Quantity\" is not a valid integer value.|");
	}

	@Test
	void labelFromResourceAndMessageOverride() {
		BuildResult r = build("    - JTextField(name=txtQty)\n", "    - txtQty.text: {label: label.quantity, mandatory: true}\n", new Messages());
		assertThat(messages(r)).isEqualTo("Quantity cannot be empty|");
	}

	@Test
	void withoutLabelTheLayoutLabelAtTheLeftIsTheFieldName() {
		BuildResult r = build("    - MigLayout: |\n        \"Item code:\"   txtCode\n", "    - txtCode.text: {mandatory: true}\n");
		assertThat(messages(r)).isEqualTo("\"Item code\" is a required field.|");
		assertThat(((javax.swing.JLabel) r.get("lblItemCode")).getLabelFor()).isSameAs(r.get("txtCode"));
	}

	@Test
	void withoutLabelTheLabelForIsTheFieldName() {
		BuildResult r = build("    - JTextField(name=txtCode)\n    - JLabel(name=lblCode, text=Code, labelFor=${txtCode})\n",
				"    - txtCode.text: {mandatory: true}\n");
		assertThat(messages(r)).isEqualTo("\"Code\" is a required field.|");
	}

	@Test
	void withoutLabelTheToolTipIsTheFieldName() {
		BuildResult r = build("    - JTextField(name=txtCode, toolTipText=Item code)\n", "    - txtCode.text: {mandatory: true}\n");
		assertThat(messages(r)).isEqualTo("\"Item code\" is a required field.|");
	}

	@Test
	void withoutAnyFieldNameTheBuildFails() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> build("    - JTextField(name=txtQty)\n", "    - txtQty.text: {mandatory: true}\n"))
			.withMessageContaining("validate: no field name for [txtQty.text]")
			.withMessageContaining("Add a label (- txtQty.text: {label: Code, mandatory: true})");
	}

	@Test
	void unknownNameIsAnError() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> build("    - JTextField(name=txtQty)\n", "    - txtQyt.text: {label: Quantity, mandatory: true}\n"))
			.withMessage("validate: [txtQyt.text] is not the name of a component or named object, so the validation would never run. Check the spelling");
	}

	@Test
	void unknownKeyIsAnError() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> build("    - JTextField(name=txtQty)\n", "    - txtQty.text: {label: Quantity, mandatry: true}\n"))
			.withMessage("Unable to set value on object for key: mandatry");
	}

	@Test
	void customValidatorRunsLast() {
		BuildResult r = build("    - JTextField(name=txtQty)\n", "    - txtQty.text: {label: Quantity, mandatory: true}\n");
		r.getValidators().add(list -> list.add(new org.javabuilders.handler.validation.ValidationMessage("custom")));
		ValidationMessageList list = r.getValidationMessages();
		assertThat(list.get(1).getMessage()).isEqualTo("custom");
	}
}
