# Errors

Most mistakes in a YAML file fail the build with a `BuildException` (or a subclass) when the window is
created, with one of the messages below. Build every window in a unit test to catch them early (see
[Getting started](getting-started.md#testing)). Some mistakes are silent: they are listed at the end.

## Messages

| Message (start) | Cause | Fix |
|---|---|---|
| `Found a tab in line N` | a tab character | indent with spaces only |
| `Unmatched number of left and right parentheses in line N` | `JButton(name=b, text=x` without `)`, or ` #` inside the parentheses (YAML comment) | close the parenthesis; see [special characters](yaml.md#special-characters-in-values) |
| `X is not a recognized alias` | unknown type `X`, or a space before `(` (`JButton (name=b)`) | register the class with `addType`, add a field of that type with that name, fix the spelling or remove the space |
| `content.JLabel(name=l, text=Name : unable to set value` | `: ` (colon and space) inside the compact form | use a resource key, a string literal in the layout or the full form; see [special characters](yaml.md#special-characters-in-values) |
| `Key/value ... from virtual constructor ... not in valid format` | an unquoted comma in a value (`text=a, b`) | `text="a, b"` |
| `JButton.colour : unable to set value ... Unable to find setter method ... The known property names for JButton are: ...` | unknown property | use a name from the list; additions are in the [reference](reference.md) |
| `Unable to process property JPanel.background : "x" is not a valid color name` | a value in the wrong format | see [property values](components.md#property-values) |
| `Unable to find method to call for name "save"` | the event method does not exist in the controller (or its superclasses as `protected`/`public`); also for `btnSave` created by the layout | add the method; check the spelling |
| `Unable to find type for prefix x for xName` | a name in the layout that is not declared and has no known prefix | declare the component before the layout, or use a [prefix](layout.md#prefixes-controls) |
| `Duplicate name "b" specified in YAML file` | two components with the same `name` | rename one |
| `Binding source path expression does not refer to a known named object: customer.name` | the source of a binding does not start with a named object | start with `this.` (the controller) or a component name: `this.customer.name` |
| `Binding target propertyName does not refer to a known named object` | the target of a binding is not a named component | use `componentName.property` |
| `Unable to set value on object for key: mandatry` | unknown key in `validate:` | see the [validation keys](validation.md) |
| `Validator greaterOrEqual on ...: "x" is not a named object` | the other field of a comparison does not exist | fix the name |
| `Instance factory for X returned null` / `failed` | a registered factory returned null or threw | see [Extending](extending.md#components-with-constructor-arguments) |
| `Failed to invoke method: save` | an event method threw an exception (when the user acted, not when building) | see the cause in the stack trace |

`InvalidFormatException`, `InvalidPropertyException` and `InvalidTypeException` are subclasses of
`BuildException`.

## Silent mistakes

These don't fail the build: check them in tests or by looking at the window.

- **A field with the right name but an incompatible type stays `null`.** E.g. `private JLabel txtName;` for
  a `JTextField(name=txtName)`. Same for a field whose name differs from the YAML.
- **Misaligned columns in a `MigLayout` text layout** create extra columns and shift the cells. See
  [Columns are positions in the text](layout.md#columns-are-positions-in-the-text).
- **A missing resource key** is shown as the key itself. Use `setMarkInvalidResourceBundleKeys(true)` while
  developing. See [Internationalization](i18n.md#missing-keys).
- **Parentheses in a compact value without double quotes become brackets**: `text=Total (EUR)` shows
  `Total [EUR]`. Write `text="Total (EUR)"`.
- **` #` inside double quotes in a compact value** (`text="Items # 5"`): YAML takes the rest of the line as a
  comment and the component is not created at all.
- **A validation without `label`** produces messages without the field name (`"null" is a required field.`).
- **Binding to a bean without property change events**: the GUI writes to the bean, but changes made in
  Java are not shown. See [Binding](binding.md#what-the-source-needs).
- **Binding to `JTable.model`** is ignored (with a warning in the log).
- **Swing calls in a `@DoInBackground` method** run outside the event dispatch thread.
