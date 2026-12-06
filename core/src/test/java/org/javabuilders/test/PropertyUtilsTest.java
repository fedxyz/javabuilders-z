package org.javabuilders.test;

import static org.assertj.core.api.Assertions.assertThat;

import javax.swing.JLabel;

import org.javabuilders.test.resources.GlobalBuildFilePanel;
import org.javabuilders.util.PropertyUtils;
import org.junit.jupiter.api.Test;

/**
 * Tests for the PropertyUtils class
 * @author jacek
 *
 */
class PropertyUtilsTest {

	@Test
	void isValid() {
		JLabel test = new JLabel("TEST");

		assertThat(PropertyUtils.isValid(test, "text")).isTrue();
		assertThat(PropertyUtils.isValid(test, "test")).isFalse();
	}

	@Test
	void nestedExpression() {
		
		GlobalBuildFilePanel panel = new GlobalBuildFilePanel();
		String test = "BIG TEST";
		
		panel.getLabel().setText(test);
		
		String value = (String) PropertyUtils.getNestedProperty(panel, "label.text");

		assertThat(value).isEqualTo(test);
		
	}

	@Test
	void expression() {
		JLabel label = new JLabel("TEST");
		
		String value = (String) PropertyUtils.getNestedProperty(label, "text");
		assertThat(value).isEqualTo("TEST");
		
		value = (String) PropertyUtils.getProperty(label, "text");
		assertThat(value).isEqualTo("TEST");
	}

	@Test
	void setter() {
		JLabel label = new JLabel("TEST");
		
		PropertyUtils.setProperty(label, "text", "NEW TEST");
		assertThat(label.getText()).isEqualTo("NEW TEST");
	}
	

}
