package org.javabuilders.swing.docs;

import static org.assertj.core.api.Assertions.*;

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
import org.junit.jupiter.api.Test;

/**
 * Checks the statements of docs/yaml.md
 */
class DocsYamlTest {

	private void save() {}

	private BuildResult build(String yaml) {
		return Builder.buildFromString(SwingJavaBuilder.getConfig(), this, yaml);
	}

	private String text(BuildResult r, String name) {
		return ((JLabel) r.get(name)).getText();
	}

	@Test
	void tabsAreAnError() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> build("JPanel:\n\t- JButton(name=b)\n"))
			.withMessageContaining("Found a tab in line");
	}

	@Test
	void commentsAtTheEndOfALine() {
		BuildResult r = build("JPanel: # root\n    - JButton(name=b, text=OK) # a button\n");
		assertThat(((JButton) r.get("b")).getText()).isEqualTo("OK");
	}

	@Test
	void specialCharactersTable() {
		BuildResult r = build("JPanel:\n" +
			"    - JLabel(name=a, text=Total amount)\n" +
			"    - JLabel(name=b, text=Ratio:1)\n" +
			"    - JLabel(name=c, text=\"Red, green\")\n" +
			"    - JLabel(name=d, text='a=b')\n" +
			"    - JLabel(name=e, text='It''s')\n" +
			"    - JLabel(name=f, text=Total (EUR))\n" +
			"    - JLabel(name=h, text=\"Total (EUR)\")\n" +
			"    - JLabel: {name: g, text: \"Note: amounts (in EUR), # of items\"}\n");
		assertThat(text(r, "a")).isEqualTo("Total amount");
		assertThat(text(r, "b")).isEqualTo("Ratio:1");
		assertThat(text(r, "c")).isEqualTo("Red, green");
		assertThat(text(r, "d")).isEqualTo("a=b");
		assertThat(text(r, "e")).isEqualTo("It's");
		assertThat(text(r, "f")).isEqualTo("Total [EUR]"); // without double quotes: brackets (old list syntax)
		assertThat(text(r, "h")).isEqualTo("Total (EUR)");
		assertThat(text(r, "g")).isEqualTo("Note: amounts (in EUR), # of items");
	}

	@Test
	void colonAndSpaceBreaksTheCompactForm() {
		for (String value : new String[] { "Name: x", "\"Name: x\"", "'Name: x'" }) {
			assertThatThrownBy(() -> build("JPanel:\n    - JLabel(name=l, text=" + value + ")\n")).isInstanceOf(BuildException.class);
		}
	}

	@Test
	void hashAfterSpaceBreaksTheCompactForm() {
		assertThatThrownBy(() -> build("JPanel:\n    - JLabel(name=l, text=# of items)\n")).isInstanceOf(BuildException.class);
	}

	@Test
	void hashInsideDoubleQuotesSilentlyDropsTheComponent() {
		BuildResult r = build("JPanel(name=p):\n    - JLabel(name=l, text=\"Items # 5\")\n");
		assertThat(((JPanel) r.get("p")).getComponentCount()).isZero();
		assertThat(r.get("l")).isNull();
	}

	@Test
	void fullFormsAreEquivalent() {
		BuildResult r = build("JPanel:\n" +
			"    - JButton(name=b1, text=Save, onAction=save)\n" +
			"    - JButton: {name: b2, text: Save, onAction: save}\n" +
			"    - JButton:\n" +
			"          name: b3\n" +
			"          text: Save\n" +
			"          onAction: save\n");
		for (String name : new String[] { "b1", "b2", "b3" }) {
			assertThat(((JButton) r.get(name)).getText()).isEqualTo("Save");
			assertThat(((JButton) r.get(name)).getActionListeners()).hasSize(1);
		}
	}

	@Test
	void fullFormWithContent() {
		BuildResult r = build("JPanel:\n" +
			"    name: panel\n" +
			"    content:\n" +
			"        - JButton: {name: btnSave, text: Save}\n");
		JPanel panel = (JPanel) r.get("panel");
		assertThat(panel.getComponent(0)).isSameAs(r.get("btnSave"));
	}

	@Test
	void namedObjectReference() {
		BuildResult r = build("JPanel:\n" +
			"    - JTextField(name=txtName)\n" +
			"    - JLabel(name=lblName, text=Name, labelFor=${txtName})\n");
		assertThat(((JLabel) r.get("lblName")).getLabelFor()).isSameAs(r.get("txtName"));
	}

	@Test
	void globalVariable() {
		SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy");
		SwingJavaBuilder.getConfig().addGlobalVariable("$${docsDateFormat}", format);
		BuildResult r = build("JPanel:\n    - JFormattedTextField(name=date, format=$${docsDateFormat})\n");
		JFormattedTextField field = (JFormattedTextField) r.get("date");
		assertThat(field.getFormatter()).isNotNull();
	}

	@Test
	void componentWithoutNameIsAdded() {
		BuildResult r = build("JPanel(name=p):\n    - JLabel(text=Hello)\n");
		JPanel p = (JPanel) r.get("p");
		assertThat(((JLabel) p.getComponent(0)).getText()).isEqualTo("Hello");
	}

	@Test
	void duplicateNameIsAnError() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> build("JPanel:\n    - JButton(name=b)\n    - JButton(name=b)\n"))
			.withMessageContaining("Duplicate name");
	}

	@Test
	void namesAreSetOnComponents() {
		BuildResult r = build("JPanel:\n    - JTextField(name=txtName)\n");
		assertThat(((JTextField) r.get("txtName")).getName()).isEqualTo("txtName");
	}

	/** Built from DocsYamlTest.InnerPanel.yml */
	public static class InnerPanel extends JPanel {
		private JLabel lblInner;

		public InnerPanel() {
			SwingJavaBuilder.build(this);
		}
	}

	@Test
	void innerClassFileName() {
		InnerPanel panel = new InnerPanel();
		assertThat(panel.lblInner.getText()).isEqualTo("Built from DocsYamlTest.InnerPanel.yml");
	}

	@Test
	void buildFromText() {
		JPanel panel = new JPanel();
		BuildResult r = SwingJavaBuilder.build(panel, "JPanel:\n    - JLabel(name=l, text=From text)\n");
		assertThat(((JLabel) r.get("l")).getText()).isEqualTo("From text");
		assertThat(r.getRoot()).isSameAs(panel);
	}
}
