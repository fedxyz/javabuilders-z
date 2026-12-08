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
import org.javabuilders.layout.mig.MigLayoutCommon;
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
	void sizeGroupIsNotTheFinalSize() {
		// same preferred size, but the field that spans the last column is wider
		BuildResult r = build("""
			JPanel(name=root):
			    - JButton(name=btnBrowse, text=Browse for a file...)
			    - MigLayout: |
			        [grow]         [pref]
			        txtFirst=1
			        txtSecond+*=1
			                       btnBrowse
			""");
		JPanel root = (JPanel) r.get("root");
		root.setSize(root.getPreferredSize().width + 200, root.getPreferredSize().height);
		root.doLayout();
		Component first = (Component) r.get("txtFirst"), second = (Component) r.get("txtSecond");
		assertThat(second.getPreferredSize()).isEqualTo(first.getPreferredSize());
		assertThat(second.getWidth()).isGreaterThan(first.getWidth() + ((Component) r.get("btnBrowse")).getWidth());
	}

	@Test
	void sizeGroupOnColumns() {
		// the page example: sg a keeps the two [grow] columns equal
		BuildResult r = build("""
			JPanel(name=root):
			    - MigLayout: |
			        [right]          [grow,sg a]     [right]       [grow,sg a]
			        "First name:"    txtFirstName    "Last name:"  txtLastName
			        "Notes:"         txaNotes+*                                   [grow]
			""");
		JPanel root = (JPanel) r.get("root");
		for (int extra : new int[] {0, 300}) {
			root.setSize(root.getPreferredSize().width + extra, root.getPreferredSize().height);
			root.doLayout();
			assertThat(((Component) r.get("txtLastName")).getWidth()).as("extra width " + extra)
				.isEqualTo(((Component) r.get("txtFirstName")).getWidth());
		}
	}

	@Test
	void pageExample() {
		BuildResult r = build("""
			JPanel(name=root):
			    - JButton(name=btnOk, text=OK, onAction=save)
			    - JButton(name=btnCancel, text=Cancel, onAction=close)
			    - MigLayout: |
			        [[insets dialog]]
			        [right]          [250,grow]
			        "First name:"    txtFirstName
			        "Last name:"     txtLastName
			        "Notes:"         txaNotes              [grow]
			        >btnOk+*=1,btnCancel=1
			        {btnOk: tag ok, btnCancel: tag cancel}
			""");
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
		BuildResult r = build("""
			JPanel(name=root):
			    - MigLayout: |
			        [right]          [250,grow]
			        "First name:"    txtFirstName
			        "Email:"          txtEmail
			""");
		assertThat(constraints(r, "txtFirstName")).isEqualTo("cell 1 0, growx");
		assertThat(constraints(r, "txtEmail")).isEqualTo("cell 2 1, growx");
	}

	@Test
	void alignmentsSpansAndSizeGroups() {
		BuildResult r = build("""
			JPanel(name=root):
			    - MigLayout: |
			        <cbxA    |cbxB    >cbxC
			        ^cbxD    -cbxE    /cbxF
			        >^cbxG+2          cbxH=2x
			        cbxI+2+2          cbxJ=2y
			""");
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
		BuildResult r = build("""
			JPanel(name=root):
			    - JScrollPane(name=scroll):
			        JTable(name=table)
			    - MigLayout: |
			        txtA   cmbB   cbxC   btnHelp
			        txaE   lstF   scroll
			""");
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
		BuildResult r = build("""
			JPanel(name=root):
			    - MigLayout: |
			        "First name:"   "<b>Total:</b>"   "label.firstName"
			""", new Labels());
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
		BuildResult r = build("""
			JPanel(name=root):
			    - MigLayout: |
			        txtA pwdB txaC cbxD rbE cmbF btnSaveAll tglBold lstH tblI trJ sldK prgL spnM sepN btnNew
			""");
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
		BuildResult r = build("""
			JPanel(name=root):
			    - JLabel(name=lblName, text=Name)
			    - JTextField(name=txtName)
			    - MigLayout:
			        layoutConstraints: wrap 2
			        columnConstraints: "[right][grow]"
			        rowConstraints: "[][]"
			        constraints:
			            - lblName: ""
			            - txtName: growx
			""");
		MigLayout mig = mig(r, "root");
		assertThat(mig.getLayoutConstraints()).isEqualTo("wrap 2");
		assertThat(constraints(r, "txtName")).isEqualTo("growx");
	}

	@Test
	void cardLayout() {
		BuildResult r = build("""
			JPanel(name=root):
			    - JPanel(name=cardList)
			    - JPanel(name=cardDetail)
			    - CardLayout(name=cards): [cardList, cardDetail]
			""");
		JPanel root = (JPanel) r.get("root");
		assertThat(root.getLayout()).isSameAs(cards);
		assertThat(((JPanel) r.get("cardList")).isVisible()).isTrue();
		cards.show(root, "cardDetail");
		assertThat(((JPanel) r.get("cardDetail")).isVisible()).isTrue();
		assertThat(((JPanel) r.get("cardList")).isVisible()).isFalse();
	}

	@Test
	void flowLayout() {
		BuildResult r = build("""
			JPanel(name=root):
			    - JButton(name=btnFirst, text=First)
			    - JButton(name=btnSecond, text=Second)
			    - FlowLayout(alignment=right, hgap=10)
			""");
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

	private void pump() {}
	private void valve() {}

	@Test
	void absolutePositions() {
		BuildResult r = build("""
			JPanel(name=root):
			    - MigLayout: |
			        btnPump  btnValve
			        {btnPump: pos 100 50, btnValve: pos 200 120}
			""");
		JPanel root = (JPanel) r.get("root");
		root.setSize(400, 300);
		root.doLayout();
		assertThat(((Component) r.get("btnPump")).getLocation()).isEqualTo(new java.awt.Point(100, 50));
		assertThat(((Component) r.get("btnValve")).getLocation()).isEqualTo(new java.awt.Point(200, 120));
	}

	@Test
	void layoutMustBeTheLastChild() {
		// a component after the layout would not be added: build error
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> build("""
				JPanel(name=root):
				    - FlowLayout(alignment=right)
				    - JButton(name=btnFirst, text=First)
				"""))
			.withMessageContaining("JButton(name=btnFirst) is declared after the FlowLayout: the layout must be the last child of the JPanel")
			.withMessageContaining("Move the FlowLayout to the end of the list");
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> build("""
				JPanel(name=root):
				    - MigLayout: |
				        btnA
				    - JButton(name=btnA, text=A)
				"""))
			.withMessageContaining("JButton(name=btnA) is declared after the MigLayout");

		// popup menus are never in the layout: they can be after it
		BuildResult r = build("""
			JPanel(name=root):
			    - JButton(name=btnFirst, text=First)
			    - FlowLayout()
			    - JPopupMenu(name=popup):
			        - JMenuItem(name=mnuCopy, text=Copy)
			""");
		assertThat(((JPanel) r.get("root")).getComponentCount()).isEqualTo(1);
	}

	private int debugMillis(String yaml) {
		Object constraints = mig(build(yaml), "root").getLayoutConstraints();
		return net.miginfocom.layout.ConstraintParser.parseLayoutConstraint(String.valueOf(constraints)).getDebugMillis();
	}

	@Test
	void layoutDebugModeWithoutTouchingTheYaml() {
		String plain = """
			JPanel(name=root):
			    - MigLayout: |
			        txtName
			""";
		String withInsets = """
			JPanel(name=root):
			    - MigLayout: |
			        [[insets 0]]
			        txtName
			""";
		String withProperties = """
			JPanel(name=root):
			    - JTextField(name=txtName)
			    - MigLayout:
			        layoutConstraints: wrap 1
			        constraints:
			            - txtName: growx
			""";
		assertThat(debugMillis(plain)).as("off by default").isEqualTo(0);
		try {
			System.setProperty(MigLayoutCommon.DEBUG_PROPERTY, "true");
			assertThat(debugMillis(plain)).isEqualTo(1000); // MigLayout's default
			assertThat(mig(build(withInsets), "root").getLayoutConstraints()).isEqualTo("insets 0, debug");
			assertThat(debugMillis(withProperties)).isEqualTo(1000);
			// a layout with its own debug keeps it
			assertThat(debugMillis(plain.replace("txtName", "[[debug 300]]\n        txtName"))).isEqualTo(300);

			System.setProperty(MigLayoutCommon.DEBUG_PROPERTY, "500");
			assertThat(debugMillis(plain)).as("milliseconds").isEqualTo(500);

			System.setProperty(MigLayoutCommon.DEBUG_PROPERTY, "false");
			assertThat(debugMillis(plain)).isEqualTo(0);
		} finally {
			System.clearProperty(MigLayoutCommon.DEBUG_PROPERTY);
		}
	}
}
