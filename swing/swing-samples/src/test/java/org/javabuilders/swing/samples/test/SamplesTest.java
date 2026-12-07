package org.javabuilders.swing.samples.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.imageio.ImageIO;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

import org.javabuilders.swing.samples.SwingSamplesFrame;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Builds the samples frame, lays out and paints every tab, and fails on any exception,
 * including exceptions thrown later on the event dispatch thread.
 * <p>
 * The frame is made displayable with pack() but never shown, so no window appears on screen.
 * Needs a display (not headless): skipped otherwise.
 * Each tab is saved as an image in build/samples-screenshots (or in the folder set by the system
 * property samples.screenshots.dir), to compare layouts by eye
 * (e.g. after a MigLayout upgrade).
 */
class SamplesTest {

	private static final int WIDTH = 1280;
	private static final int HEIGHT = 900;
	private static final File SCREENSHOTS = new File(System.getProperty("samples.screenshots.dir", "build/samples-screenshots"));
	/** Scale of the screenshots: 2 paints as on a HiDPI screen at 200% (task testHiDpi) */
	private static final int SCALE = Integer.getInteger("samples.screenshots.scale", 1);

	private final List<Throwable> edtErrors = Collections.synchronizedList(new ArrayList<>());
	private Thread.UncaughtExceptionHandler previousHandler;
	private SwingSamplesFrame frame;

	@BeforeAll
	static void init() {
		SwingSamplesFrame.init();
	}

	@BeforeEach
	void catchEdtErrors() {
		previousHandler = Thread.getDefaultUncaughtExceptionHandler();
		Thread.setDefaultUncaughtExceptionHandler((thread, error) -> edtErrors.add(error));
	}

	@AfterEach
	void cleanUp() throws Exception {
		if (frame != null) {
			SwingUtilities.invokeAndWait(frame::dispose);
		}
		Thread.setDefaultUncaughtExceptionHandler(previousHandler);
	}

	@Test
	void samples() throws Exception {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(), "Needs a display");

		SCREENSHOTS.mkdirs();
		List<String> tabTitles = new ArrayList<>();

		SwingUtilities.invokeAndWait(() -> {
			try {
				frame = new SwingSamplesFrame();
			} catch (Exception ex) {
				throw new RuntimeException(ex);
			}
			frame.pack();
			frame.setSize(WIDTH, HEIGHT);
			frame.validate();

			JTabbedPane tabs = findTabbedPane(frame.getContentPane());
			assertThat(tabs).as("JTabbedPane 'tabs' not found").isNotNull();

			for (int i = 0; i < tabs.getTabCount(); i++) {
				tabs.setSelectedIndex(i);
				frame.validate();
				tabTitles.add(tabs.getTitleAt(i));
				save(frame, String.format("%02d-%s.png", i + 1, fileName(tabs.getTitleAt(i))));
			}
		});

		// let the EDT run whatever the tab changes and painting queued
		SwingUtilities.invokeAndWait(() -> {});

		assertThat(tabTitles).as("tabs").isNotEmpty();
		if (!edtErrors.isEmpty()) {
			AssertionError failure = new AssertionError(edtErrors.size() + " exception(s) on the event dispatch thread");
			edtErrors.forEach(failure::addSuppressed);
			throw failure;
		}
		System.out.println("Rendered " + tabTitles.size() + " tabs: " + tabTitles);
	}

	private static JTabbedPane findTabbedPane(Container container) {
		for (Component child : container.getComponents()) {
			if (child instanceof JTabbedPane) {
				return (JTabbedPane) child;
			}
			if (child instanceof Container) {
				JTabbedPane found = findTabbedPane((Container) child);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	private static void save(SwingSamplesFrame frame, String name) {
		BufferedImage image = new BufferedImage(frame.getRootPane().getWidth() * SCALE, frame.getRootPane().getHeight() * SCALE,
				BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		try {
			if (SCALE != 1) {
				g.scale(SCALE, SCALE); // the transform Java uses on a HiDPI screen
			}
			frame.getRootPane().paint(g);
		} finally {
			g.dispose();
		}
		try {
			ImageIO.write(image, "png", new File(SCREENSHOTS, name));
		} catch (Exception ex) {
			throw new RuntimeException("Cannot save " + name, ex);
		}
	}

	private static String fileName(String title) {
		return title.replaceAll("[^A-Za-z0-9]+", "_");
	}
}
