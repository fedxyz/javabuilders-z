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
