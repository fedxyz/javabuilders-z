package org.javabuilders.swing.docs;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.jupiter.api.Test;

/**
 * docs/reference.md must match the Swing configuration
 */
class DocsReferenceTest {

	@Test
	void referenceIsUpToDate() throws Exception {
		Path file = Paths.get("../../docs/reference.md");
		String current = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
		assertThat(current).as("docs/reference.md is out of date: run ./gradlew :swing:swing-core:generateDocsReference").isEqualTo(ReferenceGenerator.generate());
	}
}
