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
