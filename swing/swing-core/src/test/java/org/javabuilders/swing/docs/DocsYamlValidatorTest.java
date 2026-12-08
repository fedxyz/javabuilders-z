package org.javabuilders.swing.docs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.awt.GraphicsEnvironment;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.ListResourceBundle;
import java.util.ResourceBundle;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextField;

import org.javabuilders.BuildException;
import org.javabuilders.Builder;
import org.javabuilders.swing.SwingJavaBuilder;
import org.javabuilders.swing.verify.GuiVerifier;
import org.javabuilders.swing.verify.YamlValidator;
import org.javabuilders.swing.verify.YamlValidator.FileResult;
import org.javabuilders.swing.verify.YamlValidator.Problem;
import org.javabuilders.swing.verify.YamlValidator.Severity;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks the YAML validator of docs/getting-started.md. Every error must be an error of the builder too (the GUI
 * would not open), every warning something the builder accepts: each case is also built for real.
 */
class DocsYamlValidatorTest {

	/** A controller */
	public static class Form extends JPanel {
		private void save() {
		}
	}

	/** A controller with an onException method */
	public static class CatchingForm extends JPanel {
		private void save() {
		}

		private void saveFailed(Exception e) {
		}
	}

	/** A controller that is not public: Beans Binding cannot read it */
	static class HiddenForm extends JPanel {
		public String getCode() {
			return "hidden";
		}
	}

	/** A controller with a field of the wrong type for the component with its name */
	public static class WrongField extends JPanel {
		private JButton txtName;
	}

	/** A bean for bindings, public with getters and setters */
	public static class Person {
		private String surname = "Rossi";

		public String getSurname() {
			return surname;
		}

		public void setSurname(String surname) {
			this.surname = surname;
		}
	}

	/** A controller with a field, not a component, set before the build: a named object for bind: */
	public static class PersonForm extends JPanel {
		private final Person person = new Person();
	}

	/** The same field, still null when the build runs */
	public static class LatePersonForm extends JPanel {
		private Person person;
	}

	private final YamlValidator validator = new YamlValidator();

	private List<Problem> problems(String yaml, Class<?> controller) {
		return validator.validate(yaml, "Test.yml", controller);
	}

	private static Object instance(Class<?> controller) throws Exception {
		return controller == null ? new JPanel() : controller.getDeclaredConstructor().newInstance();
	}

	/** The validator reports an error with this text, and the builder rejects the file */
	private void error(String yaml, Class<?> controller, String message) throws Exception {
		List<Problem> problems = problems(yaml, controller);
		assertThat(problems).as(yaml).anySatisfy(p -> {
			assertThat(p.severity()).isEqualTo(Severity.ERROR);
			assertThat(p.message()).contains(message);
		});
		if (!GraphicsEnvironment.isHeadless()) {
			Object caller = instance(controller);
			assertThatCode(() -> Builder.buildFromString(SwingJavaBuilder.getConfig(), caller, yaml)).as(yaml)
				.isInstanceOf(Exception.class);
		}
	}

	/** The validator reports only a warning with this text, and the builder accepts the file */
	private void warning(String yaml, Class<?> controller, String message) throws Exception {
		List<Problem> problems = problems(yaml, controller);
		assertThat(problems).as(yaml).singleElement().satisfies(p -> {
			assertThat(p.severity()).isEqualTo(Severity.WARNING);
			assertThat(p.message()).contains(message);
		});
		if (!GraphicsEnvironment.isHeadless()) {
			Builder.buildFromString(SwingJavaBuilder.getConfig(), instance(controller), yaml);
		}
	}

	@Test
	void validFile() throws Exception {
		String yaml = """
			JPanel:
			    - JTextField(name=txtName)
			    - JButton(name=btnSave, text=Save, onAction=[$validate, save])
			    - MigLayout: |
			        "Name:"   txtName
			        "Code:"   txtCode
			                  btnSave
			bind:
			    - txtName.text: txtCode.text
			validate:
			    - txtName.text: {mandatory: true}
			    - txtCode.text: {label: Code, maxLength: 5}
			""";
		assertThat(problems(yaml, Form.class)).isEmpty();
		if (!GraphicsEnvironment.isHeadless()) {
			Builder.buildFromString(SwingJavaBuilder.getConfig(), new Form(), yaml);
		}
	}

	@Test
	void onException() {
		assertThat(problems("JPanel:\n    - JButton(name=btnSave, onAction=save, onException=saveFailed)\n"
				+ "    - MigLayout: |\n        btnSave\n", CatchingForm.class)).isEmpty();
	}

