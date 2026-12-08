package org.javabuilders.swing.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import javax.swing.JDialog;
import javax.swing.JFrame;

import org.javabuilders.BuildResult;
import org.javabuilders.swing.test.issues.resources.CustomGenericPanel;
import org.javabuilders.swing.util.SwingYamlBuilder;
import org.junit.jupiter.api.Test;

class TypeHandlersTest {

	@Test
	void frameSizeTest() {
		JFrame f=  (JFrame) new SwingYamlBuilder("JFrame(name=frame,size=200x400):") {{
		}}.build(this).get("frame");

		assertThat(f.getSize().getWidth()).isCloseTo(200d, within((double) 0));
		assertThat(f.getSize().getHeight()).isCloseTo(400d, within((double) 0));
	}

	@Test
	void framePackedSizeTest() {
		//should accept packed
		JFrame f=  (JFrame) new SwingYamlBuilder("JFrame(name=frame,size=packed):") {{
		}}.build(this).get("frame");
	}

	@Test
	void windowSizeTest() {
		JDialog f=  (JDialog) new SwingYamlBuilder("JDialog(name=dialog,size=200x400):") {{
		}}.build(this).get("dialog");

		assertThat(f.getSize().getWidth()).isCloseTo(200d, within((double) 0));
		assertThat(f.getSize().getHeight()).isCloseTo(400d, within((double) 0));
	}

	@Test
	void windowPackedSizeTest() {
		//should accept packed
		JDialog f=  (JDialog) new SwingYamlBuilder("JDialog(name=dialog,size=packed):") {{
		}}.build(this).get("dialog");
	}

	@Test
	void dimensionTest() {
		CustomGenericPanel p = new CustomGenericPanel();
		assertThat(p.getDimension().getWidth()).isCloseTo(100, within((double) 0));
		assertThat(p.getDimension().getHeight()).isCloseTo(200, within((double) 0));
	}
	
}
