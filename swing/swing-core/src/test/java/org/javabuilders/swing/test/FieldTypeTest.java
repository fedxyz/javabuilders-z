package org.javabuilders.swing.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.awt.GraphicsEnvironment;
import java.lang.reflect.Field;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.text.JTextComponent;

import org.javabuilders.BuildException;
import org.javabuilders.swing.SwingJavaBuilder;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * A controller field with the name of a component receives it if its type is compatible (the same type or a
 * supertype); an incompatible type is a build error, instead of a field left null.
 */
class FieldTypeTest {

	public static class MyCombo extends JComboBox<String> {
	}

	public static class BaseController extends JPanel {
		protected JTextField txtBase;
		private JComboBox<String> cmbPrivateBase;
	}

	public static class CompatibleController extends BaseController {
		private JComponent cmbSuper;
		private JTextComponent txtAbstract;
		private MyCombo cmbCustom;

		CompatibleController() {
			SwingJavaBuilder.build(this, "JPanel:\n" +
				"    - JComboBox(name=cmbSuper)\n" +
				"    - JTextField(name=txtAbstract)\n" +
				"    - MyCombo(name=cmbCustom)\n" +
				"    - JTextField(name=txtBase)\n" +
				"    - JComboBox(name=cmbPrivateBase)\n" +
				"    - JTextField(name=border)\n" +   // JComponent has a private field "border"
				"    - JTextField(name=name)\n");     // Component has a private field "name"
		}
	}

	public static class WrongTypeController extends JPanel {
		private JTextField cmbState;

		WrongTypeController() {
			SwingJavaBuilder.build(this, "JPanel:\n    - JComboBox(name=cmbState)\n");
		}
	}

	public static class SubtypeController extends JPanel {
		private MyCombo cmbState;

		SubtypeController() {
			SwingJavaBuilder.build(this, "JPanel:\n    - JComboBox(name=cmbState)\n");
		}
	}

	public static class WrongBaseController extends BaseController {
		WrongBaseController() {
			SwingJavaBuilder.build(this, "JPanel:\n    - JComboBox(name=txtBase)\n    - JTextField(name=cmbPrivateBase)\n");
		}
	}

	public static class TitleFrame extends JFrame {
		TitleFrame() {
			SwingJavaBuilder.build(this, "JFrame:\n    - JTextField(name=title)\n"); // Frame has a private field "title"
		}
	}

	@Test
	void compatibleFieldsAreSet() throws Exception {
		CompatibleController c = new CompatibleController();
		assertThat(c.cmbSuper).isInstanceOf(JComboBox.class);
		assertThat(c.txtAbstract).isInstanceOf(JTextField.class);
		assertThat(c.cmbCustom).isInstanceOf(MyCombo.class);
		assertThat(c.txtBase).isInstanceOf(JTextField.class);
		Field privateBase = BaseController.class.getDeclaredField("cmbPrivateBase");
		privateBase.setAccessible(true);
		assertThat(privateBase.get(c)).isInstanceOf(JComboBox.class);
	}

	@Test
	void swingInternalFieldsAreIgnored() {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
		TitleFrame frame = new TitleFrame();
		assertThat(frame.getTitle()).isEmpty();
		frame.dispose();
	}

	@Test
	void incompatibleTypeIsAnError() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(WrongTypeController::new)
			.withMessageContaining("""
					field "cmbState" of WrongTypeController is a javax.swing.JTextField, \
					but "cmbState" in the YAML file is a javax.swing.JComboBox""");
	}

	@Test
	void subtypeFieldNeedsTheSubtypeInTheYaml() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(SubtypeController::new)
			.withMessageContaining("is a " + MyCombo.class.getName())
			.withMessageContaining("Declare the right type in the YAML file");
	}

	@Test
	void allMismatchesOfTheControllerHierarchyAreReported() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(WrongBaseController::new)
			.withMessageContaining("field \"txtBase\" of BaseController")
			.withMessageContaining("field \"cmbPrivateBase\" of BaseController");
	}
}
