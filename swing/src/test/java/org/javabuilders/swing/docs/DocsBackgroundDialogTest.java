package org.javabuilders.swing.docs;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.util.Arrays;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import javax.swing.AbstractButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.annotations.DoInBackground;
import org.javabuilders.event.BackgroundEvent;
import org.javabuilders.swing.SwingJavaBuilder;
import org.javabuilders.swing.handler.event.background.BackgroundDialog;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Checks the statement of docs/background-tasks.md on the owner of the progress dialog (verified by hand on i3:
 * without an owner the dialog is a normal window and i3 tiles it, with an owner it is a dialog and floats)
 */
public class DocsBackgroundDialogTest {

	/** A window with a long task, from a button and from a menu item */
	public static class Orders extends JFrame {
		final CountDownLatch release = new CountDownLatch(1);

		@DoInBackground(progressMessage = "Loading...")
		private void load(BackgroundEvent event) throws InterruptedException {
			release.await(10, TimeUnit.SECONDS);
		}
	}

	private Orders frame;
	private BuildResult result;

	@BeforeEach
	void setUp() throws Exception {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
		SwingUtilities.invokeAndWait(() -> {
			frame = new Orders();
			result = Builder.buildFromString(SwingJavaBuilder.getConfig(), frame, """
				JFrame(name=frame, title=Orders):
				    - JMenuBar:
				        - JMenu(name=mnuFile, text=File):
				            - JMenuItem(name=mnuLoad, text=Load, onAction=load)
				    - JButton(name=btnLoad, text=Load, onAction=load)
				    - MigLayout: |
				        btnLoad
				""");
			frame.pack();
			frame.setVisible(true);
		});
	}

	@AfterEach
	void tearDown() throws Exception {
		if (frame != null) {
			frame.release.countDown();
			SwingUtilities.invokeAndWait(frame::dispose);
		}
	}

	private JDialog progressDialogOf(String source) throws Exception {
		SwingUtilities.invokeLater(() -> ((AbstractButton) result.get(source)).doClick());
		for (int i = 0; i < 100; i++) {
			Thread.sleep(50);
			JDialog dialog = (JDialog) Arrays.stream(Window.getWindows())
				.filter(w -> w instanceof BackgroundDialog && w.isShowing()).findFirst().orElse(null);
			if (dialog != null) {
				return dialog;
			}
		}
		throw new AssertionError("no progress dialog");
	}

	@Test
	void ownedByTheWindowOfTheButton() throws Exception {
		JDialog dialog = progressDialogOf("btnLoad");
		assertThat(dialog.getOwner()).isSameAs(frame);
		assertThat(dialog.isModal()).isTrue();
	}

	@Test
	void ownedByTheWindowOfTheMenuItem() throws Exception {
		JDialog dialog = progressDialogOf("mnuLoad");
		assertThat(dialog.getOwner()).as("through the menu, whose popup is closed").isSameAs(frame);
	}
}
