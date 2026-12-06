package org.javabuilders.swing.docs;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.GraphicsEnvironment;
import java.util.ListResourceBundle;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;

import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.annotations.DoInBackground;
import org.javabuilders.event.BackgroundEvent;
import org.javabuilders.event.BuildAdapter;
import org.javabuilders.event.BuildEvent;
import org.javabuilders.event.CancelStatus;
import org.javabuilders.swing.SwingJavaBuilder;
import org.javabuilders.swing.docs.examples.UpperCaseHandler;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Checks the statements of docs/i18n.md, docs/background-tasks.md and docs/extending.md
 */
class DocsMoreTest {

	public static class AppTexts extends ListResourceBundle {
		@Override
		protected Object[][] getContents() {
			return new Object[][] { { "button.save", "Save (global)" }, { "label.name", "Name (first):" },
					{ "message.error.mandatory", "{0} is required!" } };
		}
	}

	public static class ClassTexts extends ListResourceBundle {
		@Override
		protected Object[][] getContents() {
			return new Object[][] { { "button.save", "Save (class)" } };
		}
	}

	private final AtomicReference<String> workThread = new AtomicReference<>();
	private final AtomicReference<String> afterThread = new AtomicReference<>();
	private final AtomicBoolean afterCalled = new AtomicBoolean();

	private void save() {}

	@DoInBackground(blocking = false)
	private void work(BackgroundEvent event) {
		workThread.set(Thread.currentThread().getName());
	}

	@DoInBackground(blocking = false)
	private void giveUp(BackgroundEvent event) {
		event.setCancelStatus(CancelStatus.COMPLETED);
	}

	private void after() {
		afterThread.set(Thread.currentThread().getName());
		afterCalled.set(true);
	}

	private BuildResult build(String yaml, java.util.ResourceBundle... bundles) {
		return Builder.buildFromString(SwingJavaBuilder.getConfig(), this, yaml, bundles);
	}

	// ---------- i18n

	public static class GlobalTexts extends ListResourceBundle {
		@Override
		protected Object[][] getContents() {
			return new Object[][] { { "docs.save", "Save (global)" }, { "docs.globalOnly", "Global only" } };
		}
	}

	public static class BuildTexts extends ListResourceBundle {
		@Override
		protected Object[][] getContents() {
			return new Object[][] { { "docs.save", "Save (build)" } };
		}
	}

	@Test
	void buildBundlesFirstThenTheApplicationOnes() {
		SwingJavaBuilder.getConfig().addResourceBundle(new GlobalTexts());
		BuildResult r = build("JPanel:\n" +
			"    - JButton(name=b, text=docs.save)\n" +
			"    - JLabel(name=g, text=docs.globalOnly)\n" +
			"    - JLabel(name=l, text=label.name)\n" +
			"    - JLabel(name=plain, text=Plain text)\n" +
			"    - JLabel(name=missing, text=label.missing)\n", new BuildTexts(), new AppTexts());
		assertThat(((JButton) r.get("b")).getText()).isEqualTo("Save (build)");
		assertThat(((JLabel) r.get("g")).getText()).isEqualTo("Global only");
		assertThat(((JLabel) r.get("l")).getText()).isEqualTo("Name (first):");
		assertThat(((JLabel) r.get("plain")).getText()).isEqualTo("Plain text");
		assertThat(((JLabel) r.get("missing")).getText()).isEqualTo("label.missing");
		assertThat(r.getResource("docs.save")).isEqualTo("Save (build)");
	}

	public static class FirstTexts extends ListResourceBundle {
		@Override
		protected Object[][] getContents() {
			return new Object[][] { { "docs.order", "first" } };
		}
	}

	public static class SecondTexts extends ListResourceBundle {
		@Override
		protected Object[][] getContents() {
			return new Object[][] { { "docs.order", "second" } };
		}
	}

	@Test
	void severalBuildBundlesAreReadInOrder() {
		for (int i = 0; i < 20; i++) {
			BuildResult r = build("JPanel:\n    - JLabel(name=l, text=docs.order)\n", new FirstTexts(), new SecondTexts());
			assertThat(((JLabel) r.get("l")).getText()).isEqualTo("first");
			r = build("JPanel:\n    - JLabel(name=l, text=docs.order)\n", new SecondTexts(), new FirstTexts());
			assertThat(((JLabel) r.get("l")).getText()).isEqualTo("second");
		}
	}

	@Test
	void markInvalidKeys() {
		SwingJavaBuilder.getConfig().setMarkInvalidResourceBundleKeys(true);
		try {
			BuildResult r = build("JPanel:\n    - JLabel(name=missing, text=label.missing)\n", new AppTexts());
			assertThat(((JLabel) r.get("missing")).getText()).isEqualTo("#label.missing#");
		} finally {
			SwingJavaBuilder.getConfig().setMarkInvalidResourceBundleKeys(false);
		}
	}

