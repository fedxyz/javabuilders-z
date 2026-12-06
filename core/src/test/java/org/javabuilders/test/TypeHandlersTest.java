package org.javabuilders.test;

import static org.assertj.core.api.Assertions.assertThat;

import org.javabuilders.Builder;
import org.javabuilders.test.resources.GlobalBuildFilePanel;
import org.junit.jupiter.api.Test;

class TypeHandlersTest {


	@Test
	void classAsValueTypeHandler() {
		GlobalBuildFilePanel panel = new GlobalBuildFilePanel();
		assertThat(panel.getTestClass()).isNotNull();
		assertThat(panel.getTestClass()).isEqualTo(Builder.class);
	}
}
