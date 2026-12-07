/**
 * 
 */
package org.javabuilders.test;

import org.javabuilders.layout.ControlConstraint;
import org.javabuilders.layout.HAlign;
import org.javabuilders.layout.LayoutCell;
import org.javabuilders.layout.LayoutException;
import org.javabuilders.layout.Size;
import org.javabuilders.layout.VAlign;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.javabuilders.layout.ControlConstraint.*;

/**
 * JUnit tests for ControlConstraint
 * @author Jacek Furmankiewicz
 *
 */
@SuppressWarnings("unused")
class ControlConstraintTest {

	private final String control1="control1";

	@Test
	void justName() throws Exception {
		ControlConstraint c = new ControlConstraint(control1);

		assertThat(c.getControlName()).isEqualTo(control1);
		assertThat(c.getHAlign()).isEqualTo(HAlign.DEFAULT);
		assertThat(c.getVAlign()).isEqualTo(VAlign.DEFAULT);
		assertThat(c.getHSpan()).isOne();
		assertThat(c.getVSpan()).isOne();
		assertThat(c.getHSize()).isEqualTo(Size.DEFAULT);
		assertThat(c.getVSize()).isEqualTo(Size.DEFAULT);
	}

	@Test
	void rightAligned() throws Exception {
		ControlConstraint c = new ControlConstraint(HALIGN_RIGHT + control1);

		assertThat(c.getControlName()).isEqualTo(control1);
		assertThat(c.getHAlign()).isEqualTo(HAlign.RIGHT);
		assertThat(c.getVAlign()).isEqualTo(VAlign.DEFAULT);
		assertThat(c.getHSpan()).isOne();
		assertThat(c.getVSpan()).isOne();
		assertThat(c.getHSize()).isEqualTo(Size.DEFAULT);
		assertThat(c.getVSize()).isEqualTo(Size.DEFAULT);
	}

	@Test
	void centered() throws Exception {
		ControlConstraint c = new ControlConstraint(HALIGN_CENTER + control1);

		assertThat(c.getControlName()).isEqualTo(control1);
		assertThat(c.getHAlign()).isEqualTo(HAlign.CENTER);
		assertThat(c.getVAlign()).isEqualTo(VAlign.DEFAULT);
		assertThat(c.getHSpan()).isOne();
		assertThat(c.getVSpan()).isOne();
		assertThat(c.getHSize()).isEqualTo(Size.DEFAULT);
		assertThat(c.getVSize()).isEqualTo(Size.DEFAULT);
	}

	@Test
	void middle() throws Exception {
		ControlConstraint c = new ControlConstraint(VALIGN_MIDDLE + control1);

		assertThat(c.getControlName()).isEqualTo(control1);
		assertThat(c.getHAlign()).isEqualTo(HAlign.DEFAULT);
		assertThat(c.getVAlign()).isEqualTo(VAlign.MIDDLE);
		assertThat(c.getHSpan()).isOne();
		assertThat(c.getVSpan()).isOne();
		assertThat(c.getHSize()).isEqualTo(Size.DEFAULT);
		assertThat(c.getVSize()).isEqualTo(Size.DEFAULT);
	}

	@Test
	void bottom() throws Exception {
		ControlConstraint c = new ControlConstraint(VALIGN_BOTTOM + control1);

		assertThat(c.getControlName()).isEqualTo(control1);
		assertThat(c.getHAlign()).isEqualTo(HAlign.DEFAULT);
		assertThat(c.getVAlign()).isEqualTo(VAlign.BOTTOM);
		assertThat(c.getHSpan()).isOne();
		assertThat(c.getVSpan()).isOne();
		assertThat(c.getHSize()).isEqualTo(Size.DEFAULT);
		assertThat(c.getVSize()).isEqualTo(Size.DEFAULT);
	}

	@Test
	void middleAndCenter() throws Exception {
		ControlConstraint c = new ControlConstraint("" + HALIGN_CENTER + VALIGN_MIDDLE +  control1);

		assertThat(c.getControlName()).isEqualTo(control1);
		assertThat(c.getHAlign()).isEqualTo(HAlign.CENTER);
		assertThat(c.getVAlign()).isEqualTo(VAlign.MIDDLE);
		assertThat(c.getHSpan()).isOne();
		assertThat(c.getVSpan()).isOne();
		assertThat(c.getHSize()).isEqualTo(Size.DEFAULT);
		assertThat(c.getVSize()).isEqualTo(Size.DEFAULT);
	}

	@Test
	void centerAndMiddle() throws Exception {
		ControlConstraint c = new ControlConstraint("" + HALIGN_CENTER + VALIGN_MIDDLE +  control1);

		assertThat(c.getControlName()).isEqualTo(control1);
		assertThat(c.getHAlign()).isEqualTo(HAlign.CENTER);
		assertThat(c.getVAlign()).isEqualTo(VAlign.MIDDLE);
		assertThat(c.getHSpan()).isOne();
		assertThat(c.getVSpan()).isOne();
		assertThat(c.getHSize()).isEqualTo(Size.DEFAULT);
		assertThat(c.getVSize()).isEqualTo(Size.DEFAULT);
	}

