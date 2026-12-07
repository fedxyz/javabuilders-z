///usr/bin/env jbang "$0" "$@" ; exit $?
//JAVA 21+
//REPOS mavenlocal,mavencentral,jitpack=https://jitpack.io
//DEPS com.github.fedxyz.javabuilders-z:javabuilder-z-swing:2.0.0
//DEPS org.slf4j:slf4j-nop:2.0.17

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.javabuilders.swing.verify.YamlValidator;

/**
 * Checks the javabuilders-z .yml files of an application without starting it: no window, no constructor, no
 * database. Reports for every file all the errors (the GUI would not open) and the warnings (accepted in silence,
 * almost always a mistake). See docs/getting-started.md, "Checking the YAML files".
 * <pre>
 * jbang tools/yaml-validator/ValidateYaml.java [options] folder [folder...]
 *
 *   folder               a source or resource folder: com/example/Order.yml is checked with the class com.example.Order
 *   --classpath PATHS    the compiled classes and the jars of the application (separated by ':' on Linux/macOS,
 *                        ';' on Windows; "lib/*" for all the jars of a folder). The controllers are loaded, never
 *                        instantiated. Without it, event methods and field types are not checked.
 *   --setup Class.method the method that configures the builder at startup (addType...): a static method, or
 *                        a method of a class with a constructor without arguments (it may be private)
 *   --errors             report only the errors
 * </pre>
 * Exit code: 0 no errors, 1 errors, 2 wrong arguments. Uses the library from the local Maven repository
 * ({@code ./gradlew publishToMavenLocal}).
 */
public class ValidateYaml {

	public static void main(String[] args) throws Exception {
		System.setProperty("java.awt.headless", "true"); // nothing is shown
		List<Path> folders = new ArrayList<>();
		List<URL> classpath = new ArrayList<>();
		String setup = null;
		boolean onlyErrors = false;
		for (int i = 0; i < args.length; i++) {
			switch (args[i]) {
			case "--classpath" -> {
				if (++i == args.length) usage("--classpath needs a value");
				for (String entry : args[i].split(File.pathSeparator)) {
					addClasspath(entry, classpath);
				}
			}
			case "--setup" -> {
				if (++i == args.length) usage("--setup needs a value");
				setup = args[i];
			}
			case "--errors" -> onlyErrors = true;
			default -> {
				if (args[i].startsWith("--")) usage("unknown option " + args[i]);
				Path folder = Path.of(args[i]);
				if (!Files.isDirectory(folder)) usage("not a folder: " + folder);
				folders.add(folder);
			}
			}
		}
		if (folders.isEmpty()) {
			usage("no folder");
		}
		ClassLoader classes = classpath.isEmpty() ? null
				: new URLClassLoader(classpath.toArray(new URL[0]), ValidateYaml.class.getClassLoader());
		if (classes != null) {
			Thread.currentThread().setContextClassLoader(classes);
		}
		if (setup != null) {
			runSetup(setup, classes != null ? classes : ValidateYaml.class.getClassLoader());
		}
		YamlValidator validator = new YamlValidator();
		List<YamlValidator.FileResult> results = new ArrayList<>();
		for (Path folder : folders) {
			for (YamlValidator.FileResult result : validator.validateFolder(folder, classes)) {
				results.add(onlyErrors ? new YamlValidator.FileResult(result.file(), result.controller(),
						result.problems().stream().filter(p -> p.severity() == YamlValidator.Severity.ERROR).toList()) : result);
			}
		}
		System.out.print(YamlValidator.report(results));
		System.exit(results.stream().anyMatch(YamlValidator.FileResult::hasErrors) ? 1 : 0);
	}

	private static void addClasspath(String entry, List<URL> classpath) throws Exception {
		if (entry.isBlank()) {
			return;
		}
		if (entry.endsWith("*")) {
			Path dir = Path.of(entry.substring(0, entry.length() - 1));
			try (Stream<Path> jars = Files.list(dir)) {
				for (Path jar : jars.filter(p -> p.toString().endsWith(".jar")).sorted().toList()) {
					classpath.add(jar.toUri().toURL());
				}
			}
		} else {
			classpath.add(Path.of(entry).toUri().toURL());
		}
	}

	/** Calls Class.method: static, or on an instance created with the constructor without arguments */
	private static void runSetup(String setup, ClassLoader loader) throws Exception {
		int dot = setup.lastIndexOf('.');
		if (dot < 0) usage("--setup must be Class.method");
		Class<?> type = Class.forName(setup.substring(0, dot), true, loader);
		Method method = type.getDeclaredMethod(setup.substring(dot + 1));
		method.setAccessible(true);
		Object target = null;
		if (!Modifier.isStatic(method.getModifiers())) {
			Constructor<?> constructor = type.getDeclaredConstructor();
			constructor.setAccessible(true);
			target = constructor.newInstance();
		}
		method.invoke(target);
	}

	private static void usage(String error) {
		System.err.println(error);
		System.err.println("Usage: jbang tools/yaml-validator/ValidateYaml.java [--classpath PATHS] [--setup Class.method] [--errors] folder [folder...]");
		System.exit(2);
	}
}
