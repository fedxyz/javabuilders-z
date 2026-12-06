package org.javabuilders.swing.docs;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThat;

import java.awt.CardLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.ListResourceBundle;
import java.util.ResourceBundle;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import net.miginfocom.swing.MigLayout;

import org.javabuilders.BuildException;
import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.swing.SwingJavaBuilder;
import org.junit.jupiter.api.Test;

/**
 * Checks the statements of docs/layout.md
 */
class DocsLayoutTest {

	private final StringBuilder calls = new StringBuilder();
	private CardLayout cards;

	private void save() {}
	private void close() {}
	private void saveAll() { calls.append("saveAll "); }
	private void doNew() { calls.append("doNew "); }
	private void add() { calls.append("add "); }
	private void bold() {}
	private void help() {}

	public static class Labels extends ListResourceBundle {
		@Override
		protected Object[][] getContents() {
			return new Object[][] { { "label.firstName", "First name (bundle):" } };
		}
	}

	private BuildResult build(String yaml, ResourceBundle... bundles) {
		return Builder.buildFromString(SwingJavaBuilder.getConfig(), this, yaml, bundles);
	}

	private static String constraints(BuildResult r, String name) {
		Component c = (Component) r.get(name);
		return String.valueOf(((MigLayout) c.getParent().getLayout()).getComponentConstraints(c));
	}

	private static MigLayout mig(BuildResult r, String name) {
		return (MigLayout) ((JPanel) r.get(name)).getLayout();
	}

	@Test
	void pageExample() {
		BuildResult r = build("JPanel(name=root):\n" +
			"    - JButton(name=btnOk, text=OK, onAction=save)\n" +
			"    - JButton(name=btnCancel, text=Cancel, onAction=close)\n" +
			"    - MigLayout: |\n" +
			"        [[insets dialog]]\n" +
			"        [right]          [250,grow]\n" +
			"        \"First name:\"    txtFirstName\n" +
			"        \"Last name:\"     txtLastName\n" +
			"        \"Notes:\"         txaNotes              [grow]\n" +
			"        >btnOk+*=1,btnCancel=1\n" +
			"        {btnOk: tag ok, btnCancel: tag cancel}\n");
		MigLayout mig = mig(r, "root");
		assertThat(mig.getLayoutConstraints()).isEqualTo("insets dialog");
		String columns = String.valueOf(mig.getColumnConstraints());
		assertThat(columns).startsWith("[right]").endsWith("[250,grow]");
		String rows = String.valueOf(mig.getRowConstraints());
		assertThat(rows).contains("[grow]");
		assertThat(constraints(r, "lblFirstName")).isEqualTo("cell 0 0"); // [right] aligns the column
		assertThat(constraints(r, "txaNotes")).isEqualTo("cell 1 2, grow");
		assertThat(constraints(r, "btnOk")).isEqualTo("cell 0 3 2 1, alignx right, sg 1, tag ok");
		assertThat(constraints(r, "btnCancel")).isEqualTo("cell 0 3, sg 1, tag cancel");
	}

	@Test
	void misalignedCellCreatesAColumn() {
		BuildResult r = build("JPanel(name=root):\n" +
			"    - MigLayout: |\n" +
			"        [right]          [250,grow]\n" +
			"        \"First name:\"    txtFirstName\n" +
			"        \"Email:\"          txtEmail\n");
		assertThat(constraints(r, "txtFirstName")).isEqualTo("cell 1 0, growx");
		assertThat(constraints(r, "txtEmail")).isEqualTo("cell 2 1, growx");
	}

	@Test
	void alignmentsSpansAndSizeGroups() {
		BuildResult r = build("JPanel(name=root):\n" +
			"    - MigLayout: |\n" +
			"        <cbxA    |cbxB    >cbxC\n" +
			"        ^cbxD    -cbxE    /cbxF\n" +
			"        >^cbxG+2          cbxH=2x\n" +
			"        cbxI+2+2          cbxJ=2y\n");
		assertThat(constraints(r, "cbxA")).isEqualTo("cell 0 0, alignx left");
		assertThat(constraints(r, "cbxB")).isEqualTo("cell 1 0, alignx center");
		assertThat(constraints(r, "cbxC")).isEqualTo("cell 2 0, alignx right");
		assertThat(constraints(r, "cbxD")).isEqualTo("cell 0 1, aligny top");
		assertThat(constraints(r, "cbxE")).isEqualTo("cell 1 1, aligny center");
		assertThat(constraints(r, "cbxF")).isEqualTo("cell 2 1, aligny bottom");
		assertThat(constraints(r, "cbxG")).isEqualTo("cell 0 2 2 1, alignx right, aligny top");
		assertThat(constraints(r, "cbxH")).isEqualTo("cell 2 2, sgx 2");
		assertThat(constraints(r, "cbxI")).isEqualTo("cell 0 3 2 2");
		assertThat(constraints(r, "cbxJ")).isEqualTo("cell 2 3, sgy 2");
	}

	@Test
	void growthByType() {
		BuildResult r = build("JPanel(name=root):\n" +
			"    - JScrollPane(name=scroll):\n" +
			"        JTable(name=table)\n" +
			"    - MigLayout: |\n" +
			"        txtA   cmbB   cbxC   btnHelp\n" +
			"        txaE   lstF   scroll\n");
		assertThat(constraints(r, "txtA")).isEqualTo("cell 0 0, growx");
		assertThat(constraints(r, "cmbB")).isEqualTo("cell 1 0, growx");
		assertThat(constraints(r, "cbxC")).isEqualTo("cell 2 0");
		assertThat(constraints(r, "btnHelp")).isEqualTo("cell 3 0");
		assertThat(constraints(r, "txaE")).isEqualTo("cell 0 1, grow");
		assertThat(constraints(r, "lstF")).isEqualTo("cell 1 1, grow");
		assertThat(constraints(r, "scroll")).isEqualTo("cell 2 1, grow");
	}

