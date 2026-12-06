package org.javabuilders.swing.docs;

import static org.junit.Assert.*;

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
import org.junit.Test;

/**
 * Checks the statements of docs/layout.md
 */
public class DocsLayoutTest {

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
	public void pageExample() {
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
		assertEquals("insets dialog", mig.getLayoutConstraints());
		String columns = String.valueOf(mig.getColumnConstraints());
		assertTrue(columns, columns.startsWith("[right]") && columns.endsWith("[250,grow]"));
		String rows = String.valueOf(mig.getRowConstraints());
		assertTrue(rows, rows.contains("[grow]"));
		assertEquals("cell 0 0", constraints(r, "lblFirstName")); // [right] aligns the column
		assertEquals("cell 1 2, grow", constraints(r, "txaNotes"));
		assertEquals("cell 0 3 2 1, alignx right, sg 1, tag ok", constraints(r, "btnOk"));
		assertEquals("cell 0 3, sg 1, tag cancel", constraints(r, "btnCancel"));
	}

	@Test
	public void misalignedCellCreatesAColumn() {
		BuildResult r = build("JPanel(name=root):\n" +
			"    - MigLayout: |\n" +
			"        [right]          [250,grow]\n" +
			"        \"First name:\"    txtFirstName\n" +
			"        \"Email:\"          txtEmail\n");
		assertEquals("cell 1 0, growx", constraints(r, "txtFirstName"));
		assertEquals("cell 2 1, growx", constraints(r, "txtEmail"));
	}

	@Test
	public void alignmentsSpansAndSizeGroups() {
		BuildResult r = build("JPanel(name=root):\n" +
			"    - MigLayout: |\n" +
			"        <cbxA    |cbxB    >cbxC\n" +
			"        ^cbxD    -cbxE    /cbxF\n" +
			"        >^cbxG+2          cbxH=2x\n" +
			"        cbxI+2+2          cbxJ=2y\n");
		assertEquals("cell 0 0, alignx left", constraints(r, "cbxA"));
		assertEquals("cell 1 0, alignx center", constraints(r, "cbxB"));
		assertEquals("cell 2 0, alignx right", constraints(r, "cbxC"));
		assertEquals("cell 0 1, aligny top", constraints(r, "cbxD"));
		assertEquals("cell 1 1, aligny center", constraints(r, "cbxE"));
		assertEquals("cell 2 1, aligny bottom", constraints(r, "cbxF"));
		assertEquals("cell 0 2 2 1, alignx right, aligny top", constraints(r, "cbxG"));
		assertEquals("cell 2 2, sgx 2", constraints(r, "cbxH"));
		assertEquals("cell 0 3 2 2", constraints(r, "cbxI"));
		assertEquals("cell 2 3, sgy 2", constraints(r, "cbxJ"));
	}

	@Test
	public void growthByType() {
		BuildResult r = build("JPanel(name=root):\n" +
			"    - JScrollPane(name=scroll):\n" +
			"        JTable(name=table)\n" +
			"    - MigLayout: |\n" +
			"        txtA   cmbB   cbxC   btnHelp\n" +
			"        txaE   lstF   scroll\n");
		assertEquals("cell 0 0, growx", constraints(r, "txtA"));
		assertEquals("cell 1 0, growx", constraints(r, "cmbB"));
		assertEquals("cell 2 0", constraints(r, "cbxC"));
		assertEquals("cell 3 0", constraints(r, "btnHelp"));
		assertEquals("cell 0 1, grow", constraints(r, "txaE"));
		assertEquals("cell 1 1, grow", constraints(r, "lstF"));
		assertEquals("cell 2 1, grow", constraints(r, "scroll"));
	}

	@Test
	public void stringLiterals() {
		BuildResult r = build("JPanel(name=root):\n" +
			"    - MigLayout: |\n" +
			"        \"First name:\"   \"<b>Total:</b>\"   \"label.firstName\"\n", new Labels());
		assertEquals("First name:", ((JLabel) r.get("lblFirstName")).getText());
		JLabel[] labels = labels((JPanel) r.get("root"));
		assertEquals("<html><b>Total:</b></html>", labels[1].getText());
		assertEquals("First name (bundle):", labels[2].getText());
	}

