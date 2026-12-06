package org.javabuilders.swing.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.awt.GraphicsEnvironment;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.javabuilders.BuildResult;
import org.javabuilders.ChildrenCardinalityException;
import org.javabuilders.Builder;
import org.javabuilders.annotations.DoInBackground;
import org.javabuilders.event.BackgroundEvent;
import org.javabuilders.event.BackgroundEventListener;
import org.javabuilders.swing.SwingJavaBuilder;
import org.javabuilders.swing.handler.type.Focus;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Characterization tests: they pin the current behavior of the known issues listed in TODO2 section 8b,
 * as observed by running the code. They do not say this behavior is right: a fix of one of these issues
 * must change its test, in the same commit, so that the change of behavior is explicit.
 */
class KnownIssuesTest {

	private JLabel txtName; // incompatible with the JTextField named txtName

	private final CountDownLatch release = new CountDownLatch(1);
	private final AtomicBoolean methodFinished = new AtomicBoolean();

	@DoInBackground(blocking = false)
	private void slow(BackgroundEvent event) throws InterruptedException {
		release.await(5, TimeUnit.SECONDS);
		methodFinished.set(true);
	}

	/** 8b-4: a field with the right name but an incompatible type stays null, without errors */
	@Test
	void fieldWithIncompatibleTypeStaysNull() {
		BuildResult r = Builder.buildFromString(SwingJavaBuilder.getConfig(), this, "JPanel:\n    - JTextField(name=txtName)\n");

		assertThat(r.get("txtName")).isInstanceOf(JTextField.class);
		assertThat(txtName).isNull();
	}

	/** 8b-5: with blocking=false, backgroundTaskEnded is fired while the background method is still running */
	@Test
	void nonBlockingTaskEndedIsFiredWhileRunning() throws Exception {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
		BuildResult r = Builder.buildFromString(SwingJavaBuilder.getConfig(), this, "JPanel:\n    - JButton(name=b, onAction=slow)\n");
		AtomicBoolean endedWhileRunning = new AtomicBoolean();
		CountDownLatch ended = new CountDownLatch(1);
		r.addBackgroundEventListener(new BackgroundEventListener() {
			@Override
			public void backgroundTaskStarted(BuildResult result, BackgroundEvent event) {
			}

			@Override
			public void backgroundTaskEnded(BuildResult result, BackgroundEvent event) {
				endedWhileRunning.set(!methodFinished.get());
				ended.countDown();
			}
		});
		try {
			SwingUtilities.invokeAndWait(((JButton) r.get("b"))::doClick);

			assertThat(ended.await(2, TimeUnit.SECONDS)).as("ended fired before the method finished").isTrue();
			assertThat(endedWhileRunning).isTrue();
		} finally {
			release.countDown();
		}
	}

	/** 8b-6: adding a global variable twice does not fail: the second value replaces the first */
	@Test
	void duplicateGlobalVariableReplacesTheValue() {
		SwingJavaBuilder.getConfig().addGlobalVariable("$${knownIssuesDuplicate}", "first");
		SwingJavaBuilder.getConfig().addGlobalVariable("$${knownIssuesDuplicate}", "second");

		assertThat(SwingJavaBuilder.getConfig().getGlobalVariable("$${knownIssuesDuplicate}", String.class)).isEqualTo("second");
	}

	/** 8b-7: Focus cannot be used in a YAML file: containers do not accept it as a child */
	@Test
	void focusIsRejectedByContainers() {
		assertThatExceptionOfType(ChildrenCardinalityException.class)
			.isThrownBy(() -> Builder.buildFromString(SwingJavaBuilder.getConfig(), this,
				"JPanel(name=p):\n    - JTextField(name=a)\n    - Focus()\n"))
			.withMessageContaining("Found unexpected type Focus");
	}

	/** 8b-7: used from Java, Focus.getComponentBefore returns the next component, like getComponentAfter */
	@Test
	void focusComponentBeforeReturnsTheNextOne() {
		JTextField a = new JTextField(), b = new JTextField(), c = new JTextField();
		Focus focus = new Focus();
		focus.setComponents(new java.util.ArrayList<>(List.of(a, b, c)));

		assertThat(focus.getComponentAfter(null, b)).isSameAs(c);
		assertThat(focus.getComponentBefore(null, b)).isSameAs(c);
	}
}