	@Test
	void bottomAndCenter() throws Exception {
		ControlConstraint c = new ControlConstraint("" + VALIGN_BOTTOM + HALIGN_CENTER +  control1);

		assertThat(c.getControlName()).isEqualTo(control1);
		assertThat(c.getHAlign()).isEqualTo(HAlign.CENTER);
		assertThat(c.getVAlign()).isEqualTo(VAlign.BOTTOM);
		assertThat(c.getHSpan()).isOne();
		assertThat(c.getVSpan()).isOne();
		assertThat(c.getHSize()).isEqualTo(Size.DEFAULT);
		assertThat(c.getVSize()).isEqualTo(Size.DEFAULT);
	}

	@Test
	void centerAndBottom() throws Exception {
		ControlConstraint c = new ControlConstraint("" + HALIGN_CENTER + VALIGN_BOTTOM +  control1);

		assertThat(c.getControlName()).isEqualTo(control1);
		assertThat(c.getHAlign()).isEqualTo(HAlign.CENTER);
		assertThat(c.getVAlign()).isEqualTo(VAlign.BOTTOM);
		assertThat(c.getHSpan()).isOne();
		assertThat(c.getVSpan()).isOne();
		assertThat(c.getHSize()).isEqualTo(Size.DEFAULT);
		assertThat(c.getVSize()).isEqualTo(Size.DEFAULT);
	}


	@Test
	void nameAndHSpan1() throws Exception {
		ControlConstraint c = new ControlConstraint("" + control1 + LayoutCell.SPAN_INDICATOR + 1);

		assertThat(c.getControlName()).isEqualTo(control1);
		assertThat(c.getHAlign()).isEqualTo(HAlign.DEFAULT);
		assertThat(c.getVAlign()).isEqualTo(VAlign.DEFAULT);
		assertThat(c.getHSpan()).isOne();
		assertThat(c.getVSpan()).isOne();
		assertThat(c.getHSize()).isEqualTo(Size.DEFAULT);
		assertThat(c.getVSize()).isEqualTo(Size.DEFAULT);
	}

	@Test
	void nameAndHSpan2() throws Exception {
		ControlConstraint c = new ControlConstraint("" + control1 + LayoutCell.SPAN_INDICATOR + 2);

		assertThat(c.getControlName()).isEqualTo(control1);
		assertThat(c.getHAlign()).isEqualTo(HAlign.DEFAULT);
		assertThat(c.getVAlign()).isEqualTo(VAlign.DEFAULT);
		assertThat(c.getHSpan()).isEqualTo(2);
		assertThat(c.getVSpan()).isOne();
		assertThat(c.getHSize()).isEqualTo(Size.DEFAULT);
		assertThat(c.getVSize()).isEqualTo(Size.DEFAULT);
	}

	@Test
	void nameAndHSpan1AndVSpan2() throws Exception {
		ControlConstraint c = new ControlConstraint("" + control1 + LayoutCell.SPAN_INDICATOR + 1 + LayoutCell.SPAN_INDICATOR + 2);

		assertThat(c.getControlName()).isEqualTo(control1);
		assertThat(c.getHAlign()).isEqualTo(HAlign.DEFAULT);
		assertThat(c.getVAlign()).isEqualTo(VAlign.DEFAULT);
		assertThat(c.getHSpan()).isOne();
		assertThat(c.getVSpan()).isEqualTo(2);
		assertThat(c.getHSize()).isEqualTo(Size.DEFAULT);
		assertThat(c.getVSize()).isEqualTo(Size.DEFAULT);
	}

	@Test
	void nameAndHSpan2AndVSpan2() throws Exception {
		ControlConstraint c = new ControlConstraint("" + control1 + LayoutCell.SPAN_INDICATOR + 2 + LayoutCell.SPAN_INDICATOR + 2);

		assertThat(c.getControlName()).isEqualTo(control1);
		assertThat(c.getHAlign()).isEqualTo(HAlign.DEFAULT);
		assertThat(c.getVAlign()).isEqualTo(VAlign.DEFAULT);
		assertThat(c.getHSpan()).isEqualTo(2);
		assertThat(c.getVSpan()).isEqualTo(2);
		assertThat(c.getHSize()).isEqualTo(Size.DEFAULT);
		assertThat(c.getVSize()).isEqualTo(Size.DEFAULT);
	}

	@Test
	void minWidth() {
		ControlConstraint c = new ControlConstraint("control1<");
		assertThat(c.getControlName()).isEqualTo(control1);
		assertThat(c.getHAlign()).isEqualTo(HAlign.DEFAULT);
		assertThat(c.getVAlign()).isEqualTo(VAlign.DEFAULT);
		assertThat(c.getHSpan()).isOne();
		assertThat(c.getVSpan()).isOne();
		assertThat(c.getHSize()).isEqualTo(Size.MIN);
		assertThat(c.getVSize()).isEqualTo(Size.DEFAULT);
	}