	@Test
	void stringLiterals() {
		BuildResult r = build("JPanel(name=root):\n" +
			"    - MigLayout: |\n" +
			"        \"First name:\"   \"<b>Total:</b>\"   \"label.firstName\"\n", new Labels());
		assertThat(((JLabel) r.get("lblFirstName")).getText()).isEqualTo("First name:");
		JLabel[] labels = labels((JPanel) r.get("root"));
		assertThat(labels[1].getText()).isEqualTo("<html><b>Total:</b></html>");
		assertThat(labels[2].getText()).isEqualTo("First name (bundle):");
	}

	private static JLabel[] labels(JPanel panel) {
		return java.util.Arrays.stream(panel.getComponents()).map(c -> (JLabel) c).toArray(JLabel[]::new);
	}

	@Test
	void prefixes() {
		BuildResult r = build("JPanel(name=root):\n" +
			"    - MigLayout: |\n" +
			"        txtA pwdB txaC cbxD rbE cmbF btnSaveAll tglBold lstH tblI trJ sldK prgL spnM sepN btnNew\n");
		String[][] expected = { { "txtA", "JTextField" }, { "pwdB", "JPasswordField" }, { "txaC", "JTextArea" },
				{ "cbxD", "JCheckBox" }, { "rbE", "JRadioButton" }, { "cmbF", "JComboBox" }, { "btnSaveAll", "JButton" },
				{ "tglBold", "JToggleButton" }, { "lstH", "JList" }, { "tblI", "JTable" }, { "trJ", "JTree" },
				{ "sldK", "JSlider" }, { "prgL", "JProgressBar" }, { "spnM", "JSpinner" }, { "sepN", "JSeparator" } };
		for (String[] e : expected) {
			assertThat(r.get(e[0]).getClass().getSimpleName()).as(e[0]).isEqualTo(e[1]);
		}
		JButton saveAll = (JButton) r.get("btnSaveAll");
		assertThat(saveAll.getText()).isEqualTo("Save All");
		saveAll.doClick();
		((JButton) r.get("btnNew")).doClick();
		assertThat(calls).hasToString("saveAll doNew ");
	}

	@Test
	void buttonPrefixNeedsTheMethod() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> build("JPanel:\n    - MigLayout: |\n        btnPrint\n"))
			.withMessage("Unable to find method to call for name \"print\"");
	}

	@Test
	void unknownNameInLayoutIsAnError() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> build("JPanel:\n    - MigLayout: |\n        txtA  missingButton\n"))
			.withMessage("Unable to find type for prefix missing for missingButton");
	}

	@Test
	void prototype() {
		SwingJavaBuilder.getConfig().prototype("JButton(name=btnAdd, text=Add, onAction=add)");
		BuildResult r = build("JPanel:\n    - MigLayout: |\n        txtA  $btnAdd\n");
		JButton add = (JButton) r.get("btnAdd");
		assertThat(add.getText()).isEqualTo("Add");
		add.doClick();
		assertThat(calls).hasToString("add ");
	}

	@Test
	void migLayoutProperties() {
		BuildResult r = build("JPanel(name=root):\n" +
			"    - JLabel(name=lblName, text=Name)\n" +
			"    - JTextField(name=txtName)\n" +
			"    - MigLayout:\n" +
			"        layoutConstraints: wrap 2\n" +
			"        columnConstraints: \"[right][grow]\"\n" +
			"        rowConstraints: \"[][]\"\n" +
			"        constraints:\n" +
			"            - lblName: \"\"\n" +
			"            - txtName: growx\n");
		MigLayout mig = mig(r, "root");
		assertThat(mig.getLayoutConstraints()).isEqualTo("wrap 2");
		assertThat(constraints(r, "txtName")).isEqualTo("growx");
	}

	@Test
	void cardLayout() {
		BuildResult r = build("JPanel(name=root):\n" +
			"    - JPanel(name=cardList)\n" +
			"    - JPanel(name=cardDetail)\n" +
			"    - CardLayout(name=cards): [cardList, cardDetail]\n");
		JPanel root = (JPanel) r.get("root");
		assertThat(root.getLayout()).isSameAs(cards);
		assertThat(((JPanel) r.get("cardList")).isVisible()).isTrue();
		cards.show(root, "cardDetail");
		assertThat(((JPanel) r.get("cardDetail")).isVisible()).isTrue();
		assertThat(((JPanel) r.get("cardList")).isVisible()).isFalse();
	}

	@Test
	void flowLayout() {
		BuildResult r = build("JPanel(name=root):\n" +
			"    - JButton(name=btnFirst, text=First)\n" +
			"    - JButton(name=btnSecond, text=Second)\n" +
			"    - FlowLayout(alignment=right, hgap=10)\n");
		JPanel root = (JPanel) r.get("root");
		FlowLayout flow = (FlowLayout) root.getLayout();
		assertThat(flow.getAlignment()).isEqualTo(FlowLayout.RIGHT);
		assertThat(flow.getHgap()).isEqualTo(10);
		assertThat(root.getComponent(1)).isSameAs(r.get("btnSecond"));
	}

	@Test
	void noLayoutEntryKeepsTheDefault() {
		BuildResult r = build("JPanel(name=root):\n    - JButton(name=b)\n");
		assertThat(((JPanel) r.get("root")).getLayout()).isInstanceOf(FlowLayout.class);
	}
}
