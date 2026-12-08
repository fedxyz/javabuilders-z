package org.javabuilders.swing.docs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.awt.GraphicsEnvironment;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import javax.swing.JButton;
import javax.swing.JList;
import javax.swing.JMenuItem;
import javax.swing.SwingUtilities;

import org.javabuilders.BuildException;
import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.annotations.DoInBackground;
import org.javabuilders.event.BackgroundEvent;
import org.javabuilders.event.BackgroundEventListener;
import org.javabuilders.swing.SwingJavaBuilder;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Checks the statements of docs/events.md#exceptions-onexception and docs/background-tasks.md about errors
 */
class DocsOnExceptionTest {

	private final List<String> calls = new CopyOnWriteArrayList<>();

	/** What an onException method received */
	private record Caught(String method, Object source, Throwable error, boolean onEdt) {
	}

	private final List<Caught> caught = new CopyOnWriteArrayList<>();

	public class Controller {
		private JList<String> list;

		private void fail() {
			calls.add("fail");
			throw new IllegalStateException("database not available");
		}

		private void error() {
			calls.add("error");
			throw new AssertionError("not an Exception");
		}

		private void ok() {
			calls.add("ok");
		}

		private void after() {
			calls.add("after");
		}

		// changes the selection from code: onSelection=showDetail runs inside setSelectedIndex
		private void refresh() {
			calls.add("refresh");
			list.setSelectedIndex(1);
			calls.add("refresh end");
		}

		private void showDetail() {
			calls.add("showDetail");
			throw new IllegalStateException("detail not found");
		}

		@DoInBackground(blocking = false)
		private void load(BackgroundEvent event) {
			calls.add("load");
			throw new IllegalStateException("server not available");
		}

		@DoInBackground(blocking = false)
		private void loadOk(BackgroundEvent event) {
			calls.add("loadOk");
		}

		@DoInBackground(blocking = false)
		private void loadError(BackgroundEvent event) {
			throw new AssertionError("not an Exception");
		}

		@DoInBackground
		private void loadWithDialog(BackgroundEvent event) {
			calls.add("load");
			throw new IllegalStateException("server not available");
		}

		// onException methods, one per signature
		private void noParameter() {
			record("noParameter", null, null);
		}

		private void exception(Exception e) {
			record("exception", null, e);
		}

		private void withSource(JButton source, Exception e) {
			record("withSource", source, e);
		}

		// wrong signatures: build errors
		private void throwable(Throwable t) {
		}

		private void onlyIllegalArgument(IllegalArgumentException e) {
		}

		private void listFailed(JList<?> source, Exception e) {
			record("listFailed", source, e);
		}

		private void failing(Exception e) {
			calls.add("failing");
			throw new IllegalStateException("the onException method fails too");
		}

		@DoInBackground
		private void inBackground(BackgroundEvent event) {
		}

		private void record(String method, Object source, Throwable error) {
			calls.add(method);
			caught.add(new Caught(method, source, error, SwingUtilities.isEventDispatchThread()));
		}
	}

	private final Controller controller = new Controller();

	private BuildResult build(String yaml) {
		return Builder.buildFromString(SwingJavaBuilder.getConfig(), controller, yaml);
	}

	private BuildResult button(String onAction, String onException) {
		return build("JPanel:\n    - JButton(name=b, onAction=[" + onAction + "]"
				+ (onException == null ? "" : ", onException=" + onException) + ")\n");
	}

	private static void click(BuildResult r) {
		((JButton) r.get("b")).doClick();
	}

	@Test
	void caughtLikeACatchBlock() {
		BuildResult r = button("fail, after", "exception");
		click(r); // no exception

		assertThat(calls).as("the methods after the failed one are not called").containsExactly("fail", "exception");
		assertThat(caught.get(0).error()).as("the exception of the method, not wrapped")
			.isInstanceOf(IllegalStateException.class).hasMessage("database not available");
	}

	@Test
	void coversTheWholeList() {
		click(button("ok, fail, after", "exception"));
		assertThat(calls).containsExactly("ok", "fail", "exception");
	}

