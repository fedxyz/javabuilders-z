package org.javabuilders.test;

import static org.junit.Assert.*;

import java.nio.charset.Charset;

import org.javabuilders.test.resources.Utf8Panel;
import org.javabuilders.util.BuilderUtils;
import org.junit.Test;

/**
 * .yml files are read as UTF-8 whatever the JVM default charset is.
 * The build runs the tests with -Dfile.encoding=ISO-8859-1 so that reading with the
 * default charset would garble the non-ASCII characters.
 */
public class Utf8YamlTest {

	@Test
	public void testsRunWithNonUtf8DefaultCharset() {
		// if this fails, the other tests in this class prove nothing
		assertEquals("ISO-8859-1", Charset.defaultCharset().name());
	}

	@Test
	public void buildReadsYamlAsUtf8() {
		assertEquals(Utf8Panel.TEXT, new Utf8Panel().getLabel().getText());
	}

	@Test
	public void getYamlContentReadsYamlAsUtf8() throws Exception {
		String content = BuilderUtils.getYamlContent(new TestBuilderConfig(), Utf8Panel.class);
		assertTrue(content, content.contains(Utf8Panel.TEXT));
	}
}
