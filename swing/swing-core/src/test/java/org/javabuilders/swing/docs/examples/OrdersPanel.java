package org.javabuilders.swing.docs.examples;

import java.util.List;

import javax.swing.JLabel;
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

	// tblOrders: onSelection=orderSelected
	private void orderSelected(ListSelectionEvent event) {
		int row = tblOrders.getSelectedRow();
		if (!event.getValueIsAdjusting() && row >= 0) {
			Order order = ordersModel.getOrderAt(tblOrders.convertRowIndexToModel(row));
			lblDetail.setText(order.number() + " - " + order.customer() + " - " + order.total());
		}
	}
}
