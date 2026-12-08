# Cheat sheet

## Files

`Foo.java` (controller, `SwingJavaBuilder.build(this)` in the constructor) + `Foo.yml` (same package, on the
classpath). Inner class: `Outer.Inner.yml`. Other file: `@BuildFile("Other.yml")`.

## File structure

```yaml
JDialog(name=dialog, title=Customer, modal=true, size=packed, defaultCloseOperation=disposeOnClose):
    - JTextField(name=txtName)                        # child components, in order
    - JButton(name=btnOk, text=OK, onAction=[$validate, save, close])
    - MigLayout: |                                    # layout: always the last child
        [right]       [250,grow]
        "Name:"       txtName
        >btnOk+*
bind:                                                 # optional
    - txtName.text: this.customer.name
validate:                                             # optional
    - txtName.text: {label: Name, mandatory: true}
```

## Syntax

| What | Syntax |
|---|---|
| component | `Type(name=n, prop=value, ...)`, children in a list under `Type(...):` |
| full form | `Type: {name: n, prop: value}`, children under `content:` |
| JScrollPane child | single value, not a list: `JScrollPane(name=s):` + newline + `    JTable(name=t)` |
| list value | `onAction=[a, b]` |
| text with comma or parentheses | `text="a, b"`, `text="Total (EUR)"` (double quotes) |
| text with `: ` or ` #` | resource key, layout string literal `"Name:"`, or full form |
| named object as value | `labelFor=${txtName}` |
| global variable | `format=$${dateFormat}` (Java: `addGlobalVariable("$${dateFormat}", format)`) |
| mnemonic, shortcut | `text="&Save\tCtrl+S"` |

## Controller

| What | How |
|---|---|
| reference a component | field with the same `name` and a compatible type (can be private) |
| bean for `bind:` | public getter (`public Customer getCustomer()`), set before `build()` |
| event method | `private void save()`, or with `(ActionEvent e)`, `(JButton source)`, `(JButton source, ActionEvent e)` |
| stop an event list | the method returns `false` |
| component with constructor arguments | create it in the field before `build()`, or `forType(X.class).factory(ctx -> ...)` |
| validate in Java | `result.validate()` (shows errors), `result.validate(false)`, `result.getValidationMessages()` |
| background method | `@DoInBackground private void load(BackgroundEvent e)` + next method in the list for the GUI |
| catch event exceptions | `onException=saveFailed` + `private void saveFailed(Exception e)` (`switch` on the type inside) |

## Layout (`MigLayout: |`)

| Line | Meaning |
|---|---|
| `[[insets dialog, fill]]` | layout constraints |
| `[right]   [grow]` | column constraints |
| `a   b   c   [grow]` | a row; `[...]` at the end = row constraint |
| `{a: tag ok}` | extra constraints |

Cells start at the **same character position** as their column header, or they make a new column.

| Cell | Meaning |
|---|---|
| `<a` `\|a` `>a` | left, center, right |
| `^a` `-a` `/a` | top, middle, bottom |
| `a+2` `a+*` `a+2+3` | span 2 columns, the rest of the row, 2 columns x 3 rows |
| `a=1` `a=1x` `a=1y` | size group (both, width, height) |
| `a,b` | two components in one cell |
| `"Text:"` `"key"` | a JLabel (text or resource key) |
| `txtX` `btnX` ... | created by prefix: `txt` `pwd` `txa` `cbx` `rb` `cmb` `btn` `tgl` `lst` `tbl` `tr` `sld` `prg` `spn` `sep` |
| `btnSaveAll` | JButton "Save All" calling `saveAll()` (must exist) |
| `$btnAdd` | prototype from `getConfig().prototype(...)` |

Other layouts: `CardLayout(name=cards): [a, b]`, `FlowLayout(alignment=right)`.

## Events

| Component | Events |
|---|---|
| all | `onFocus` `onFocusLost` `onKeyPressed` `onKeyReleased` `onKeyTyped` `onMouseClicked` `onMouseDoubleClicked` `onMouseRightClicked` ... |
| buttons, menu items, Action, JTextField, JComboBox | `onAction` |
| JList, JTable, JTree | `onSelection` |
| JTabbedPane | `onChange` |
| windows | `onWindowOpened` `onWindowClosing` `onWindowClosed` ... |

Commands: `$validate` (stop if errors), `$confirm` (stop on No).

`onException=method` (all components and Action): `method(Exception e)` receives every exception of their
events, like `catch (Exception e)`; an `Error` is rethrown.

## Binding (`bind:`)

| Entry | Meaning |
|---|---|
| `txt.text: this.bean.prop` | read and write; bean updated at every keystroke |
| `txt.text_ON_FOCUS_LOST: this.bean.prop` | bean updated on focus lost (`_ON_ACTION_OR_FOCUS_LOST` too) |
| `lbl.text: [this.bean.prop, read]` | one way (`readOnce`, `readWrite` too) |
| `lbl.text: "${this.bean.a} ${this.bean.b}"` | expression on one object |
| `lst.model: this.items` | List into JList / JComboBox (not JTable) |

## Validation (`validate:`)

`name.text: {label: L, mandatory: true, minLength: 2, maxLength: 50, type: int, minValue: 1, maxValue: 9,
regex: "...", regexMessage: "''{0}'' ...", dateFormat: dd/MM/yyyy, email: true, greaterOrEqual: other.text}`

Field name in messages: `label`, else the tooltip, else the label at its left in the layout (or `labelFor`);
none of them is a build error. Empty values are checked only by `mandatory`.

## Values

Color `olive` `ff00ee` `f0e`; font `italic bold 14pt Arial`; size `200x30`; border `loweredBevel`
`raisedEtched` `3` `red 2`; icon `images/x.png` (relative to the controller's package) or `/abs/x.png`;
int/enum constants `exitOnClose` `singleSelection`; window `size=800x400|packed`, `state=max`; panel
`groupTitle=Title`; tab child `tabTitle=T`.
