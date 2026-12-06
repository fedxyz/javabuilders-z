# Events

Events connect a component to methods of the controller, by name:

```yaml
- JButton(name=btnSave, text=Save, onAction=save)
- JButton(name=btnOk, text=OK, onAction=[$validate, save, close])
```

The event properties start with `on`. The common ones:

| Component | Events |
|---|---|
| every component | `onFocus`, `onFocusLost`, `onKeyPressed`, `onKeyReleased`, `onKeyTyped`, `onMouseClicked`, `onMouseDoubleClicked`, `onMouseRightClicked`, `onMousePressed`, `onMouseReleased`, `onMouseEntered`, `onMouseExited`, `onMouseMoved`, `onMouseDragged`, `onMouseWheelMoved` |
| buttons, menu items, `Action`, `JTextField` (Enter), `JComboBox` | `onAction` |
| `JList`, `JTable`, `JTree` | `onSelection` |
| `JTabbedPane` | `onChange` |
| `JFrame`, `JDialog`, windows | `onWindowOpened`, `onWindowClosing`, `onWindowClosed`, `onWindowActivated`, `onWindowDeactivated`, `onWindowIconified`, `onWindowDeiconified`, `onWindowFocus`, `onWindowFocusLost`, `onStateChanged` |

The complete list by type is in the [reference](reference.md#additions-by-type).

## Event methods

A method called by an event:

- is a method of the controller (the object passed to `build()`) or of one of its superclasses
  (`protected` or `public` there); it can be `private` in the controller itself;
- can have any of these signatures. If several overloads exist, the first one of this list is used:

  ```java
  private void save(JButton source, ActionEvent event) {}  // source component and Swing event
  private void save(ActionEvent event) {}                  // Swing event
  private void save(JButton source) {}                     // source component
  private void save() {}                                   // nothing
  ```

  The source parameter can be any supertype of the component (`AbstractButton`, `JComponent`...).
  The event types: `ActionEvent` (onAction), `ListSelectionEvent` (onSelection of lists and tables),
  `TreeSelectionEvent`, `ChangeEvent` (onChange), `MouseEvent`, `KeyEvent`, `FocusEvent`, `WindowEvent`.
- runs on the Swing event dispatch thread, like any listener. For long work see
  [Background tasks](background-tasks.md).

A method that does not exist is an error when building (`Unable to find method to call for name "..."`),
so a test that builds the GUI checks all the events.

An exception thrown by a method is wrapped in a `BuildException` (`Failed to invoke method: ...`) and
the methods after it in the list are not called.

## Several methods

`onAction=[validateInput, save, close]` calls the methods in order. **A method (or command) that returns
`false` stops the list**: the following ones are not called. Methods returning `void` or anything else
continue.

```java
private boolean checkStock() {
    if (stock.isEmpty()) {
        JOptionPane.showMessageDialog(this, "Out of stock");
        return false;  // save() and close() are not called
    }
    return true;
}
```

A `@DoInBackground` method in the list runs on a background thread; the methods after it run when it has
finished, on the event dispatch thread. See [Background tasks](background-tasks.md).

## Commands

Names starting with `$` are commands, usable in any list:

- `$validate`: runs the validations of the `validate:` section; if there are errors it shows them in a
  dialog and stops the list. See [Validation](validation.md).
- `$confirm`: asks "Are you sure?" (Yes/No); No stops the list. Typical: `onAction=[$confirm, delete]`.

Your own commands are registered once, in Java. A command returning `false` stops the list:

```java
SwingJavaBuilder.getConfig().addCustomCommand("$checkLicense", (result, source) -> license.isValid());
```

```yaml
- JButton(name=btnExport, text=Export, onAction=[$checkLicense, export])
```

## Mnemonics and keyboard shortcuts

The text of buttons, menu items and actions can define a mnemonic and a shortcut:

```yaml
- JButton(name=btnSave, text="&Save\tCtrl+S", onAction=save)
- JMenuItem(name=mnuOpen, text="&Open...\tCtrl+O", onAction=open)
```

- `&` before a letter or digit marks the mnemonic (`&Save`: Alt+S). A `&` followed by anything else is
  plain text (`Save & Close`).
- `\t` followed by a key combination sets the shortcut: modifiers `Ctrl`, `Alt`, `Shift`, `Meta` joined
  with `+`, then a key (`Ctrl+Shift+N`, `F5`). The text needs double quotes because of `\t`.
- On a `JButton` the shortcut works while the window containing the button has the focus.
- In a resource bundle, write the same text: `button.save=&Save\tCtrl+S`.

## Actions

An `Action` defines text, icon, tooltip and event once, and is used by menu items and toolbar buttons:

```yaml
JFrame(name=frame, title=Orders):
    - Action(name=saveAction, text="&Save\tCtrl+S", toolTipText=Save the order, icon=images/save.png, onAction=save)
    - JMenuBar:
        - JMenu(name=fileMenu, text=File):
            - JMenuItem(name=saveItem, action=saveAction)
    - JToolBar(name=toolbar):
        - JButton(name=saveButton, action=saveAction)
```

Disabling the action (`saveAction.setEnabled(false)` in Java, with a `private Action saveAction;` field)
disables the menu item and the button together. See [Components](components.md#menus-toolbars-and-actions).
