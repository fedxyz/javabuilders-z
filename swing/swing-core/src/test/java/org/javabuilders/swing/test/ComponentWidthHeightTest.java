package org.javabuilders.swing.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Dimension;

import javax.swing.JPanel;

import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.swing.SwingJavaBuilder;
import org.junit.jupiter.api.Test;

/**
 * width and height set the size of a component (they failed with a ClassCastException)
 */
class ComponentWidthHeightTest {

	@Test
	void widthAndHeight() {
		BuildResult r = Builder.buildFromString(SwingJavaBuilder.getConfig(), this,
				"JPanel:\n    - JPanel(name=p, width=300, height=200)\n");
		assertThat(((JPanel) r.get("p")).getSize()).isEqualTo(new Dimension(300, 200));
	}
}
