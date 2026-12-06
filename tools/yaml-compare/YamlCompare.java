import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Loads every .yml file under the given folders with two snakeyaml versions and reports
 * the files whose result differs (values, types or key order) or that only one version can read.
 * <p>
 * javabuilders reads its .yml files with {@code new Yaml().load(String)}: if both versions return
 * the same maps, lists and values, the library builds the same GUI.
 * <p>
 * Usage (Java 11+, no build needed):
 * <pre>
 * java tools/yaml-compare/YamlCompare.java snakeyaml-1.14.jar snakeyaml-2.7.jar dir1 [dir2 ...]
 * </pre>
 * Jars: https://repo1.maven.org/maven2/org/yaml/snakeyaml/VERSION/snakeyaml-VERSION.jar
 * Files are read as UTF-8. Exit code 1 if any file differs.
 */
public class YamlCompare {

	public static void main(String[] args) throws Exception {
		if (args.length < 3) {
			System.err.println("Usage: java YamlCompare.java OLD.jar NEW.jar DIR [DIR ...]");
			System.exit(2);
		}
		Loader oldYaml = new Loader(Paths.get(args[0]));
		Loader newYaml = new Loader(Paths.get(args[1]));

		List<Path> files = new ArrayList<>();
		for (int i = 2; i < args.length; i++) {
			try (Stream<Path> walk = Files.walk(Paths.get(args[i]))) {
				files.addAll(walk.filter(p -> p.toString().endsWith(".yml") || p.toString().endsWith(".yaml"))
						.filter(p -> !p.toString().contains("/build/"))
						.sorted().collect(Collectors.toList()));
			}
		}

		int same = 0, different = 0;
		for (Path file : files) {
			String content = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
			Result before = oldYaml.load(content);
			Result after = newYaml.load(content);

			String difference;
			if (before.error != null || after.error != null) {
				difference = before.error != null && after.error != null
						? null // both fail: same behavior
						: "old: " + (before.error != null ? before.error : "ok") + "\n      new: " + (after.error != null ? after.error : "ok");
			} else {
				difference = diff("", before.value, after.value);
			}

			if (difference == null) {
				same++;
			} else {
				different++;
				System.out.println("DIFFERENT " + file + "\n      " + difference);
			}
		}
		System.out.printf("%d files: %d same, %d different (%s vs %s)%n",
				files.size(), same, different, args[0], args[1]);
		System.exit(different == 0 ? 0 : 1);
	}

	/** @return null if equal, otherwise where and how the two values differ */
	static String diff(String path, Object a, Object b) {
		if (a == null || b == null) {
			return a == b ? null : path + ": " + describe(a) + " -> " + describe(b);
		}
		if (a instanceof Map && b instanceof Map) {
			Map<?, ?> ma = (Map<?, ?>) a, mb = (Map<?, ?>) b;
			if (!new ArrayList<>(ma.keySet()).equals(new ArrayList<>(mb.keySet()))) {
				return path + ": keys " + ma.keySet() + " -> " + mb.keySet();
			}
			for (Object key : ma.keySet()) {
				String d = diff(path + "/" + key, ma.get(key), mb.get(key));
				if (d != null) {
					return d;
				}
			}
			return null;
		}
		if (a instanceof List && b instanceof List) {
			List<?> la = (List<?>) a, lb = (List<?>) b;
			if (la.size() != lb.size()) {
				return path + ": list size " + la.size() + " -> " + lb.size();
			}
			Iterator<?> ia = la.iterator(), ib = lb.iterator();
			for (int i = 0; ia.hasNext(); i++) {
				String d = diff(path + "[" + i + "]", ia.next(), ib.next());
				if (d != null) {
					return d;
				}
			}
			return null;
		}
		if (a.getClass() != b.getClass() || !a.equals(b)) {
			return path + ": " + describe(a) + " -> " + describe(b);
		}
		return null;
	}

	static String describe(Object value) {
		return value == null ? "null" : value.getClass().getSimpleName() + " '" + value + "'";
	}

	static class Result {
		Object value;
		String error;
	}

	/** One snakeyaml version, in its own class loader */
	static class Loader {
		private final Class<?> yamlClass;

		Loader(Path jar) throws IOException, ClassNotFoundException {
			URLClassLoader cl = new URLClassLoader(new URL[] { jar.toUri().toURL() },
					ClassLoader.getPlatformClassLoader());
			yamlClass = cl.loadClass("org.yaml.snakeyaml.Yaml");
		}

		Result load(String content) {
			Result r = new Result();
			try {
				Object yaml = yamlClass.getConstructor().newInstance();
				r.value = yamlClass.getMethod("load", String.class).invoke(yaml, content);
			} catch (InvocationTargetException ex) {
				Throwable cause = ex.getCause();
				r.error = cause.getClass().getSimpleName() + ": " + String.valueOf(cause.getMessage()).split("\n")[0];
			} catch (ReflectiveOperationException ex) {
				throw new IllegalStateException(ex);
			}
			return r;
		}
	}
}
