package org.javabuilders.swing.verify;

import java.awt.Component;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.javabuilders.BuildProcess;
import org.javabuilders.Builder;
import org.javabuilders.BuilderConfig;
import org.javabuilders.BuilderPreProcessor;
import org.javabuilders.Diagnostics;
import org.javabuilders.IKeyValueConsumer;
import org.javabuilders.InvalidTypeException;
import org.javabuilders.NamedObjectProperty;
import org.javabuilders.TypeDefinition;
import org.javabuilders.annotations.Alias;
import org.javabuilders.handler.DefaultPropertyHandler;
import org.javabuilders.handler.ITypeChildrenHandler;
import org.javabuilders.handler.ITypeHandler;
import org.javabuilders.handler.ITypeHandlerFinishProcessor;
import org.javabuilders.handler.validation.PropertyValidations;
import org.javabuilders.layout.ControlConstraint;
import org.javabuilders.layout.LayoutCell;
import org.javabuilders.layout.LayoutConstraints;
import org.javabuilders.layout.mig.AbstractMigLayoutHandler;
import org.javabuilders.layout.mig.MigLayoutCommon;
import org.javabuilders.swing.SwingJavaBuilder;
import org.javabuilders.util.BuilderUtils;
import org.javabuilders.util.PropertyUtils;
import org.yaml.snakeyaml.Yaml;

/**
 * Checks YAML files without building them: nothing is created and no constructor runs (no database, no
 * services). It reports, for every file, all the problems it finds:
 * <ul>
 * <li>errors: what the builder rejects (the GUI would not open): the compact form rules, unknown types and
 * properties, properties written as children, components declared after the layout, names in the layout that are
 * neither components nor known prefixes, duplicate names, unknown names in {@code bind:} and {@code validate:},
 * unknown keys and missing field names in {@code validate:}; with the controller class, also missing event
 * methods, fields of the wrong type, bindings on a controller that is not public or without the property;</li>
 * <li>warnings: what the builder accepts in silence: components missing from the MigLayout (e.g. a GUI still
 * being written).</li>
 * </ul>
 * The controller class (if given) is only loaded and read with reflection, never instantiated. Some problems
 * are found only by building, e.g. a value that cannot be converted to the type of its property.
 */
public class YamlValidator {

	/** How serious a problem is */
	public enum Severity {
		/** the builder rejects it: the GUI does not open */
		ERROR,
		/** accepted in silence, but almost always a mistake */
		WARNING
	}

	/** A problem of a file */
	public record Problem(Severity severity, String where, String message) {
		@Override
		public String toString() {
			return severity + (where.isEmpty() ? "" : " [" + where + "]") + ": " + message.replace("\n", "\n    ");
		}
	}

	/** The problems of one file */
	public record FileResult(String file, String controller, List<Problem> problems) {
		/** @return true if there are errors */
		public boolean hasErrors() {
			return problems.stream().anyMatch(p -> p.severity() == Severity.ERROR);
		}
	}

	// the same pattern the builder uses to create components from their name in the layout (e.g. txtName)
	private static final Pattern PREFIX_NAME = Pattern.compile("([a-z]+)([A-Z0-9]+[a-zA-Z0-9]*)");
	private static final Pattern EVENT = Pattern.compile("on[A-Z].*");

	private final BuilderConfig config;

	/** Uses the configuration of SwingJavaBuilder (with the types the application registers) */
	public YamlValidator() {
		this(SwingJavaBuilder.getConfig());
	}

	public YamlValidator(BuilderConfig config) {
		this.config = config;
	}

	/**
	 * Checks all the .yml files under a folder (a source or resource folder): the controller of
	 * {@code com/example/Order.yml} is {@code com.example.Order}, of {@code Orders.Edit.yml} the inner class
	 * {@code Orders$Edit}
	 * @param root The folder
	 * @param classes Loads the controllers (without initializing them), or null to check without them
	 * @return a result for each file, in order of path
	 */
	public List<FileResult> validateFolder(Path root, ClassLoader classes) throws IOException {
		List<Path> files;
		try (Stream<Path> walk = Files.walk(root)) {
			files = walk.filter(p -> p.toString().endsWith(".yml") && Files.isRegularFile(p)).sorted().toList();
		}
		List<FileResult> results = new ArrayList<>();
		for (Path file : files) {
			String relative = root.relativize(file).toString().replace(file.getFileSystem().getSeparator(), "/");
			String className = GuiVerifier.toClassName(relative);
			Class<?> controller = null;
			if (classes != null) {
				try {
					controller = Class.forName(className, false, classes);
				} catch (ClassNotFoundException | LinkageError ex) {
					// no controller: checked without it
				}
			}
			String yaml = Files.readString(file, StandardCharsets.UTF_8);
			results.add(new FileResult(relative, controller == null ? null : controller.getName(),
					validate(yaml, relative, controller)));
		}
		return results;
	}

