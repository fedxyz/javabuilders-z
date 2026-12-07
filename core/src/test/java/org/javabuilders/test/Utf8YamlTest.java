package org.javabuilders.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.Charset;

import org.javabuilders.test.resources.Utf8Panel;
import org.javabuilders.util.BuilderUtils;
import org.junit.jupiter.api.Test;

/**
 * .yml files are read as UTF-8 whatever the JVM default charset is.
 * The build runs the tests with -Dfile.encoding=ISO-8859-1 so that reading with the
 * default charset would garble the non-ASCII characters.
 */
class Utf8YamlTest {

	@Test
	void testsRunWithNonUtf8DefaultCharset() {
		// if this fails, the other tests in this class prove nothing
		assertThat(Charset.defaultCharset().name()).isEqualTo("ISO-8859-1");
	}

	@Test
	void buildReadsYamlAsUtf8() {
		assertThat(new Utf8Panel().getLabel().getText()).isEqualTo(Utf8Panel.TEXT);
	}

	@Test
	void getYamlContentReadsYamlAsUtf8() throws Exception {
		String content = BuilderUtils.getYamlContent(new TestBuilderConfig(), Utf8Panel.class);
		assertThat(content).contains(Utf8Panel.TEXT);
	}
}
