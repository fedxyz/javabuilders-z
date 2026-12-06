package org.javabuilders;

/**
 * Creates the instances of a type, instead of its no-argument constructor.
 * Use it for components whose constructor needs arguments, e.g. a service of the application:
 *
 * <pre>
 * SwingJavaBuilder.getConfig()
 *     .addType(MyComponent.class)
 *     .forType(MyComponent.class)
 *     .factory(ctx -&gt; new MyComponent(ctx.getCaller(MyPanel.class).getService(), 42));
 * </pre>
 *
 * The YAML file does not change: {@code MyComponent(name=chart, foreground=red)}. After the factory
 * has created the instance, the build goes on as usual: properties, children, events, binding.
 * <p>
 * A factory applies to its exact type only, not to subclasses. If the caller has a field with the
 * same name that is already set before the build, that instance is used and the factory is not called.
 *
 * @param <T> Type of the created instances
 */
@FunctionalInterface
public interface IInstanceFactory<T> {

	/**
	 * @param context Information about the object being built
	 * @return A new instance (not null)
	 */
	T create(InstanceFactoryContext context);
}