	/**
	 * The {@link Diagnostics.FileCheck}: checks all the .yml files where the file of the given GUI is (the folder or
	 * jar of its class; with {@code -Djavabuilders.dev.src}, the source folder) and writes the problems to the
	 * diagnostics. The GUIs of the library itself are skipped.
	 * @return false for a GUI of the library or a file that is not found, to try again at the next build
	 */
	public static boolean checkForDiagnostics(Class<?> type, String fileName) throws IOException, URISyntaxException {
		URI location = codeSource(type);
		if (location == null || location.equals(codeSource(SwingJavaBuilder.class)) || location.equals(codeSource(Builder.class))) {
			return false;
		}
		String devSource = BuilderConfig.getDevSourceFolder();
		if (devSource != null) {
			return check(Path.of(location.resolve(devSource + "/")), type);
		}
		URL url = type.getResource(fileName);
		if (url == null) {
			return false;
		}
		String name = url.toString();
		int depth = (type.getPackageName().isEmpty() ? 0 : type.getPackageName().split("\\.").length)
				+ fileName.split("/").length;
		if (name.startsWith("jar:") && name.contains("!/")) {
			Path jar = Path.of(new URI(name.substring("jar:".length(), name.indexOf("!/"))));
			try (FileSystem files = FileSystems.newFileSystem(jar)) {
				return check(files.getPath("/"), type);
			}
		}
		Path root = Path.of(url.toURI());
		for (int i = 0; i < depth; i++) {
			root = root.getParent();
		}
		return check(root, type);
	}

	private static URI codeSource(Class<?> type) throws URISyntaxException {
		java.security.CodeSource source = type.getProtectionDomain().getCodeSource();
		return source == null || source.getLocation() == null ? null : source.getLocation().toURI();
	}

	private static boolean check(Path root, Class<?> type) throws IOException {
		List<FileResult> results = new YamlValidator().validateFolder(root, type.getClassLoader());
		int errors = 0;
		int warnings = 0;
		for (FileResult result : results) {
			for (Problem problem : result.problems()) {
				boolean error = problem.severity() == Severity.ERROR;
				Diagnostics.fileProblem(result.file() + (problem.where().isEmpty() ? "" : " [" + problem.where() + "]"),
						problem.message(), error);
				if (error) {
					errors++;
				} else {
					warnings++;
				}
			}
		}
		Diagnostics.filesChecked(root.toUri() + ": " + results.size() + " files, " + errors + " errors, " + warnings + " warnings");
		return true;
	}

	/**
	 * @param yaml The content of the file
	 * @param fileName For the messages
	 * @param controller The controller class, or null: then event methods and field types are not checked, and
	 *            types known only from the fields of the controller are reported as unknown
	 * @return the problems, empty if none
	 */
	public List<Problem> validate(String yaml, String fileName, Class<?> controller) {
		return new Check(controller).run(yaml, fileName);
	}

	/** The state of the check of one file */
	private final class Check {
		private final Class<?> controller;
		private final List<Problem> problems = new ArrayList<>();
		private final BuildProcess process;
		/** names of the objects of the file, with their type */
		private final Map<String, Class<?>> names = new LinkedHashMap<>();
		/** names whose component has a label: a string literal at its left in the layout, or a toolTipText */
		private final Set<String> labelled = new HashSet<>();

		Check(Class<?> controller) {
			this.controller = controller;
			this.process = new BuildProcess(config, new Object());
			process.setCallerClass(controller == null ? Object.class : controller);
		}

		private void error(String where, String message) {
			problems.add(new Problem(Severity.ERROR, where, message));
		}

		private void warning(String where, String message) {
			problems.add(new Problem(Severity.WARNING, where, message));
		}

		private Class<?> type(String key) {
			return BuilderUtils.getClassFromAlias(process, key, null);
		}

