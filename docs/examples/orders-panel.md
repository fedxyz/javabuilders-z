# Example: orders panel

A panel with a table of orders, loaded in background from a service, and the details of the selected one.
A second button processes the orders in background and handles its failure with `onException`.

What to notice:

- the panel receives the service in its constructor: whoever contains it must create it before its own
  `build()` (see the [main frame](main-frame.md));
- the `TableModel` is a field created before `build()`: the YAML entry `OrdersTableModel(name=ordersModel)`
  puts that instance in the table;
- `onAction=[load, showOrders]`: `load()` runs in background with a progress dialog and only stores the
  result; `showOrders()` runs afterwards on the event dispatch thread and updates the GUI;
- `selectionMode=singleSelection` is the constant `ListSelectionModel.SINGLE_SELECTION` in camel case;
- `onSelection` passes a `ListSelectionEvent`: skip the events with `getValueIsAdjusting()`;
- `onAction=[process, showProcessed], onException=processFailed`: `process()` has no try/catch. If it throws,
  `showProcessed()` is not called and `processFailed()` receives the exception on the event dispatch thread:
  it clears the data, which may be half processed, and shows the message. It receives every `Exception`,
  like a `catch (Exception e)` (see [onException](../events.md#exceptions-onexception));
- `btnRefresh` has no `onException`: an exception in `load()` is rethrown, as usual;
- `btnRefresh,btnProcess` in the layout: two components side by side in the same cell.

`OrdersPanel.yml`:

<!-- include: swing/swing-core/src/test/resources/org/javabuilders/swing/docs/examples/OrdersPanel.yml -->
```yaml
JPanel:
    - JButton(name=btnRefresh, text=Refresh, onAction=[load, showOrders])
    - JButton(name=btnProcess, text=Process, onAction=[process, showProcessed], onException=processFailed)
    - JScrollPane(name=scroll):
        JTable(name=tblOrders, selectionMode=singleSelection, autoCreateRowSorter=true, onSelection=orderSelected):
            - OrdersTableModel(name=ordersModel)
    - JLabel(name=lblDetail, text=No orders loaded)
    - MigLayout: |
        [grow]
        btnRefresh,btnProcess
        scroll          [grow]
        lblDetail
```

`OrdersPanel.java`:

<!-- include: swing/swing-core/src/test/java/org/javabuilders/swing/docs/examples/OrdersPanel.java -->
```java
package org.javabuilders.swing.docs.examples;

import java.util.List;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.event.ListSelectionEvent;

import org.javabuilders.annotations.DoInBackground;
import org.javabuilders.event.BackgroundEvent;
import org.javabuilders.swing.SwingJavaBuilder;

/**
 * Lists the orders and shows the selected one. Built from OrdersPanel.yml.
 */
public class OrdersPanel extends JPanel {

	private final OrderService service;

	// created before build(): the YAML entry OrdersTableModel(name=ordersModel) uses this instance
	private final OrdersTableModel ordersModel = new OrdersTableModel();

	// set by the build
	private JTable tblOrders;
	private JLabel lblDetail;

	private List<Order> loaded = List.of();

	public OrdersPanel(OrderService service) {
		this.service = service;
		SwingJavaBuilder.build(this);
	}

	// btnRefresh: onAction=[load, showOrders]
	// Runs on a background thread, with a progress dialog: no Swing calls here
	@DoInBackground(progressMessage = "Loading orders...")
	private void load(BackgroundEvent event) {
		loaded = service.findAll();
	}

	// Runs on the event dispatch thread, after load() has finished
	private void showOrders() {
		ordersModel.setOrders(loaded);
		lblDetail.setText(loaded.size() + " orders");
	}

	// btnProcess: onAction=[process, showProcessed], onException=processFailed
	// Background thread: no Swing calls, and no try/catch
	@DoInBackground(progressMessage = "Processing orders...")
	private void process(BackgroundEvent event) throws Exception {
		loaded = service.process(loaded);
	}

	// Event dispatch thread, only if process() succeeded
	private void showProcessed() {
		ordersModel.setOrders(loaded);
		lblDetail.setText(loaded.size() + " orders processed");
	}

	// Event dispatch thread, if process() or showProcessed() threw an Exception, like a catch (Exception e):
	// clears the data, which may be half processed
	private void processFailed(Exception error) {
		loaded = List.of();
		ordersModel.setOrders(loaded);
		lblDetail.setText("Processing failed: press Refresh");
		JOptionPane.showMessageDialog(this, error.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
	}

	// tblOrders: onSelection=orderSelected
	private void orderSelected(ListSelectionEvent event) {
		int row = tblOrders.getSelectedRow();
		if (!event.getValueIsAdjusting() && row >= 0) {
			Order order = ordersModel.getOrderAt(tblOrders.convertRowIndexToModel(row));
			lblDetail.setText(order.number() + " - " + order.customer() + " - " + order.total());
		}
	}
}
```

`OrdersTableModel.java`:

<!-- include: swing/swing-core/src/test/java/org/javabuilders/swing/docs/examples/OrdersTableModel.java -->
```java
package org.javabuilders.swing.docs.examples;

import java.util.ArrayList;
import java.util.List;

import javax.swing.table.AbstractTableModel;

public class OrdersTableModel extends AbstractTableModel {

	private static final String[] COLUMNS = { "Number", "Customer", "Total" };

	private List<Order> orders = new ArrayList<>();

	public void setOrders(List<Order> orders) {
		this.orders = new ArrayList<>(orders);
		fireTableDataChanged();
	}

	public Order getOrderAt(int row) {
		return orders.get(row);
	}

	@Override
	public int getRowCount() {
		return orders.size();
	}

	@Override
	public int getColumnCount() {
		return COLUMNS.length;
	}

	@Override
	public String getColumnName(int column) {
		return COLUMNS[column];
	}

	@Override
	public Object getValueAt(int row, int column) {
		Order order = orders.get(row);
		return switch (column) {
			case 0 -> order.number();
			case 1 -> order.customer();
			default -> order.total();
		};
	}
}
```

`Order.java` and `OrderService.java` (`process` is a default method, so a lambda is still a service):

<!-- include: swing/swing-core/src/test/java/org/javabuilders/swing/docs/examples/Order.java -->
```java
package org.javabuilders.swing.docs.examples;

import java.math.BigDecimal;

public record Order(String number, String customer, BigDecimal total) {
}
```

<!-- include: swing/swing-core/src/test/java/org/javabuilders/swing/docs/examples/OrderService.java -->
```java
package org.javabuilders.swing.docs.examples;

import java.util.List;

/** The application service the panel needs (e.g. a database access) */
public interface OrderService {

	List<Order> findAll();

	/**
	 * Processes the orders (e.g. a stored procedure) and returns them updated; it may fail. By default there is
	 * nothing to process.
	 */
	default List<Order> process(List<Order> orders) throws Exception {
		return orders;
	}
}
```