	@Test
	void errors() throws Exception {
		error("JPanel:\n    - JButton(name=btnSave, text=Save: now)\n", null, "\": \"");
		error("JPanel:\n    - JBoton(name=btnSave)\n", null, "JBoton");
		error("JPanel:\n    - JTextField(name=txtName, colums=5)\n", null, "Unknown property \"colums\" of JTextField");
		error("JPanel:\n    - JTextField(name=txtName)\n    - columns: 5\n", null, "but it is not a component");
		error("JPanel:\n    - JTextField(name=name1)\n    - MigLayout: |\n        name1 other\n", null,
				"\"other\" is in the layout, but no component with this name is declared");
		error("JPanel:\n    - JTextField(name=txtName)\n    - JTextField(name=txtName)\n", null, "Duplicate name \"txtName\"");
		error("JPanel:\n    - JTextField(name=txtName)\nbind:\n    - txtMissing.text: txtName.text\n", null,
				"does not refer to a known named object: txtMissing.text");
		error("JPanel:\n    - JTextField(name=txtName)\nvalidate:\n    - txtName.text: {label: Name, mandator: true}\n", null,
				"Unknown key \"mandator\"");
		error("JPanel:\n    - JTextField(name=txtName)\nvalidate:\n    - txtName.text: {mandatory: true}\n", null,
				"no field name for the messages");
		error("JPanel:\n    - JButton(name=btnDelete, onAction=delete)\n", Form.class, "onAction: no method \"delete\" in Form");
		error("JPanel:\n    - JButton(name=btnSave, onAction=save, onException=saveFailed)\n", Form.class,
				"onException: no method \"saveFailed\" in Form");
		error("JPanel:\n    - FlowLayout()\n    - JTextField(name=txtName)\n", null, "declared after the layout");
		error("JPanel:\n    - JTextField(name=txtName)\nvalidate:\n    - txtMissing.text: {label: Code, mandatory: true}\n",
				null, "\"txtMissing\" is not the name of a component or named object");
		error("JPanel:\n    - JTextField(name=txtName)\nbind:\n    - txtName.text: this.nmae\n", Form.class,
				"Form has no readable property \"nmae\"");
		error("JPanel:\n    - JTextField(name=txtName)\nbind:\n    - txtName.text: this.code\n", HiddenForm.class,
				"is not public");
		error("JPanel:\n    - JTextField(name=txtName)\n", WrongField.class,
				"The field WrongField.txtName is a JButton, but the component with its name is a JTextField");
	}

	@Test
	void warnings() throws Exception {
		warning("JPanel:\n    - JTextField(name=txtName)\n    - JTextField(name=txtOther)\n    - MigLayout: |\n        txtName\n",
				null, "not in the MigLayout");
		warning("JPanel:\n    - JButton(name=btnSave, Text=Save)\n", null,
				"Property \"Text\" of JButton: write \"text\"");
	}

	@Test
	void capitalizedPropertyIsSetWithoutItsHandler() {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
		ResourceBundle bundle = new ListResourceBundle() {
			@Override
			protected Object[][] getContents() {
				return new Object[][] { { "save", "Salva" } };
			}
		};
		JPanel lower = new JPanel();
		Builder.buildFromString(SwingJavaBuilder.getConfig(), lower, "JPanel:\n    - JButton(name=btnSave, text=save)\n", bundle);
		JPanel upper = new JPanel();
		Builder.buildFromString(SwingJavaBuilder.getConfig(), upper, "JPanel:\n    - JButton(name=btnSave, Text=save)\n", bundle);

		assertThat(((JButton) lower.getComponent(0)).getText()).isEqualTo("Salva");
		assertThat(((JButton) upper.getComponent(0)).getText()).as("not translated").isEqualTo("save");
	}

	@Test
	void controllerFieldsAreNamedObjects() throws Exception {
		String yaml = """
			JPanel:
			    - JTextField(name=txtSurname)
			bind:
			    - txtSurname.text: person.surname
			""";
		assertThat(problems(yaml, PersonForm.class)).isEmpty();
		assertThat(problems(yaml, null)).as("without the controller class the field is unknown")
			.singleElement().satisfies(p -> assertThat(p.message()).contains("known named object: person.surname")
				.endsWith("(no controller class: its fields are unknown)"));
		if (!GraphicsEnvironment.isHeadless()) {
			PersonForm form = new PersonForm();
			Builder.buildFromString(SwingJavaBuilder.getConfig(), form, yaml);
			assertThat(((JTextField) form.getComponent(0)).getText()).isEqualTo("Rossi");
			assertThat(problems(yaml, LatePersonForm.class)).as("the validator cannot know the value").isEmpty();
			assertThatExceptionOfType(BuildException.class)
				.isThrownBy(() -> Builder.buildFromString(SwingJavaBuilder.getConfig(), new LatePersonForm(), yaml))
				.withMessageContaining("known named object: person.surname");
			assertThat(problems(yaml.replace("person.surname", "persn.surname"), PersonForm.class)).singleElement()
				.satisfies(p -> assertThat(p.message()).as("with the controller class, no hint")
					.endsWith("known named object: persn.surname"));
		}
	}

