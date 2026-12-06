package org.javabuilders;

import java.util.Collections;
import java.util.Map;

/**
 * What an {@link IInstanceFactory} knows about the object it must create
 */
public class InstanceFactoryContext {

	private final BuildProcess process;
	private final Node parent;
	private final String key;
	private final Map<String, Object> properties;

	/**
	 * @param process Current build process
	 * @param parent Parent node (null for the root object)
	 * @param key Alias of the type in the YAML file, e.g. "MyComponent"
	 * @param properties Properties of the object in the YAML file
	 */
	public InstanceFactoryContext(BuildProcess process, Node parent, String key, Map<String, Object> properties) {
		this.process = process;
		this.parent = parent;
		this.key = key;
		this.properties = properties;
	}

	/**
	 * @return The object being built with SwingJavaBuilder.build(this), usually the controller
	 */
	public Object getCaller() {
		return process.getCaller();
	}

	/**
	 * @param callerType Expected type of the caller
	 * @return The caller, cast to the expected type
	 * @throws BuildException if the caller is not of that type
	 */
	public <C> C getCaller(Class<C> callerType) {
		Object caller = getCaller();
		if (!callerType.isInstance(caller)) {
			throw new BuildException("Instance factory for {0}: the caller is {1}, not a {2}", key,
					caller == null ? "null" : caller.getClass().getName(), callerType.getName());
		}
		return callerType.cast(caller);
	}

	/**
	 * @return The object that will contain the new one (e.g. the parent JPanel), or null for the root object
	 */
	public Object getParentObject() {
		return parent == null ? null : parent.getMainObject();
	}

	/**
	 * @return The value of the "name" property in the YAML file, or null
	 */
	public String getName() {
		Object name = properties == null ? null : properties.get(Builder.NAME);
		return name == null ? null : String.valueOf(name);
	}

	/**
	 * @return The properties of the object in the YAML file (read-only), with values already converted
	 *         to their types (e.g. background=red is a java.awt.Color). They are applied to the new
	 *         instance after the factory, as usual
	 */
	public Map<String, Object> getProperties() {
		return properties == null ? Collections.<String, Object>emptyMap() : Collections.unmodifiableMap(properties);
	}

	/**
	 * @return The current build process
	 */
	public BuildProcess getProcess() {
		return process;
	}
}