		@SuppressWarnings("unchecked")
		List<Problem> run(String yaml, String fileName) {
			Object document;
			try {
				BuilderUtils.validateYamlContent(yaml, fileName);
				document = new Yaml().load(yaml);
				document = BuilderPreProcessor.preprocess(config, process, document, null);
			} catch (Exception ex) {
				error("", ex.getMessage());
				return problems;
			}
			if (!(document instanceof Map)) {
				error("", "The file must start with a type, e.g. JPanel:");
				return problems;
			}
			Map<String, Object> root = (Map<String, Object>) document;
			for (Map.Entry<String, Object> entry : root.entrySet()) {
				String key = entry.getKey();
				if (Builder.BIND.equals(key) || Builder.VALIDATE.equals(key)) {
					continue; // after the components, as the builder does
				}
				Object value = entry.getValue();
				if (value instanceof List) {
					Map<String, Object> content = new LinkedHashMap<>();
					content.put(Builder.CONTENT, value);
					value = content;
				}
				if (value instanceof Map) {
					node(key, key, (Map<String, Object>) value);
				}
			}
			if (root.get(Builder.BIND) instanceof Map) {
				bind((Map<String, Object>) root.get(Builder.BIND));
			}
			if (root.get(Builder.VALIDATE) instanceof Map) {
				validations((Map<String, Object>) root.get(Builder.VALIDATE));
			}
			fieldTypes();
			return problems;
		}

		/** A type with its properties and children */
		@SuppressWarnings("unchecked")
		private void node(String where, String key, Map<String, Object> data) {
			Class<?> type = type(key);
			if (type == null) {
				error(where, new InvalidTypeException(key).getMessage() + unknownTypeHint());
				return;
			}
			Object name = data.get(Builder.NAME);
			String here = name == null ? where : where + "(" + name + ")";
			if (name != null) {
				addName(here, String.valueOf(name), type);
				if (data.containsKey("toolTipText")) {
					labelled.add(String.valueOf(name));
				}
			}
			if (data.get("labelFor") != null) {
				labelFor.add(String.valueOf(data.get("labelFor")).replace("${", "").replace("}", ""));
			}
			ITypeHandler handler = TypeDefinition.getTypeHandler(config, type);
			if (handler instanceof ITypeChildrenHandler) {
				return; // the handler reads its own content (e.g. a layout)
			}
			Set<String> consumed = new HashSet<>(handler.getConsumedKeys());
			TypeDefinition definition = config.getTypeDefinition(type);
			if (definition != null) {
				ITypeHandlerFinishProcessor finish = definition.getFinishProcessor();
				if (finish instanceof IKeyValueConsumer consumer) {
					consumed.addAll(consumer.getConsumedKeys());
				}
			}
			Set<String> ignored = TypeDefinition.getIgnored(config, type);
			for (Map.Entry<String, Object> entry : data.entrySet()) {
				String child = entry.getKey();
				Object value = entry.getValue();
				// name is accepted on any object (it registers the object by name)
				if (Builder.NAME.equals(child) || consumed.contains(child) || ignored.contains(child)
						|| child.startsWith(Builder.INTERNAL_FIELD_PREFIX)) {
					continue;
				}
				Class<?> childType = type(child);
				if (childType != null && value instanceof Map) {
					node(here + " > " + child, child, (Map<String, Object>) value);
				} else if ((Builder.CONTENT.equals(child) || childType != null) && value instanceof List) {
					children(here, child, (List<Object>) value, type);
				} else {
					property(here, type, child, value);
				}
			}
		}

