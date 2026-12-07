package org.javabuilders.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;

import org.javabuilders.test.resources.GlobalBuildFilePanel;
import org.javabuilders.util.BuilderUtils;
import org.junit.jupiter.api.Test;

/**
 * Reflection on controllers that extend JDK classes (Swing), whose fields and methods
 * live in the java.desktop module.
 * <p>
 * On Java 16+ (or Java 9-15 with --illegal-access=deny, set by the build) the JDK
 * members cannot be made accessible: the library must skip them silently and still
 * see the controller's own members. These tests run without a display: no window is shown.
 */
class ReflectionAccessTest {

	public static class ReflectionPanel extends JPanel {
		private JButton okButton;
		protected JLabel titleLabel;

		private void onOk() {}
		protected void onCancel() {}
	}

	public static class ReflectionDialog extends JDialog {
		private JButton okButton;

		private void onOk() {}
	}

	@Test
	void getAllFieldsFindsControllerFieldsOfJPanelSubclass() {
		Map<String, Field> fields = BuilderUtils.getAllFields(ReflectionPanel.class);

		assertThat(fields)
				.containsKey("okButton")
				.containsKey("titleLabel");
	}

	@Test
	void getAllFieldsReturnsOnlyUsableFields() throws Exception {
		ReflectionPanel panel = new ReflectionPanel();

		for (Field field : BuilderUtils.getAllFields(ReflectionPanel.class).values()) {
			// must not throw IllegalAccessException / InaccessibleObjectException
			field.get(Modifier.isStatic(field.getModifiers()) ? null : panel);
		}
	}

	@Test
	void getAllFieldsFindsControllerFieldsOfJDialogSubclass() {
		// class-level reflection only: creating a JDialog would fail when headless
		Map<String, Field> fields = BuilderUtils.getAllFields(ReflectionDialog.class);

		assertThat(fields).containsKey("okButton");
	}

	@Test
	void getAllMethodsFindsControllerMethods() {
		assertThat(containsMethod(BuilderUtils.getAllMethods(ReflectionPanel.class), "onOk")).isTrue();
		assertThat(containsMethod(BuilderUtils.getAllMethods(ReflectionPanel.class), "onCancel")).isTrue();
		assertThat(containsMethod(BuilderUtils.getAllMethods(ReflectionDialog.class), "onOk")).isTrue();
	}

	@Test
	void getAllMethodsReturnsOnlyUsableMethods() {
		ReflectionPanel panel = new ReflectionPanel();

		for (Method method : BuilderUtils.getAllMethods(ReflectionPanel.class)) {
			Object target = Modifier.isStatic(method.getModifiers()) ? null : panel;
			assertThat(method.canAccess(target)).as("Not accessible: " + method).isTrue();
		}
	}

	@Test
	void getFieldFindsControllerField() {
		Field field = BuilderUtils.getField(new ReflectionPanel(), "okButton", JButton.class);

		assertThat(field).isNotNull();
		assertThat(field.getName()).isEqualTo("okButton");
	}

	@Test
	void namedObjectIsInjectedIntoJPanelSubclass() {
		// GlobalBuildFilePanel extends JPanel and declares "private JLabel test"
		assertThat(new GlobalBuildFilePanel().getLabel()).isNotNull();
	}

	private static boolean containsMethod(List<Method> methods, String name) {
		for (Method method : methods) {
			if (method.getName().equals(name)) {
				return true;
			}
		}
		return false;
	}
}
