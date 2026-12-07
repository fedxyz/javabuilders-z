# YAML syntax

A javabuilders file is standard YAML (read with SnakeYAML) with one extension: the compact form
`Type(property=value, ...)`. Most files use only the compact form.

## Structure of a file

```yaml
JDialog(name=dialog, title=Customer):      # root: the object passed to build() if its class matches
    - JTextField(name=txtName)             # children: a YAML list under the parent
    - JButton(name=btnOk, text=OK, onAction=save)
    - MigLayout: |                         # layout of the parent, see layout.md
        txtName  btnOk
bind:                                      # optional root section: data binding, see binding.md
    - txtName.text: this.customer.name
validate:                                  # optional root section: validation, see validation.md
    - txtName.text: {label: Name, mandatory: true}
```

- Indent with spaces only. A tab anywhere is an error (`Found a tab in line ...`).
- Children go in a list (`- `) under their parent. They are added to the parent in order: components to
  a container, `JMenuItem` to a `JMenu`, a `TableColumn` to a `JTable`, and so on.
- A `JScrollPane` has a single child, written as a value, not as a list:

  ```yaml
  - JScrollPane(name=scroll):
      JTable(name=tblOrders)
  ```

- `#` starts a comment, also at the end of a line.

## The compact form: `Type(property=value, ...)`

```yaml
- JButton(name=btnSave, text=Save, enabled=false, onAction=[$validate, save])
```

- `Type` is an alias: `JButton`, `JPanel`... See the [list of types](reference.md#types-available-in-yaml).
  No space between the type and `(`.
- Every `property=value` calls the JavaBean setter (`enabled=false` calls `setEnabled(false)`), or a
  property added by the library (`onAction`, `groupTitle`, `tabTitle`...). An unknown property is an error
  that lists the valid ones.
- Values are converted to the type of the setter: numbers, `true`/`false`, enum constants, `int`
  constants, colors, fonts, dimensions, borders, icons. See [Components](components.md#property-values).
- `[a, b]` is a list (used for multiple event methods).
- Properties go inside the parentheses (or in the full form), never in the list of children: under
  `JPanel(...):`, `- number: 1` is an error, because every `- ` item must be a component. Write
  `JPanel(number=1):`. This also applies to properties of the controller (the root object).
- A child list follows the `:` at the end of the line, as in the example above.

### Special characters in values

The compact form is parsed before YAML, so some characters need care. Checked rules:

| Text | Write | Result |
|---|---|---|
| plain text, spaces, `:` not followed by a space | `text=Total amount`, `text=Ratio:1` | as written |
| a comma | `text="Red, green"` (double quotes) | `Red, green` |
| parentheses | `text="Total (EUR)"` (double quotes) | `Total (EUR)` |
| `=` | `text='a=b'` | `a=b` |
| an apostrophe | `text='It''s'` (doubled, in single quotes) | `It's` |
| `: ` (colon and space) | not possible in the compact form | see below |
| ` #` (space and hash) | not possible in the compact form | see below |

These mistakes are errors when building, with the line and what to write instead:

- `: ` or ` #` inside the parentheses, even in double quotes (YAML reads the line before the compact form is
  expanded: `: ` would start a map value, ` #` a comment);
- parentheses in a value without double quotes (`text=Total (EUR)`), including the old list syntax
  `(a, b)`: write `text="Total (EUR)"`, and `[a, b]` for lists;
- a comma in a value without double quotes (`text=Rossi, Mario`).

For texts with `: ` or ` #` (e.g. labels like `Name:`), use one of these:

- **A resource key** (best for real applications): `JLabel(name=lblName, text=label.name)` with
  `label.name=Name (first):` in the resource bundle. See [Internationalization](i18n.md).
- **A string literal in the layout**: `"Name:"` in a `MigLayout` section creates the label. See
  [Layout](layout.md#string-literals-labels).
- **The full form** for that one component:

  ```yaml
  - JLabel: {name: lblNote, text: "Note: amounts (in EUR), # of items"}
  ```

## The full form

The compact form is a shortcut for standard YAML maps. These are equivalent:

```yaml
- JButton(name=btnSave, text=Save, onAction=save)
- JButton: {name: btnSave, text: Save, onAction: save}
- JButton:
      name: btnSave
      text: Save
      onAction: save
```

With the full form the children go under a `content` key:

```yaml
JPanel:
    name: panel
    content:
        - JButton: {name: btnSave, text: Save}
```

In the compact form `content` is implicit: the list under `Type(...):` is the content. The forms can be
mixed in the same file.

## References in values

- `${name}` as a whole value refers to a named object of the same file, e.g. `labelFor=${txtName}` sets
  the label's `labelFor` to the `JTextField` named `txtName`.
- `$${name}` refers to a global variable registered in Java with
  `SwingJavaBuilder.getConfig().addGlobalVariable("$${name}", value)`, e.g. a shared formatter. Register it
  once, at startup: registering the same name again is an error.
- `$name` in an event (`onAction=[$validate, save]`) is a command. See [Events](events.md#commands).

## Names

- `name` is the key of a component: fields of the controller, layout, `bind:`, `validate:` and
  `${name}` all use it. It must be unique in the file (a duplicate is an error).
- A component without a `name` cannot be referenced, but is still created and added to its parent.
- Names are also set with `setName()` on the components (useful for tests and tools).
