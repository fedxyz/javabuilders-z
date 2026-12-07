package org.javabuilders.swing.verify;

import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.JarURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import javax.swing.SwingUtilities;

/**
 * Builds GUIs to check them, without showing any window, and reports every problem at once: unknown types or
 * properties, missing event methods, layout errors, bad validations, field types... everything that fails
 * when a GUI is built.
 *
 * <pre>
 * // in a test of the application, after the same configuration as main() (resource bundles, addType...)
 * GuiVerifier.Report report = new GuiVerifier()
 *     .factory(OrdersPanel.class, () -&gt; new OrdersPanel(fakeService))  // constructors with arguments
 *     .verifyPackage("com.example");
 * report.assertNoProblems();
 * </pre>
 *
 * From the command line, with the application on the classpath:
 * {@code java -cp ... org.javabuilders.swing.verify.GuiVerifier [--setup com.example.Main.configureBuilder] com.example}
 * (exit code 1 if there are problems).
 * <p>
 * A controller is found for each .yml file: {@code Order.yml} is the class {@code Order} of the same package,
 * {@code Orders.Edit.yml} the inner class {@code Orders.Edit}. Windows ({@code JFrame}, {@code JDialog}...) need a
 * display: when headless they are skipped. The windows created during the check are disposed.
 */
public class GuiVerifier {

	/** A controller that failed to build */
	public static final class Problem {
		private final String controller;
		private final String message;

		Problem(String controller, String message) {
			this.controller = controller;
			this.message = message;
		}

		/** @return the class name of the controller */
		public String getController() {
			return controller;
		}

		/** @return the error, as reported by the build */
		public String getMessage() {
			return message;
		}

		@Override
		public String toString() {
			return controller + ":\n    " + message.replace("\n", "\n    ");
		}
	}

	/** The result of a verification */
	public static final class Report {
		private final List<String> verified = new ArrayList<>();
		private final List<Problem> problems = new ArrayList<>();
		private final Map<String, String> skipped = new LinkedHashMap<>();

		/** @return the controllers built without errors */
		public List<String> getVerified() {
			return Collections.unmodifiableList(verified);
		}

		/** @return the controllers that failed to build */
		public List<Problem> getProblems() {
			return Collections.unmodifiableList(problems);
		}

		/** @return the controllers (or .yml files) not checked, with the reason */
		public Map<String, String> getSkipped() {
			return Collections.unmodifiableMap(skipped);
		}

		/** @return true if no controller failed */
		public boolean isOk() {
			return problems.isEmpty();
		}

		/**
		 * @throws AssertionError with the whole report, if a controller failed
		 */
		public void assertNoProblems() {
			if (!isOk()) {
				throw new AssertionError(toString());
			}
		}

		@Override
		public String toString() {
			StringBuilder b = new StringBuilder();
			b.append(verified.size()).append(" verified, ").append(problems.size()).append(" with problems, ")
					.append(skipped.size()).append(" skipped\n");
			for (Problem problem : problems) {
				b.append("\nPROBLEM ").append(problem).append('\n');
			}
			if (!skipped.isEmpty()) {
				b.append('\n');
				skipped.forEach((name, reason) -> b.append("SKIPPED ").append(name).append(": ").append(reason).append('\n'));
			}
			return b.toString();
		}
	}

	private final Map<Class<?>, Supplier<?>> factories = new LinkedHashMap<>();

	/**
	 * Tells how to create a controller whose constructor needs arguments (e.g. with a fake service)
	 * @param type The controller class
	 * @param factory Creates the instance (its constructor builds the GUI)
	 * @return this
	 */
	public <T> GuiVerifier factory(Class<T> type, Supplier<? extends T> factory) {
		factories.put(type, factory);
		return this;
	}

	/**
	 * Builds the controllers of all the .yml files of a package and its subpackages
	 * @param packageName e.g. "com.example"
	 * @return the report
	 */
	public Report verifyPackage(String packageName) {
		Report report = new Report();
		List<Class<?>> controllers = new ArrayList<>();
		ClassLoader loader = Thread.currentThread().getContextClassLoader();
		for (String ymlPath : findYamlFiles(loader, packageName)) {
			String className = toClassName(ymlPath);
			try {
				controllers.add(Class.forName(className, false, loader));
			} catch (ClassNotFoundException | LinkageError ex) {
				report.skipped.put(ymlPath, "no class " + className + " (a file used with @BuildFile or by another class?)");
			}
		}
		verify(report, controllers);
		return report;
	}

	/**
	 * Builds the given controllers
	 * @param controllers The controller classes
	 * @return the report
	 */
	public Report verify(Class<?>... controllers) {
		Report report = new Report();
		verify(report, Arrays.asList(controllers));
		return report;
	}

	private void verify(Report report, List<Class<?>> controllers) {
		for (Class<?> type : controllers) {
			String name = type.getName();
			if (type.isInterface() || Modifier.isAbstract(type.getModifiers())) {
				report.skipped.put(name, "abstract class or interface");
				continue;
			}
			if (Window.class.isAssignableFrom(type) && GraphicsEnvironment.isHeadless()) {
				report.skipped.put(name, "a window needs a display (headless environment)");
				continue;
			}
			Supplier<?> factory = factories.get(type);
			if (factory == null) {
				Constructor<?> constructor = noArgumentConstructor(type);
				if (constructor == null) {
					report.skipped.put(name, "no constructor without arguments: register one with factory("
							+ type.getSimpleName() + ".class, () -> new " + type.getSimpleName() + "(...))");
					continue;
				}
				factory = () -> {
					try {
						return constructor.newInstance();
					} catch (InvocationTargetException ex) {
						throw new BuildFailure(ex.getCause());
					} catch (ReflectiveOperationException ex) {
						throw new BuildFailure(ex);
					}
				};
			}
			String error = build(factory);
			if (error == null) {
				report.verified.add(name);
			} else {
				report.problems.add(new Problem(name, error));
			}
		}
	}

