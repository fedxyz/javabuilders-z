package org.javabuilders.test;

import static org.junit.Assert.*;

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
import org.junit.Test;

/**
 * Reflection on controllers that extend JDK classes (Swing), whose fields and methods
 * live in the java.desktop module.
 * <p>
 * On Java 16+ (or Java 9-15 with --illegal-access=deny, set by the build) the JDK
 * members cannot be made accessible: the library must skip them silently and still
 * see the controller's own members. These tests run without a display: no window is shown.
 */
public class ReflectionAccessTest {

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
	public void getAllFieldsFindsControllerFieldsOfJPanelSubclass() {
		Map<String, Field> fields = BuilderUtils.getAllFields(ReflectionPanel.class);

		assertTrue(fields.containsKey("okButton"));
		assertTrue(fields.containsKey("titleLabel"));
	}

	@Test
	public void getAllFieldsReturnsOnlyUsableFields() throws Exception {
		ReflectionPanel panel = new ReflectionPanel();

		for (Field field : BuilderUtils.getAllFields(ReflectionPanel.class).values()) {
			// must not throw IllegalAccessException / InaccessibleObjectException
			field.get(Modifier.isStatic(field.getModifiers()) ? null : panel);
		}
	}

	@Test
	public void getAllFieldsFindsControllerFieldsOfJDialogSubclass() {
		// class-level reflection only: creating a JDialog would fail when headless
		Map<String, Field> fields = BuilderUtils.getAllFields(ReflectionDialog.class);

		assertTrue(fields.containsKey("okButton"));
	}

	@Test
	public void getAllMethodsFindsControllerMethods() {
		assertTrue(containsMethod(BuilderUtils.getAllMethods(ReflectionPanel.class), "onOk"));
		assertTrue(containsMethod(BuilderUtils.getAllMethods(ReflectionPanel.class), "onCancel"));
		assertTrue(containsMethod(BuilderUtils.getAllMethods(ReflectionDialog.class), "onOk"));
	}

	@Test
	public void getAllMethodsReturnsOnlyUsableMethods() {
		ReflectionPanel panel = new ReflectionPanel();

		for (Method method : BuilderUtils.getAllMethods(ReflectionPanel.class)) {
			Object target = Modifier.isStatic(method.getModifiers()) ? null : panel;
			assertTrue("Not accessible: " + method, method.canAccess(target));
		}
	}

	@Test
	public void getFieldFindsControllerField() {
		Field field = BuilderUtils.getField(new ReflectionPanel(), "okButton", JButton.class);

		assertNotNull(field);
		assertEquals("okButton", field.getName());
	}

	@Test
	public void namedObjectIsInjectedIntoJPanelSubclass() {
		// GlobalBuildFilePanel extends JPanel and declares "private JLabel test"
		assertNotNull(new GlobalBuildFilePanel().getLabel());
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
