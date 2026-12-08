# Layout

The layout of a container is one of its children, and it **must be the last one**: a component declared after
it fails the build with `JButton(name=btnFirst) is declared after the FlowLayout: the layout must be the last
child...`, because it would not be added to the container. Popup menus, windows and children set with a method
of the parent (such as the `JMenuBar` of a `JFrame`) can be anywhere. The main layout is `MigLayout` with a text "drawing" of the grid;
`CardLayout` and `FlowLayout` are also supported. A container without a layout entry keeps its default Swing
layout (e.g. `FlowLayout` for `JPanel`).

## MigLayout text layout

```yaml
JPanel:
    - JButton(name=btnOk, text=OK, onAction=save)
    - JButton(name=btnCancel, text=Cancel, onAction=close)
    - MigLayout: |
        [[insets dialog]]
        [right]          [250,grow]
        "First name:"    txtFirstName
        "Last name:"     txtLastName
        "Notes:"         txaNotes              [grow]
        >btnOk+*=1,btnCancel=1
        {btnOk: tag ok, btnCancel: tag cancel}
```

Each line of the block (`|` keeps the line breaks) is one of:

| Line | Meaning |
|---|---|
| `[[...]]` | Layout constraints of MigLayout, e.g. `[[insets 0, fill]]`. Optional. |
| `[...]  [...]  [...]` | Column constraints, one per column, e.g. `[right]  [grow]  [100]`. Optional. |
| `cell  cell  cell  [...]` | A row of cells. An optional `[...]` at the end is the row constraint, e.g. `[grow]`. |
| `{name: constraint, ...}` | Extra MigLayout constraints for some components, e.g. `{btnOk: tag ok}`. |

