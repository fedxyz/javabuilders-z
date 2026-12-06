package org.javabuilders.test;

import static org.assertj.core.api.Assertions.assertThat;

import org.javabuilders.layout.ControlConstraint;
import org.javabuilders.layout.DefaultResize;
import org.javabuilders.layout.mig.MigLayoutCommon;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MigLayoutCommonTest {

	private String control1 = "control1";
	private StringBuilder builder = new StringBuilder();

	@BeforeEach
	void before() {
		builder.setLength(0);
	}

	@Test
	void resizeBoth() {
		ControlConstraint c = new ControlConstraint("control1");
		MigLayoutCommon.handleResize(builder, c, DefaultResize.BOTH, null);
		assertThat(builder).hasToString("grow");
	}

	@Test
	void resizeXAxis() {
		ControlConstraint c = new ControlConstraint("control1");
		MigLayoutCommon.handleResize(builder, c, DefaultResize.X_AXIS, null);
		assertThat(builder).hasToString("growx");
	}

	@Test
	void resizeYAxis() {
		ControlConstraint c = new ControlConstraint("control1");
		MigLayoutCommon.handleResize(builder, c, DefaultResize.Y_AXIS, null);
		assertThat(builder).hasToString("growy");
	}

	@Test
	void noResize() {
		ControlConstraint c = new ControlConstraint("control1");
		MigLayoutCommon.handleResize(builder, c, DefaultResize.NONE, null);
		assertThat(builder).hasToString("");
	}

	@Test
	void minWidth() {
		ControlConstraint c = new ControlConstraint("control1<");
		MigLayoutCommon.handleResize(builder, c, DefaultResize.BOTH, null);
		assertThat(builder).hasToString("width min!, growy");
	}

	@Test
	void prefWidth() {
		ControlConstraint c = new ControlConstraint("control1|");
		MigLayoutCommon.handleResize(builder, c, DefaultResize.X_AXIS, null);
		assertThat(builder).hasToString("width pref!, height pref!");
	}

	@Test
	void prefWidth2() {
		ControlConstraint c = new ControlConstraint("control1|");
		MigLayoutCommon.handleResize(builder, c, DefaultResize.BOTH, null);
		assertThat(builder).hasToString("width pref!, growy");
	}

	@Test
	void prefWidth3() {
		ControlConstraint c = new ControlConstraint("control1|");
		MigLayoutCommon.handleResize(builder, c, DefaultResize.NONE, null);
		assertThat(builder).hasToString("width pref!, height pref!");
	}

	@Test
	void maxWidth() {
		ControlConstraint c = new ControlConstraint("control1>");
		MigLayoutCommon.handleResize(builder, c, DefaultResize.BOTH, null);
		assertThat(builder).hasToString("growx, growy");
	}

	@Test
	void minHeight() {
		ControlConstraint c = new ControlConstraint("control1^");
		MigLayoutCommon.handleResize(builder, c, DefaultResize.BOTH, null);
		assertThat(builder).hasToString("growx, height min!");
	}

	@Test
	void prefHeight() {
		ControlConstraint c = new ControlConstraint("control1-");
		MigLayoutCommon.handleResize(builder, c, DefaultResize.X_AXIS, null);
		assertThat(builder).hasToString("growx, height pref!");
	}

	@Test
	void prefHeight2() {
		ControlConstraint c = new ControlConstraint("control1-");
		MigLayoutCommon.handleResize(builder, c, DefaultResize.BOTH, null);
		assertThat(builder).hasToString("growx, height pref!");
	}

	@Test
	void prefHeight3() {
		ControlConstraint c = new ControlConstraint("control1-");
		MigLayoutCommon.handleResize(builder, c, DefaultResize.NONE, null);
		assertThat(builder).hasToString("width pref!, height pref!");
	}

	@Test
	void maxHeight() {
		ControlConstraint c = new ControlConstraint("control1/");
		MigLayoutCommon.handleResize(builder, c, DefaultResize.BOTH, null);
		assertThat(builder).hasToString("growx, growy");
	}

	@Test
	void minWidthAndMaxHeight() {
		ControlConstraint c = new ControlConstraint("control1</");
		MigLayoutCommon.handleResize(builder, c, DefaultResize.BOTH, null);
		assertThat(builder).hasToString("width min!, growy");
	}

	@Test
	void prefWidthAndPrefHeight() {
		ControlConstraint c = new ControlConstraint("control1|-");
		MigLayoutCommon.handleResize(builder, c, DefaultResize.BOTH, null);
		assertThat(builder).hasToString("width pref!, height pref!");
	}

	@Test
	void maxWidthAndMaxHeight() {
		ControlConstraint c = new ControlConstraint("control1>/");
		MigLayoutCommon.handleResize(builder, c, DefaultResize.BOTH, null);
		assertThat(builder).hasToString("growx, growy");
	}

}
