# Components

Any Swing component can be used with its alias (`JButton`, `JTable`...) and its JavaBean properties
(`enabled=false` calls `setEnabled(false)`). This page covers what the library adds or handles in a
special way. All types and additions are listed in the [reference](reference.md).

## Windows

```yaml
JFrame(name=frame, title=Orders, size=800x400, state=max, defaultCloseOperation=exitOnClose):
JDialog(name=dialog, title=Edit, modal=true, size=packed, defaultCloseOperation=disposeOnClose):
```

- `size=800x400` sets the size; `size=packed` calls `pack()` after the children are added (the usual
  choice for dialogs). `width` and `height` can be used instead, together.
- `state` (frames): `max`, `maxh`, `maxv`, `icon`, `normal`.
- `defaultCloseOperation`: `exitOnClose`, `disposeOnClose`, `hideOnClose`, `doNothingOnClose`.
- `title` can be a resource key.
- A `JMenuBar` child becomes the menu bar. Children of the content are added to the content pane.
- Pass the owner window to the `JDialog` constructor in Java (`super(owner)`) before `build()`.

For other components use `preferredSize=200x30`, `minimumSize`, `maximumSize`: `size` is overridden by the
layout.

## Containers

```yaml
- JPanel(name=pnlCustomer, groupTitle=Customer)            # titled border
- JScrollPane(name=scroll, vScrollBar=always, hScrollBar=never):
    JTextArea(name=txaNotes)                                # one child, not a list
- JSplitPane(name=split, orientation=verticalSplit, resizeWeight=0.5):
    - JPanel(name=top)                                      # first child: left or top
    - JPanel(name=bottom)                                   # second child: right or bottom
- JTabbedPane(name=tabs, onChange=tabChanged):
    - JPanel(name=tabGeneral, tabTitle=General, tabToolTip=General data, tabIcon=images/general.png)
    - JPanel(name=tabNotes, tabTitle=Notes, tabEnabled=false)
- JBSeparator(name=sepAddress, text=Address)                # a separator with a title
```

- `groupTitle` (any `JComponent`) sets a `TitledBorder`; it can be a resource key.
- Scroll bar policies (`vScrollBar` = `verticalScrollBarPolicy`, `hScrollBar` = `horizontalScrollBarPolicy`):
  `always`, `asNeeded`, `never`.
- `JSplitPane` `orientation`: `verticalSplit`, `horizontalSplit`.
- The `tab...` properties are read only on the children of a `JTabbedPane`.
- `JDesktopPane` takes `JInternalFrame` children (`visible=true` to show them).

## Menus, toolbars and actions

```yaml
JFrame(name=frame, title=Orders):
    - Action(name=saveAction, text="&Save\tCtrl+S", icon=images/save.png, onAction=save)
    - JMenuBar:
        - JMenu(name=mnuFile, text=&File):
            - JMenuItem(name=mnuSave, action=saveAction)
            - JSeparator()
            - JMenuItem(name=mnuExit, text=E&xit, onAction=[$confirm, exit])
        - JMenu(name=mnuView, text=&View):
            - JRadioButtonMenuItem(name=mnuList, text=List, selected=true)
            - JRadioButtonMenuItem(name=mnuGrid, text=Grid)
            - ButtonGroup: [mnuList, mnuGrid]
    - JToolBar(name=toolbar, floatable=false):
        - JButton(name=btnSave, action=saveAction)
    - JPopupMenu(name=popup):
        - JMenuItem(name=mnuCopy, text=Copy, onAction=copy)
    - JTextArea(name=txaNotes, popupMenu=popup)
```