		/** The list of children of a container */
		@SuppressWarnings("unchecked")
		private void children(String where, String listKey, List<Object> items, Class<?> parentType) {
			Map<String, Class<?>> components = new LinkedHashMap<>(); // declared before the layout
			Set<String> placed = new HashSet<>();
			String layout = null;
			boolean migLayoutText = false;
			for (Object item : items) {
				if (!(item instanceof Map)) {
					continue;
				}
				for (Map.Entry<String, Object> entry : ((Map<String, Object>) item).entrySet()) {
					String key = entry.getKey();
					Object value = entry.getValue();
					Class<?> type = type(key);
					if (Builder.CONTENT.equals(listKey) && !(value instanceof Map) && !(value instanceof List) && type == null) {
						String parent = parentType.getSimpleName();
						error(where, "\"- " + key + ": " + value + "\" is in the list of children of the " + parent
								+ ", but it is not a component.\n  If \"" + key + "\" is a property, write it on the "
								+ parent + ": " + parent + "(" + key + "=" + value + "), or in the full form without \"-\"");
						continue;
					}
					if (type == null) {
						error(where + " > " + key, new InvalidTypeException(key).getMessage() + unknownTypeHint());
						continue;
					}
					ITypeHandler handler = TypeDefinition.getTypeHandler(config, type);
					if (handler instanceof AbstractMigLayoutHandler && value instanceof Map) {
						layout = where + " > " + key;
						migLayoutText = ((Map<String, Object>) value).get(Builder.LAYOUT) != null;
						migLayout(layout, (Map<String, Object>) value, components, placed);
						continue;
					}
					if (isLayout(type) && layout == null) {
						layout = where + " > " + key;
						continue;
					}
					if (value instanceof Map) {
						Object name = ((Map<String, Object>) value).get(Builder.NAME);
						// a component set with a method of the parent (e.g. the JMenuBar of a JFrame) is not in the layout,
						// nor are popup menus and windows
						boolean inLayout = Component.class.isAssignableFrom(type)
								&& TypeDefinition.getTypeAsMethod(config, parentType, type) == null
								&& !javax.swing.JPopupMenu.class.isAssignableFrom(type) && !java.awt.Window.class.isAssignableFrom(type);
						if (layout != null && inLayout) {
							error(where + " > " + key + (name == null ? "" : "(" + name + ")"),
									"declared after the layout: the layout must be the last child, otherwise the component "
											+ "is not added. Move the layout to the end of the list");
						}
						if (name != null && inLayout) {
							components.put(String.valueOf(name), type);
						}
						node(where + " > " + key, key, (Map<String, Object>) value);
					}
				}
			}
			if (migLayoutText) {
				for (String name : components.keySet()) {
					if (!placed.contains(name)) {
						warning(where + " > " + name, "not in the MigLayout: the component is not added to the container");
					}
				}
			}
		}

		private boolean isLayout(Class<?> type) {
			return java.awt.LayoutManager.class.isAssignableFrom(type);
		}

		/** The text of a MigLayout: every name must be a component declared before it, or be creatable */
		private void migLayout(String where, Map<String, Object> data, Map<String, Class<?>> components, Set<String> placed) {
			Object text = data.get(Builder.LAYOUT);
			if (text == null) {
				return; // only constraints
			}
			LayoutConstraints layout;
			try {
				layout = LayoutConstraints.getParsedLayoutConstraints(String.valueOf(text),
						MigLayoutCommon.DEFAULT_ROW_COLUMN_CONSTRAINT, MigLayoutCommon.DEFAULT_ROW_COLUMN_CONSTRAINT);
			} catch (Exception ex) {
				error(where, ex.getMessage());
				return;
			}
			Map<LayoutCell, String> single = new LinkedHashMap<>();
			for (LayoutCell cell : layout.getCells()) {
				for (ControlConstraint control : cell.getControls()) {
					String name = control.getControlName();
					if (cell.getControls().size() == 1) {
						single.put(cell, name);
					}
					if (name.startsWith("\"")) {
						continue; // a label created from the text
					}
					String plain = name.startsWith(Builder.PROTOTYPE_FIELD_PREFIX) ? name.substring(1) : name;
					if (components.containsKey(plain)) {
						placed.add(plain);
					} else if (name.startsWith(Builder.PROTOTYPE_FIELD_PREFIX)) {
						if (config.getPrototype(plain) == null) {
							error(where, "Unable to find prototype definition for " + plain);
						}
					} else {
						Matcher m = PREFIX_NAME.matcher(name);
						if (m.find() && m.groupCount() == 2 && config.getPrefix(m.group(1)) != null) {
							addName(where, name, config.getPrefix(m.group(1)).getType()); // created by the layout
						} else {
							error(where, "\"" + name + "\" is in the layout, but no component with this name is declared "
									+ "before the layout, and it does not start with a known prefix (txt, btn, lbl...)");
						}
					}
				}
			}
			// a string literal is the label of the component in the next cell of its row
			for (Map.Entry<LayoutCell, String> entry : single.entrySet()) {
				LayoutCell cell = entry.getKey();
				if (!entry.getValue().startsWith("\"")) {
					continue;
				}
				LayoutCell next = null;
				for (LayoutCell other : single.keySet()) {
					if (other.getRowIndex() == cell.getRowIndex() && other.getColumnIndex() > cell.getColumnIndex()
							&& (next == null || other.getColumnIndex() < next.getColumnIndex())) {
						next = other;
					}
				}
				if (next != null) {
					labelled.add(single.get(next));
				}
			}
		}

		private void addName(String where, String name, Class<?> type) {
			if (names.containsKey(name)) {
				error(where, "Duplicate name \"" + name + "\"");
			} else {
				names.put(name, type);
			}
		}