	private static JLabel[] labels(JPanel panel) {
		return java.util.Arrays.stream(panel.getComponents()).map(c -> (JLabel) c).toArray(JLabel[]::new);
	}

	@Test
	public void prefixes() {
		BuildResult r = build("JPanel(name=root):\n" +
			"    - MigLayout: |\n" +
			"        txtA pwdB txaC cbxD rbE cmbF btnSaveAll tglBold lstH tblI trJ sldK prgL spnM sepN btnNew\n");
		String[][] expected = { { "txtA", "JTextField" }, { "pwdB", "JPasswordField" }, { "txaC", "JTextArea" },
				{ "cbxD", "JCheckBox" }, { "rbE", "JRadioButton" }, { "cmbF", "JComboBox" }, { "btnSaveAll", "JButton" },
				{ "tglBold", "JToggleButton" }, { "lstH", "JList" }, { "tblI", "JTable" }, { "trJ", "JTree" },
				{ "sldK", "JSlider" }, { "prgL", "JProgressBar" }, { "spnM", "JSpinner" }, { "sepN", "JSeparator" } };
		for (String[] e : expected) {
			assertEquals(e[0], e[1], r.get(e[0]).getClass().getSimpleName());
		}
		JButton saveAll = (JButton) r.get("btnSaveAll");
		assertEquals("Save All", saveAll.getText());
		saveAll.doClick();
		((JButton) r.get("btnNew")).doClick();
		assertEquals("saveAll doNew ", calls.toString());
	}

	@Test
	public void buttonPrefixNeedsTheMethod() {
		try {
			build("JPanel:\n    - MigLayout: |\n        btnPrint\n");
			fail();
		} catch (BuildException ex) {
			assertEquals("Unable to find method to call for name \"print\"", ex.getMessage());
		}
	}

	@Test
	public void unknownNameInLayoutIsAnError() {
		try {
			build("JPanel:\n    - MigLayout: |\n        txtA  missingButton\n");
			fail();
		} catch (BuildException ex) {
			assertEquals("Unable to find type for prefix missing for missingButton", ex.getMessage());
		}
	}

	@Test
	public void prototype() {
		SwingJavaBuilder.getConfig().prototype("JButton(name=btnAdd, text=Add, onAction=add)");
		BuildResult r = build("JPanel:\n    - MigLayout: |\n        txtA  $btnAdd\n");
		JButton add = (JButton) r.get("btnAdd");
		assertEquals("Add", add.getText());
		add.doClick();
		assertEquals("add ", calls.toString());
	}

	@Test
	public void migLayoutProperties() {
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
		assertEquals("wrap 2", mig.getLayoutConstraints());
		assertEquals("growx", constraints(r, "txtName"));
	}

	@Test
	public void cardLayout() {
		BuildResult r = build("JPanel(name=root):\n" +
			"    - JPanel(name=cardList)\n" +
			"    - JPanel(name=cardDetail)\n" +
			"    - CardLayout(name=cards): [cardList, cardDetail]\n");
		JPanel root = (JPanel) r.get("root");
		assertSame(cards, root.getLayout());
		assertTrue(((JPanel) r.get("cardList")).isVisible());
		cards.show(root, "cardDetail");
		assertTrue(((JPanel) r.get("cardDetail")).isVisible());
		assertFalse(((JPanel) r.get("cardList")).isVisible());
	}

	@Test
	public void flowLayout() {
		BuildResult r = build("JPanel(name=root):\n" +
			"    - JButton(name=btnFirst, text=First)\n" +
			"    - JButton(name=btnSecond, text=Second)\n" +
			"    - FlowLayout(alignment=right, hgap=10)\n");
		JPanel root = (JPanel) r.get("root");
		FlowLayout flow = (FlowLayout) root.getLayout();
		assertEquals(FlowLayout.RIGHT, flow.getAlignment());
		assertEquals(10, flow.getHgap());
		assertSame(r.get("btnSecond"), root.getComponent(1));
	}

	@Test
	public void noLayoutEntryKeepsTheDefault() {
		BuildResult r = build("JPanel(name=root):\n    - JButton(name=b)\n");
		assertTrue(((JPanel) r.get("root")).getLayout() instanceof FlowLayout);
	}
}