- An `Action` is declared among the children of the window and used by name (`action=saveAction`).
  See [Events](events.md#actions) for mnemonics and shortcuts.
- `JSeparator()` in a menu adds a separator.
- `popupMenu=popup` on any component shows the `JPopupMenu` on right click.
- `ButtonGroup: [a, b]` groups radio buttons or radio menu items, listed by name; it can have a name:
  `ButtonGroup(name=answer): [rbYes, rbNo]`.

## Tables

The data of a `JTable` comes from a `TableModel`, which is a child of the table:

```yaml
- JScrollPane(name=scroll):
    JTable(name=tblOrders, selectionMode=singleSelection, autoCreateRowSorter=true, onSelection=orderSelected):
        - OrdersTableModel(name=ordersModel)
```

The model class is found through a field of the controller with that name and type (or registered with
`addType`); if the field is already set before `build()`, that instance is used. The
[orders example](examples/orders-panel.md) shows the whole pattern. Binding a `List` to `JTable.model` is
not supported.

Columns can be declared to set headers, sizes, editors and renderers:

```yaml
JTable(name=tblItems, autoResizeMode=autoResizeLastColumn):
    - TableColumn(name=colProduct, headerValue=Product):
        - JComboBox(name=cmbProduct)              # editor: JComboBox, JCheckBox or JTextField
    - TableColumn(name=colQuantity, headerValue=Quantity, preferredWidth=60)
    - TableColumn(name=colAmount, headerValue=Amount):
        - AmountRenderer(name=amountRenderer)     # a TableCellRenderer (forHeader=true: header renderer)
```

`headerValue` can be a resource key. A `TableCellEditor` child is used as the editor.

## Lists and combo boxes

Fill them by binding a `List` to their `model` (see [Binding](binding.md#lists-and-combo-boxes)) or from
Java. Items cannot be listed in the YAML file.

## Property values

Values are converted to the type of the property:

| Type | Examples |
|---|---|
| `String`, numbers, `boolean` | `text=Save`, `columns=20`, `resizeWeight=0.5`, `enabled=false` |
| `int` constants | by name or in camel case: `horizontalAlignment=right`, `selectionMode=singleSelection`, `defaultCloseOperation=EXIT_ON_CLOSE` |
| enums | by constant or in camel case |
| `Color` | HTML name `olive`, hex `ff00ee`, short hex `f0e` |
| `Font` | `bold`, `italic`, `14pt`, a family name, combined: `italic bold 14pt Arial` (missing parts keep the current font) |
| `Dimension` | `200x30` |
| `Border` | `loweredBevel`, `raisedBevel`, `loweredEtched`, `raisedEtched`, a line width `3`, a color and a width `red 2` |
| `Icon`, `Image` | a path relative to the package of the controller class (`images/save.png`) or absolute in the classpath (`/com/example/images/save.png`); or a resource key whose value is the path. `.svg` files and `@2x` images: see [Icons on HiDPI screens](#icons-on-hidpi-screens) |
| any object | `${name}`: a named object of the file; `$${name}`: a global variable (see [YAML](yaml.md#references-in-values)) |

## Icons on HiDPI screens

On a screen scaled over 100% (e.g. 150% or 200%) Java paints the whole GUI enlarged: texts stay sharp, but
PNG/GIF icons are enlarged and blurred (`./gradlew :swing:swing-samples:testHiDpi` saves the samples painted at
200% in `swing/swing-samples/build/samples-screenshots-hidpi`). How the scale is set, and the difference between the Java and the FlatLaf
scale: [HiDPI screens](hidpi.md). Two ways to have sharp icons, in every icon property (`icon`,
`tabIcon`, `leadingIcon`, `Action` icons...):

- **SVG**: a path ending in `.svg` is drawn with `FlatSVGIcon` of FlatLaf Extras, which must be on the
  classpath (`com.formdev:flatlaf-extras`, version 2.0 or later; the library finds it at runtime and does not
  depend on it). The icon has the size of the SVG and is sharp at any scale.

  ```yaml
  - JButton(name=btnSave, text=Save, icon=images/save.svg)
  ```

- **`@2x` images**: put `save@2x.png` (twice the size) next to `save.png`; `icon=images/save.png` then paints
  `save@2x.png` on screens over 100%. The YAML does not change, and without the `@2x` file nothing changes.

Notes:

- An `.svg` without FlatLaf Extras on the classpath, or that cannot be read, is a `BuildException`.
- A window `iconImage` in `.svg` sets the icon in all the sizes used by the operating system
  (`Window.setIconImages`); other `Image` properties get the image of the SVG at its size.
- Disabled icons (grayed) work with SVG and `@2x` images, with FlatLaf and with the Swing look and feels.

## Custom and third-party components

A class that is not a Swing class can be used in two ways:

- **a field of the controller** with that type and the same name: the class is found from the field.
  `private OrdersPanel ordersPanel;` lets you write `OrdersPanel(name=ordersPanel)`;
- **registration**, once, before building: `SwingJavaBuilder.getConfig().addType(StarRating.class)` (alias
  = simple class name) or `addType("Stars", StarRating.class)`.

The class needs a public no-argument constructor, unless the field is already set before `build()` or a
factory is registered (see [Extending](extending.md#components-with-constructor-arguments)). Its JavaBean
properties work as for any component.

## JFormattedTextField

Its `format` must be a global variable holding a `java.text.Format`:

```java
SwingJavaBuilder.getConfig().addGlobalVariable("$${dateFormat}", new SimpleDateFormat("dd/MM/yyyy"));
```

```yaml
- JFormattedTextField(name=txtDate, format=$${dateFormat})
```

## FlatLaf

With the [FlatLaf](https://www.formdev.com/flatlaf/) look and feel, these properties set the FlatLaf client
properties (`putClientProperty`) of any Swing component. The library does not depend on FlatLaf: with another
look and feel they are ignored.

| Property | FlatLaf client property | Example |
|---|---|---|
| `placeholderText` | `JTextField.placeholderText` | `placeholderText=Search...` (a resource key is translated) |
| `showClearButton` | `JTextField.showClearButton` | `showClearButton=true` |
| `leadingIcon`, `trailingIcon` | `JTextField.leadingIcon`, `JTextField.trailingIcon` | `leadingIcon=images/search.png` (as any `Icon`) |
| `selectAllOnFocusPolicy` | `JTextField.selectAllOnFocusPolicy` | `never`, `once`, `always` |
| `buttonType` | `JButton.buttonType` | `help`, `square`, `roundRect`, `tab`, `toolBarButton`, `borderless` |
| `outline` | `JComponent.outline` | `error`, `warning`, `success` |
| `minimumWidth` | `JComponent.minimumWidth` | `minimumWidth=120` |
| `roundRect` | `JComponent.roundRect` | `roundRect=true` |
| `style` | `FlatLaf.style` | `style=arc:8;borderWidth:2` |
| `styleClass` | `FlatLaf.styleClass` | `styleClass=large` |

```yaml
- JTextField(name=txtSearch, placeholderText=placeholder.search, showClearButton=true, leadingIcon=images/search.png)
- JButton(name=btnHelp, buttonType=help)
- JTextField: {name: txtCode, style: "arc: 8; borderWidth: 2"}
```

- In the compact form `": "` is not allowed inside the parentheses: write the style without spaces
  (`arc:8;borderWidth:2`, which FlatLaf accepts) or use the full form.
- A component with a real JavaBean property of the same name (e.g. its own `setStyle`) keeps using its setter.

## Date picker (SwingX JXDatePicker)

`JXDatePicker` of [SwingX](https://github.com/ebourg/swingx) (`org.swinglabs.swingx:swingx-core`) works as any
third-party component: register it once, and bind and validate its `date` property.

```java
SwingJavaBuilder.getConfig().addType(JXDatePicker.class);
SwingJavaBuilder.getConfig().addGlobalVariable("$${pickerFormats}",
        new DateFormat[] { new SimpleDateFormat("dd/MM/yyyy") });
```

```yaml
JPanel:
    - JXDatePicker(name=dateFrom, formats=$${pickerFormats})
    - JXDatePicker(name=dateTo, formats=$${pickerFormats})
    - MigLayout: |
        "From"  dateFrom
        "To"    dateTo
bind:
    - dateFrom.date: this.period.from
    - dateTo.date: this.period.to
validate:
    - dateFrom.date: {label: From, mandatory: true}
    - dateTo.date: {label: To, greaterOrEqual: dateFrom.date}
```

- `formats` needs a `DateFormat[]` (a global variable as above, or set in Java): a text like
  `formats=dd/MM/yyyy` is a `BuildException`. Without it the format depends on the locale.
- The binding works in both directions; an empty picker has a `null` date, reported by `mandatory`.
