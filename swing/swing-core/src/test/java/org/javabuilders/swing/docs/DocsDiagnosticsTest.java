package org.javabuilders.swing.docs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.ListResourceBundle;
import java.util.ResourceBundle;

import javax.swing.JButton;
import javax.swing.JPanel;

import org.javabuilders.BuildException;
import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.Diagnostics;
import org.javabuilders.swing.SwingJavaBuilder;
import org.javabuilders.swing.docs.examples.HelloPanel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks the statements of docs/errors.md#diagnostics-mode
 */
public class DocsDiagnosticsTest {

	@TempDir
	Path folder;
	private Path log;

	/** A controller */
	public static class Orders extends JPanel {
		private void save() {
			throw new IllegalStateException("database not available");
		}
	}

	public static class Texts extends ListResourceBundle {
		@Override
		protected Object[][] getContents() {
			return new Object[][] { { "button.save", "Save" } };
		}
	}

	@BeforeEach
	void setUp() {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
		log = folder.resolve("diagnostics.log");
		Diagnostics.setFile(log);
	}

	@AfterEach
	void tearDown() {
		Diagnostics.setFile(null);
	}

	private BuildResult build(Object caller, String yaml, ResourceBundle... bundles) {
		return Builder.buildFromString(SwingJavaBuilder.getConfig(), caller, yaml, "Orders.yml", null, bundles);
	}

	private List<String> lines() throws IOException {
		return Files.exists(log) ? Files.readAllLines(log, StandardCharsets.UTF_8) : List.of();
	}

	@Test
	void everyBuildIsListed() throws IOException {
		build(new Orders(), "JPanel:\n    - JButton(name=btnSave, text=Save)\n    - MigLayout: |\n        btnSave\n");
		assertThat(lines()).hasSize(2);
		assertThat(lines().get(0)).matches("\\d{4}-\\d\\d-\\d\\d \\d\\d:\\d\\d:\\d\\d START Java .*");
		assertThat(lines().get(1)).endsWith(" OK " + Orders.class.getName() + " (Orders.yml)");
	}

	@Test
	void aGuiBuiltFromItsFileIsListedOnce() throws IOException {
		new HelloPanel();
		assertThat(lines()).filteredOn(line -> line.contains(" OK ")).singleElement().asString()
			.endsWith(" OK " + HelloPanel.class.getName() + " (HelloPanel.yml)");
	}

	/** A panel that builds its own YAML, with a mistake */
	public static class Inner extends JPanel {
		public Inner() {
			Builder.buildFromString(SwingJavaBuilder.getConfig(), this, "JPanel:\n    - JButton(name=btnX, txet=X)\n",
					"Inner.yml", null);
		}
	}

	/** A controller that uses the panel */
	public static class Outer extends JPanel {
		private Inner inner;
	}