	@Test
	void prefWidth() {
		ControlConstraint c = new ControlConstraint("control1|");
		assertThat(c.getControlName()).isEqualTo(control1);
		assertThat(c.getHAlign()).isEqualTo(HAlign.DEFAULT);
		assertThat(c.getVAlign()).isEqualTo(VAlign.DEFAULT);
		assertThat(c.getHSpan()).isOne();
		assertThat(c.getVSpan()).isOne();

		assertThat(c.getHSize()).isEqualTo(Size.PREF);
		assertThat(c.getVSize()).isEqualTo(Size.DEFAULT);
	}

	@Test
	void maxWidth() {
		ControlConstraint c = new ControlConstraint("control1>");
		assertThat(c.getControlName()).isEqualTo(control1);
		assertThat(c.getHAlign()).isEqualTo(HAlign.DEFAULT);
		assertThat(c.getVAlign()).isEqualTo(VAlign.DEFAULT);
		assertThat(c.getHSpan()).isOne();
		assertThat(c.getVSpan()).isOne();

		assertThat(c.getHSize()).isEqualTo(Size.MAX);
		assertThat(c.getVSize()).isEqualTo(Size.DEFAULT);
	}

	@Test
	void minHeight() {
		ControlConstraint c = new ControlConstraint("control1^");
		assertThat(c.getControlName()).isEqualTo(control1);
		assertThat(c.getHAlign()).isEqualTo(HAlign.DEFAULT);
		assertThat(c.getVAlign()).isEqualTo(VAlign.DEFAULT);
		assertThat(c.getHSpan()).isOne();
		assertThat(c.getVSpan()).isOne();
		assertThat(c.getHSize()).isEqualTo(Size.DEFAULT);
		assertThat(c.getVSize()).isEqualTo(Size.MIN);
	}

	@Test
	void prefHeight() {
		ControlConstraint c = new ControlConstraint("control1-");
		assertThat(c.getControlName()).isEqualTo(control1);
		assertThat(c.getHAlign()).isEqualTo(HAlign.DEFAULT);
		assertThat(c.getVAlign()).isEqualTo(VAlign.DEFAULT);
		assertThat(c.getHSpan()).isOne();
		assertThat(c.getVSpan()).isOne();

		assertThat(c.getHSize()).isEqualTo(Size.DEFAULT);
		assertThat(c.getVSize()).isEqualTo(Size.PREF);
	}

	@Test
	void maxHeight() {
		ControlConstraint c = new ControlConstraint("control1/");
		assertThat(c.getControlName()).isEqualTo(control1);
		assertThat(c.getHAlign()).isEqualTo(HAlign.DEFAULT);
		assertThat(c.getVAlign()).isEqualTo(VAlign.DEFAULT);
		assertThat(c.getHSpan()).isOne();
		assertThat(c.getVSpan()).isOne();

		assertThat(c.getHSize()).isEqualTo(Size.DEFAULT);
		assertThat(c.getVSize()).isEqualTo(Size.MAX);
	}

	@Test
	void allSizeCombination() {
		ControlConstraint c = new ControlConstraint("control1+2+3=4</");
		assertThat(c.getControlName()).isEqualTo(control1);
		assertThat(c.getHSpan()).isEqualTo(2);
		assertThat(c.getVSpan()).isEqualTo(3);
		assertThat(c.getSizeGroup()).isEqualTo(Integer.valueOf(4));
		assertThat(c.getHSize()).isEqualTo(Size.MIN);
		assertThat(c.getVSize()).isEqualTo(Size.MAX);
	}


	@Test
	void invalidSpanException() throws Exception {
		assertThatExceptionOfType(LayoutException.class).isThrownBy(() -> {
			ControlConstraint c = new ControlConstraint("" + control1 + LayoutCell.SPAN_INDICATOR);
		});
	}

	@Test
	void invalidNumericHSpanException() throws Exception {
		assertThatExceptionOfType(LayoutException.class).isThrownBy(() -> {
			ControlConstraint c = new ControlConstraint("" + control1 + LayoutCell.SPAN_INDICATOR + "A");
		});
	}

	@Test
	void invalidNumericVSpanException() throws Exception {
		assertThatExceptionOfType(LayoutException.class).isThrownBy(() -> {
			ControlConstraint c = new ControlConstraint("" + control1 + LayoutCell.SPAN_INDICATOR + 1 + LayoutCell.SPAN_INDICATOR + "A");
		});
	}

	@Test
	void invalidNumberOfSpansException() throws Exception {
		assertThatExceptionOfType(LayoutException.class).isThrownBy(() -> {
			ControlConstraint c = new ControlConstraint("" + control1 + LayoutCell.SPAN_INDICATOR + 1 + LayoutCell.SPAN_INDICATOR + "1" + LayoutCell.SPAN_INDICATOR + 4);
		});
	}
	

	
}
