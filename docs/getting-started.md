# Getting started

javabuilders-z builds Swing user interfaces from YAML files. Each window or panel is made of two files
with the same name in the same package:

- `CustomerDialog.yml`: what the GUI contains: components, their properties, layout, data binding,
  validation, and which Java methods the events call. No code.
- `CustomerDialog.java`: the controller: a class (usually extending the Swing class it builds) with the
  event methods and the logic. All the code is here.

```
src/main/java/com/example/CustomerDialog.java
src/main/resources/com/example/CustomerDialog.yml    (or next to the .java file, if the build copies it)
```

## Dependency

Requires Java 21 or later.

```groovy
repositories {
    maven { url 'https://jitpack.io' }
}
dependencies {
    implementation 'com.github.fedxyz.javabuilders-z:javabuilder-z-swing:<version>'
}
```

See the [README](../README.md) to use a local build instead of jitpack.

## A first panel

`HelloPanel.yml`:

<!-- include: swing/swing-core/src/test/resources/org/javabuilders/swing/docs/examples/HelloPanel.yml -->
```yaml
JPanel:
    - JTextField(name=txtName, columns=20)
    - JButton(name=btnGreet, text=Greet, onAction=greet)
    - JLabel(name=lblGreeting)
    - MigLayout: |
        [pref]     [grow]
        "Name:"    txtName
        btnGreet   lblGreeting
```

`HelloPanel.java`:

<!-- include: swing/swing-core/src/test/java/org/javabuilders/swing/docs/examples/HelloPanel.java -->
```java
package org.javabuilders.swing.docs.examples;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import org.javabuilders.swing.SwingJavaBuilder;

public class HelloPanel extends JPanel {

	// set by the build: same name as in the YAML file
	private JTextField txtName;
	private JLabel lblGreeting;

	public HelloPanel() {
		SwingJavaBuilder.build(this);
	}

	// called by onAction=greet
	private void greet() {
		lblGreeting.setText("Hello, " + txtName.getText());
	}
}
```

What happens in `SwingJavaBuilder.build(this)`:

1. The library reads `HelloPanel.yml` from the same package as the class.
2. The root entry `JPanel` is the object passed to `build()` (`this`), because its class is a `JPanel`.
   Every other entry creates a new component: `JTextField(name=txtName, columns=20)` calls
   `new JTextField()`, `setName("txtName")` and `setColumns(20)`.
3. Each component with a `name` is assigned to the field of the controller with the same name and a
   compatible type, even if private: here `txtName` and `lblGreeting`.
4. `onAction=greet` adds an action listener that calls the private method `greet()`.
5. The `MigLayout` entry lays out the components, by name. `"Name:"` creates a `JLabel`.
   See [Layout](layout.md).

The build checks everything at once: an unknown type, a property without a setter, an event method that
does not exist or a layout that refers to an unknown name are a `BuildException` at build time, not when
the user clicks. See [Errors](errors.md).

## Rules worth knowing from the start

- **Names connect everything.** The `name` of a component is used by the fields of the controller, the
  layout, the `bind:` and `validate:` sections and the events. Keep it identical everywhere.
- **A field with the name of a component must be able to hold it**: the same type or a supertype
  (`JComponent`, `JTextComponent`...). An incompatible type is an error when building. A field whose
  name differs from the YAML stays `null`.
- **Build in the constructor.** Fields that the YAML needs (e.g. a bean bound in `bind:`) must be set
  before calling `build()`; fields set by the build can be used right after it.
- **The YAML file must be on the classpath** next to the compiled class. With Gradle or Maven put it in
  `src/main/resources` with the same package path, or add `src/main/java` to the resources.
- **Event methods can be private** and can have no parameters. See [Events](events.md).

## YAML for the structure, Java for the logic

The YAML file declares what the GUI is: components, layout, binding, validation, which method each event
calls. Everything that computes or decides is Java code in the controller: filters, calculations, calls to
services, enabling and disabling components. There is no expression language in the YAML file beyond the
`${...}` of data binding.

For example, a search field that filters a table: the YAML declares the field and its event,

```yaml
- JTextField(name=txtSearch, onKeyReleased=filter)
```

and the controller does the filtering with standard Swing:

```java
private void filter() {
    String text = txtSearch.getText().trim();
    sorter.setRowFilter(text.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(text)));
}
```

(`sorter` is a `TableRowSorter` set on the table after `build()`; with a `List` of beans,
`list.stream().filter(...)` and a model update work as well.)

## The BuildResult

`build()` returns a `BuildResult`, which you usually keep in a field:

```java
private final BuildResult result;

public CustomerDialog(Frame owner, Customer customer) {
    super(owner);
    this.customer = customer;
    result = SwingJavaBuilder.build(this);
}
```

- `result.get("txtName")`: any named object (also those without a field).
- `result.validate()`: runs the validations of the `validate:` section and shows the errors.
  `result.getValidationMessages()` returns them without showing anything. See [Validation](validation.md).
- `result.getBindingContext()`: the Beans Binding `BindingGroup` of the `bind:` section.

## Other ways to find the YAML file

- **Inner classes**: for `public static class Customers.EditPanel`, the file is `Customers.EditPanel.yml`.
- **`@BuildFile`** on the class chooses the file: a path relative to the package
  (`@BuildFile("Common.yml")`) or absolute in the classpath (`@BuildFile("/com/example/Common.yml")`).
  Useful to share one YAML file between several classes.
