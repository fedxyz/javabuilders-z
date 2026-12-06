package org.javabuilders.swing.docs;

import static org.junit.Assert.assertEquals;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.Test;

/**
 * docs/reference.md must match the Swing configuration
 */
public class DocsReferenceTest {

	@Test
	public void referenceIsUpToDate() throws Exception {
		Path file = Paths.get("../../docs/reference.md");
		String current = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
		assertEquals("docs/reference.md is out of date: run ./gradlew :swing:swing-core:generateDocsReference",
				ReferenceGenerator.generate(), current);
	}
}
