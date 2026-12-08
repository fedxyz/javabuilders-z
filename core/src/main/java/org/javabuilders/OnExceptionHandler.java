package org.javabuilders;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.concurrent.ExecutionException;

import org.javabuilders.annotations.Alias;
import org.javabuilders.event.ObjectMethod;
import org.javabuilders.handler.AbstractPropertyHandler;
import org.javabuilders.util.BuilderUtils;

/**
 * Handles the onException property: the method of the caller that receives the exceptions thrown by the event
 * methods of an object (onAction, onSelection, ..., also {@code @DoInBackground} ones), like a
 * {@code catch (Exception e)} block.
 * <p>
 * The method is {@code m()}, {@code m(Exception e)} or {@code m(Source source, Exception e)}: it receives every
 * {@link Exception}, and checks the type inside if needed. An {@link Error} is rethrown, as when there is no
 * onException.
 */
public class OnExceptionHandler extends AbstractPropertyHandler {

	private static final OnExceptionHandler singleton = new OnExceptionHandler();

	/**
	 * @return Singleton
	 */
	public static OnExceptionHandler getInstance() {
		return singleton;
	}

	private OnExceptionHandler() {
		super(Builder.ON_EXCEPTION);
	}

	public void handle(BuilderConfig config, BuildProcess process, Node node, String key) throws BuildException {
		Object value = node.getProperty(key);
		if (!(value instanceof String methodName)) {
			throw new BuildException("{0}: one method name expected, not {1}", key, value);
		}
		Object source = node.getMainObject();
		ObjectMethod method = findMethod(process.getCaller(), methodName, source.getClass());
		process.getBuildResult().exceptionMethods.put(source, method);
	}

	/**
	 * The onException method: by name or @Alias, with the parameters (), (Exception) or (source class,
	 * Exception); the one with more parameters wins
	 */
	private static ObjectMethod findMethod(Object caller, String methodName, Class<?> sourceClass) {
		Method best = null;
		boolean named = false;
		for (Method method : BuilderUtils.getAllMethods(caller.getClass())) {
			Alias alias = method.getAnnotation(Alias.class);
			if (alias != null ? alias.value().equals(methodName) : method.getName().equals(methodName)) {
				named = true;
				if (isExceptionMethod(method, sourceClass)
						&& (best == null || method.getParameterCount() > best.getParameterCount())) {
					best = method;
				}
			}
		}
		if (best == null) {
			throw new BuildException(named
					? "onException: the method \"{0}\" of {1} must have the parameters (), (Exception) or ({2}, Exception): "
							+ "it receives every Exception, check the type inside the method"
					: "onException: no method \"{0}\" in {1}",
					methodName, caller.getClass().getSimpleName(), sourceClass.getSimpleName());
		}
		if (!best.trySetAccessible()) {
			throw new BuildException("Unable to set accessible on method \"{0}\"", methodName);
		}
		return new ObjectMethod(caller, best);
	}

	private static boolean isExceptionMethod(Method method, Class<?> sourceClass) {
		Class<?>[] types = method.getParameterTypes();
		return switch (types.length) {
			case 0 -> true;
			case 1 -> types[0] == Exception.class;
			case 2 -> types[0].isAssignableFrom(sourceClass) && types[1] == Exception.class;
			default -> false;
		};
	}

	/**
	 * The exception thrown by an event method, without the wrappers added by reflection and by the background
	 * worker
	 */
	public static Throwable unwrap(Throwable error) {
		Throwable cause = error;
		while ((cause instanceof InvocationTargetException || cause instanceof ExecutionException)
				&& cause.getCause() != null) {
			cause = cause.getCause();
		}
		return cause;
	}

	/**
	 * @param result the build result of the GUI
	 * @param source the object that fired the event
	 * @param error the exception, already unwrapped
	 * @return true if the error is an Exception and the source has an onException method; false during the
	 *         build, so that an exception in an event fired while building still fails the build
	 */
	public static boolean catches(BuildResult result, Object source, Throwable error) {
		return result.built && error instanceof Exception && result.exceptionMethods.containsKey(source);
	}

	/**
	 * Calls the onException method of the source, if it catches the error
	 * @param result the build result of the GUI
	 * @param source the object that fired the event
	 * @param error the exception, already unwrapped
	 * @return true if the error was caught, false if it must be rethrown
	 * @throws BuildException if the onException method itself fails
	 */
	public static boolean handle(BuildResult result, Object source, Throwable error) {
		if (!catches(result, source, error)) {
			return false;
		}
		ObjectMethod method = result.exceptionMethods.get(source);
		Method m = method.getMethod();
		try {
			switch (m.getParameterCount()) {
				case 0 -> m.invoke(method.getInstance());
				case 1 -> m.invoke(method.getInstance(), error);
				default -> m.invoke(method.getInstance(), source, error);
			}
		} catch (Exception ex) {
			Diagnostics.eventFailed(result.getCaller(), m.getName(), unwrap(ex));
			throw new BuildException(ex, "Failed to invoke method: {0}. {1}", m.getName(), ex.getMessage());
		}
		return true;
	}
}