		private void property(String where, Class<?> type, String key, Object value) {
			if (TypeDefinition.getPropertyHandler(config, type, key) instanceof DefaultPropertyHandler) {
				Set<String> properties = PropertyUtils.getPropertyNames(type);
				String lower = key.isEmpty() ? key : Character.toLowerCase(key.charAt(0)) + key.substring(1);
				if (!properties.contains(key) && !lower.equals(key) && properties.contains(lower)) {
					// the builder calls the setter anyway (set + capitalized name), but the handlers of the
					// property are skipped (e.g. text is not translated with the resource bundle)
					warning(where, "Property \"" + key + "\" of " + type.getSimpleName() + ": write \"" + lower
							+ "\"; with the capital letter it is set as is, without its handler (e.g. translation)");
				} else if (!properties.contains(key)) {
					error(where, "Unknown property \"" + key + "\" of " + type.getSimpleName());
				}
				return;
			}
			if (controller != null && EVENT.matcher(key).matches()) {
				Collection<?> methods = value instanceof List<?> list ? list : Collections.singletonList(value);
				for (Object method : methods) {
					String name = String.valueOf(method);
					if (!config.getCustomCommands().containsKey(name) && !hasMethod(name)) {
						error(where, key + ": no method \"" + name + "\" in " + controller.getSimpleName());
					}
				}
			}
		}

		/** The same methods the builder looks for: by name or @Alias, with up to 2 parameters */
		private boolean hasMethod(String name) {
			for (Method method : BuilderUtils.getAllMethods(controller)) {
				if (method.getParameterCount() <= 2) {
					Alias alias = method.getAnnotation(Alias.class);
					if (alias != null ? alias.value().equals(name) : method.getName().equals(name)) {
						return true;
					}
				}
			}
			return false;
		}

		@SuppressWarnings("unchecked")
		private void bind(Map<String, Object> data) {
			Object content = data.get(Builder.CONTENT);
			if (!(content instanceof List)) {
				return;
			}
			for (Object item : (List<Object>) content) {
				if (!(item instanceof Map)) {
					error("bind", "Binding definition in invalid format: " + item);
					continue;
				}
				for (Map.Entry<String, Object> entry : ((Map<String, Object>) item).entrySet()) {
					String target = entry.getKey();
					Object expression = entry.getValue();
					String source = expression instanceof List<?> list && !list.isEmpty() ? String.valueOf(list.get(0))
							: String.valueOf(expression);
					for (NamedObjectProperty property : BuilderUtils.getParsedPropertyExpression(source)) {
						if (!isNamed(property.getName())) {
							error("bind > " + target, "Binding source path expression does not refer to a known named object: " + property + unknownFieldHint());
						}
					}
					thisPath(target, source);
					List<NamedObjectProperty> targets = BuilderUtils.getParsedPropertyExpression(target);
					if (targets.size() == 1 && !isNamed(targets.get(0).getName())) {
						error("bind > " + target, "Binding target propertyName does not refer to a known named object: " + targets.get(0) + unknownFieldHint());
					}
				}
			}
		}

		/**
		 * A source path on the controller (this.customer.name): the controller class must be public and have the
		 * first property. The rest of the path depends on the objects: the builder checks it.
		 */
		private void thisPath(String target, String source) {
			if (controller == null || source.contains("${") || !source.startsWith(Builder.THIS + ".")) {
				return;
			}
			String first = source.substring(Builder.THIS.length() + 1).split("\\.")[0];
			try {
				for (java.beans.PropertyDescriptor property : java.beans.Introspector.getBeanInfo(controller).getPropertyDescriptors()) {
					if (property.getName().equals(first) && property.getReadMethod() != null) {
						// Beans Binding reads the getter of a public class or interface (only the modifiers of the
						// class itself count: a public class nested in a non-public one is fine)
						if (!declaredPublic(controller, property.getReadMethod())) {
							error("bind > " + target, "the controller class " + controller.getName()
									+ " is not public: Beans Binding cannot read " + source);
						}
						return;
					}
				}
			} catch (java.beans.IntrospectionException ex) {
				return;
			}
			error("bind > " + target, controller.getSimpleName() + " has no readable property \"" + first
					+ "\" (a public get" + Character.toUpperCase(first.charAt(0)) + first.substring(1) + "() method): "
					+ source + " cannot be read");
		}