	@Test
	void signatures() {
		BuildResult r = button("fail", "withSource");
		click(r);
		assertThat(caught.get(0).source()).isSameAs(r.get("b"));

		calls.clear();
		click(button("fail", "noParameter"));
		assertThat(calls).containsExactly("fail", "noParameter");
	}

	@Test
	void anErrorIsRethrown() {
		assertThatExceptionOfType(BuildException.class).as("an Error is not an Exception")
			.isThrownBy(() -> click(button("error", "exception")))
			.withMessageContaining("Failed to invoke method: error")
			.withRootCauseInstanceOf(AssertionError.class);
		assertThatExceptionOfType(BuildException.class).as("also with a method without parameter")
			.isThrownBy(() -> click(button("error", "noParameter")));
		assertThat(caught).isEmpty();
	}

	@Test
	void theParameterMustBeException() {
		for (String method : new String[] { "onlyIllegalArgument", "throwable" }) {
			assertThatExceptionOfType(BuildException.class)
				.isThrownBy(() -> button("fail", method))
				.withMessageContaining("onException: the method \"" + method + "\" of Controller must have the "
						+ "parameters (), (Exception) or (JButton, Exception): it receives every Exception, "
						+ "check the type inside the method");
		}
	}

	@Test
	void withoutOnExceptionTheExceptionIsRethrown() {
		BuildResult r = build("""
			JPanel:
			    - JButton(name=b, onAction=fail, onException=exception)
			    - JButton(name=other, onAction=fail)
			""");
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> ((JButton) r.get("other")).doClick())
			.withMessageContaining("Failed to invoke method: fail")
			.withRootCauseInstanceOf(IllegalStateException.class);
		assertThat(caught).isEmpty();
	}

	@Test
	void anOnExceptionMethodThatFailsIsRethrown() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> click(button("fail", "failing")))
			.withMessageContaining("Failed to invoke method: failing")
			.withRootCauseInstanceOf(IllegalStateException.class);
		assertThat(calls).containsExactly("fail", "failing");
	}

	@Test
	void buildErrors() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> button("fail", "doesNotExist"))
			.withMessage("onException: no method \"doesNotExist\" in Controller");
		assertThatExceptionOfType(BuildException.class).as("a list")
			.isThrownBy(() -> button("fail", "[after, ok]"))
			.withMessageContaining("onException: one method name expected");
		assertThatExceptionOfType(BuildException.class).as("a method without an exception parameter")
			.isThrownBy(() -> button("fail", "inBackground"))
			.withMessageContaining("onException: the method \"inBackground\" of Controller must have the parameters");
	}

	@Test
	void anExceptionWhileBuildingStillFailsTheBuild() {
		// JTabbedPane fires onChange while its tabs are added
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> build("""
				JTabbedPane(onChange=fail, onException=exception):
				    - JPanel(name=a, tabTitle=A)
				    - JPanel(name=b, tabTitle=B)
				"""))
			.withMessageContaining("Failed to invoke method: fail");
		assertThat(caught).isEmpty();
	}

	@Test
	void action() {
		BuildResult r = build("""
			JPanel:
			    - Action(name=saveAction, text=Save, onAction=fail, onException=exception)
			    - JMenuBar:
			        - JMenu(text=File):
			            - JMenuItem(name=item, action=saveAction)
			""");
		((JMenuItem) r.get("item")).doClick();
		assertThat(calls).containsExactly("fail", "exception");
	}

	@Test
	void eventFiredByCode() {
		BuildResult r = build("""
			JPanel:
			    - JList(name=list, onSelection=showDetail, onException=listFailed)
			    - JButton(name=b, onAction=[refresh, after])
			""");
		controller.list.setListData(new String[] { "a", "b" });
		click(r);

		assertThat(calls).as("the event fired by code is caught by its own onException, the calling method continues")
			.containsExactly("refresh", "showDetail", "listFailed", "refresh end", "after");
		assertThat(caught.get(0).source()).isSameAs(controller.list);
	}

	@Test
	void backgroundTask() throws Exception {
		backgroundTask("load");
	}

	@Test
	void backgroundTaskWithDialog() throws Exception {
		backgroundTask("loadWithDialog");
	}

	private void backgroundTask(String method) throws Exception {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
		List<Throwable> uncaught = new CopyOnWriteArrayList<>();
		Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
		Thread.setDefaultUncaughtExceptionHandler((thread, error) -> uncaught.add(error));
		try {
			BuildResult r = button(method + ", after", "withSource");
			CountDownLatch ended = new CountDownLatch(1);
			r.addBackgroundEventListener(new BackgroundEventListener() {
				@Override
				public void backgroundTaskStarted(BuildResult result, BackgroundEvent event) {
				}

				@Override
				public void backgroundTaskEnded(BuildResult result, BackgroundEvent event) {
					calls.add("ended");
					ended.countDown();
				}
			});
			JButton b = (JButton) r.get("b");
			SwingUtilities.invokeLater(b::doClick);
			assertThat(ended.await(10, TimeUnit.SECONDS)).as("ended fired").isTrue();
			SwingUtilities.invokeAndWait(() -> { });

			assertThat(calls).as("backgroundTaskEnded after onException, the following methods not called")
				.containsExactly("load", "withSource", "ended");
			Caught c = caught.get(0);
			assertThat(c.onEdt()).as("called on the event dispatch thread").isTrue();
			assertThat(c.source()).isSameAs(b);
			assertThat(c.error()).isInstanceOf(IllegalStateException.class).hasMessage("server not available");
			assertThat(uncaught).as("nothing rethrown").isEmpty();
			assertThat(b.isEnabled()).as("the button is enabled again").isTrue();
		} finally {
			Thread.setDefaultUncaughtExceptionHandler(previous);
		}
	}

	@Test
	void aMethodAfterABackgroundTask() throws Exception {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
		BuildResult r = button("loadOk, fail, after", "exception");
		CountDownLatch ended = new CountDownLatch(1);
		r.addBackgroundEventListener(new BackgroundEventListener() {
			@Override
			public void backgroundTaskStarted(BuildResult result, BackgroundEvent event) {
			}

			@Override
			public void backgroundTaskEnded(BuildResult result, BackgroundEvent event) {
				ended.countDown();
			}
		});
		SwingUtilities.invokeLater(((JButton) r.get("b"))::doClick);
		assertThat(ended.await(10, TimeUnit.SECONDS)).as("ended fired").isTrue();
		SwingUtilities.invokeAndWait(() -> { });

		assertThat(calls).containsExactly("loadOk", "fail", "exception");
		assertThat(caught.get(0).onEdt()).as("called on the event dispatch thread").isTrue();
	}

	@Test
	void onTheThreadOfTheEvent() throws Exception {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
		BuildResult r = button("fail", "exception");
		SwingUtilities.invokeAndWait(() -> click(r));
		assertThat(caught.get(0).onEdt()).as("an event fired on the event dispatch thread").isTrue();

		click(r); // the test thread
		assertThat(caught.get(1).onEdt()).as("an event fired by code on another thread").isFalse();
	}

	@Test
	void backgroundTaskWithAnError() throws Exception {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
		List<Throwable> uncaught = new CopyOnWriteArrayList<>();
		Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
		Thread.setDefaultUncaughtExceptionHandler((thread, error) -> uncaught.add(error));
		try {
			BuildResult r = button("loadError", "exception");
			CountDownLatch ended = new CountDownLatch(1);
			r.addBackgroundEventListener(new BackgroundEventListener() {
				@Override
				public void backgroundTaskStarted(BuildResult result, BackgroundEvent event) {
				}

				@Override
				public void backgroundTaskEnded(BuildResult result, BackgroundEvent event) {
					ended.countDown();
				}
			});
			SwingUtilities.invokeLater(((JButton) r.get("b"))::doClick);
			assertThat(ended.await(10, TimeUnit.SECONDS)).isTrue();
			SwingUtilities.invokeAndWait(() -> { });

			assertThat(caught).isEmpty();
			assertThat(uncaught).as("an Error is rethrown on the event dispatch thread, as without onException")
				.singleElement().isInstanceOf(BuildException.class)
				.satisfies(e -> assertThat(e).hasRootCauseInstanceOf(AssertionError.class));
		} finally {
			Thread.setDefaultUncaughtExceptionHandler(previous);
		}
	}
}
