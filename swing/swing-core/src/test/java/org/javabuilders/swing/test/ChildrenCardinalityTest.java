package org.javabuilders.swing.test;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import org.javabuilders.ChildrenCardinalityException;
import org.javabuilders.swing.util.SwingYamlBuilder;
import org.junit.jupiter.api.Test;

/**
 * Swing builder children cardinalities testing
 * @author Jacek Furmankiewicz
 *
 */
class ChildrenCardinalityTest {

	@Test
	void jFrameSimple() {
		new SwingYamlBuilder("JFrame()") {{
		}}.build(this);
	}

	@Test
	void jFrameInvalidObject() {
		assertThatExceptionOfType(ChildrenCardinalityException.class).isThrownBy(() ->
			new SwingYamlBuilder("JFrame():") {{
				___("- TableColumn()");
			}}.build(this));
	}

	@Test
	void scrollPane() {
		new SwingYamlBuilder("JScrollPane():") {{
			___("JPanel()");
		}}.build(this);
	}

	@Test
	void scrollPaneInvalidList() {
		assertThatExceptionOfType(ChildrenCardinalityException.class).isThrownBy(() ->
			new SwingYamlBuilder("JScrollPane():") {{
				___("- JPanel()");
			}}.build(this));
	}

	@Test
	void scrollPaneInvalidListMoreThanOne() {
		assertThatExceptionOfType(ChildrenCardinalityException.class).isThrownBy(() ->
			new SwingYamlBuilder("JScrollPane():") {{
				___("- JPanel()");
				___("- JPanel()");
			}}.build(this));
	}

	@Test
	void jSplitPane() {
		new SwingYamlBuilder("JSplitPane()") {{
		}}.build(this);
	}

	@Test
	void jSplitPaneWithOne() {
		new SwingYamlBuilder("JSplitPane():") {{
			___("- JPanel()");
		}}.build(this);
	}

	@Test
	void jSplitPaneWithTwo() {
		new SwingYamlBuilder("JSplitPane():") {{
			___("- JPanel()");
			___("- JPanel()");
		}}.build(this);
		
	}

	@Test
	void jSplitPaneWithInvalidThree() {
		assertThatExceptionOfType(ChildrenCardinalityException.class).isThrownBy(() ->
			new SwingYamlBuilder("JSplitPane():") {{
				___("- JPanel()");
				___("- JPanel()");
				___("- JPanel()");
			}}.build(this));

	}

	@Test
	void jSplitPaneWithInvalidChild() {
		assertThatExceptionOfType(ChildrenCardinalityException.class).isThrownBy(() ->
			new SwingYamlBuilder("JSplitPane():") {{
				___("JPanel()");
			}}.build(this));
	}

	@Test
	void jPanel() {
		new SwingYamlBuilder("JPanel()") {{
		}}.build(this);
	}

	@Test
	void jPanelWith1() {
		new SwingYamlBuilder("JPanel():") {{
			___("- JButton()");
		}}.build(this);
	}

	@Test
	void jPanelWith2() {
		new SwingYamlBuilder("JPanel():") {{
			___("- JButton()");
			___("- JButton()");
		}}.build(this);
	}

	@Test
	void jPanelWith3() {
		new SwingYamlBuilder("JPanel():") {{
			___("- JButton()");
			___("- JButton()");
			___("- JButton()");
		}}.build(this);
	}

	@Test
	void jPanelWithInvalidChild() {
		assertThatExceptionOfType(ChildrenCardinalityException.class).isThrownBy(() ->
			new SwingYamlBuilder("JPanel():") {{
				___("JButton()");
			}}.build(this));
	}

	@Test
	void jLabel() {
		new SwingYamlBuilder("JPanel():") {{
			___("- JLabel()");
		}}.build(this);
	}

	@Test
	void jLabelWithInvalidChild() {
		assertThatExceptionOfType(ChildrenCardinalityException.class).isThrownBy(() ->
			new SwingYamlBuilder("JPanel():") {{
				___("- JLabel():");
				_____("- JLabel():");
			}}.build(this));
	}

	@Test
	void jButton() {
		new SwingYamlBuilder("JPanel():") {{
			___("- JButton()");
		}}.build(this);
	}

	@Test
	void jButtonWithInvalidChild() {
		assertThatExceptionOfType(ChildrenCardinalityException.class).isThrownBy(() ->
			new SwingYamlBuilder("JPanel():") {{
				___("- JButton():");
				_____("- JLabel():");
			}}.build(this));
	}

	@Test
	void jTextField() {
		new SwingYamlBuilder("JPanel():") {{
			___("- JTextField()");
		}}.build(this);
	}

	@Test
	void jTextFieldWithInvalidChild() {
		assertThatExceptionOfType(ChildrenCardinalityException.class).isThrownBy(() ->
			new SwingYamlBuilder("JPanel():") {{
				___("- JTextField():");
				_____("- JLabel():");
			}}.build(this));
	}

	@Test
	void jRadioButton() {
		new SwingYamlBuilder("JPanel():") {{
			___("- JRadioButton()");
		}}.build(this);
	}

	@Test
	void jRadioButtonWithInvalidChild() {
		assertThatExceptionOfType(ChildrenCardinalityException.class).isThrownBy(() ->
			new SwingYamlBuilder("JPanel():") {{
				___("- JRadioButton():");
				_____("- JLabel():");
			}}.build(this));
	}

	@Test
	void jCheckBox() {
		new SwingYamlBuilder("JPanel():") {{
			___("- JCheckBox()");
		}}.build(this);
	}

	@Test
	void jCheckBoxWithInvalidChild() {
		assertThatExceptionOfType(ChildrenCardinalityException.class).isThrownBy(() ->
			new SwingYamlBuilder("JPanel():") {{
				___("- JCheckBox():");
				_____("- JLabel():");
			}}.build(this));
	}

	@Test
	void jList() {
		new SwingYamlBuilder("JPanel():") {{
			___("- JList()");
		}}.build(this);
	}

	@Test
	void jListWithInvalidChild() {
		assertThatExceptionOfType(ChildrenCardinalityException.class).isThrownBy(() ->
			new SwingYamlBuilder("JPanel():") {{
				___("- JList():");
				_____("- JLabel():");
			}}.build(this));
	}

	@Test
	void jProgressBar() {
		new SwingYamlBuilder("JPanel():") {{
			___("- JProgressBar()");
		}}.build(this);
	}

	@Test
	void jProgressBarWithInvalidChild() {
		assertThatExceptionOfType(ChildrenCardinalityException.class).isThrownBy(() ->
			new SwingYamlBuilder("JPanel():") {{
				___("- JProgressBar():");
				_____("- JLabel():");
			}}.build(this));
	}

	@Test
	void jSpinner() {
		new SwingYamlBuilder("JPanel():") {{
			___("- JSpinner()");
		}}.build(this);
	}

	@Test
	void jSpinnerWithInvalidChild() {
		assertThatExceptionOfType(ChildrenCardinalityException.class).isThrownBy(() ->
			new SwingYamlBuilder("JPanel():") {{
				___("- JSpinner():");
				_____("- JLabel():");
			}}.build(this));
	}

}
