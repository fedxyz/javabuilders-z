package org.javabuilders.swing.docs;

import static org.junit.Assert.*;

import java.text.SimpleDateFormat;

import javax.swing.JButton;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import org.javabuilders.BuildException;
import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.swing.SwingJavaBuilder;
import org.junit.Test;

/**
 * Checks the statements of docs/yaml.md
 */
public class DocsYamlTest {

	private void save() {}

	private BuildResult build(String yaml) {
		return Builder.buildFromString(SwingJavaBuilder.getConfig(), this, yaml);
	}

	private String text(BuildResult r, String name) {
		return ((JLabel) r.get(name)).getText();
	}

	@Test
	public void tabsAreAnError() {
		try {
			build("JPanel:\n\t- JButton(name=b)\n");
			fail();
		} catch (BuildException ex) {
			assertTrue(ex.getMessage(), ex.getMessage().contains("Found a tab in line"));
		}
	}

	@Test
	public void commentsAtTheEndOfALine() {
		BuildResult r = build("JPanel: # root\n    - JButton(name=b, text=OK) # a button\n");
		assertEquals("OK", ((JButton) r.get("b")).getText());
	}

	@Test
	public void specialCharactersTable() {
		BuildResult r = build("JPanel:\n" +
			"    - JLabel(name=a, text=Total amount)\n" +
			"    - JLabel(name=b, text=Ratio:1)\n" +
			"    - JLabel(name=c, text=\"Red, green\")\n" +
			"    - JLabel(name=d, text='a=b')\n" +
			"    - JLabel(name=e, text='It''s')\n" +
			"    - JLabel(name=f, text='f(x)')\n" +
			"    - JLabel: {name: g, text: \"Note: amounts (in EUR), # of items\"}\n");
		assertEquals("Total amount", text(r, "a"));
		assertEquals("Ratio:1", text(r, "b"));
		assertEquals("Red, green", text(r, "c"));
		assertEquals("a=b", text(r, "d"));
		assertEquals("It's", text(r, "e"));
		assertEquals("f[x]", text(r, "f")); // parentheses become brackets in the compact form
		assertEquals("Note: amounts (in EUR), # of items", text(r, "g"));
	}

	@Test
	public void colonAndSpaceBreaksTheCompactForm() {
		for (String value : new String[] { "Name: x", "\"Name: x\"", "'Name: x'" }) {
			try {
				build("JPanel:\n    - JLabel(name=l, text=" + value + ")\n");
				fail(value);
			} catch (BuildException expected) {
			}
		}
	}

	@Test
	public void hashAfterSpaceBreaksTheCompactForm() {
		try {
			build("JPanel:\n    - JLabel(name=l, text=# of items)\n");
			fail();
		} catch (BuildException expected) {
		}
	}

	@Test
	public void fullFormsAreEquivalent() {
		BuildResult r = build("JPanel:\n" +
			"    - JButton(name=b1, text=Save, onAction=save)\n" +
			"    - JButton: {name: b2, text: Save, onAction: save}\n" +
			"    - JButton:\n" +
			"          name: b3\n" +
			"          text: Save\n" +
			"          onAction: save\n");
		for (String name : new String[] { "b1", "b2", "b3" }) {
			assertEquals("Save", ((JButton) r.get(name)).getText());
			assertEquals(1, ((JButton) r.get(name)).getActionListeners().length);
		}
	}

	@Test
	public void fullFormWithContent() {
		BuildResult r = build("JPanel:\n" +
			"    name: panel\n" +
			"    content:\n" +
			"        - JButton: {name: btnSave, text: Save}\n");
		JPanel panel = (JPanel) r.get("panel");
		assertSame(r.get("btnSave"), panel.getComponent(0));
	}

	@Test
	public void namedObjectReference() {
		BuildResult r = build("JPanel:\n" +
			"    - JTextField(name=txtName)\n" +
			"    - JLabel(name=lblName, text=Name, labelFor=${txtName})\n");
		assertSame(r.get("txtName"), ((JLabel) r.get("lblName")).getLabelFor());
	}

	@Test
	public void globalVariable() {
		SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy");
		SwingJavaBuilder.getConfig().addGlobalVariable("$${docsDateFormat}", format);
		BuildResult r = build("JPanel:\n    - JFormattedTextField(name=date, format=$${docsDateFormat})\n");
		JFormattedTextField field = (JFormattedTextField) r.get("date");
		assertNotNull(field.getFormatter());
	}

	@Test
	public void componentWithoutNameIsAdded() {
		BuildResult r = build("JPanel(name=p):\n    - JLabel(text=Hello)\n");
		JPanel p = (JPanel) r.get("p");
		assertEquals("Hello", ((JLabel) p.getComponent(0)).getText());
	}

	@Test
	public void duplicateNameIsAnError() {
		try {
			build("JPanel:\n    - JButton(name=b)\n    - JButton(name=b)\n");
			fail();
		} catch (BuildException ex) {
			assertTrue(ex.getMessage(), ex.getMessage().contains("Duplicate name"));
		}
	}

	@Test
	public void namesAreSetOnComponents() {
		BuildResult r = build("JPanel:\n    - JTextField(name=txtName)\n");
		assertEquals("txtName", ((JTextField) r.get("txtName")).getName());
	}

	/** Built from DocsYamlTest.InnerPanel.yml */
	public static class InnerPanel extends JPanel {
		private JLabel lblInner;

		public InnerPanel() {
			SwingJavaBuilder.build(this);
		}
	}

	@Test
	public void innerClassFileName() {
		InnerPanel panel = new InnerPanel();
		assertEquals("Built from DocsYamlTest.InnerPanel.yml", panel.lblInner.getText());
	}

	@Test
	public void buildFromText() {
		JPanel panel = new JPanel();
		BuildResult r = SwingJavaBuilder.build(panel, "JPanel:\n    - JLabel(name=l, text=From text)\n");
		assertEquals("From text", ((JLabel) r.get("l")).getText());
		assertSame(panel, r.getRoot());
	}
}
