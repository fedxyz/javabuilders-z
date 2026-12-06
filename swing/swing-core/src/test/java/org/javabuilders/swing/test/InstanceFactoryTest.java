package org.javabuilders.swing.test;

import static org.junit.Assert.*;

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
import org.junit.Test;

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
	public void factoryCreatesTheComponent() {
		BuildResult r = Builder.buildFromString(config, this,
			"JPanel(name=root):\n" +
			"    - Chart(name=chart, background=red):\n" +
			"        - JButton(name=inside, text=Inside)\n");

		assertNotNull(chart);
		assertSame(chart, r.get("chart"));
		assertEquals("the service", chart.getService());
		assertEquals(42, chart.getSize2());
		// YAML properties and children are applied after the factory, as usual
		assertEquals(Color.RED, chart.getBackground());
		assertSame(chart, inside.getParent());
	}

	@Test
	public void factoryReceivesTheContext() {
		BuildResult r = Builder.buildFromString(config, this,
			"JPanel(name=root):\n" +
			"    - Chart(name=chart, background=red)\n");

		assertSame(this, lastContext.getCaller());
		assertSame(r.get("root"), lastContext.getParentObject());
		assertEquals("chart", lastContext.getName());
		// values are already converted to their types
		assertEquals(Color.RED, lastContext.getProperties().get("background"));
	}

	@Test
	public void withoutFactoryTheComponentCannotBeCreated() {
		try {
			Builder.buildFromString(config, this, "JPanel:\n    - Gauge(name=gauge)\n");
			fail("Expected BuildException");
		} catch (BuildException ex) {
			assertTrue(ex.getMessage(), ex.getMessage().contains("Gauge"));
		}
	}

	@Test
	public void existingFieldWinsOverTheFactory() {
		meter = new Meter("set before build");
		Builder.buildFromString(config, this, "JPanel:\n    - Meter(name=meter)\n");

		assertEquals("set before build", meter.getService());
	}

	@Test
	public void existingFieldWorksWithoutFactory() {
		// mechanism 6a: no factory needed if the field is set before build()
		gauge = new Gauge("service");
		Gauge before = gauge;
		Builder.buildFromString(config, this, "JPanel:\n    - Gauge(name=gauge)\n");

		assertSame(before, gauge);
	}

	private Gauge gauge;

	@Test
	public void factoryDoesNotApplyToSubclasses() {
		int calls = chartFactoryCalls.get();
		Builder.buildFromString(config, this, "JPanel:\n    - SmallChart(name=small)\n");

		assertNotNull(small);
		assertEquals("small", small.getService());
		assertEquals(calls, chartFactoryCalls.get());
	}

	@Test
	public void factoryReturningNullIsAnError() {
		config.forType(Broken.class).factory(ctx -> null);
		try {
			Builder.buildFromString(config, this, "JPanel:\n    - Broken(name=broken)\n");
			fail("Expected BuildException");
		} catch (BuildException ex) {
			assertTrue(ex.getMessage(), ex.getMessage().contains("returned null"));
		}
	}

	@Test
	public void factoryReturningWrongTypeIsAnError() {
		config.forType(Broken.class).factory(ctx -> new JButton());
		try {
			Builder.buildFromString(config, this, "JPanel:\n    - Broken(name=broken)\n");
			fail("Expected BuildException");
		} catch (BuildException ex) {
			assertTrue(ex.getMessage(), ex.getMessage().contains("not a"));
		}
	}

	@Test
	public void failingFactoryIsReportedWithTheType() {
		config.forType(Broken.class).factory(ctx -> {
			throw new IllegalStateException("service not available");
		});
		try {
			Builder.buildFromString(config, this, "JPanel:\n    - Broken(name=broken)\n");
			fail("Expected BuildException");
		} catch (BuildException ex) {
			assertTrue(ex.getMessage(), ex.getMessage().contains("Broken"));
			assertTrue(ex.getMessage(), ex.getMessage().contains("service not available"));
		}
	}
}