	@Test
	void builtInMessagesCanBeOverridden() {
		BuildResult r = build("JPanel:\n    - JTextField(name=t)\nvalidate:\n    - t.text: {label: Name, mandatory: true}\n", new AppTexts());
		assertThat(r.getValidationMessages().get(0).getMessage()).isEqualTo("Name is required!");
	}

	// ---------- background tasks

	@Test
	void backgroundMethodThenEdt() throws Exception {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
		BuildResult r = build("JPanel:\n    - JButton(name=b, onAction=[work, after])\n");
		SwingUtilities.invokeLater(((JButton) r.get("b"))::doClick);
		DocsExamplesTest.waitUntil(afterCalled::get);
		assertThat(workThread.get()).doesNotStartWith("AWT-EventQueue");
		assertThat(afterThread.get()).startsWith("AWT-EventQueue");
	}

	@Test
	void cancelledTaskSkipsTheRest() throws Exception {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
		BuildResult r = build("JPanel:\n    - JButton(name=b, onAction=[giveUp, after])\n");
		JButton b = (JButton) r.get("b");
		SwingUtilities.invokeLater(b::doClick);
		Thread.sleep(300);
		DocsExamplesTest.waitUntil(b::isEnabled); // the button is disabled while the task runs
		Thread.sleep(100);
		assertThat(afterCalled.get()).isFalse();
	}

	// ---------- extending

	@Test
	void customPropertyHandler() {
		SwingJavaBuilder.getConfig().forType(JTextComponent.class).propertyHandler(new UpperCaseHandler());
		BuildResult r = build("JPanel:\n    - JTextField(name=txtCode, upperCase=true)\n    - JTextField(name=txtName)\n");
		((JTextField) r.get("txtCode")).setText("ab-12");
		((JTextField) r.get("txtName")).setText("ab-12");
		assertThat(((JTextField) r.get("txtCode")).getText()).isEqualTo("AB-12");
		assertThat(((JTextField) r.get("txtName")).getText()).isEqualTo("ab-12");
	}

	@Test
	void afterCreationProcessor() {
		SwingJavaBuilder.getConfig().forType(DocsMoreTest.Marked.class)
			.afterCreationProcessor((config, process, node, key, properties) ->
				((Marked) node.getMainObject()).setToolTipText("created by the builder"));
		BuildResult r = build("JPanel:\n    - Marked(name=marked)\n");
		assertThat(((Marked) r.get("marked")).getToolTipText()).isEqualTo("created by the builder");
		// it runs before the YAML properties, which win
		r = build("JPanel:\n    - Marked(name=marked, toolTipText=from YAML)\n");
		assertThat(((Marked) r.get("marked")).getToolTipText()).isEqualTo("from YAML");
	}

	public static class Marked extends JLabel {
	}

	private Marked marked;

	@Test
	void buildListener() {
		AtomicReference<Object> root = new AtomicReference<>();
		BuildAdapter listener = new BuildAdapter() {
			@Override
			public void buildEnded(BuildEvent event) {
				root.set(event.getResult().getRoot());
			}
		};
		SwingJavaBuilder.getConfig().addBuildListener(listener);
		try {
			BuildResult r = build("JPanel(name=p):\n    - JLabel(name=l, text=x)\n");
			assertThat(root.get()).isSameAs(r.get("p"));
		} finally {
			SwingJavaBuilder.getConfig().removeBuildListener(listener);
		}
	}

	// ---------- getting-started: logic in the controller

	public static class SearchPanel extends javax.swing.JPanel {
		private JTextField txtSearch;
		private javax.swing.JTable tblItems;
		private javax.swing.table.TableRowSorter<javax.swing.table.TableModel> sorter;

		public SearchPanel() {
			SwingJavaBuilder.build(this, "JPanel:\n" +
				"    - JTextField(name=txtSearch, onKeyReleased=filter)\n" +
				"    - JTable(name=tblItems)\n");
			tblItems.setModel(new javax.swing.table.DefaultTableModel(new Object[][] { { "Red chair" }, { "Blue table" }, { "red lamp" } },
					new Object[] { "Item" }));
			sorter = new javax.swing.table.TableRowSorter<>(tblItems.getModel());
			tblItems.setRowSorter(sorter);
		}

		private void filter() {
			String text = txtSearch.getText().trim();
			sorter.setRowFilter(text.isEmpty() ? null : javax.swing.RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(text)));
		}
	}

	@Test
	void searchFieldFiltersTheTable() {
		SearchPanel panel = new SearchPanel();
		panel.txtSearch.setText("red");
		java.awt.event.KeyEvent key = new java.awt.event.KeyEvent(panel.txtSearch, java.awt.event.KeyEvent.KEY_RELEASED,
				System.currentTimeMillis(), 0, java.awt.event.KeyEvent.VK_D, 'd');
		for (java.awt.event.KeyListener l : panel.txtSearch.getKeyListeners()) {
			l.keyReleased(key);
		}
		assertThat(panel.tblItems.getRowCount()).isEqualTo(2);
	}
}
