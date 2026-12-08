# Errors

Most mistakes in a YAML file fail the build with a `BuildException` (or a subclass) when the window is
created, with one of the messages below. Build every window in a unit test to catch them early (see
[Getting started](getting-started.md#testing)). Some mistakes are silent: they are listed at the end. To test
the GUIs by hand, the [diagnostics mode](#diagnostics-mode) writes all the errors to a file.

## Messages

| Message (start) | Cause | Fix |
|---|---|---|
| `Found a tab in line N` | a tab character | indent with spaces only |
| `Unmatched number of left and right parentheses in line N` | `JButton(name=b, text=x` without `)` | close the parenthesis |
| `Line N: " #" is not allowed inside the parentheses of the compact form` | ` #` in a value, also in double quotes (YAML comment) | use a resource key, a string literal in the layout or the full form; see [special characters](yaml.md#special-characters-in-values) |
| `X is not a recognized alias` | unknown type `X`, or a space before `(` (`JButton (name=b)`) | register the class with `addType`, add a field of that type with that name, fix the spelling or remove the space |
| `Line N: ": " (colon and space) is not allowed inside the parentheses of the compact form` | `: ` in a value, also in double quotes | use a resource key, a string literal in the layout or the full form; see [special characters](yaml.md#special-characters-in-values) |
| `Parentheses in the value of "text" are not allowed` | parentheses in a value without double quotes, or the old list syntax `(a, b)` | `text="Total (EUR)"`; lists: `[a, b]` |
| `Key/value ... from virtual constructor ... not in valid format` | an unquoted comma in a value (`text=a, b`) | `text="a, b"` |
| `JButton.colour : unable to set value ... Unable to find setter method ... The known property names for JButton are: ...` | unknown property | use a name from the list; additions are in the [reference](reference.md) |
| `Unable to process property JPanel.background : "x" is not a valid color name` | a value in the wrong format | see [property values](components.md#property-values) |
| `Unable to find method to call for name "save"` | the event method does not exist in the controller (or its superclasses as `protected`/`public`); also for `btnSave` created by the layout | add the method; check the spelling |
| `Unable to find type for prefix x for xName` | a name in the layout that is not declared and has no known prefix | declare the component before the layout, or use a [prefix](layout.md#prefixes-controls) |
| `Duplicate name "b" specified in YAML file` | two components with the same `name` | rename one |
| `Binding source path expression does not refer to a known named object: customer.name` | the source of a binding does not start with a named object | start with `this.` (the controller) or a component name: `this.customer.name` |
| `Binding target propertyName does not refer to a known named object` | the target of a binding is not a named component | use `componentName.property` |
| `bind txtName.text: the source path "customer.nmae" cannot be read` | a property of the path does not exist (also `_ON_FOCUS_LOST` written on the source instead of the target), or its class is not public | fix the spelling; make the class public; see [Binding](binding.md#what-the-source-needs) |
| `JButton(name=btnFirst) is declared after the FlowLayout: the layout must be the last child` | a component after the layout | move the layout to the end of the list |
| `validate: [txtQyt.text] is not the name of a component or named object` | a misspelled name in `validate:` | fix the name |
| `validate: no field name for [txtCode.text]` | a validation without `label`, and the component has no tooltip and no linked label | add `label: ...`, or a string literal at its left in the layout; see [Validation](validation.md#rules) |
| `The type of a field does not match the component with its name: field "cmbState" of OrderPanel is a javax.swing.JTextField, but "cmbState" in the YAML file is a javax.swing.JComboBox` | a controller field (also in a base class) has the name of a component but a type that cannot hold it | change the field type (a supertype such as `JComponent` is fine), declare the right type in the YAML (`MyCombo(name=cmbState)` for a field of a subclass), or rename one of the two |
| `"- number: 1" is in the list of children of the OrderPanel, but it is not a component` | a property written as a child (`- name: value`) | write it on the parent: `JPanel(number=1)`, or in the full form without `-`; see [YAML](yaml.md) |
| `Unable to set value on object for key: mandatry` | unknown key in `validate:` | see the [validation keys](validation.md) |
| `Validator greaterOrEqual on ...: "x" is not a named object` | the other field of a comparison does not exist | fix the name |
| `Instance factory for X returned null` / `failed` | a registered factory returned null or threw | see [Extending](extending.md#components-with-constructor-arguments) |
| `Failed to invoke method: save` | an event method threw an exception (when the user acted, not when building) | see the cause in the stack trace; [onException](events.md#exceptions-onexception) can show it to the user |

`InvalidFormatException`, `InvalidPropertyException` and `InvalidTypeException` are subclasses of
`BuildException`.

## Silent mistakes

These don't fail the build: check them in tests or by looking at the window.

- **A field whose name differs from the YAML** stays `null`: the names must be identical.
- **Misaligned columns in a `MigLayout` text layout** create extra columns and shift the cells. See
  [Columns are positions in the text](layout.md#columns-are-positions-in-the-text).
- **A missing resource key** is shown as the key itself. Use `setMarkInvalidResourceBundleKeys(true)` while
  developing. See [Internationalization](i18n.md#missing-keys).
- **Binding through a bean that is `null` when building**: the rest of the path is checked only when the
  bean is set.
- **A component declared but missing from the `MigLayout` text** is not shown. The
  [YAML validator](getting-started.md#checking-the-yaml-files-without-starting-the-application) reports it
  as a warning.
- **Binding to a bean without property change events**: the GUI writes to the bean, but changes made in
  Java are not shown. See [Binding](binding.md#what-the-source-needs).
- **Binding to `JTable.model`** is ignored (with a warning in the log).
- **Swing calls in a `@DoInBackground` method** run outside the event dispatch thread.

## Diagnostics mode

To test an application by hand (opening all its GUIs from the menus), turn on the diagnostics: the builder
writes to a file every GUI it builds and everything that went wrong, also when the application catches the
error and shows nothing. Set the path of the file, before starting the application, with the environment
variable `JAVABUILDERS_DIAGNOSTICS` or the option `-Djavabuilders.diagnostics` (the option wins), or in Java
with `Diagnostics.setFile(path)`:

```
JAVABUILDERS_DIAGNOSTICS=/tmp/gui-check.log java -jar app.jar
```

Off by default. The file is appended to, one line per event, then the stack trace (indented) for errors:

```
2026-12-07 10:15:03 START Java 21.0.7
2026-12-07 10:15:04 YAML ERROR com/example/Wrong.yml [JPanel > JButton(btnSave)]: onAction: no method "save" in Wrong
2026-12-07 10:15:04 YAML CHECK file:/opt/app/classes/: 212 files, 1 errors, 0 warnings
2026-12-07 10:15:04 OK com.example.OrdersPanel (OrdersPanel.yml)
2026-12-07 10:15:09 ERROR com.example.CustomerDialog (CustomerDialog.yml): JButton.txet : unable to set value "Save".
    JButton.txet : unable to set value "Save".
    ...
2026-12-07 10:15:12 EVENT ERROR com.example.OrdersPanel: save: java.lang.IllegalStateException: database not available
    ...
2026-12-07 10:15:15 EVENT THREAD com.example.OrdersPanel: refresh: called on the thread "worker-1", not the event dispatch thread
2026-12-07 10:15:20 WARNING com.example.MainFrame (MainFrame.yml): JButton(name=btnCancel) is declared but not in the MigLayout: it is not shown
2026-12-07 10:15:20 MISSING KEY com.example.MainFrame (MainFrame.yml): button.print
```

| Line | When |
|---|---|
| `OK` | a GUI was built: the list shows which GUIs the test opened |
| `ERROR` | a build failed; an error inside a nested build (a component that builds its own YAML) is written once |
| `EVENT ERROR` | an event method threw an exception (also a `@DoInBackground` one, and also when [onException](events.md#exceptions-onexception) catches it) |
| `EVENT THREAD` | an event method called outside the event dispatch thread: the application fired the event from another thread (e.g. it changed a model from a worker thread), so the method, and its [onException](events.md#exceptions-onexception), touch Swing from that thread; once per class and method |
| `WARNING` | a component missing from the `MigLayout` text; a binding to `JTable.model` (ignored) |
| `MISSING KEY` | with a resource bundle, a value not found in it that looks like a key (words with dots: `button.print`, not `Close`); once per key |
| `YAML ERROR`, `YAML WARNING` | a problem found by the [YAML validator](getting-started.md#checking-the-yaml-files-without-starting-the-application), in any file of the application (see below) |
| `YAML CHECK` | the end of the validation: where the files are, how many files and problems |

At the first build of a file, the diagnostics also run the YAML validator on **all** the `.yml` files of the
application, also those of the GUIs that the test does not open: the folder or the jar where the file of that
GUI is (with `-Djavabuilders.dev.src`, the source folder), with the configuration the application has set up
until then (`addType`...) and its classes. It runs once, before that build, and only with the diagnostics on.
The files of the library (e.g. its progress dialog) do not start it.

