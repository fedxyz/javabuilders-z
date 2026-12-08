package org.javabuilders;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Diagnostics mode: writes to a file every GUI that is built, every build error (also when the application
 * catches it and shows nothing), every exception of an event method, an event method called outside the event
 * dispatch thread and the mistakes the builder accepts in silence (a component missing from the MigLayout, a missing resource key). Meant for a manual test that
 * opens all the GUIs of an application: afterwards, the file lists what went wrong. At the first build of a file,
 * the {@link FileCheck} (set by SwingJavaBuilder: the YAML validator) also checks all the files of the
 * application, also those of the GUIs that the test does not open.
 * <p>
 * Off by default. Turned on, before the first build, by the system property {@value #PROPERTY} or the
 * environment variable {@value #ENVIRONMENT} (the property wins), with the path of the file; or in Java with
 * {@link #setFile(Path)}. The file is appended to, never emptied.
 */
public final class Diagnostics {

	/** System property with the path of the file */
	public static final String PROPERTY = "javabuilders.diagnostics";
	/** Environment variable with the path of the file */
	public static final String ENVIRONMENT = "JAVABUILDERS_DIAGNOSTICS";

	private static final Logger logger = LoggerFactory.getLogger(Diagnostics.class);
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
	// a value that looks like a resource key (label.name), not a plain text (Save, Name:)
	private static final Pattern KEY = Pattern.compile("[A-Za-z0-9_\\-]+(\\.[A-Za-z0-9_\\-]+)+");

	/**
	 * Checks all the GUI files of the application, once, at the first build of a file
	 */
	@FunctionalInterface
	public interface FileCheck {
		/**
		 * @param type the class of the GUI that is being built
		 * @param fileName its file, relative to the class
		 * @return true if the files were checked; false to try again at the next build (e.g. a GUI of the library)
		 */
		boolean check(Class<?> type, String fileName) throws Exception;
	}

	private static Path file;
	private static FileCheck fileCheck;
	private static boolean checked = false;
	private static boolean configured = false;
	private static boolean started = false;
	private static final Set<String> missingKeys = new HashSet<>();
	private static final Set<String> wrongThreads = new HashSet<>();
	// errors already written: an error of a nested build is not written again by the outer builds
	private static final Set<Throwable> written = Collections.newSetFromMap(new IdentityHashMap<>());
	private static final ThreadLocal<Deque<Build>> builds = ThreadLocal.withInitial(ArrayDeque::new);

	private record Build(Object caller, String fileName) {
		@Override
		public String toString() {
			return caller.getClass().getName() + (fileName == null ? "" : " (" + fileName + ")");
		}
	}

	private Diagnostics() {
	}

	/**
	 * @param path the file to write to; null turns the diagnostics off
	 */
	public static synchronized void setFile(Path path) {
		file = path;
		configured = true;
		started = false;
		checked = false;
		missingKeys.clear();
		wrongThreads.clear();
		written.clear();
	}

	/**
	 * @return the file of the diagnostics, or null when they are off
	 */
	public static synchronized Path getFile() {
		if (!configured) {
			configured = true;
			String path = System.getProperty(PROPERTY);
			if (path == null || path.isBlank()) {
				path = System.getenv(ENVIRONMENT);
			}
			file = path == null || path.isBlank() ? null : Path.of(path.trim());
		}
		return file;
	}

	public static boolean isEnabled() {
		return getFile() != null;
	}

	/**
	 * @param check runs once, at the first build of a file when the diagnostics are on; null for none
	 */
	public static synchronized void setFileCheck(FileCheck check) {
		fileCheck = check;
	}

	/**
	 * A problem found by the {@link FileCheck}
	 * @param where the file, and the place in it
	 */
	public static void fileProblem(String where, String message, boolean error) {
		if (isEnabled()) {
			write(error ? "YAML ERROR" : "YAML WARNING", where, message, null);
		}
	}

	/**
	 * The end of the {@link FileCheck}
	 * @param summary what was checked, and how many problems were found
	 */
	public static void filesChecked(String summary) {
		if (isEnabled()) {
			write("YAML CHECK", summary, null, null);
		}
	}

	/**
	 * Called when a build starts
	 * @return true if it is a new build (false when build(file) calls buildFromString for the same caller)
	 */
	static boolean enter(Object caller, String fileName) {
		Deque<Build> stack = builds.get();
		Build top = stack.peek();
		if (top != null && top.caller() == caller) {
			return false;
		}
		if (fileName != null) {
			checkFiles(caller.getClass(), fileName);
		}
		stack.push(new Build(caller, fileName));
		return true;
	}

	private static void checkFiles(Class<?> type, String fileName) {
		FileCheck check;
		synchronized (Diagnostics.class) {
			if (checked || fileCheck == null || !isEnabled()) {
				return;
			}
			checked = true;
			check = fileCheck;
		}
		boolean done;
		try {
			done = check.check(type, fileName);
		} catch (Exception | LinkageError ex) {
			write("YAML CHECK", type.getName() + " (" + fileName + ")", "failed: " + ex, ex);
			done = true;
		}
		if (!done) {
			synchronized (Diagnostics.class) {
				checked = false;
			}
		}
	}

	/** Called when a build started by {@link #enter} ends, also with an error */
	static void exit() {
		builds.get().pop();
	}

	static void built() {
		if (isEnabled()) {
			write("OK", current(), null, null);
		}
	}

	static void buildFailed(Throwable error) {
		if (isEnabled() && isNew(error)) {
			write("ERROR", current(), error.getMessage(), error);
		}
	}

	/**
	 * An event method threw an exception
	 */
	public static void eventFailed(Object caller, String method, Throwable error) {
		if (isEnabled() && isNew(error)) {
			write("EVENT ERROR", caller == null ? "?" : caller.getClass().getName(), method + ": " + error, error);
		}
	}

	/**
	 * An event method is about to be called: written, once per class and method, when the thread is not the event
	 * dispatch thread (the application fired the event from another thread)
	 */
	public static void eventCalled(Object caller, String method) {
		if (isEnabled() && !java.awt.EventQueue.isDispatchThread()) {
			String where = caller == null ? "?" : caller.getClass().getName();
			synchronized (Diagnostics.class) {
				if (!wrongThreads.add(where + "." + method)) {
					return;
				}
			}
			write("EVENT THREAD", where, method + ": called on the thread \"" + Thread.currentThread().getName()
					+ "\", not the event dispatch thread", null);
		}
	}

	/**
	 * A mistake the builder accepts in silence, in the build that is running
	 */
	public static void warning(String message) {
		if (isEnabled()) {
			write("WARNING", current(), message, null);
		}
	}

	/**
	 * A value not found in the resource bundles: written once per key, and only when it looks like a key
	 * (words with dots, e.g. label.name), not like a text
	 */
	static void missingKey(String key) {
		if (isEnabled() && key != null && KEY.matcher(key).matches()) {
			synchronized (Diagnostics.class) {
				if (!missingKeys.add(key)) {
					return;
				}
			}
			write("MISSING KEY", current(), key, null);
		}
	}

	private static String current() {
		Build build = builds.get().peek();
		return build == null ? "?" : build.toString();
	}

	private static synchronized boolean isNew(Throwable error) {
		for (Throwable t = error; t != null; t = t.getCause()) {
			if (written.contains(t)) {
				return false;
			}
		}
		written.add(error);
		return true;
	}

	private static synchronized void write(String kind, String where, String message, Throwable error) {
		Path path = getFile();
		if (path == null) {
			return;
		}
		StringBuilder text = new StringBuilder();
		if (!started) {
			started = true;
			text.append(LocalDateTime.now().format(TIME)).append(" START Java ").append(System.getProperty("java.version"))
					.append(System.lineSeparator());
		}
		text.append(LocalDateTime.now().format(TIME)).append(' ').append(kind).append(' ').append(where);
		if (message != null) {
			// with an error, the whole message is in the stack trace below
			String shown = message.strip();
			if (error != null && shown.contains("\n")) {
				shown = shown.substring(0, shown.indexOf('\n')).strip();
			}
			text.append(": ").append(shown.replace("\n", System.lineSeparator() + "    "));
		}
		text.append(System.lineSeparator());
		if (error != null) {
			StringWriter trace = new StringWriter();
			error.printStackTrace(new PrintWriter(trace));
			for (String line : trace.toString().split("\\R")) {
				text.append("    ").append(line).append(System.lineSeparator());
			}
		}
		try {
			Files.writeString(path, text, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch (IOException ex) {
			logger.warn("Unable to write the diagnostics to {}", path, ex);
		}
	}
}
