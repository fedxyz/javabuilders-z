package org.javabuilders.swing.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.GraphicsEnvironment;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import javax.swing.JButton;
import javax.swing.SwingUtilities;

import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.annotations.DoInBackground;
import org.javabuilders.event.BackgroundEvent;
import org.javabuilders.event.BackgroundEventListener;
import org.javabuilders.swing.SwingJavaBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;

/**
 * backgroundTaskEnded is fired once, when the task has really finished: after the background method and
 * the methods that follow it in the list, or when the method fails. For blocking and non-blocking tasks.
 */
class BackgroundTaskEndedTest {

	private final List<String> events = new CopyOnWriteArrayList<>();
	private final CountDownLatch ended = new CountDownLatch(1);

	@BeforeEach
	void needsDisplay() {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
	}

	@DoInBackground(blocking = false)
	private void work(BackgroundEvent event) throws InterruptedException {
		Thread.sleep(200);
		events.add("work");
	}

	@DoInBackground
	private void workWithDialog(BackgroundEvent event) throws InterruptedException {
		Thread.sleep(200);
		events.add("work");
	}

	@DoInBackground(blocking = false)
	private void broken(BackgroundEvent event) {
		events.add("broken");
		throw new IllegalStateException("broken on purpose");
	}

	private void after() {
		events.add("after");
	}

	private void click(String method) throws Exception {
		BuildResult r = Builder.buildFromString(SwingJavaBuilder.getConfig(), this,
				"JPanel:\n    - JButton(name=b, onAction=[" + method + ", after])\n");
		r.addBackgroundEventListener(new BackgroundEventListener() {
			@Override
			public void backgroundTaskStarted(BuildResult result, BackgroundEvent event) {
				events.add("started");
			}

			@Override
			public void backgroundTaskEnded(BuildResult result, BackgroundEvent event) {
				events.add("ended");
				ended.countDown();
			}
		});
		SwingUtilities.invokeLater(((JButton) r.get("b"))::doClick);
		assertThat(ended.await(10, TimeUnit.SECONDS)).as("ended fired").isTrue();
		Thread.sleep(200); // a second "ended" would arrive now
		SwingUtilities.invokeAndWait(() -> {});
	}

	@Test
	void nonBlockingTaskEndsAfterTheFollowingMethods() throws Exception {
		click("work");
		assertThat(events).containsExactly("started", "work", "after", "ended");
	}

	@Test
	void blockingTaskEndsAfterTheFollowingMethods() throws Exception {
		click("workWithDialog");
		assertThat(events).containsExactly("started", "work", "after", "ended");
	}

	@Test
	void failedTaskEndsWithoutTheFollowingMethods() throws Exception {
		Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
		Thread.setDefaultUncaughtExceptionHandler((thread, error) -> { }); // the failure is rethrown on the EDT
		try {
			click("broken");
		} finally {
			Thread.setDefaultUncaughtExceptionHandler(previous);
		}
		assertThat(events).containsExactly("started", "broken", "ended");
	}
}
