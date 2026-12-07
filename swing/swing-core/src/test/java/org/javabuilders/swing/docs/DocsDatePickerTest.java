package org.javabuilders.swing.docs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.awt.GraphicsEnvironment;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import org.javabuilders.BuildException;
import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.swing.SwingJavaBuilder;
import org.jdesktop.swingx.JXDatePicker;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Checks the date picker section of docs/components.md: SwingX JXDatePicker with binding and validation
 */
public class DocsDatePickerTest {

	/** The bean edited by the panel */
	public static class Period {
		private Date from;
		private Date to;

		public Date getFrom() {
			return from;
		}

		public void setFrom(Date from) {
			this.from = from;
		}

		public Date getTo() {
			return to;
		}

		public void setTo(Date to) {
			this.to = to;
		}
	}

	private final Period period = new Period();
	private JXDatePicker dateFrom;
	private JXDatePicker dateTo;

	public Period getPeriod() {
		return period;
	}

	private static final String YAML = """
		JPanel:
		    - JXDatePicker(name=dateFrom, formats=$${pickerFormats})
		    - JXDatePicker(name=dateTo, formats=$${pickerFormats})
		    - MigLayout: |
		        "From"  dateFrom
		        "To"    dateTo
		bind:
		    - dateFrom.date: this.period.from
		    - dateTo.date: this.period.to
		validate:
		    - dateFrom.date: {label: From, mandatory: true}
		    - dateTo.date: {label: To, greaterOrEqual: dateFrom.date}
		""";

	private static boolean formatsRegistered;

	@BeforeAll
	static void register() {
		if (!SwingJavaBuilder.getConfig().getTypeAliases().containsKey("JXDatePicker")) {
			SwingJavaBuilder.getConfig().addType(JXDatePicker.class);
		}
		if (!formatsRegistered) { // a global variable can be registered only once
			formatsRegistered = true;
			SwingJavaBuilder.getConfig().addGlobalVariable("$${pickerFormats}",
					new DateFormat[] { new SimpleDateFormat("dd/MM/yyyy") });
		}
	}

	private static Date date(int year, int month, int day) {
		return new GregorianCalendar(year, month - 1, day).getTime();
	}

	@Test
	void bindingAndValidation() throws Exception {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
		SwingUtilities.invokeAndWait(() -> {
			BuildResult r = Builder.buildFromString(SwingJavaBuilder.getConfig(), this, YAML);
			assertThat(r.getRoot()).isInstanceOf(JPanel.class);
			assertThat(dateFrom.getFormats()[0].format(date(2026, 12, 7))).isEqualTo("07/12/2026");

			// picker -> bean
			dateFrom.setDate(date(2026, 1, 10));
			assertThat(period.getFrom()).isEqualTo(date(2026, 1, 10));

			// empty mandatory date
			dateFrom.setDate(null);
			assertThat(r.validate(false)).isFalse();
			assertThat(r.getValidationMessages().toString()).contains("From");

			// "to" before "from"
			dateFrom.setDate(date(2026, 1, 10));
			dateTo.setDate(date(2026, 1, 9));
			assertThat(r.validate(false)).isFalse();
			assertThat(r.getValidationMessages().toString()).contains("\"To\" cannot be less than \"From\"");

			dateTo.setDate(date(2026, 1, 10));
			assertThat(r.validate(false)).isTrue();
			assertThat(period.getTo()).isEqualTo(date(2026, 1, 10));
		});
	}

	@Test
	void beanToPicker() throws Exception {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
		SwingUtilities.invokeAndWait(() -> {
			period.setFrom(date(2026, 3, 1));
			Builder.buildFromString(SwingJavaBuilder.getConfig(), this, YAML);
			assertThat(dateFrom.getDate()).isEqualTo(date(2026, 3, 1));
			Calendar c = Calendar.getInstance();
			c.setTime(dateFrom.getDate());
			assertThat(c.get(Calendar.MONTH)).isEqualTo(Calendar.MARCH);
		});
	}

	@Test
	void formatsIsNotAText() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> Builder.buildFromString(SwingJavaBuilder.getConfig(), this,
					"JPanel:\n    - JXDatePicker(name=dateFrom, formats=dd/MM/yyyy)\n"))
			.withMessageContaining("JXDatePicker.formats : unable to set value \"dd/MM/yyyy\"");
	}
}
