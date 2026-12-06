package org.javabuilders.swing.docs;

import static org.junit.Assert.*;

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
import org.junit.Test;

/**
 * Checks the statements of docs/events.md
 */
public class DocsEventsTest {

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
	public void signatures() {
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
		assertEquals("both event source none inherited pick(source,event) ", controller.calls.toString());
	}

	@Test
	public void falseStopsTheList() {
		BuildResult r = build("JPanel:\n    - JButton(name=b, onAction=[none, check, after])\n");
		click(r, "b");
		assertEquals("none check ", controller.calls.toString());
	}

	@Test
	public void missingMethodIsABuildError() {
		try {
			build("JPanel:\n    - JButton(name=b, onAction=doesNotExist)\n");
			fail();
		} catch (BuildException ex) {
			assertEquals("Unable to find method to call for name \"doesNotExist\"", ex.getMessage());
		}
	}

	@Test
	public void exceptionInAMethod() {
		BuildResult r = build("JPanel:\n    - JButton(name=b, onAction=[fail, after])\n");
		try {
			click(r, "b");
			org.junit.Assert.fail();
		} catch (BuildException ex) {
			assertTrue(ex.getMessage(), ex.getMessage().contains("Failed to invoke method: fail"));
		}
		assertEquals("", controller.calls.toString());
	}

	@Test
	public void customCommandAsLambda() {
		SwingJavaBuilder.getConfig().addCustomCommand("$docsNever", (result, source) -> false);
		SwingJavaBuilder.getConfig().addCustomCommand("$docsAlways", (result, source) -> true);
		BuildResult r = build("JPanel:\n" +
			"    - JButton(name=b1, onAction=[$docsAlways, none])\n" +
			"    - JButton(name=b2, onAction=[$docsNever, after])\n");
		click(r, "b1");
		click(r, "b2");
		assertEquals("none ", controller.calls.toString());
	}

	@Test
	public void tabbedPaneChange() {
		BuildResult r = build("JPanel:\n" +
			"    - JTabbedPane(name=tabs, onChange=tabChanged):\n" +
			"        - JPanel(name=p1, tabTitle=One)\n" +
			"        - JPanel(name=p2, tabTitle=Two)\n");
		controller.calls.setLength(0);
		((JTabbedPane) r.get("tabs")).setSelectedIndex(1);
		assertEquals("tab ", controller.calls.toString());
	}

	@Test
	public void buttonAccelerator() {
		BuildResult r = build("JPanel:\n    - JButton(name=b, text=\"&Save\\tCtrl+S\", onAction=none)\n");
		JButton b = (JButton) r.get("b");
		assertEquals("Save", b.getText());
		assertEquals(KeyEvent.VK_S, b.getMnemonic());
		KeyStroke ctrlS = KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK);
		assertNotNull(b.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(ctrlS));
	}

	@Test
	public void actionsShareTextIconAndEvent() {
		BuildResult r = build("JFrame(name=frame, title=Orders):\n" +
			"    - Action(name=saveAction, text=\"&Save\\tCtrl+S\", toolTipText=Save the order, icon=images/save.png, onAction=save)\n" +
			"    - JMenuBar:\n" +
			"        - JMenu(name=fileMenu, text=File):\n" +
			"            - JMenuItem(name=saveItem, action=saveAction)\n" +
			"    - JToolBar(name=toolbar):\n" +
			"        - JButton(name=saveButton, action=saveAction)\n");
		javax.swing.JMenuItem item = (javax.swing.JMenuItem) r.get("saveItem");
		JButton button = (JButton) r.get("saveButton");
		assertEquals("Save", item.getText());
		assertEquals("Save the order", button.getToolTipText());
		assertNotNull(button.getIcon());
		assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK), item.getAccelerator());
		assertSame(controller.saveAction, item.getAction());
		button.doClick();
		assertEquals("save ", controller.calls.toString());
		controller.saveAction.setEnabled(false);
		assertFalse(item.isEnabled());
		assertFalse(button.isEnabled());
		((javax.swing.JFrame) r.get("frame")).dispose();
	}
}
