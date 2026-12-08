package org.javabuilders.swing.test;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JPanel;

import org.javabuilders.BuildException;
import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.BuilderConfig;
import org.javabuilders.InstanceFactoryContext;
import org.javabuilders.swing.SwingJavaBuilder;
import org.junit.jupiter.api.Test;

/**
 * Components whose constructor needs arguments: created by a factory registered with
 * forType(...).factory(...), or set in a field of the controller before the build.
 */
public class InstanceFactoryTest {

	/** A component without a no-argument constructor */
	public static class Chart extends JPanel {
		private final String service;
		private final int size;

		public Chart(String service, int size) {
			this.service = service;
			this.size = size;
		}

		public String getService() {
			return service;
		}

		public int getSize2() {
			return size;
		}
	}

	/** Same as Chart, never registered with a factory */
	public static class Gauge extends JPanel {
		public Gauge(String service) {
		}
	}

	/** Same as Chart, used for the "existing field" test */
	public static class Meter extends JPanel {
		private final String service;

		public Meter(String service) {
			this.service = service;
		}

		public String getService() {
			return service;
		}
	}

	/** Subclass with a no-argument constructor: the Chart factory must not apply to it */
	public static class SmallChart extends Chart {
		public SmallChart() {
			super("small", 1);
		}
	}

	/** Factory that fails in different ways */
	public static class Broken extends JPanel {
	}

	private static final BuilderConfig config = SwingJavaBuilder.getConfig();
	private static final AtomicInteger chartFactoryCalls = new AtomicInteger();
	private static InstanceFactoryContext lastContext;

	static {
		config.addType(Chart.class, Gauge.class, Meter.class, SmallChart.class, Broken.class);
		config.forType(Chart.class).factory(ctx -> {
			chartFactoryCalls.incrementAndGet();
			lastContext = ctx;
			return new Chart(ctx.getCaller(InstanceFactoryTest.class).getService(), 42);
		});
		config.forType(Meter.class).factory(ctx -> new Meter("from factory"));
	}

	// fields of the controller, set by the build
	private Chart chart;
	private JButton inside;
	private SmallChart small;
	private Meter meter;

	public String getService() {
		return "the service";
	}

	@Test
	void factoryCreatesTheComponent() {
		BuildResult r = Builder.buildFromString(config, this,
			"""
			JPanel(name=root):
			    - Chart(name=chart, background=red):
			        - JButton(name=inside, text=Inside)
			""");

		assertThat(chart).isNotNull();
		assertThat(r.get("chart")).isSameAs(chart);
		assertThat(chart.getService()).isEqualTo("the service");
		assertThat(chart.getSize2()).isEqualTo(42);
		// YAML properties and children are applied after the factory, as usual
		assertThat(chart.getBackground()).isEqualTo(Color.RED);
		assertThat(inside.getParent()).isSameAs(chart);
	}

	@Test
	void factoryReceivesTheContext() {
		BuildResult r = Builder.buildFromString(config, this,
			"""
			JPanel(name=root):
			    - Chart(name=chart, background=red)
			""");

		assertThat(lastContext.getCaller()).isSameAs(this);
		assertThat(lastContext.getParentObject()).isSameAs(r.get("root"));
		assertThat(lastContext.getName()).isEqualTo("chart");
		// values are already converted to their types
		assertThat(lastContext.getProperties()).containsEntry("background", Color.RED);
	}

	@Test
	void withoutFactoryTheComponentCannotBeCreated() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> Builder.buildFromString(config, this, "JPanel:\n    - Gauge(name=gauge)\n"))
			.withMessageContaining("Gauge");
	}

	@Test
	void existingFieldWinsOverTheFactory() {
		meter = new Meter("set before build");
		Builder.buildFromString(config, this, "JPanel:\n    - Meter(name=meter)\n");

		assertThat(meter.getService()).isEqualTo("set before build");
	}

	@Test
	void existingFieldWorksWithoutFactory() {
		// mechanism 6a: no factory needed if the field is set before build()
		gauge = new Gauge("service");
		Gauge before = gauge;
		Builder.buildFromString(config, this, "JPanel:\n    - Gauge(name=gauge)\n");

		assertThat(gauge).isSameAs(before);
	}

	private Gauge gauge;

	@Test
	void factoryDoesNotApplyToSubclasses() {
		int calls = chartFactoryCalls.get();
		Builder.buildFromString(config, this, "JPanel:\n    - SmallChart(name=small)\n");

		assertThat(small).isNotNull();
		assertThat(small.getService()).isEqualTo("small");
		assertThat(chartFactoryCalls.get()).isEqualTo(calls);
	}

	@Test
	void factoryReturningNullIsAnError() {
		config.forType(Broken.class).factory(ctx -> null);
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> Builder.buildFromString(config, this, "JPanel:\n    - Broken(name=broken)\n"))
			.withMessageContaining("returned null");
	}

	@Test
	void factoryReturningWrongTypeIsAnError() {
		config.forType(Broken.class).factory(ctx -> new JButton());
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> Builder.buildFromString(config, this, "JPanel:\n    - Broken(name=broken)\n"))
			.withMessageContaining("not a");
	}

	@Test
	void failingFactoryIsReportedWithTheType() {
		config.forType(Broken.class).factory(ctx -> {
			throw new IllegalStateException("service not available");
		});
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> Builder.buildFromString(config, this, "JPanel:\n    - Broken(name=broken)\n"))
			.withMessageContainingAll("Broken", "service not available");
	}
}
