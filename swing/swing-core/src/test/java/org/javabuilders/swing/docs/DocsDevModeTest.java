package org.javabuilders.swing.docs;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.javabuilders.BuilderConfig;

import com.example.devmode.DevModePanel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks the development mode of docs/getting-started.md: with -Djavabuilders.dev.src the .yml files are read
 * from that folder (e.g. the sources) at every build, so they can be changed while the application runs.
 */
class DocsDevModeTest {

	/** The property is read once, when BuilderConfig is loaded: the test sets the value it holds */
	private static void setDevSourceFolder(String folder) throws Exception {
		Field field = BuilderConfig.class.getDeclaredField("devSourceFolder");
		field.setAccessible(true);
		field.set(null, folder);
	}

	@Test
	void withoutDevModeTheClasspathFileIsUsed() {
		assertThat(new DevModePanel().getMessage()).isEqualTo("From the classpath");
	}

	@Test
	void devModeReadsTheFileAtEveryBuild(@TempDir Path sources) throws Exception {
		Path yml = sources.resolve("com/example/devmode/DevModePanel.yml");
		Files.createDirectories(yml.getParent());
		Files.writeString(yml, "JPanel:\n    - JLabel(name=lblMessage, text=First version)\n", StandardCharsets.UTF_8);
		try {
			setDevSourceFolder(sources.toAbsolutePath().toString());
			assertThat(new DevModePanel().getMessage()).isEqualTo("First version");

			// edit the file while the application runs: the next window built uses it
			Files.writeString(yml, "JPanel:\n    - JLabel(name=lblMessage, text=Second version)\n", StandardCharsets.UTF_8);
			assertThat(new DevModePanel().getMessage()).isEqualTo("Second version");
		} finally {
			setDevSourceFolder(null);
		}
	}

	@Test
	void relativePathFromTheCompiledClasses() throws Exception {
		// relative to the compiled classes: build/classes/java/test -> ../../../../ is the module folder
		// (src/test/devmode-sources is not on the classpath: its text differs from the classpath copy)
		try {
			setDevSourceFolder("../../../../src/test/devmode-sources");
			assertThat(new DevModePanel().getMessage()).isEqualTo("From the sources");
		} finally {
			setDevSourceFolder(null);
		}
	}
}
