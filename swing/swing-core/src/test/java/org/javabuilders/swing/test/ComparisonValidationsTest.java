package org.javabuilders.swing.test;

import static org.junit.Assert.*;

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
import org.junit.Test;

/**
 * Comparison validators: greaterThan, greaterOrEqual, lessThan, lessOrEqual
 */
public class ComparisonValidationsTest {

	private static final String FIELDS =
		"JPanel(name=panel): \n" +
		"    - JTextField(name=from)\n" +
		"    - JTextField(name=to)\n" +
		"    - JTextField(name=other)\n";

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
	public void numericTextsAreComparedAsNumbers() {
		BuildResult result = build(
			"    - from.text: {label: From}\n" +
			"    - to.text: {label: To, greaterOrEqual: from.text}");

		// "10" < "9" as strings, but not as numbers
		assertEquals(0, validate(result, "9", "10").size());
		assertEquals(0, validate(result, "10", "10").size());

		ValidationMessageList list = validate(result, "10", "9");
		assertEquals(1, list.size());
		assertEquals("\"To\" cannot be less than \"From\".", list.get(0).getMessage());
	}

	@Test
	public void greaterThanRejectsEqualValues() {
		BuildResult result = build(
			"    - from.text: {label: From}\n" +
			"    - to.text: {label: To, greaterThan: from.text}");

		assertEquals(0, validate(result, "1.5", "2").size());

		ValidationMessageList list = validate(result, "2", "2.0");
		assertEquals(1, list.size());
		assertEquals("\"To\" must be greater than \"From\".", list.get(0).getMessage());
	}

	@Test
	public void lessThanAndLessOrEqual() {
		BuildResult result = build(
			"    - to.text: {label: To}\n" +
			"    - from.text: {label: From, lessThan: to.text}");
		assertEquals(0, validate(result, "1", "2").size());
		assertEquals("\"From\" must be less than \"To\".", validate(result, "2", "2").get(0).getMessage());

		result = build(
			"    - to.text: {label: To}\n" +
			"    - from.text: {label: From, lessOrEqual: to.text}");
		assertEquals(0, validate(result, "2", "2").size());
		assertEquals("\"From\" cannot be more than \"To\".", validate(result, "3", "2").get(0).getMessage());
	}

	@Test
	public void nonNumericTextsAreComparedAsStrings() {
		BuildResult result = build(
			"    - from.text: {label: From}\n" +
			"    - to.text: {label: To, greaterOrEqual: from.text}");

		assertEquals(0, validate(result, "apple", "banana").size());
		assertEquals(1, validate(result, "banana", "apple").size());
	}

	@Test
	public void textDatesWithDateFormatAreComparedAsDates() {
		BuildResult result = build(
			"    - from.text: {label: From, dateFormat: dd/MM/yyyy}\n" +
			"    - to.text: {label: To, dateFormat: dd/MM/yyyy, greaterOrEqual: from.text}");

		// "01/01/2026" < "31/12/2025" as strings, but not as dates
		assertEquals(0, validate(result, "31/12/2025", "01/01/2026").size());

		ValidationMessageList list = validate(result, "01/01/2026", "31/12/2025");
		assertEquals(1, list.size());
		assertEquals("\"To\" cannot be less than \"From\".", list.get(0).getMessage());
	}

	@Test
	public void invalidTextDateIsLeftToTheDateFormatValidator() {
		BuildResult result = build(
			"    - from.text: {label: From, dateFormat: dd/MM/yyyy}\n" +
			"    - to.text: {label: To, dateFormat: dd/MM/yyyy, greaterOrEqual: from.text}");

		ValidationMessageList list = validate(result, "01/01/2026", "not a date");
		assertEquals(1, list.size());
		assertTrue(list.get(0).getMessage(), list.get(0).getMessage().contains("valid date"));
	}

	@Test
	public void dateValuesAreCompared() {
		String yaml =
			"JPanel(name=panel): \n" +
			"    - JSpinner(name=dateFrom)\n" +
			"    - JSpinner(name=dateTo)\n" +
			"validate: \n" +
			"    - dateFrom.value: {label: From}\n" +
			"    - dateTo.value: {label: To, greaterOrEqual: dateFrom.value}";
		BuildResult result = Builder.buildFromString(config, this, yaml);
		JSpinner from = (JSpinner) result.get("dateFrom");
		JSpinner to = (JSpinner) result.get("dateTo");
		from.setModel(new SpinnerDateModel());
		to.setModel(new SpinnerDateModel());

		from.setValue(date(2025, Calendar.DECEMBER, 31));
		to.setValue(date(2026, Calendar.JANUARY, 1));
		assertEquals(0, result.getValidationMessages().size());

		to.setValue(date(2025, Calendar.DECEMBER, 30));
		ValidationMessageList list = result.getValidationMessages();
		assertEquals(1, list.size());
		assertEquals("\"To\" cannot be less than \"From\".", list.get(0).getMessage());
	}

	@Test
	public void emptyValuesAreLeftToTheMandatoryValidator() {
		BuildResult result = build(
			"    - from.text: {label: From}\n" +
			"    - to.text: {label: To, greaterOrEqual: from.text}");

		assertEquals(0, validate(result, "", "5").size());
		assertEquals(0, validate(result, "5", "").size());
		assertEquals(0, validate(result, "  ", "5").size());
	}

	@Test
	public void otherLabelDefaultsWhenTheOtherFieldHasNoValidations() {
		BuildResult result = build("    - to.text: {label: To, greaterOrEqual: from.text}");

		ValidationMessageList list = validate(result, "10", "9");
		assertEquals(1, list.size());
		assertTrue(list.get(0).getMessage(), list.get(0).getMessage().startsWith("\"To\" cannot be less than "));
	}

	@Test
	public void unknownOtherFieldIsAnError() {
		BuildResult result = build("    - to.text: {label: To, greaterOrEqual: missing.text}");
		try {
			validate(result, "1", "2");
			fail("Expected BuildException");
		} catch (BuildException ex) {
			assertTrue(ex.getMessage(), ex.getMessage().contains("missing"));
		}
	}

	@Test
	public void incompatibleTypesAreAnError() {
		String yaml =
			"JPanel(name=panel): \n" +
			"    - JSpinner(name=dateFrom)\n" +
			"    - JTextField(name=to)\n" +
			"validate: \n" +
			"    - to.text: {label: To, greaterOrEqual: dateFrom.value}";
		BuildResult result = Builder.buildFromString(config, this, yaml);
		JSpinner from = (JSpinner) result.get("dateFrom");
		from.setModel(new SpinnerDateModel());
		from.setValue(date(2025, Calendar.DECEMBER, 31));
		((JTextField) result.get("to")).setText("hello");

		try {
			result.getValidationMessages();
			fail("Expected BuildException");
		} catch (BuildException ex) {
			assertTrue(ex.getMessage(), ex.getMessage().contains("cannot compare"));
		}
	}

	private static Date date(int year, int month, int day) {
		return new GregorianCalendar(year, month, day).getTime();
	}
}
