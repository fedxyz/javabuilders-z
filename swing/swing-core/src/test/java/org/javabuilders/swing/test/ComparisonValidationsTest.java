package org.javabuilders.swing.test;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;

import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;

import org.javabuilders.BuildException;
import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.BuilderConfig;
import org.javabuilders.handler.validation.ValidationMessageList;
import org.javabuilders.swing.SwingJavaBuilder;
import org.junit.jupiter.api.Test;

/**
 * Comparison validators: greaterThan, greaterOrEqual, lessThan, lessOrEqual
 */
class ComparisonValidationsTest {

	private static final String FIELDS =
		"""
		JPanel(name=panel):\s
		    - JTextField(name=from)
		    - JTextField(name=to)
		    - JTextField(name=other)
		""";

	private final BuilderConfig config = SwingJavaBuilder.getConfig();

	private BuildResult build(String validations) {
		return Builder.buildFromString(config, this, FIELDS + "validate: \n" + validations);
	}

	private static ValidationMessageList validate(BuildResult result, String from, String to) {
		((JTextField) result.get("from")).setText(from);
		((JTextField) result.get("to")).setText(to);
		return result.getValidationMessages();
	}

	@Test
	void numericTextsAreComparedAsNumbers() {
		BuildResult result = build(
			"""
			    - from.text: {label: From}
			    - to.text: {label: To, greaterOrEqual: from.text}\
			""");

		// "10" < "9" as strings, but not as numbers
		assertThat(validate(result, "9", "10")).hasSize(0);
		assertThat(validate(result, "10", "10")).hasSize(0);

		ValidationMessageList list = validate(result, "10", "9");
		assertThat(list).hasSize(1);
		assertThat(list.get(0).getMessage()).isEqualTo("\"To\" cannot be less than \"From\".");
	}

	@Test
	void greaterThanRejectsEqualValues() {
		BuildResult result = build(
			"""
			    - from.text: {label: From}
			    - to.text: {label: To, greaterThan: from.text}\
			""");

		assertThat(validate(result, "1.5", "2")).hasSize(0);

		ValidationMessageList list = validate(result, "2", "2.0");
		assertThat(list).hasSize(1);
		assertThat(list.get(0).getMessage()).isEqualTo("\"To\" must be greater than \"From\".");
	}

	@Test
	void lessThanAndLessOrEqual() {
		BuildResult result = build(
			"""
			    - to.text: {label: To}
			    - from.text: {label: From, lessThan: to.text}\
			""");
		assertThat(validate(result, "1", "2")).hasSize(0);
		assertThat(validate(result, "2", "2").get(0).getMessage()).isEqualTo("\"From\" must be less than \"To\".");

		result = build(
			"""
			    - to.text: {label: To}
			    - from.text: {label: From, lessOrEqual: to.text}\
			""");
		assertThat(validate(result, "2", "2")).hasSize(0);
		assertThat(validate(result, "3", "2").get(0).getMessage()).isEqualTo("\"From\" cannot be more than \"To\".");
	}

	@Test
	void nonNumericTextsAreComparedAsStrings() {
		BuildResult result = build(
			"""
			    - from.text: {label: From}
			    - to.text: {label: To, greaterOrEqual: from.text}\
			""");

		assertThat(validate(result, "apple", "banana")).hasSize(0);
		assertThat(validate(result, "banana", "apple")).hasSize(1);
	}

	@Test
	void textDatesWithDateFormatAreComparedAsDates() {
		BuildResult result = build(
			"""
			    - from.text: {label: From, dateFormat: dd/MM/yyyy}
			    - to.text: {label: To, dateFormat: dd/MM/yyyy, greaterOrEqual: from.text}\
			""");

		// "01/01/2026" < "31/12/2025" as strings, but not as dates
		assertThat(validate(result, "31/12/2025", "01/01/2026")).hasSize(0);

		ValidationMessageList list = validate(result, "01/01/2026", "31/12/2025");
		assertThat(list).hasSize(1);
		assertThat(list.get(0).getMessage()).isEqualTo("\"To\" cannot be less than \"From\".");
	}

	@Test
	void invalidTextDateIsLeftToTheDateFormatValidator() {
		BuildResult result = build(
			"""
			    - from.text: {label: From, dateFormat: dd/MM/yyyy}
			    - to.text: {label: To, dateFormat: dd/MM/yyyy, greaterOrEqual: from.text}\
			""");

		ValidationMessageList list = validate(result, "01/01/2026", "not a date");
		assertThat(list).hasSize(1);
		assertThat(list.get(0).getMessage()).contains("valid date");
	}

	@Test
	void dateValuesAreCompared() {
		String yaml =
			"""
			JPanel(name=panel):\s
			    - JSpinner(name=dateFrom)
			    - JSpinner(name=dateTo)
			validate:\s
			    - dateFrom.value: {label: From}
			    - dateTo.value: {label: To, greaterOrEqual: dateFrom.value}\
			""";
		BuildResult result = Builder.buildFromString(config, this, yaml);
		JSpinner from = (JSpinner) result.get("dateFrom");
		JSpinner to = (JSpinner) result.get("dateTo");
		from.setModel(new SpinnerDateModel());
		to.setModel(new SpinnerDateModel());

		from.setValue(date(2025, Calendar.DECEMBER, 31));
		to.setValue(date(2026, Calendar.JANUARY, 1));
		assertThat(result.getValidationMessages()).hasSize(0);

		to.setValue(date(2025, Calendar.DECEMBER, 30));
		ValidationMessageList list = result.getValidationMessages();
		assertThat(list).hasSize(1);
		assertThat(list.get(0).getMessage()).isEqualTo("\"To\" cannot be less than \"From\".");
	}

	@Test
	void emptyValuesAreLeftToTheMandatoryValidator() {
		BuildResult result = build(
			"""
			    - from.text: {label: From}
			    - to.text: {label: To, greaterOrEqual: from.text}\
			""");

		assertThat(validate(result, "", "5")).hasSize(0);
		assertThat(validate(result, "5", "")).hasSize(0);
		assertThat(validate(result, "  ", "5")).hasSize(0);
	}

	@Test
	void otherLabelDefaultsWhenTheOtherFieldHasNoValidations() {
		BuildResult result = build("    - to.text: {label: To, greaterOrEqual: from.text}");

		ValidationMessageList list = validate(result, "10", "9");
		assertThat(list).hasSize(1);
		assertThat(list.get(0).getMessage()).startsWith("\"To\" cannot be less than ");
	}

	@Test
	void unknownOtherFieldIsAnError() {
		BuildResult result = build("    - to.text: {label: To, greaterOrEqual: missing.text}");
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> validate(result, "1", "2"))
			.withMessageContaining("missing");
	}

	@Test
	void incompatibleTypesAreAnError() {
		String yaml =
			"""
			JPanel(name=panel):\s
			    - JSpinner(name=dateFrom)
			    - JTextField(name=to)
			validate:\s
			    - to.text: {label: To, greaterOrEqual: dateFrom.value}\
			""";
		BuildResult result = Builder.buildFromString(config, this, yaml);
		JSpinner from = (JSpinner) result.get("dateFrom");
		from.setModel(new SpinnerDateModel());
		from.setValue(date(2025, Calendar.DECEMBER, 31));
		((JTextField) result.get("to")).setText("hello");

		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> result.getValidationMessages())
			.withMessageContaining("cannot compare");
	}

	private static Date date(int year, int month, int day) {
		return new GregorianCalendar(year, month, day).getTime();
	}
}
