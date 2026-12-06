package org.javabuilders.swing.test;

import static org.assertj.core.api.Assertions.assertThat;

import org.javabuilders.layout.ControlConstraint;
import org.javabuilders.layout.Flow;
import org.javabuilders.layout.HAlign;
import org.javabuilders.layout.LayoutCell;
import org.javabuilders.layout.LayoutConstraints;
import org.javabuilders.layout.mig.MigLayoutCommon;
import org.junit.jupiter.api.Test;

/**
 * Tests for parsing the layout constraints
 * @author Jacek Furmankiewicz
 */
class LayoutConstraintsTest {


	@Test
	void layoutOptions() throws Exception {
		String layout =
			"[[gap 5px 10px]]\n" + 
			">findLabel  /textField+2,/textField2  findButton+1+3 [fill] 20\n" +
			"            checkBox1     checkBox2   cancelButton   [top] 20\n" +
			"            checkBox3     checkBox4                  [bottom]\n" +
		    "[fill]      [grow]                    [gap 30]"; //+
		    //"(checkBox1,checkBox2),(checkBox3,checkBox4)\n" +
			//"|findButton,cancelButton|";
		
		LayoutConstraints c = LayoutConstraints.getParsedLayoutConstraints(layout, MigLayoutCommon.DEFAULT_ROW_COLUMN_CONSTRAINT,
				MigLayoutCommon.DEFAULT_ROW_COLUMN_CONSTRAINT);

		assertThat(c.getLayoutConstraints()).isEqualTo("gap 5px 10px");
		assertThat(c.getRowConstraints().get(0)).isEqualTo("[fill] 20");
		assertThat(c.getRowConstraints().get(1)).isEqualTo("[top] 20");
		assertThat(c.getRowConstraints().get(2)).isEqualTo("[bottom]");
		
		for(LayoutCell cell : c.getCells()) {
			for(ControlConstraint cc : cell.getControls()) {
				
				//cell with multiple controls
				if (cell.getRowIndex() == 0 && cell.getColumnIndex() == 1) {
					//this cell has the two text fields
					assertThat(cell.getControls()).hasSize(2);
					ControlConstraint[] controls = new ControlConstraint[2];
					cell.getControls().toArray(controls);

					assertThat(controls[0].getControlName()).isEqualTo("textField");
					assertThat(controls[1].getControlName()).isEqualTo("textField2");
				} else if (cell.getRowIndex() == 0 && cell.getColumnIndex() == 3) {
					//this cell has the two buttons, spanned vertically
					assertThat(cell.getControls()).hasSize(2);
					assertThat(cell.getFlow()).isEqualTo(Flow.VERTICAL);
					ControlConstraint[] controls = new ControlConstraint[2];
					cell.getControls().toArray(controls);

					assertThat(controls[0].getControlName()).isEqualTo("findButton");
					assertThat(controls[1].getControlName()).isEqualTo("cancelButton");
				} else {
					assertThat(cell.getControls()).hasSize(1);
				}
				
				//controls
				String control = cc.getControlName();
				if ("findLabel".equals(control)) {
					assertThat(cell.getRowIndex()).isZero();
					assertThat(cell.getColumnIndex()).isZero();
					assertThat(cc.getHAlign()).isEqualTo(HAlign.RIGHT);
				} else if ("textField".equals(control)) {
					assertThat(cell.getRowIndex()).isZero();
					assertThat(cell.getColumnIndex()).isOne();
					assertThat(cc.getHSpan()).isEqualTo(2);
				} else if ("textField2".equals(control)) {
					assertThat(cell.getRowIndex()).isZero();
					assertThat(cell.getColumnIndex()).isOne();
				} else if ("findButton".equals(control)) {
					assertThat(cell.getRowIndex()).isZero();
					assertThat(cell.getColumnIndex()).isEqualTo(3);
				} else if ("cancelButton".equals(control)) {
					assertThat(cell.getRowIndex()).isZero();
					assertThat(cell.getColumnIndex()).isEqualTo(3);
				} else if ("checkBox1".equals(control)) {
					assertThat(cell.getRowIndex()).isOne();
					assertThat(cell.getColumnIndex()).isOne();
				} else if ("checkBox2".equals(control)) {
					assertThat(cell.getRowIndex()).isOne();
					assertThat(cell.getColumnIndex()).isEqualTo(2);
				} else if ("checkBox3".equals(control)) {
					assertThat(cell.getRowIndex()).isEqualTo(2);
					assertThat(cell.getColumnIndex()).isOne();
				} else if ("checkBox4".equals(control)) {
					assertThat(cell.getRowIndex()).isEqualTo(2);
					assertThat(cell.getColumnIndex()).isEqualTo(2);
				} else {
					throw new Exception("Unknown control name: " + cc.getControlName());
				}
				
			}
		}
	}
	
}
