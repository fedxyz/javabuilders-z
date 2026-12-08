package org.javabuilders.swing.docs;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Component;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import javax.swing.JPanel;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.swing.SwingJavaBuilder;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks the layout formatter of docs/layout.md (tools/layout-fmt/LayoutFmt.java): the script is compiled once
 * against the test classpath and run as a command, as an editor runs it.
 */
class DocsLayoutFormatterTest {

	private static final String EXAMPLES = "/org/javabuilders/swing/docs/examples/";

	@TempDir
	static Path classes;

	/** The output and the exit code of a run */
	record Run(String output, int exitCode) {
	}

	@BeforeAll
	static void compile() {
		JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
		int result = javac.run(null, null, null, "-d", classes.toString(), "-cp",
				System.getProperty("java.class.path"), Paths.get("../tools/layout-fmt/LayoutFmt.java").toString());
		assertThat(result).as("compiling the script").isEqualTo(0);
	}

	private static Run run(String input, String... args) throws IOException, InterruptedException {
		List<String> command = new ArrayList<>(List.of(
				Paths.get(System.getProperty("java.home"), "bin", "java").toString(), "-cp",
				classes + File.pathSeparator + System.getProperty("java.class.path"), "LayoutFmt"));
		command.addAll(List.of(args));
		// stderr discarded: the test classpath has no slf4j provider, the script declares slf4j-nop
		Process process = new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start();
		try (OutputStream in = process.getOutputStream()) {
			in.write(input.getBytes(StandardCharsets.UTF_8));
		}
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try (InputStream stdout = process.getInputStream()) {
			stdout.transferTo(out);
		}
		return new Run(out.toString(StandardCharsets.UTF_8), process.waitFor());
	}

	private static String format(String input, String... args) throws IOException, InterruptedException {
		Run run = run(input, args);
		assertThat(run.exitCode()).as(run.output()).isEqualTo(0);
		return run.output();
	}