	private static Constructor<?> noArgumentConstructor(Class<?> type) {
		if (type.getEnclosingClass() != null && !Modifier.isStatic(type.getModifiers())) {
			return null; // inner (non static) class: needs the outer instance
		}
		try {
			Constructor<?> constructor = type.getDeclaredConstructor();
			return constructor.trySetAccessible() ? constructor : null;
		} catch (NoSuchMethodException ex) {
			return null;
		}
	}

	/** @return null if the build succeeded, otherwise the error */
	private static String build(Supplier<?> factory) {
		Set<Window> before = Collections.newSetFromMap(new java.util.IdentityHashMap<>());
		before.addAll(Arrays.asList(Window.getWindows()));
		String[] error = new String[1];
		Runnable task = () -> {
			try {
				factory.get();
			} catch (BuildFailure ex) {
				error[0] = describe(ex.getCause());
			} catch (Throwable ex) {
				error[0] = describe(ex);
			} finally {
				for (Window window : Window.getWindows()) {
					if (!before.contains(window)) {
						window.dispose();
					}
				}
			}
		};
		try {
			if (SwingUtilities.isEventDispatchThread()) {
				task.run();
			} else {
				SwingUtilities.invokeAndWait(task);
			}
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			return describe(ex);
		} catch (InvocationTargetException ex) {
			return describe(ex.getCause());
		}
		return error[0];
	}

	private static String describe(Throwable error) {
		StringBuilder b = new StringBuilder(error.getClass().getSimpleName()).append(": ").append(error.getMessage());
		for (Throwable cause = error.getCause(); cause != null && cause != cause.getCause(); cause = cause.getCause()) {
			b.append("\ncaused by ").append(cause.getClass().getSimpleName()).append(": ").append(cause.getMessage());
		}
		return b.toString();
	}

	/** "com/example/Orders.Edit.yml" -> "com.example.Orders$Edit" */
	static String toClassName(String ymlPath) {
		String path = ymlPath.substring(0, ymlPath.length() - ".yml".length());
		int slash = path.lastIndexOf('/');
		String pkg = slash < 0 ? "" : path.substring(0, slash).replace('/', '.');
		String simple = path.substring(slash + 1).replace('.', '$');
		return pkg.isEmpty() ? simple : pkg + "." + simple;
	}

	private static Set<String> findYamlFiles(ClassLoader loader, String packageName) {
		String root = packageName.replace('.', '/');
		Set<String> files = new TreeSet<>();
		try {
			Enumeration<URL> urls = loader.getResources(root);
			while (urls.hasMoreElements()) {
				URL url = urls.nextElement();
				if ("file".equals(url.getProtocol())) {
					collect(new File(URLDecoder.decode(url.getPath(), StandardCharsets.UTF_8)), root, files);
				} else if ("jar".equals(url.getProtocol())) {
					JarURLConnection connection = (JarURLConnection) url.openConnection();
					connection.setUseCaches(false);
					try (JarFile jar = connection.getJarFile()) {
						for (Enumeration<JarEntry> entries = jar.entries(); entries.hasMoreElements();) {
							String entry = entries.nextElement().getName();
							if (entry.startsWith(root + "/") && entry.endsWith(".yml")) {
								files.add(entry);
							}
						}
					}
				}
			}
		} catch (IOException ex) {
			throw new IllegalStateException("Unable to read the package " + packageName, ex);
		}
		return files;
	}

	private static void collect(File dir, String path, Set<String> files) {
		File[] children = dir.listFiles();
		if (children == null) {
			return;
		}
		for (File child : children) {
			if (child.isDirectory()) {
				collect(child, path + "/" + child.getName(), files);
			} else if (child.getName().endsWith(".yml")) {
				files.add(path + "/" + child.getName());
			}
		}
	}

	/** Wraps an error thrown by a constructor, to report its cause */
	private static final class BuildFailure extends RuntimeException {
		BuildFailure(Throwable cause) {
			super(cause);
		}
	}

	/**
	 * Command line: [--setup com.example.Main.configureBuilder] package [package...]
	 * The setup method is a public static method without arguments that configures the builder (resource
	 * bundles, addType...), as the application does at startup.
	 */
	public static void main(String[] args) throws Exception {
		System.exit(run(args, System.out));
	}

	/**
	 * The command line, without System.exit
	 * @return 0 if no problems, 1 if problems, 2 for wrong arguments
	 */
	public static int run(String[] args, java.io.PrintStream out) throws Exception {
		List<String> packages = new ArrayList<>(Arrays.asList(args));
		if (packages.size() >= 2 && "--setup".equals(packages.get(0))) {
			String setup = packages.get(1);
			int dot = setup.lastIndexOf('.');
			Method method = Class.forName(setup.substring(0, dot)).getDeclaredMethod(setup.substring(dot + 1));
			method.trySetAccessible();
			method.invoke(null);
			packages = packages.subList(2, packages.size());
		}
		if (packages.isEmpty()) {
			out.println("Usage: GuiVerifier [--setup com.example.Main.configureBuilder] package [package...]");
			return 2;
		}
		boolean ok = true;
		for (String pkg : packages) {
			Report report = new GuiVerifier().verifyPackage(pkg);
			out.println("== " + pkg + ": " + report);
			ok &= report.isOk();
		}
		return ok ? 0 : 1;
	}
}
