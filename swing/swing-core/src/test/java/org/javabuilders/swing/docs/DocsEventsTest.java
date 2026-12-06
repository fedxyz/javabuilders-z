package org.javabuilders.swing.docs;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThat;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JTabbedPane;
import javax.swing.KeyStroke;
import javax.swing.event.ChangeEvent;

import org.javabuilders.BuildException;
import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.swing.SwingJavaBuilder;
import org.junit.jupiter.api.Test;

/**
 * Checks the statements of docs/events.md
 */
class DocsEventsTest {

	/** Methods inherited from a base controller */
	public static class BaseController {
		protected final StringBuilder calls = new StringBuilder();

		protected void inherited() {
			calls.append("inherited ");
		}
	}

	public static class Controller extends BaseController {
		private void both(JButton source, ActionEvent event) { calls.append("both "); }
		private void event(ActionEvent event) { calls.append("event "); }
		private void source(JButton source) { calls.append("source "); }
		private void none() { calls.append("none "); }
		private boolean check() { calls.append("check "); return false; }
		private void after() { calls.append("after "); }
		private void tabChanged(ChangeEvent event) { calls.append("tab "); }
		private void fail() { throw new IllegalStateException("broken"); }
		private void save() { calls.append("save "); }
		private javax.swing.Action saveAction;

		// overloads: the most specific one is called
		private void pick() { calls.append("pick() "); }
		private void pick(ActionEvent event) { calls.append("pick(event) "); }
		private void pick(JButton source, ActionEvent event) { calls.append("pick(source,event) "); }
	}

	private final Controller controller = new Controller();

	private BuildResult build(String yaml) {
		return Builder.buildFromString(SwingJavaBuilder.getConfig(), controller, yaml);
	}

	private void click(BuildResult r, String name) {
		((JButton) r.get(name)).doClick();
	}

	@Test
	void signatures() {
		BuildResult r = build("JPanel:\n" +
			"    - JButton(name=b1, onAction=both)\n" +
			"    - JButton(name=b2, onAction=event)\n" +
			"    - JButton(name=b3, onAction=source)\n" +
			"    - JButton(name=b4, onAction=none)\n" +
			"    - JButton(name=b5, onAction=inherited)\n" +
			"    - JButton(name=b6, onAction=pick)\n");
		for (String b : new String[] { "b1", "b2", "b3", "b4", "b5", "b6" }) {
			click(r, b);
		}
		assertThat(controller.calls).hasToString("both event source none inherited pick(source,event) ");
	}

	@Test
	void falseStopsTheList() {
		BuildResult r = build("JPanel:\n    - JButton(name=b, onAction=[none, check, after])\n");
		click(r, "b");
		assertThat(controller.calls).hasToString("none check ");
	}

	@Test
	void missingMethodIsABuildError() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> build("JPanel:\n    - JButton(name=b, onAction=doesNotExist)\n"))
			.withMessage("Unable to find method to call for name \"doesNotExist\"");
	}

	@Test
	void exceptionInAMethod() {
		BuildResult r = build("JPanel:\n    - JButton(name=b, onAction=[fail, after])\n");
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> click(r, "b"))
			.withMessageContaining("Failed to invoke method: fail");
		assertThat(controller.calls).hasToString("");
	}

	@Test
	void customCommandAsLambda() {
		SwingJavaBuilder.getConfig().addCustomCommand("$docsNever", (result, source) -> false);
		SwingJavaBuilder.getConfig().addCustomCommand("$docsAlways", (result, source) -> true);
		BuildResult r = build("JPanel:\n" +
			"    - JButton(name=b1, onAction=[$docsAlways, none])\n" +
			"    - JButton(name=b2, onAction=[$docsNever, after])\n");
		click(r, "b1");
		click(r, "b2");
		assertThat(controller.calls).hasToString("none ");
	}

	@Test
	void tabbedPaneChange() {
		BuildResult r = build("JPanel:\n" +
			"    - JTabbedPane(name=tabs, onChange=tabChanged):\n" +
			"        - JPanel(name=p1, tabTitle=One)\n" +
			"        - JPanel(name=p2, tabTitle=Two)\n");
		controller.calls.setLength(0);
		((JTabbedPane) r.get("tabs")).setSelectedIndex(1);
		assertThat(controller.calls).hasToString("tab ");
	}

	@Test
	void buttonAccelerator() {
		BuildResult r = build("JPanel:\n    - JButton(name=b, text=\"&Save\\tCtrl+S\", onAction=none)\n");
		JButton b = (JButton) r.get("b");
		assertThat(b.getText()).isEqualTo("Save");
		assertThat(b.getMnemonic()).isEqualTo(KeyEvent.VK_S);
		KeyStroke ctrlS = KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK);
		assertThat(b.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(ctrlS)).isNotNull();
	}

	@Test
	void actionsShareTextIconAndEvent() {
		BuildResult r = build("JFrame(name=frame, title=Orders):\n" +
			"    - Action(name=saveAction, text=\"&Save\\tCtrl+S\", toolTipText=Save the order, icon=images/save.png, onAction=save)\n" +
			"    - JMenuBar:\n" +
			"        - JMenu(name=fileMenu, text=File):\n" +
			"            - JMenuItem(name=saveItem, action=saveAction)\n" +
			"    - JToolBar(name=toolbar):\n" +
			"        - JButton(name=saveButton, action=saveAction)\n");
		javax.swing.JMenuItem item = (javax.swing.JMenuItem) r.get("saveItem");
		JButton button = (JButton) r.get("saveButton");
		assertThat(item.getText()).isEqualTo("Save");
		assertThat(button.getToolTipText()).isEqualTo("Save the order");
		assertThat(button.getIcon()).isNotNull();
		assertThat(item.getAccelerator()).isEqualTo(KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK));
		assertThat(item.getAction()).isSameAs(controller.saveAction);
		button.doClick();
		assertThat(controller.calls).hasToString("save ");
		controller.saveAction.setEnabled(false);
		assertThat(item.isEnabled()).isFalse();
		assertThat(button.isEnabled()).isFalse();
		((javax.swing.JFrame) r.get("frame")).dispose();
	}
}
