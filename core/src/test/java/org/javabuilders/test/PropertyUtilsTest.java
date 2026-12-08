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

	public static class SetterBean {
		public void setIntValue(int v) {}
		public void setLongValue(long v) {}
		public void setDoubleValue(double v) {}
		public void setShortValue(short v) {}
		public void setCharValue(char v) {}
		public void setFlag(boolean v) {}
		public void setBoxedLong(Long v) {}
		public void setNumber(Number v) {}
		public void setText(CharSequence v) {}
	}

	private static boolean accepts(String property, Object value) {
		return PropertyUtils.getSetterFor(new SetterBean(), property, value) != null;
	}

	@Test
	void setterForUnboxesAndWidensLikeJavaAssignment() {
		// wrapper -> primitive, with primitive widening (as Java does for int x = Integer; long y = int)
		assertThat(accepts("intValue", 1)).isTrue();
		assertThat(accepts("longValue", 1)).isTrue();
		assertThat(accepts("doubleValue", 1)).isTrue();
		assertThat(accepts("doubleValue", 1.5f)).isTrue();
		assertThat(accepts("shortValue", (byte) 1)).isTrue();
		assertThat(accepts("intValue", 'a')).isTrue();
		assertThat(accepts("charValue", 'a')).isTrue();
		assertThat(accepts("flag", true)).isTrue();
		// no narrowing
		assertThat(accepts("intValue", 1L)).isFalse();
		assertThat(accepts("longValue", 1.5f)).isFalse();
		assertThat(accepts("shortValue", 1)).isFalse();
		assertThat(accepts("charValue", 1)).isFalse();
		assertThat(accepts("shortValue", 'a')).isFalse();
		assertThat(accepts("intValue", true)).isFalse();
		// wrapper -> other wrapper: no widening
		assertThat(accepts("boxedLong", 1)).isFalse();
		assertThat(accepts("boxedLong", 1L)).isTrue();
		// reference types: subclasses and interfaces
		assertThat(accepts("number", 1)).isTrue();
		assertThat(accepts("text", "abc")).isTrue();
		assertThat(accepts("number", "abc")).isFalse();
		assertThat(accepts("text", 1)).isFalse();
	}
	

}