The constraints inside `[...]` and `[[...]]` are standard MigLayout constraints
(see the [MigLayout cheat sheet](http://www.migcalendar.com/miglayout/cheatsheetswing.html)).

### Columns are positions in the text

**The column of a cell is the position of its first character in the line.** Every distinct starting
position, in all the lines, becomes a column, from left to right. So:

- All the cells of a column, and its `[...]` constraint in the header, must start at **exactly the same
  character position**.
- A cell that starts one character off creates an extra column and shifts the layout.
- Indent all the lines of the block equally, and use spaces only.

```
        [right]          [250,grow]         <- header: columns at positions 8 and 25
        "First name:"    txtFirstName       <- 8 and 25: correct
        "Email:"          txtEmail          <- 26: WRONG, creates a third column
```

A row may have fewer cells than the header; cells are left empty. A cell is a name, a string literal or
several comma-separated names (see below), without spaces inside.

### Cell syntax

`[alignment]name[+span][=sizegroup]`, for example `>btnOk+*=1`:

| Part | Syntax | Meaning |
|---|---|---|
| horizontal alignment (before the name) | `<` left (default), `\|` center, `>` right | MigLayout `alignx` |
| vertical alignment (before the name) | `^` top, `-` center, `/` bottom | MigLayout `aligny` |
| span columns | `+2`, or `+*` for the rest of the row | the cell takes 2 columns, or all the remaining ones |
| span columns and rows | `+2+3`, `+1+*` | 2 columns and 3 rows; 1 column and the remaining rows |
| size group | `=1` (width and height), `=1x` (width), `=1y` (height) | same minimum, preferred and maximum size as the others with the same number (`sg`, `sgx`, `sgy`); see below |
| several components in one cell | `btnOk,btnCancel` (alignment and span go on the first) | side by side in the same cell |

Alignments can be combined: `>^btnNew` is right and top.

A size group does not make the final sizes equal: a component that grows, or spans more columns, still takes
the size of its cells. To have columns of the same width, put a size group on the columns:

```yaml
- MigLayout: |
    [right]          [grow,sg a]     [right]       [grow,sg a]
    "First name:"    txtFirstName    "Last name:"  txtLastName
    "Notes:"         txaNotes+*                                   [grow]
```

Without `sg a` the two `[grow]` columns are not guaranteed the same width: when a wide component spans them,
MigLayout decides how to divide its width among them, and this can change between MigLayout versions.

### Growing

Components grow by type, without any constraint:

- horizontally: text fields (also password and formatted), combo boxes, spinners, progress bars, separators;
- in both directions: panels, text areas and panes, lists, trees, sliders, scroll panes, split panes,
  tabbed panes, desktop panes;
- not at all: buttons, labels, check boxes, radio buttons, toolbars, and a `JTable` on its own (put it in a
  `JScrollPane`, which grows).

They grow into the space of their cell: use `[grow]` on the column (header) and on the row (end of line)
to give the cell the free space of the container:

```yaml
- MigLayout: |
    [pref]       [grow]
    "Search:"    txtSearch
    scroll+*                 [grow]
```

### Absolute positions

MigLayout can also place components at fixed coordinates (in pixels, from the top left corner of the container),
with its `pos` constraint in the `{...}` line. Useful for diagrams or synoptic panels:

```yaml
- MigLayout: |
    btnPump  btnValve
    {btnPump: pos 100 50, btnValve: pos 200 120}
```

### Debugging a layout

`[[debug]]` makes MigLayout draw the cells (red, dashed) and the components (blue): useful to see an extra column
or a wrong span. To turn it on in **every** layout the builder makes, without touching the YAML files, set the
environment variable `JAVABUILDERS_LAYOUT_DEBUG` or the option `-Djavabuilders.layout.debug` (the option wins)
before starting the application:

```
JAVABUILDERS_LAYOUT_DEBUG=true ./gradlew run
```

`debug` is added to the layout constraints of each MigLayout, also those given as `layoutConstraints:`; a
number sets the repaint interval in milliseconds (`debug 500`; `true` is MigLayout's default, 1000), `false` or
`0` turns it off. A layout that has its own `debug` keeps it. Layouts created in Java are not touched. It is
read at every build: GUIs already open stay as they are.

### Formatting the text layout

`tools/layout-fmt/LayoutFmt.java` (a [JBang](https://www.jbang.dev/) script) aligns the text layouts, like a SQL
formatter: it reads a `.yml` file from stdin and writes it to stdout with every `MigLayout: |` block formatted.
This layout, after a label got longer:

<!-- include: swing/src/test/resources/org/javabuilders/swing/docs/examples/LayoutFmtBefore.yml -->
```yaml
JPanel(name=root):
    - JButton(name=btnOk, text=OK)
    - JButton(name=btnCancel, text=Cancel)
    - MigLayout: |
        [[insets dialog]]
        [right]          [grow]           [pref]
        "First name:"    txtFirstName     "(required)"
        "Date of birth:" txtBirthDate
        "Notes:"         txaNotes+*  [grow]
        >btnOk+*=1,btnCancel=1
        {btnOk: tag ok, btnCancel: tag cancel}
```

becomes:

<!-- include: swing/src/test/resources/org/javabuilders/swing/docs/examples/LayoutFmtAfter.yml -->
```yaml
JPanel(name=root):
    - JButton(name=btnOk, text=OK)
    - JButton(name=btnCancel, text=Cancel)
    - MigLayout: |
        [[insets dialog]]
        [right]             [grow]          [pref]
        "First name:"       txtFirstName    "(required)"
        "Date of birth:"    txtBirthDate
        "Notes:"            txaNotes+*                      [grow]
        >btnOk+*=1,btnCancel=1
        {btnOk: tag ok, btnCancel: tag cancel}
```

- every column is as wide as its longest cell or column constraint, with 4 spaces before the next one
  (`--gap N` to change it); a cell that spans columns (`+2`, `+*`) widens only the last of them, if it does not fit;
- the row constraints are aligned after the last column;
- the `[[...]]` and `{...}` lines lose their extra spaces; the rest of the file is not changed.

The layout does not change: the script reads the result with the parser of the library and compares it with
the original. It does not guess either: a cell out of line by one character is a column of its own for the
library, and stays one, now clearly visible:

```
[right]  [grow]                          [right]     [grow]     []
"Name:"  txtName                  ->     "Name:"     txtName
"Email:"  txtEmail                       "Email:"               txtEmail
```

A layout it cannot format is left as it is. `--check` tells why, with the suspicious layouts, as
`file:line: message` (exit code 1 if there are any):

```
jbang tools/layout-fmt/LayoutFmt.java --check src/main/resources
```

| Message | Meaning |
|---|---|
| `the cell ... starts 1 character after the column of ...: it makes a column of its own (out of line?)` | two columns 1 or 2 characters apart, never in the same line: formatted, but probably a mistake |
| `the column constraint ... does not start where a column of cells starts: the library ignores it` | not formatted |
| `a second column constraints line: the library uses only the last one` | not formatted |
| `tab in the layout: the library reads it as part of a cell, use spaces` | not formatted |

In an editor it is a filter, so it never writes to stderr. It formats the `MigLayout: |` blocks of what it gets:
lines of a layout without their `MigLayout: |` line are left as they are, because they may be only some of
its rows (aligned alone, they would leave the columns of the others). `--line N` formats only the layout that
contains line N of the input, its `MigLayout: |` line included: give it the whole file and the cursor line.
In Vim, `gggqG` formats the whole file and `<leader>lf` the layout under the cursor (`--quiet`: no JBang
messages in the text):

```vim
let g:layoutfmt = 'jbang --quiet /path/to/tools/layout-fmt/LayoutFmt.java'
autocmd FileType yaml let &l:formatprg = g:layoutfmt
nnoremap <leader>lf :let v = winsaveview()<CR>:execute '%!' . g:layoutfmt . ' --line ' . line('.')<CR>:call winrestview(v)<CR>
```

## Components created by the layout

The layout can create simple components, so they don't need a line of their own.

### String literals: labels

A cell in double quotes creates a `JLabel` with that text: `"First name:"`. The text can contain spaces,
`:` and parentheses. If a resource bundle is active, a resource key works too: `"label.firstName"`.
HTML is wrapped automatically: `"<b>Total:</b>"` becomes `<html><b>Total:</b></html>`.
The label gets a name made of `lbl` and the words of the text (`"First name:"` is `lblFirstName`). It is
linked to the component in the next cell of its row (`labelFor`): screen readers use it, and so do validation
messages when the validation has no `label`.

### Prefixes: controls

An undeclared name with a known prefix creates the control: `txtFirstName` creates a `JTextField` named
`txtFirstName`, which can have a field in the controller, a binding and validations like any other.

| Prefix | Component | Prefix | Component |
|---|---|---|---|
| `txt` | `JTextField` | `lst` | `JList` |
| `pwd` | `JPasswordField` | `tbl` | `JTable` |
| `txa` | `JTextArea` | `tr` | `JTree` |
| `cbx` | `JCheckBox` | `sld` | `JSlider` |
| `rb` | `JRadioButton` | `prg` | `JProgressBar` |
| `cmb` | `JComboBox` | `spn` | `JSpinner` |
| `btn` | `JButton` | `sep` | `JSeparator` |
| `tgl` | `JToggleButton` | | |

`btn` and `tgl` also set the text and the event: `btnSaveAll` has text `Save All` and calls
`saveAll()`, which must exist in the controller (otherwise: `Unable to find method to call for name
"saveAll"`). Since `new` is a Java keyword, `btnNew` calls `doNew()`.

A name used in the layout that is neither declared nor prefixed (e.g. `missingButton`) is an error:
`Unable to find type for prefix missing for missingButton`. Declare components that need properties
(e.g. `JButton(name=btnOk, text=OK, onAction=save)`) before the layout entry.

### Prototypes: shared components

A prototype defines a component once for the whole application, in Java:

```java
SwingJavaBuilder.getConfig().prototype("JButton(name=btnAdd, text=Add, onAction=add, icon=/icons/add.png)");
```

and `$btnAdd` in a layout creates it: same name, properties and event in every window.

## MigLayout without the text layout

The standard MigLayout constraints can also be given as properties:

```yaml
- MigLayout:
    layoutConstraints: wrap 2
    columnConstraints: "[right][grow]"
    rowConstraints: "[][]"
    constraints:
        - lblName: ""
        - txtName: growx
```

## Visual padding

Some look and feels paint a component smaller than its bounds. FlatLaf leaves an invisible border around text
fields, buttons, combo boxes and similar for the focus ring: `Component.focusWidth`, 2 pixels in the IntelliJ
themes and 0 in FlatLightLaf. FlatLaf passes this border (the *visual padding*) to MigLayout, which then measures
insets and gaps from the **visible** edges, so the components are closer than their bounds suggest:

```yaml
- MigLayout: |
    txtFirst
    txtSecond
```

| FlatIntelliJLaf (field 28 high) | first field at | second field at |
|---|---|---|
| visual padding (MigLayout default) | y 4 | y 34 |
| no visual padding | y 6 | y 40 |

The library keeps the MigLayout default; turning it off is a choice of the application, which lays out by the
bounds as MigLayout 3.7.1 did (the version used by this library before 2.0):

- in one layout, with the layout constraint `novisualpadding`:

  ```yaml
  - MigLayout: |
      [[novisualpadding]]
      txtFirst
      txtSecond
  ```

- in the whole application, before building the GUIs:

  ```java
  net.miginfocom.swing.SwingComponentWrapper.setVisualPaddingEnabled(false);
  ```

Without a focus width (FlatLightLaf) there is no visual padding, and turning it off changes nothing.

## CardLayout

The children listed in the value are the cards, named after the components:

```yaml
JPanel:
    - JPanel(name=cardList)
    - JPanel(name=cardDetail)
    - CardLayout(name=cards): [cardList, cardDetail]
```

With a `private CardLayout cards;` field, `cards.show(this, "cardDetail")` switches card.

## FlowLayout

All the children are added in order:

```yaml
JPanel:
    - JButton(name=btnFirst, text=First)
    - JButton(name=btnSecond, text=Second)
    - FlowLayout(alignment=right, hgap=10)
```

## Other layouts

No other layout managers are supported in the YAML file; MigLayout covers what `GridBagLayout`,
`BorderLayout` or `GroupLayout` do.
