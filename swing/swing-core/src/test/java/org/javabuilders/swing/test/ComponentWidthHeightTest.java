package org.javabuilders.swing.test;

import static org.junit.Assert.*;

import java.awt.Dimension;

import javax.swing.JPanel;

import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.swing.SwingJavaBuilder;
import org.junit.Test;

/**
 * width and height set the size of a component (they failed with a ClassCastException)
 */
public class ComponentWidthHeightTest {

	@Test
	public void widthAndHeight() {
		BuildResult r = Builder.buildFromString(SwingJavaBuilder.getConfig(), this,
				"JPanel:\n    - JPanel(name=p, width=300, height=200)\n");
		assertEquals(new Dimension(300, 200), ((JPanel) r.get("p")).getSize());
	}
}