		/** A public class or interface of the hierarchy of the type declares the method */
		private static boolean declaredPublic(Class<?> type, java.lang.reflect.Method method) {
			if (type == null) {
				return false;
			}
			if (java.lang.reflect.Modifier.isPublic(type.getModifiers())) {
				try {
					type.getDeclaredMethod(method.getName(), method.getParameterTypes());
					return true;
				} catch (NoSuchMethodException ex) {
					// look in the super types
				}
			}
			for (Class<?> i : type.getInterfaces()) {
				if (declaredPublic(i, method)) {
					return true;
				}
			}
			return declaredPublic(type.getSuperclass(), method);
		}

		/**
		 * A name of the file, "this", or a field of the controller: the builder finds a field too (BuildResult.get),
		 * if its value is not null at build time, which only the builder can check
		 */
		private boolean isNamed(String name) {
			return Builder.THIS.equals(name) || names.containsKey(name)
					|| (controller != null && BuilderUtils.getAllFields(controller).containsKey(name));
		}

		@SuppressWarnings("unchecked")
		private void validations(Map<String, Object> data) {
			Object content = data.get(Builder.CONTENT);
			if (!(content instanceof List)) {
				return;
			}
			Set<String> keys = PropertyUtils.getPropertyNames(PropertyValidations.class);
			for (Object item : (List<Object>) content) {
				if (!(item instanceof Map)) {
					error("validate", "Unable to parse validator data: " + item);
					continue;
				}
				for (Map.Entry<String, Object> entry : ((Map<String, Object>) item).entrySet()) {
					String where = "validate > " + entry.getKey();
					String name = BuilderUtils.getParsedProperty(entry.getKey()).getName();
					Map<String, Object> rules = entry.getValue() instanceof Map ? (Map<String, Object>) entry.getValue()
							: Collections.emptyMap();
					for (String key : rules.keySet()) {
						if (!keys.contains(key)) {
							error(where, "Unknown key \"" + key + "\"");
						}
					}
					if (!isNamed(name)) {
						error(where, "\"" + name + "\" is not the name of a component or named object: the validation "
								+ "would never run" + unknownFieldHint());
					} else if (rules.get("label") == null && !labelled.contains(name) && !hasLabelFor(name)) {
						error(where, "no field name for the messages: add a label (" + entry.getKey()
								+ ": {label: Code, ...}), or put a label at its left in the layout (\"Code:\"  " + name
								+ "), or give it a toolTipText");
					}
				}
			}
		}

		/** A JLabel with labelFor names the component: the validator uses it, don't report a missing label */
		private boolean hasLabelFor(String name) {
			return labelFor.contains(name);
		}

		private final Set<String> labelFor = new HashSet<>();

		/** Fields of the controller with the name of a component and an incompatible type */
		private void fieldTypes() {
			if (controller == null) {
				return;
			}
			Map<String, Field> fields = BuilderUtils.getAllFields(controller);
			for (Map.Entry<String, Class<?>> entry : names.entrySet()) {
				Field field = fields.get(entry.getKey());
				if (field != null && !field.getType().isPrimitive() && !field.getType().isAssignableFrom(entry.getValue())) {
					error(entry.getKey(), "The field " + controller.getSimpleName() + "." + field.getName() + " is a "
							+ field.getType().getSimpleName() + ", but the component with its name is a "
							+ entry.getValue().getSimpleName());
				}
			}
		}

		/** A name can be a field of the controller: without the class it is unknown (e.g. an orphan file) */
		private String unknownFieldHint() {
			return controller == null ? " (no controller class: its fields are unknown)" : "";
		}

		private String unknownTypeHint() {
			return controller == null ? " (without the controller class, types known only from its fields are not found)" : "";
		}
	}

	/** The problems of a list of results, as text */
	public static String report(List<FileResult> results) {
		StringBuilder b = new StringBuilder();
		int errors = 0;
		int warnings = 0;
		for (FileResult result : results) {
			if (result.problems().isEmpty()) {
				continue;
			}
			b.append(result.file());
			if (result.controller() == null) {
				b.append(" (no controller class)");
			}
			b.append('\n');
			for (Problem problem : result.problems()) {
				b.append("  ").append(problem.toString().replace("\n", "\n  ")).append('\n');
				if (problem.severity() == Severity.ERROR) {
					errors++;
				} else {
					warnings++;
				}
			}
		}
		b.append(results.size()).append(" files, ").append(errors).append(" errors, ").append(warnings).append(" warnings\n");
		return b.toString();
	}
}
