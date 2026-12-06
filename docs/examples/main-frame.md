# Example: main frame

The main window: actions shared by the menu and the toolbar, tabs, a status bar and all the texts from a
resource bundle.

What to notice:

- each `Action` defines text, mnemonic, shortcut, tooltip and event once; the menu item and the toolbar
  button use it with `action=...`;
- `action.newCustomer=&New customer...\tCtrl+N` in the bundle: text, mnemonic N, shortcut Ctrl+N;
- `OrdersPanel` needs a service: the field is set before `build()`, and the YAML entry with the same name
  uses that instance (it also gets `tabTitle`);
- the bundle is passed to `build()` for this class only; for the whole application use
  `SwingJavaBuilder.getConfig().addResourceBundle(...)` in `main()`;
- `onAction=[$confirm, exit]` asks for confirmation first.

`MainFrame.yml`:

<!-- include: swing/swing-core/src/test/resources/org/javabuilders/swing/docs/examples/MainFrame.yml -->
```yaml
JFrame(name=frame, title=frame.title, size=900x600, defaultCloseOperation=disposeOnClose):
    - Action(name=newCustomerAction, text=action.newCustomer, toolTipText=action.newCustomer.tip, onAction=newCustomer)
    - Action(name=exitAction, text=action.exit, onAction=[$confirm, exit])
    - JMenuBar:
        - JMenu(name=fileMenu, text=menu.file):
            - JMenuItem(name=newCustomerItem, action=newCustomerAction)
            - JSeparator()
            - JMenuItem(name=exitItem, action=exitAction)
    - JToolBar(name=toolbar, floatable=false):
        - JButton(name=newCustomerButton, action=newCustomerAction)
    - JTabbedPane(name=tabs):
        - OrdersPanel(name=ordersPanel, tabTitle=tab.orders)
        - JPanel(name=customersPanel, tabTitle=tab.customers)
    - JLabel(name=lblStatus, text=status.ready)
    - MigLayout: |
        [grow]
        toolbar
        tabs            [grow]
        lblStatus
```

`MainFrame.properties`:

<!-- include: swing/swing-core/src/test/resources/org/javabuilders/swing/docs/examples/MainFrame.properties -->
```properties
frame.title=Orders
menu.file=&File
action.newCustomer=&New customer...\tCtrl+N
action.newCustomer.tip=Create a customer
action.exit=E&xit
tab.orders=Orders
tab.customers=Customers
status.ready=Ready
```

`MainFrame.java`:

<!-- include: swing/swing-core/src/test/java/org/javabuilders/swing/docs/examples/MainFrame.java -->
```java
package org.javabuilders.swing.docs.examples;

import java.math.BigDecimal;
import java.util.List;
import java.util.ResourceBundle;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import org.javabuilders.swing.SwingJavaBuilder;

/**
 * Main window: menu, toolbar, tabs and a status bar. Built from MainFrame.yml, with the texts
 * of MainFrame.properties (same package).
 */
public class MainFrame extends JFrame {

	// OrdersPanel needs a service in its constructor: create it before build(),
	// the YAML entry OrdersPanel(name=ordersPanel) then uses this instance
	private final OrdersPanel ordersPanel;

	// set by the build
	private JLabel lblStatus;

	public MainFrame(OrderService service) {
		ordersPanel = new OrdersPanel(service);
		SwingJavaBuilder.build(this, ResourceBundle.getBundle(MainFrame.class.getName()));
	}

	// newCustomerAction: onAction=newCustomer
	private void newCustomer() {
		CustomerDialog dialog = new CustomerDialog(this, new Customer());
		dialog.setVisible(true); // modal: returns when the dialog is closed
		if (dialog.isSaved()) {
			lblStatus.setText("Saved " + dialog.getCustomer().getLastName());
		}
	}

	// exitAction: onAction=[$confirm, exit] asks "Are you sure?" first
	private void exit() {
		dispose();
	}

	public static void main(String[] args) {
		OrderService demo = () -> List.of(
				new Order("A-001", "Smith", new BigDecimal("120.50")),
				new Order("A-002", "Rossi", new BigDecimal("75.00")));
		SwingUtilities.invokeLater(() -> new MainFrame(demo).setVisible(true));
	}
}
```
