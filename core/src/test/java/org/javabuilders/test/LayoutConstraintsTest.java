package org.javabuilders.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.javabuilders.layout.ControlConstraint;
import org.javabuilders.layout.LayoutConstraints;
import org.javabuilders.util.JBStringUtils;
import org.junit.jupiter.api.Test;

class LayoutConstraintsTest {

	@Test
	void quotesAndCommas() {
		String test = "11\"a,b\"11,22\"c, d\"22";
		
		List<String> tokens = JBStringUtils.split(test, ',');

		assertThat(tokens).hasSize(2);
		assertThat(tokens.get(0)).isEqualTo("11\"a,b\"11");
		assertThat(tokens.get(1)).isEqualTo("22\"c, d\"22");
	}

	@Test
	void cellSplittingWithLiteralControlsAndEmbeddedCommas() {
		String layout =" >\"label,1\"=5,\"label,2\"  date=5";

		LayoutConstraints c = LayoutConstraints.getParsedLayoutConstraints(layout, "[]","[]");
		
		List<ControlConstraint> controls = c.getCellAt(0,0).getControls();

		assertThat(controls).hasSize(2);
		assertThat(controls.get(0).getControlName()).isEqualTo("\"label,1\"");
		assertThat(controls.get(1).getControlName()).isEqualTo("\"label,2\"");
		assertThat(controls.get(0).getSizeGroup()).isEqualTo(Integer.valueOf(5));
		
		controls = c.getCellAt(0,1).getControls();
		assertThat(controls).hasSize(1);
		assertThat(controls.get(0).getControlName()).isEqualTo("date");
	}


	@Test
	void simpleStringLiteralControls() {
		String layout =
			" \"First Name\"  firstName";
		
		LayoutConstraints c = LayoutConstraints.getParsedLayoutConstraints(layout, "[]","[]");
	
		List<ControlConstraint> controls = c.getCellAt(0,0).getControls();

		assertThat(controls).hasSize(1);
		assertThat(controls.get(0).getControlName()).isEqualTo("\"First Name\"");
		
		controls = c.getCellAt(0,1).getControls();
		assertThat(controls).hasSize(1);
		assertThat(controls.get(0).getControlName()).isEqualTo("firstName");
	}

	@Test
	void complexSimpleStringLiteralControls() {
		String layout =
			" >\"First Name\"=5  firstName=5";
		
		LayoutConstraints c = LayoutConstraints.getParsedLayoutConstraints(layout, "[]","[]");
	
		
		List<ControlConstraint> controls = c.getCellAt(0,0).getControls();

		assertThat(controls).hasSize(1);
		assertThat(controls.get(0).getControlName()).isEqualTo("\"First Name\"");
		assertThat(controls.get(0).getSizeGroup()).isEqualTo(Integer.valueOf(5));
		
		controls = c.getCellAt(0,1).getControls();
		assertThat(controls).hasSize(1);
		assertThat(controls.get(0).getControlName()).isEqualTo("firstName");
		
	}

	@Test
	void complexSimpleStringLiteralControlsWithEmbeddedCharacters() {
		String layout =
			" >\"Date YYYY/MM/DD\"=5  date=5";
		
		LayoutConstraints c = LayoutConstraints.getParsedLayoutConstraints(layout, "[]","[]");
	
		List<ControlConstraint> controls = c.getCellAt(0,0).getControls();

		assertThat(controls).hasSize(1);
		assertThat(controls.get(0).getControlName()).isEqualTo("\"Date YYYY/MM/DD\"");
		assertThat(controls.get(0).getSizeGroup()).isEqualTo(Integer.valueOf(5));
		
		controls = c.getCellAt(0,1).getControls();
		assertThat(controls).hasSize(1);
		assertThat(controls.get(0).getControlName()).isEqualTo("date");
		
	}

	@Test
	void cellSplittingWithLiteralControls() {
		String layout =" >\"Date YYYY/MM/DD\"=5,someLabel  date=5";

		LayoutConstraints c = LayoutConstraints.getParsedLayoutConstraints(layout, "[]","[]");
		
		List<ControlConstraint> controls = c.getCellAt(0,0).getControls();

		assertThat(controls).hasSize(2);
		assertThat(controls.get(0).getControlName()).isEqualTo("\"Date YYYY/MM/DD\"");
		assertThat(controls.get(1).getControlName()).isEqualTo("someLabel");
		assertThat(controls.get(0).getSizeGroup()).isEqualTo(Integer.valueOf(5));
		
		controls = c.getCellAt(0,1).getControls();
		assertThat(controls).hasSize(1);
		assertThat(controls.get(0).getControlName()).isEqualTo("date");
	}

	@Test
	void cellSplittingWith2LiteralControls() {
		String layout =" >\"Date YYYY/MM/DD\"=5,\"Some other label\"  date=5";

		LayoutConstraints c = LayoutConstraints.getParsedLayoutConstraints(layout, "[]","[]");
		
		List<ControlConstraint> controls = c.getCellAt(0,0).getControls();

		assertThat(controls).hasSize(2);
		assertThat(controls.get(0).getControlName()).isEqualTo("\"Date YYYY/MM/DD\"");
		assertThat(controls.get(1).getControlName()).isEqualTo("\"Some other label\"");
		assertThat(controls.get(0).getSizeGroup()).isEqualTo(Integer.valueOf(5));
		
		controls = c.getCellAt(0,1).getControls();
		assertThat(controls).hasSize(1);
		assertThat(controls.get(0).getControlName()).isEqualTo("date");
	}
	
}
