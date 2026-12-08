package org.javabuilders.swing.docs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import org.javabuilders.handler.validation.ValidationMessageList;
import org.javabuilders.swing.docs.examples.Customer;
import org.javabuilders.swing.docs.examples.CustomerDialog;
import org.javabuilders.swing.docs.examples.MainFrame;
import org.javabuilders.swing.docs.examples.Order;
import org.javabuilders.swing.docs.examples.OrderService;
import org.javabuilders.swing.docs.examples.OrdersPanel;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Runs the complete examples of the documentation (docs/examples), which include these source files
 */
class DocsExamplesTest {

	@BeforeEach
	void needsDisplay() {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(), "Needs a display");
	}

	@Test
	void customerDialog() throws Exception {
		Customer customer = new Customer();
		customer.setFirstName("John");
		customer.setLastName("Smith");

		CustomerDialog dialog = onEdt(() -> new CustomerDialog(null, customer));
		try {
			JTextField first = find(dialog, "txtFirstName", JTextField.class);
			JTextField last = find(dialog, "txtLastName", JTextField.class);
			JTextField email = find(dialog, "txtEmail", JTextField.class);
			JTextField birth = find(dialog, "txtBirthDate", JTextField.class);

			// bean -> GUI when built
			assertThat(first.getText()).isEqualTo("John");
			assertThat(dialog.isModal()).isTrue();
			assertThat(dialog.getWidth()).isGreaterThan(0);

			// GUI -> bean as the user types
			onEdt(() -> { last.setText("Rossi"); return null; });
			assertThat(customer.getLastName()).isEqualTo("Rossi");

			// validation
			onEdt(() -> {
				first.setText("");
				email.setText("not an email");
				birth.setText("31/02/2025");
				return null;
			});
			ValidationMessageList messages = dialog.getResult().getValidationMessages();
			assertThat(messages).as(messages.toString()).hasSize(3);
			assertThat(messages.get(0).getMessage()).isEqualTo("\"First name\" is a required field.");

			// OK: $validate passes, save() and close() run
			onEdt(() -> {
				first.setText("Mario");
				email.setText("mario@example.com");
				birth.setText("28/02/2025");
				find(dialog, "btnOk", JButton.class).doClick();
				return null;
			});
			assertThat(dialog.isSaved()).isTrue();
			assertThat(dialog.isDisplayable()).isFalse();
			assertThat(customer.getFirstName()).isEqualTo("Mario");
		} finally {
			onEdt(() -> { dialog.dispose(); return null; });
		}
	}

	@Test
	void ordersPanel() throws Exception {
		List<Order> orders = List.of(
				new Order("A-001", "Smith", new BigDecimal("120.50")),
				new Order("A-002", "Rossi", new BigDecimal("75.00")));
		AtomicReference<String> loadThread = new AtomicReference<>();
		OrdersPanel panel = onEdt(() -> new OrdersPanel(() -> {
			loadThread.set(Thread.currentThread().getName());
			return orders;
		}));
		JTable table = find(panel, "tblOrders", JTable.class);
		JLabel detail = find(panel, "lblDetail", JLabel.class);
		JButton refresh = find(panel, "btnRefresh", JButton.class);
		assertThat(detail.getText()).isEqualTo("No orders loaded");

		// load() runs in background (progress dialog), then showOrders() on the EDT
		SwingUtilities.invokeLater(refresh::doClick);
		waitUntil(() -> table.getRowCount() == 2);
		assertThat(loadThread.get()).doesNotStartWith("AWT-EventQueue");
		waitUntil(() -> "2 orders".equals(detail.getText()));

		onEdt(() -> { table.setRowSelectionInterval(1, 1); return null; });
		assertThat(detail.getText()).isEqualTo("A-002 - Rossi - 75.00");
	}

	@Test
	void ordersPanelProcess() throws Exception {
		List<Order> orders = List.of(new Order("A-001", "Smith", new BigDecimal("120.50")));
		AtomicReference<Boolean> fail = new AtomicReference<>(false);
		OrdersPanel panel = onEdt(() -> new OrdersPanel(new OrderService() {
			@Override
			public List<Order> findAll() {
				return orders;
			}

			@Override
			public List<Order> process(List<Order> toProcess) throws Exception {
				if (fail.get()) {
					throw new Exception("database not available");
				}
				return toProcess;
			}
		}));
		JTable table = find(panel, "tblOrders", JTable.class);
		JLabel detail = find(panel, "lblDetail", JLabel.class);
		SwingUtilities.invokeLater(find(panel, "btnRefresh", JButton.class)::doClick);
		waitUntil(() -> "1 orders".equals(detail.getText()));

		// process() then showProcessed()
		JButton process = find(panel, "btnProcess", JButton.class);
		SwingUtilities.invokeLater(process::doClick);
		waitUntil(() -> "1 orders processed".equals(detail.getText()));

		// process() fails: onException=processFailed clears the data and shows the error
		fail.set(true);
		SwingUtilities.invokeLater(process::doClick);
		AtomicReference<javax.swing.JDialog> errorDialog = new AtomicReference<>();
		waitUntil(() -> {
			for (java.awt.Window w : java.awt.Window.getWindows()) {
				if (w instanceof javax.swing.JDialog d && d.isShowing() && "Error".equals(d.getTitle())) {
					errorDialog.set(d);
					return true;
				}
			}
			return false;
		});
		javax.swing.JOptionPane pane = findType(errorDialog.get(), javax.swing.JOptionPane.class);
		assertThat(pane.getMessage()).as("the exception of process(), not wrapped").isEqualTo("database not available");
		assertThat(table.getRowCount()).isZero();
		assertThat(detail.getText()).isEqualTo("Processing failed: press Refresh");
		onEdt(() -> { errorDialog.get().dispose(); return null; });
		waitUntil(process::isEnabled);
	}

	static <T> T findType(Container root, Class<T> type) {
		for (Component c : root.getComponents()) {
			if (type.isInstance(c)) {
				return type.cast(c);
			}
			if (c instanceof Container container) {
				T found = findType(container, type);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	@Test
	void mainFrame() throws Exception {
		MainFrame frame = onEdt(() -> new MainFrame(() -> List.of()));
		try {
			// texts from MainFrame.properties
			assertThat(frame.getTitle()).isEqualTo("Orders");
			JTabbedPane tabs = find(frame, "tabs", JTabbedPane.class);
			assertThat(tabs.getTitleAt(0)).isEqualTo("Orders");
			assertThat(tabs.getTitleAt(1)).isEqualTo("Customers");
			assertThat(tabs.getComponentAt(0)).isInstanceOf(OrdersPanel.class);
			assertThat(find(frame, "lblStatus", JLabel.class).getText()).isEqualTo("Ready");

			// action text "&New customer...\tCtrl+N": text, mnemonic and accelerator
			JMenuItem item = (JMenuItem) frame.getJMenuBar().getMenu(0).getMenuComponent(0);
			assertThat(frame.getJMenuBar().getMenu(0).getText()).isEqualTo("File");
			assertThat(item.getText()).isEqualTo("New customer...");
			assertThat(item.getMnemonic()).isEqualTo(KeyEvent.VK_N);
			assertThat(item.getAccelerator()).isEqualTo(KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK));
			assertThat(item.getToolTipText()).isEqualTo("Create a customer");

			// the toolbar button shares the action
			JButton toolbarButton = find(frame, "newCustomerButton", JButton.class);
			assertThat(toolbarButton.getAction()).isSameAs(item.getAction());
			assertThat(frame.getWidth()).isEqualTo(900);
		} finally {
			onEdt(() -> { frame.dispose(); return null; });
		}
	}

	static <T> T onEdt(Callable<T> task) throws Exception {
		AtomicReference<T> result = new AtomicReference<>();
		AtomicReference<Exception> error = new AtomicReference<>();
		SwingUtilities.invokeAndWait(() -> {
			try {
				result.set(task.call());
			} catch (Exception ex) {
				error.set(ex);
			}
		});
		if (error.get() != null) {
			throw error.get();
		}
		return result.get();
	}

	static void waitUntil(Callable<Boolean> condition) throws Exception {
		long end = System.currentTimeMillis() + 10_000;
		while (!onEdt(condition)) {
			if (System.currentTimeMillis() > end) {
				fail("Timed out");
			}
			Thread.sleep(20);
		}
	}

	static <T> T find(Container root, String name, Class<T> type) {
		for (Component c : root instanceof javax.swing.JFrame f ? new Component[] { f.getRootPane() }
				: root instanceof javax.swing.JDialog d ? new Component[] { d.getRootPane() } : root.getComponents()) {
			if (name.equals(c.getName()) && type.isInstance(c)) {
				return type.cast(c);
			}
			if (c instanceof Container container) {
				T found = find(container, name, type);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}
}
