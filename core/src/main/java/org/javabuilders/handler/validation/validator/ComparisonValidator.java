package org.javabuilders.handler.validation.validator;

import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import org.javabuilders.BuildException;
import org.javabuilders.BuildResult;
import org.javabuilders.NamedObjectProperty;
import org.javabuilders.handler.validation.ValidationMessage;
import org.javabuilders.handler.validation.ValidationMessageList;
import org.javabuilders.util.PropertyUtils;

/**
 * Compares the value of a property with the value of another property, e.g. a "to" date that cannot
 * be before the "from" date:
 *
 * <pre>
 * validate:
 *     - dateTo.date: {label: To, greaterOrEqual: dateFrom.date}
 * </pre>
 *
 * Works with any {@link Comparable} values of compatible types (dates, numbers, strings).
 * Texts that are both numbers are compared as numbers; texts of a property with a {@code dateFormat}
 * are compared as dates. Nothing is reported when either value is empty or cannot be read in its
 * format: the mandatory, type and dateFormat validators report those.
 */
public class ComparisonValidator extends AbstractValidator {

	/** The available comparisons, with their YAML key and default message resource key */
	public enum Operator {
		GREATER_THAN("greaterThan") {
			boolean accepts(int comparison) { return comparison > 0; }
		},
		GREATER_OR_EQUAL("greaterOrEqual") {
			boolean accepts(int comparison) { return comparison >= 0; }
		},
		LESS_THAN("lessThan") {
			boolean accepts(int comparison) { return comparison < 0; }
		},
		LESS_OR_EQUAL("lessOrEqual") {
			boolean accepts(int comparison) { return comparison <= 0; }
		};

		private final String key;

		Operator(String key) {
			this.key = key;
		}

		/** @return the key used in the YAML validate: section, e.g. "greaterOrEqual" */
		public String getKey() {
			return key;
		}

		/** @return the resource key of the default message, e.g. "message.error.greaterOrEqual" */
		public String getMessageKey() {
			return "message.error." + key;
		}

		/** @param comparison result of compareTo(value, other value) */
		abstract boolean accepts(int comparison);
	}

	private final Operator operator;
	private final NamedObjectProperty otherProperty;
	private final String otherLabel;
	private final String dateFormat;
	private final String otherDateFormat;
	private final Locale locale;

	/**
	 * @param property The property to validate
	 * @param label Label of the property, for the message
	 * @param messageFormat Message format (or resource key): {0} is the label, {1} the label of the other property
	 * @param result Build result
	 * @param operator The comparison
	 * @param otherProperty The property to compare with, e.g. "dateFrom.date"
	 * @param otherLabel Label of the other property, for the message
	 * @param dateFormat Date format of the property if its value is a text date, otherwise null
	 * @param otherDateFormat Date format of the other property if its value is a text date, otherwise null
	 * @param locale Locale for the date formats
	 */
	public ComparisonValidator(NamedObjectProperty property, String label, String messageFormat, BuildResult result,
			Operator operator, NamedObjectProperty otherProperty, String otherLabel,
			String dateFormat, String otherDateFormat, Locale locale) {
		super(property, label, messageFormat, result);
		this.operator = operator;
		this.otherProperty = otherProperty;
		this.otherLabel = otherLabel;
		this.dateFormat = dateFormat;
		this.otherDateFormat = otherDateFormat;
		this.locale = locale;
	}

	public void validate(Object value, ValidationMessageList list) {
		Object otherValue = getOtherValue();

		Object a = normalize(value, dateFormat);
		Object b = normalize(otherValue, otherDateFormat);
		if (a == null || b == null) {
			return;
		}

		if (!operator.accepts(compare(a, b))) {
			list.add(new ValidationMessage(getProperty(), getMessage(getLabel(), otherLabel)));
		}
	}

	/** @return the operator */
	public Operator getOperator() {
		return operator;
	}

	/** @return the property this one is compared with */
	public NamedObjectProperty getOtherProperty() {
		return otherProperty;
	}

	private Object getOtherValue() {
		Object namedObject = getResult().get(otherProperty.getName());
		if (namedObject == null) {
			throw new BuildException("Validator {0} on \"{1}\": \"{2}\" is not a named object",
					operator.getKey(), getProperty(), otherProperty.getName());
		}
		try {
			return PropertyUtils.getNestedProperty(namedObject, otherProperty.getPropertyExpression());
		} catch (Exception ex) {
			throw new BuildException(ex, "Validator {0} on \"{1}\": unable to read \"{2}\": {3}",
					operator.getKey(), getProperty(), otherProperty, ex.getMessage());
		}
	}

	/**
	 * @return the value to compare: a Date for text dates, a BigDecimal for numbers and numeric texts,
	 *         the value itself otherwise; null if empty or not readable
	 */
	private Object normalize(Object value, String format) {
		if (value == null) {
			return null;
		}
		if (value instanceof String string) {
			String text = string.trim();
			if (text.isEmpty()) {
				return null;
			}
			if (format != null) {
				return parseDate(text, format);
			}
			BigDecimal number = toNumber(text);
			return number != null ? number : text;
		}
		if (value instanceof Number) {
			BigDecimal number = toNumber(value.toString());
			return number != null ? number : value;
		}
		return value;
	}

	private Date parseDate(String text, String format) {
		SimpleDateFormat sdf = new SimpleDateFormat(format, locale);
		sdf.setLenient(false);
		try {
			return sdf.parse(text);
		} catch (ParseException ex) {
			return null; // reported by the dateFormat validator
		}
	}

	private static BigDecimal toNumber(String text) {
		try {
			return new BigDecimal(text);
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private int compare(Object a, Object b) {
		if (a instanceof Comparable comparable && (a.getClass().isInstance(b) || b.getClass().isInstance(a))) {
			try {
				return comparable.compareTo(b);
			} catch (ClassCastException ex) {
				// reported below
			}
		}
		throw new BuildException("Validator {0} on \"{1}\": cannot compare {2} ({3}) with \"{4}\" {5} ({6})",
				operator.getKey(), getProperty(), a, a.getClass().getName(), otherProperty, b, b.getClass().getName());
	}
}
