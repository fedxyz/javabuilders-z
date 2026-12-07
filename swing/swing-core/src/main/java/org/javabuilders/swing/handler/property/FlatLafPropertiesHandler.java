package org.javabuilders.swing.handler.property;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.Icon;
import javax.swing.JComponent;

import org.javabuilders.BuildException;
import org.javabuilders.BuildProcess;
import org.javabuilders.BuilderConfig;
import org.javabuilders.Node;
import org.javabuilders.TypeDefinition;
import org.javabuilders.handler.AbstractPropertyHandler;
import org.javabuilders.handler.ITypeAsValueHandler;
import org.javabuilders.util.PropertyUtils;

/**
 * Properties for the FlatLaf look and feel: each one sets a client property of the component
 * (JComponent.putClientProperty) with the name FlatLaf documents in FlatClientProperties. The library does not
 * depend on FlatLaf: with another look and feel the client properties are simply ignored.
 * If a component has a real JavaBean property with the same name, the setter is used instead.
 */
public class FlatLafPropertiesHandler extends AbstractPropertyHandler {

	/** YAML property -> FlatLaf client property */
	public static final Map<String, String> CLIENT_PROPERTIES;

	static {
		Map<String, String> map = new LinkedHashMap<>();
		map.put("style", "FlatLaf.style");
		map.put("styleClass", "FlatLaf.styleClass");
		map.put("placeholderText", "JTextField.placeholderText");
		map.put("showClearButton", "JTextField.showClearButton");
		map.put("leadingIcon", "JTextField.leadingIcon");
		map.put("trailingIcon", "JTextField.trailingIcon");
		map.put("selectAllOnFocusPolicy", "JTextField.selectAllOnFocusPolicy");
		map.put("buttonType", "JButton.buttonType");
		map.put("outline", "JComponent.outline");
		map.put("minimumWidth", "JComponent.minimumWidth");
		map.put("roundRect", "JComponent.roundRect");
		CLIENT_PROPERTIES = Collections.unmodifiableMap(map);
	}

	private static final FlatLafPropertiesHandler singleton = new FlatLafPropertiesHandler();

	public static FlatLafPropertiesHandler getInstance() {
		return singleton;
	}

	private FlatLafPropertiesHandler() {
		super(CLIENT_PROPERTIES.keySet().toArray(new String[0]));
	}

	/** Called once per component: handles all its FlatLaf properties (they are then marked as consumed) */
	public void handle(BuilderConfig config, BuildProcess process, Node node, String firstKey) throws BuildException {
		Object component = node.getMainObject();
		for (String key : CLIENT_PROPERTIES.keySet()) {
			if (node.getProperties().containsKey(key)) {
				Object value = node.getProperties().get(key);
				// the builder has translated only the key it called this handler for (e.g. placeholderText)
				if (!key.equals(firstKey) && value instanceof String
						&& TypeDefinition.isLocalizableProperty(key, config.getTypeDefinitions(component.getClass()))) {
					value = process.getBuildResult().getResource((String) value);
				}
				set(config, process, node, component, key, value);
			}
		}
	}

	private static void set(BuilderConfig config, BuildProcess process, Node node, Object component, String key,
			Object value) throws BuildException {
		// a real property of the component wins (e.g. a third-party component with its own setStyle)
		if (PropertyUtils.isValid(component, key)) {
			try {
				PropertyUtils.setProperty(component, key, value);
				return;
			} catch (Exception ex) {
				throw new BuildException(ex, "Unable to set {0} on {1}: {2}", key, component.getClass().getSimpleName(), ex.getMessage());
			}
		}
		if (!(component instanceof JComponent)) {
			throw new BuildException("{0} is a FlatLaf property of Swing components, not of {1}", key, component.getClass().getName());
		}
		if (("leadingIcon".equals(key) || "trailingIcon".equals(key)) && value instanceof String) {
			ITypeAsValueHandler<? extends Object> icons = TypeDefinition.getTypeAsValueHandler(config, Icon.class);
			value = icons.getValue(process, node, key, value);
		}
		((JComponent) component).putClientProperty(CLIENT_PROPERTIES.get(key), value);
	}

	public Class<?> getApplicableClass() {
		return JComponent.class;
	}
}
