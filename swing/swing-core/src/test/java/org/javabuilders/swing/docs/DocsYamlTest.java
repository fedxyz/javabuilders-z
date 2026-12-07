package org.javabuilders.swing.docs;

import static org.assertj.core.api.Assertions.*;

import java.text.SimpleDateFormat;

import javax.swing.JButton;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import org.javabuilders.BuildException;
import org.javabuilders.exception.InvalidFormatException;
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
		BuildResult r = build("""
			JPanel:
			    - JLabel(name=a, text=Total amount)
			    - JLabel(name=b, text=Ratio:1)
			    - JLabel(name=c, text="Red, green")
			    - JLabel(name=d, text='a=b')
			    - JLabel(name=e, text='It''s')
			    - JLabel(name=h, text="Total (EUR)")
			    - JLabel: {name: g, text: "Note: amounts (in EUR), # of items"}
			""");
		assertThat(text(r, "a")).isEqualTo("Total amount");
		assertThat(text(r, "b")).isEqualTo("Ratio:1");
		assertThat(text(r, "c")).isEqualTo("Red, green");
		assertThat(text(r, "d")).isEqualTo("a=b");
		assertThat(text(r, "e")).isEqualTo("It's");
		assertThat(text(r, "h")).isEqualTo("Total (EUR)");
		assertThat(text(r, "g")).isEqualTo("Note: amounts (in EUR), # of items");
	}

	@Test
	void colonAndSpaceIsAnError() {
		for (String value : new String[] { "Name: x", "\"Name: x\"", "'Name: x'" }) {
			assertThatExceptionOfType(InvalidFormatException.class)
				.isThrownBy(() -> build("JPanel:\n    - JLabel(name=l, text=" + value + ")\n"))
				.withMessageContaining("Line 2: \": \" (colon and space) is not allowed inside the parentheses of the compact form");
		}
	}

	@Test
	void hashIsAnError() {
		for (String value : new String[] { "Items # 5", "\"Items # 5\"" }) {
			assertThatExceptionOfType(InvalidFormatException.class)
				.isThrownBy(() -> build("JPanel:\n    - JLabel(name=l, text=" + value + ")\n"))
				.withMessageContaining("Line 2: \" #\" is not allowed inside the parentheses of the compact form")
				.withMessageNotContaining("Unmatched number of left and right parentheses");
		}
	}

	@Test
	void parenthesesWithoutDoubleQuotesAreAnError() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> build("JPanel:\n    - JLabel(name=l, text=Total (EUR))\n"))
			.withMessageContaining("Parentheses in the value of \"text\" are not allowed")
			.withMessageContaining("For a text use double quotes: text=\"Total (EUR)\"");
	}

	@Test
	void oldListSyntaxIsAnError() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> build("JPanel:\n    - JButton(name=b, onAction=(save, save))\n"))
			.withMessageContaining("For a list use [a, b] instead of (a, b)");
	}

	@Test
	void commaWithoutDoubleQuotesSuggestsThem() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> build("JPanel:\n    - JLabel(name=l, text=Rossi, Mario)\n"))
			.withMessageContaining("if a text contains a comma, put it in double quotes");
	}

	@Test
	void linesThatLookSimilarAreStillValid() {
		BuildResult r = build("""
			JPanel(name=p): # comment with (parentheses): and # signs
			    - JLabel(name=a, text="Total (EUR), net") # see (note): x
			    - JLabel: {name: b, text: "Note: (EUR) # 1, x"}
			    - JScrollPane(name=s): JTextArea(name=t)
			    - MigLayout: |
			        a
			        "Name: Mario (customer) # 1"
			        b
			        s
			""");
		assertThat(text(r, "a")).isEqualTo("Total (EUR), net");
		assertThat(text(r, "b")).isEqualTo("Note: (EUR) # 1, x");
		assertThat(((JPanel) r.get("p")).getComponentCount()).isEqualTo(4);
	}

	@Test
	void fullFormsAreEquivalent() {
		BuildResult r = build("""
			JPanel:
			    - JButton(name=b1, text=Save, onAction=save)
			    - JButton: {name: b2, text: Save, onAction: save}
			    - JButton:
			          name: b3
			          text: Save
			          onAction: save
			""");
		for (String name : new String[] { "b1", "b2", "b3" }) {
			assertThat(((JButton) r.get(name)).getText()).isEqualTo("Save");
			assertThat(((JButton) r.get(name)).getActionListeners()).hasSize(1);
		}
	}

	@Test
	void fullFormWithContent() {
		BuildResult r = build("""
			JPanel:
			    name: panel
			    content:
			        - JButton: {name: btnSave, text: Save}
			""");
		JPanel panel = (JPanel) r.get("panel");
		assertThat(panel.getComponent(0)).isSameAs(r.get("btnSave"));
	}

	@Test
	void namedObjectReference() {
		BuildResult r = build("""
			JPanel:
			    - JTextField(name=txtName)
			    - JLabel(name=lblName, text=Name, labelFor=${txtName})
			""");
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

	// ---------- properties of the root object (issue 4 of the original project)

	public static class NumberPanel extends JPanel {
		private int number;
		private Integer count;
		private String code;

		public int getNumber() { return number; }
		public void setNumber(int number) { this.number = number; }
		public Integer getCount() { return count; }
		public void setCount(Integer count) { this.count = count; }
		public String getCode() { return code; }
		public void setCode(String code) { this.code = code; }
	}

	@Test
	void propertyWrittenAsChildIsAnError() {
		for (String child : new String[] { "number: 1", "count: 2", "code: A1" }) {
			String name = child.substring(0, child.indexOf(':'));
			String value = child.substring(child.indexOf(' ') + 1);
			assertThatExceptionOfType(BuildException.class)
				.isThrownBy(() -> Builder.buildFromString(SwingJavaBuilder.getConfig(), new NumberPanel(), """
					JPanel:
					    - %s
					""".formatted(child)))
				.withMessageContaining("\"- " + child + "\" is in the list of children of the NumberPanel, but it is not a component")
				.withMessageContaining("write it on the NumberPanel: NumberPanel(" + name + "=" + value + ")");
		}
	}

	@Test
	void propertiesOfTheRootObject() {
		NumberPanel compact = new NumberPanel();
		Builder.buildFromString(SwingJavaBuilder.getConfig(), compact, """
			JPanel(number=1, count=2, code=A1):
			    - JLabel(name=l, text=x)
			""");
		assertThat(compact.getNumber()).isEqualTo(1);
		assertThat(compact.getCount()).isEqualTo(2);
		assertThat(compact.getCode()).isEqualTo("A1");

		NumberPanel full = new NumberPanel();
		Builder.buildFromString(SwingJavaBuilder.getConfig(), full, """
			JPanel:
			    number: 3
			    count: 4
			    content:
			        - JLabel(name=l, text=x)
			""");
		assertThat(full.getNumber()).isEqualTo(3);
		assertThat(full.getCount()).isEqualTo(4);
	}
}