	private static String example(String name) throws IOException {
		try (InputStream in = Objects.requireNonNull(DocsLayoutFormatterTest.class.getResourceAsStream(EXAMPLES + name))) {
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	private BuildResult build(String yaml) {
		return Builder.buildFromString(SwingJavaBuilder.getConfig(), this, yaml);
	}

	@Test
	void formatsTheExample() throws Exception {
		assertThat(format(example("LayoutFmtBefore.yml"))).isEqualTo(example("LayoutFmtAfter.yml"));
	}

	@Test
	void formattingDoesNotChangeTheLayout() throws Exception {
		JPanel before = (JPanel) build(example("LayoutFmtBefore.yml")).get("root");
		BuildResult after = build(example("LayoutFmtAfter.yml"));
		JPanel root = (JPanel) after.get("root");
		before.setSize(before.getPreferredSize());
		before.doLayout();
		root.setSize(root.getPreferredSize());
		root.doLayout();
		assertThat(root.getPreferredSize()).isEqualTo(before.getPreferredSize());
		assertThat(root.getComponentCount()).isEqualTo(before.getComponentCount());
		for (int i = 0; i < root.getComponentCount(); i++) {
			Component a = before.getComponent(i), b = root.getComponent(i);
			assertThat(b.getName()).isEqualTo(a.getName());
			assertThat(b.getBounds()).as(b.getName()).isEqualTo(a.getBounds());
		}
	}

	@Test
	void formattingTwiceChangesNothing() throws Exception {
		String formatted = example("LayoutFmtAfter.yml");
		assertThat(format(formatted)).isEqualTo(formatted);
	}

	@Test
	void gapOption() throws Exception {
		String yaml = """
			- MigLayout: |
			    [right] [grow]
			    "Name:" txtName
			""";
		assertThat(format(yaml, "--gap", "2")).isEqualTo("""
			- MigLayout: |
			    [right]  [grow]
			    "Name:"  txtName
			""");
	}

	@Test
	void rowConstraintsAfterTheLastColumn() throws Exception {
		assertThat(format("""
			- MigLayout: |
			    [pref]    [grow]
			    "Search:" txtSearch
			    scroll+*  [grow]
			""")).isEqualTo("""
			- MigLayout: |
			    [pref]       [grow]
			    "Search:"    txtSearch
			    scroll+*                  [grow]
			""");
	}

	@Test
	void spanningCellWidensOnlyTheLastColumn() throws Exception {
		assertThat(format("""
			- MigLayout: |
			    [[insets 0,   fill]]
			    [right] [grow] [pref]
			    "A:"    txtA   btnA
			    txtAVeryLongNameThatSpans+2
			    {txtA:   wmin 50}
			""")).isEqualTo("""
			- MigLayout: |
			    [[insets 0,   fill]]
			    [right]    [grow]              [pref]
			    "A:"       txtA                btnA
			    txtAVeryLongNameThatSpans+2
			    {txtA:   wmin 50}
			""");
		// the extra spaces before the [[...]] and {...} lines go away
		assertThat(format("""
			- MigLayout: |
			    a
			      [[insets 0]]
			      {a: wmin 50}
			""")).isEqualTo("""
			- MigLayout: |
			    a
			    [[insets 0]]
			    {a: wmin 50}
			""");
	}

	@Test
	void tabIsNotFormatted() throws Exception {
		String yaml = "- MigLayout: |\n    \"Name:\"\ttxtName\n";
		assertThat(format(yaml)).isEqualTo(yaml);
		assertThat(run(yaml, "--check").output())
				.isEqualTo("<stdin>:2: tab in the layout: the library reads it as part of a cell, use spaces\n");
	}

	@Test
	void cellOutOfLineStaysAColumnOfItsOwn() throws Exception {
		String yaml = """
			- MigLayout: |
			    [right]  [grow]
			    "Name:"  txtName
			    "Email:"  txtEmail
			""";
		// the formatter does not guess: the misplaced cell becomes a visible column, with the [] it already had
		assertThat(format(yaml)).isEqualTo("""
			- MigLayout: |
			    [right]     [grow]     []
			    "Name:"     txtName
			    "Email:"               txtEmail
			""");
		Run check = run(yaml, "--check");
		assertThat(check.exitCode()).isEqualTo(1);
		assertThat(check.output()).isEqualTo("<stdin>:4: the cell txtEmail starts 1 character after the column of "
				+ "txtName: it makes a column of its own (out of line?)\n");
	}

	@Test
	void layoutThatCannotBeFormattedIsLeftAsItIs() throws Exception {
		String yaml = """
			- MigLayout: |
			    [right]   [grow]
			    "Name:"  txtName
			""";
		assertThat(format(yaml)).isEqualTo(yaml);
		assertThat(run(yaml, "--check").output()).isEqualTo("<stdin>:2: the column constraint [grow] does not "
				+ "start where a column of cells starts: the library ignores it\n");

		String twoHeaders = """
			- MigLayout: |
			    [grow]
			    [right]  [grow]
			    "Name:"  txtName
			""";
		assertThat(format(twoHeaders)).isEqualTo(twoHeaders);
		assertThat(run(twoHeaders, "--check").output())
				.isEqualTo("<stdin>:3: a second column constraints line: the library uses only the last one\n");
	}

	@Test
	void checkFolder(@TempDir Path folder) throws Exception {
		Files.writeString(folder.resolve("Ok.yml"), example("LayoutFmtBefore.yml"));
		Run check = run("", "--check", folder.toString());
		assertThat(check.output()).isEmpty();
		assertThat(check.exitCode()).isEqualTo(0);
	}

	@Test
	void onlyTheLayoutsChange() throws Exception {
		String yaml = "JPanel:   \r\n    - JLabel(name=lbl,  text=\"a  b\")\r\n    - MigLayout: |\r\n        [grow]  \r\n"
				+ "        lbl    [grow]\r\n# end";
		assertThat(format(yaml)).isEqualTo("JPanel:   \r\n    - JLabel(name=lbl,  text=\"a  b\")\r\n"
				+ "    - MigLayout: |\r\n        [grow]\r\n        lbl       [grow]\r\n# end");
	}

	@Test
	void linesOfALayoutWithoutTheKeyAreLeftAsTheyAre() throws Exception {
		// they may be some rows of a layout: aligned alone, they would leave the columns of the others
		String rows = """
			        "First name:"    txtFirstName
			        "Last name:" txtLastName
			""";
		assertThat(format(rows)).isEqualTo(rows);
	}

	@Test
	void onlyTheLayoutOfALine() throws Exception {
		String yaml = """
			JPanel:
			    - JPanel(name=top):
			        - MigLayout: |
			            [right] [grow]
			            "A:"    txtA
			    - MigLayout: |
			        [grow]  [pref]
			        top     btnOk
			""";
		String topFormatted = """
			JPanel:
			    - JPanel(name=top):
			        - MigLayout: |
			            [right]    [grow]
			            "A:"       txtA
			    - MigLayout: |
			        [grow]  [pref]
			        top     btnOk
			""";
		// any line of the layout, its key included
		assertThat(format(yaml, "--line", "3")).isEqualTo(topFormatted);
		assertThat(format(yaml, "--line", "5")).isEqualTo(topFormatted);
		assertThat(format(yaml, "--line", "8")).isEqualTo("""
			JPanel:
			    - JPanel(name=top):
			        - MigLayout: |
			            [right] [grow]
			            "A:"    txtA
			    - MigLayout: |
			        [grow]    [pref]
			        top       btnOk
			""");
		// a line outside the layouts: nothing changes
		assertThat(format(yaml, "--line", "1")).isEqualTo(yaml);
	}
}