- **From a string**: `SwingJavaBuilder.build(this, yamlText)` builds from YAML text instead of a file.

## Development mode: edit the YAML while the application runs

Start the application with the system property `javabuilders.dev.src` pointing to the folder of the `.yml`
sources:

```
-Djavabuilders.dev.src=/home/me/project/src/main/resources
```

Each `.yml` file is then read from that folder (same package path) **every time a window or panel is built**:
change the file, close and reopen the window, and the new version is used, without restarting the application.

- An absolute path is the simplest. A relative path is resolved from the folder of the compiled classes (with
  Gradle, `build/classes/java/main`: `../../../../src/main/resources`).
- The property is read once, at startup.
- It does not apply to the library's own windows (classes in the `org.javabuilders` packages).
- Don't use it in production: the files must be in that folder.

## Testing

A GUI built this way is easy to test: constructing it builds it, and every error in the YAML file
fails the build. A unit test that only creates the object already checks names, types, properties,
events and layout:

```java
@Test
public void customerDialogBuilds() {
    new CustomerDialog(null, new Customer());
}
```

Windows (`JFrame`, `JDialog`) need a display (on a server, e.g. `xvfb-run`); panels don't, unless they
contain windows.

### Checking all the GUIs at once

`GuiVerifier` builds the controller of every `.yml` file of a package (and its subpackages), without showing
any window, and reports all the problems together:

```java
@Test
public void allGuisBuild() {
    MyApplication.configureBuilder();     // the same configuration as main(): bundles, addType, globals...
    new GuiVerifier()
        .factory(OrdersPanel.class, () -> new OrdersPanel(fakeService))   // constructors with arguments
        .verifyPackage("com.example")
        .assertNoProblems();              // fails with the list of every GUI that does not build
}
```

- The controller of `Order.yml` is the class `Order` of the same package; `Orders.Edit.yml` is the inner class
  `Orders.Edit`.
- Controllers without a no-argument constructor and no factory are listed as skipped, as are `.yml` files
  without a class (e.g. used with `@BuildFile`) and, without a display, windows.
- The windows created while checking are disposed.

From the command line, with the application on the classpath (exit code 1 if there are problems; useful to
check a GUI just written, e.g. by an agent):

```
java -cp <classpath> org.javabuilders.swing.verify.GuiVerifier --setup com.example.MyApplication.configureBuilder com.example
```

### Checking the YAML files without starting the application

When the GUIs can't be built in a test (their constructors need the database or other services), the
`.yml` files can be checked without building them: `YamlValidator` creates nothing and runs no constructor.
The controller classes, if available, are only loaded and read with reflection (not even their static
initializers run). For every file it reports all the problems:

- **errors**, the GUI would not open: the compact form rules, unknown types and properties, properties written
  as children, components declared after the layout, names in the MigLayout text that are neither components
  declared before the layout nor known prefixes, duplicate names, unknown names in `bind:` and `validate:`,
  unknown keys and missing field names in `validate:`; with the controller class, also missing event methods,
  fields of the wrong type, and bindings from a controller that is not public or has no such property;
- **warnings**, accepted by the builder: components missing from the MigLayout (e.g. a GUI still being
  written); properties written with a capital letter (`Text=Save`): the builder calls the setter, but skips the
  handler of the property, so the text is not translated with the resource bundle. Write `text=Save`.

In `bind:` a source can also start with a field of the controller (e.g. a bean set in the constructor
before the build): with the controller class, the validator accepts it. The builder also needs its value not
to be null at build time. Without the controller class (e.g. a `.yml` file left after its class was deleted)
the field is unknown: the error ends with `(no controller class: its fields are unknown)`.

Some problems appear only when building, e.g. a value that cannot be converted to the type of its property: the
validator does not replace opening the GUIs.

From the command line, with [JBang](https://www.jbang.dev/). The script uses the released library from jitpack;
to try a local build, publish it (`./gradlew publishToMavenLocal`) and set its version in the `//DEPS` line:

```
jbang tools/yaml-validator/ValidateYaml.java \
    --classpath "build/classes/java/main:lib/*" \
    --setup com.example.startup.BuilderSetup.load \
    src/main/java
```

- the folders are source or resource folders: `com/example/Order.yml` is checked with the class
  `com.example.Order` (`Orders.Edit.yml` with the inner class `Orders.Edit`);
- `--classpath`: the compiled classes and the jars of the application (`:` on Linux/macOS, `;` on Windows;
  `lib/*` for all the jars of a folder). Without it, event methods and field types are not checked;
- `--setup`: the method that configures the builder at startup (`addType`, global variables...): a static
  method, or a method of a class with a constructor without arguments, even private;
- `--errors`: only the errors. Exit code 1 if there are errors.

In Java: `new YamlValidator().validateFolder(Path.of("src/main/java"), classLoader)` and
`YamlValidator.report(results)`.

## Next

- [YAML syntax](yaml.md): the compact `Type(property=value)` form and its limits.
- [Layout](layout.md): the MigLayout text layout.
- [Components](components.md): frames, dialogs, menus, tables, borders, colors, fonts, icons.
- [Complete examples](examples/README.md).