	@Test
	void anErrorInANestedBuildIsWrittenOnce() throws IOException {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> build(new Outer(), "JPanel:\n    - Inner(name=inner)\n"));
		assertThat(lines()).filteredOn(line -> line.contains(" ERROR ")).singleElement().asString()
			.contains(" ERROR " + Inner.class.getName() + " (Inner.yml): JButton.txet");
	}

	@Test
	void buildErrorsAreWrittenAlsoWhenTheApplicationHidesThem() throws IOException {
		try {
			build(new Orders(), "JPanel:\n    - JButton(name=btnSave, txet=Save)\n");
		} catch (BuildException ex) {
			// the application shows nothing
		}
		assertThat(lines().get(1)).endsWith(" ERROR " + Orders.class.getName()
				+ " (Orders.yml): JButton.txet : unable to set value \"Save\".");
		assertThat(lines()).as("then the stack trace, indented, with the whole message")
			.contains("    JButton.txet : unable to set value \"Save\".",
					"    Unable to find setter method: javax.swing.JButton.setTxet.")
			.anySatisfy(line -> assertThat(line).startsWith("    \tat org.javabuilders.Builder."));
	}

	@Test
	void eventMethodErrors() throws IOException {
		Orders orders = new Orders();
		BuildResult r = build(orders, "JPanel:\n    - JButton(name=btnSave, text=Save, onAction=save)\n"
				+ "    - MigLayout: |\n        btnSave\n");
		assertThatExceptionOfType(BuildException.class).isThrownBy(() -> ((JButton) r.get("btnSave")).doClick());
		assertThat(lines()).anySatisfy(line -> assertThat(line)
			.endsWith(" EVENT ERROR " + Orders.class.getName() + ": save: java.lang.IllegalStateException: database not available"));
		assertThat(lines()).anySatisfy(line -> assertThat(line).startsWith("    java.lang.IllegalStateException: database not available"));
	}

	@Test
	void componentMissingFromTheMigLayout() throws IOException {
		build(new Orders(), """
			JPanel:
			    - JButton(name=btnSave, text=Save)
			    - JButton(name=btnCancel, text=Cancel)
			    - JPopupMenu(name=popup):
			        - JMenuItem(name=mnuCopy, text=Copy)
			    - MigLayout: |
			        btnSave
			""");
		assertThat(lines()).filteredOn(line -> line.contains("WARNING")).singleElement().asString()
			.endsWith(" WARNING " + Orders.class.getName()
					+ " (Orders.yml): JButton(name=btnCancel) is declared but not in the MigLayout: it is not shown");
	}

	/** A controller with a list for a table */
	public static class Lists extends JPanel {
		public List<String> getRows() {
			return List.of("a");
		}
	}

	@Test
	void tableModelBinding() throws IOException {
		build(new Lists(), "JPanel:\n    - JTable(name=table)\nbind:\n    - table.model: this.rows\n");
		assertThat(lines()).filteredOn(line -> line.contains("WARNING")).singleElement().asString()
			.endsWith(" WARNING " + Lists.class.getName() + " (Orders.yml): Binding to JTable.model is not supported and was ignored: rows -> table.model");
	}

	@Test
	void missingKeysOnceAndOnlyIfTheyLookLikeKeys() throws IOException {
		String yaml = """
			JPanel:
			    - JButton(name=btnSave, text=button.save)
			    - JButton(name=btnPrint, text=button.print)
			    - JButton(name=btnClose, text=Close)
			    - MigLayout: |
			        btnSave btnPrint btnClose
			""";
		build(new Orders(), yaml, new Texts());
		build(new Orders(), yaml, new Texts());
		assertThat(lines()).filteredOn(line -> line.contains("MISSING KEY")).singleElement().asString()
			.endsWith(" MISSING KEY " + Orders.class.getName() + " (Orders.yml): button.print");
	}

	@Test
	void offByDefault() throws Exception {
		Diagnostics.setFile(null);
		build(new Orders(), "JPanel:\n    - JButton(name=btnSave, txet=Save)\n".replace("txet", "text"));
		assertThat(log).doesNotExist();
	}

	@Test
	void turnedOnBySystemProperty() throws Exception {
		Path other = folder.resolve("other.log");
		System.setProperty(Diagnostics.PROPERTY, other.toString());
		try {
			// read once, at the first build: simulate a new start
			var configured = Diagnostics.class.getDeclaredField("configured");
			configured.setAccessible(true);
			configured.setBoolean(null, false);
			assertThat(Diagnostics.getFile()).isEqualTo(other);
			build(new Orders(), "JPanel:\n    - JButton(name=btnSave, text=Save)\n");
			assertThat(Files.readString(other)).contains(" OK " + Orders.class.getName());
		} finally {
			System.clearProperty(Diagnostics.PROPERTY);
		}
	}

	@Test
	void turnedOnByEnvironmentVariable() throws Exception {
		// a new JVM, with the variable set by the environment
		Path probe = folder.resolve("Probe.java");
		Files.writeString(probe, "public class Probe { public static void main(String[] a) { "
				+ "System.out.print(org.javabuilders.Diagnostics.getFile()); } }");
		Path other = folder.resolve("from-env.log");
		ProcessBuilder process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
				"-cp", System.getProperty("java.class.path"), probe.toString()).redirectErrorStream(true);
		process.environment().put(Diagnostics.ENVIRONMENT, other.toString());
		Process p = process.start();
		String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
		assertThat(p.waitFor()).as(out).isZero();
		assertThat(out.lines().reduce((a, b) -> b).orElse("")).as("last line, after the logging warnings").isEqualTo(other.toString());
	}
}