	@Test
	void everyProblemOfAFile() {
		String yaml = """
			JPanel:
			    - JTextField(name=txtName, colums=5)
			    - JButton(name=btnSave, onAction=delete)
			    - MigLayout: |
			        txtName other btnSave
			""";
		assertThat(problems(yaml, Form.class)).extracting(Problem::message).hasSize(3)
			.anySatisfy(m -> assertThat(m).contains("colums"))
			.anySatisfy(m -> assertThat(m).contains("no method \"delete\""))
			.anySatisfy(m -> assertThat(m).contains("\"other\" is in the layout"));
	}

	@Test
	void withoutTheControllerEventMethodsAreNotChecked() {
		assertThat(problems("JPanel:\n    - JButton(name=btnDelete, onAction=delete)\n", null)).isEmpty();
	}

	@Test
	void folderWithControllersNeverInitialized(@TempDir Path root) throws Exception {
		// the controller of com/example/verify/StaticInitPanel.yml cannot even be initialized (static database
		// connection): the validator only reads it
		Path file = root.resolve("com/example/verify/StaticInitPanel.yml");
		Files.createDirectories(file.getParent());
		Files.writeString(file, "JPanel:\n    - JButton(name=btnSave, onAction=save)\n    - JButton(name=btnNew, onAction=create)\n",
				StandardCharsets.UTF_8);
		Files.writeString(root.resolve("com/example/verify/Orphan.yml"), "JPanel:\n    - JBoton(name=btnSave)\n",
				StandardCharsets.UTF_8);

		List<FileResult> results = validator.validateFolder(root, getClass().getClassLoader());

		assertThat(results).extracting(FileResult::file).containsExactly("com/example/verify/Orphan.yml",
				"com/example/verify/StaticInitPanel.yml");
		assertThat(results.get(0).controller()).isNull();
		assertThat(results.get(1).controller()).isEqualTo("com.example.verify.StaticInitPanel");
		assertThat(results.get(1).problems()).singleElement()
			.satisfies(p -> assertThat(p.message()).contains("no method \"create\""));
		assertThat(YamlValidator.report(results)).contains("com/example/verify/Orphan.yml (no controller class)")
			.contains("2 files, 2 errors, 0 warnings");
		assertThatExceptionOfType(ExceptionInInitializerError.class)
			.as("the class really cannot be initialized")
			.isThrownBy(() -> Class.forName("com.example.verify.StaticInitPanel", true, getClass().getClassLoader()));
	}

	/**
	 * Every .yml of the tests with a controller that can be built: the validator finds no error in the files that
	 * build, and an error in each file that does not build
	 */
	@Test
	void sameResultAsTheBuilder() throws Exception {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
		List<FileResult> results = validator.validateFolder(Path.of("build/resources/test"), getClass().getClassLoader());
		int compared = 0;
		for (FileResult result : results) {
			if (result.controller() == null) {
				continue;
			}
			GuiVerifier.Report build = new GuiVerifier().verify(Class.forName(result.controller()));
			if (!build.getSkipped().isEmpty()) {
				continue; // no constructor without arguments
			}
			compared++;
			assertThat(result.hasErrors()).as(result.file() + " " + result.problems() + " " + build.getProblems())
				.isEqualTo(!build.isOk());
		}
		assertThat(compared).isGreaterThanOrEqualTo(20);
	}

	/** Runs tools/yaml-validator/ValidateYaml.java with the Java source launcher (as JBang does, without it) */
	private static String[] commandLine(String... args) throws Exception {
		List<String> command = new java.util.ArrayList<>(List.of(
				Path.of(System.getProperty("java.home"), "bin", "java").toString(),
				"-cp", System.getProperty("java.class.path"),
				Path.of("../../tools/yaml-validator/ValidateYaml.java").toString()));
		command.addAll(List.of(args));
		Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
		String out = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
		return new String[] { String.valueOf(process.waitFor()), out };
	}

	@Test
	void commandLine(@TempDir Path root) throws Exception {
		Path file = root.resolve("com/example/verify/StaticInitPanel.yml");
		Files.createDirectories(file.getParent());
		Files.writeString(file, "JPanel:\n    - CustomField(name=txtCode, pattern=AB99)\n    - JButton(name=btnSave, onAction=save)\n"
				+ "    - MigLayout: |\n        txtCode btnSave\n", StandardCharsets.UTF_8);
		String classes = Path.of("build/classes/java/test").toAbsolutePath().toString();

		String[] withSetup = commandLine("--classpath", classes, "--setup", "com.example.verify.StartupSetup.load", root.toString());
		assertThat(withSetup[1]).contains("1 files, 0 errors, 0 warnings");
		assertThat(withSetup[0]).isEqualTo("0");

		String[] withoutSetup = commandLine("--classpath", classes, root.toString());
		assertThat(withoutSetup[1]).contains("CustomField").contains("1 errors");
		assertThat(withoutSetup[0]).isEqualTo("1");

		assertThat(commandLine("--wrong")[0]).isEqualTo("2");
	}
}
