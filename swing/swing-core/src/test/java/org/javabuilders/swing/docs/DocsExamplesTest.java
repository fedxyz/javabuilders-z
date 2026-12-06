package org.javabuilders.swing.docs;

import static org.junit.Assert.*;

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
import org.javabuilders.swing.docs.examples.OrdersPanel;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

/**
 * Runs the complete examples of the documentation (docs/examples), which include these source files
 */
public class DocsExamplesTest {

	@Before
	public void needsDisplay() {
		Assume.assumeFalse("Needs a display", GraphicsEnvironment.isHeadless());
	}

	@Test
	public void customerDialog() throws Exception {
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
			assertEquals("John", first.getText());
			assertTrue(dialog.isModal());
			assertTrue(dialog.getWidth() > 0);

			// GUI -> bean as the user types
			onEdt(() -> { last.setText("Rossi"); return null; });
			assertEquals("Rossi", customer.getLastName());

			// validation
			onEdt(() -> {
				first.setText("");
				email.setText("not an email");
				birth.setText("31/02/2025");
				return null;
			});
			ValidationMessageList messages = dialog.getResult().getValidationMessages();
			assertEquals(messages.toString(), 3, messages.size());
			assertEquals("\"First name\" is a required field.", messages.get(0).getMessage());

			// OK: $validate passes, save() and close() run
			onEdt(() -> {
				first.setText("Mario");
				email.setText("mario@example.com");
				birth.setText("28/02/2025");
				find(dialog, "btnOk", JButton.class).doClick();
				return null;
			});
			assertTrue(dialog.isSaved());
			assertFalse(dialog.isDisplayable());
			assertEquals("Mario", customer.getFirstName());
		} finally {
			onEdt(() -> { dialog.dispose(); return null; });
		}
	}

	@Test
	public void ordersPanel() throws Exception {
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
		assertEquals("No orders loaded", detail.getText());

		// load() runs in background (progress dialog), then showOrders() on the EDT
		SwingUtilities.invokeLater(refresh::doClick);
		waitUntil(() -> table.getRowCount() == 2);
		assertFalse(loadThread.get().startsWith("AWT-EventQueue"));
		waitUntil(() -> "2 orders".equals(detail.getText()));

		onEdt(() -> { table.setRowSelectionInterval(1, 1); return null; });
		assertEquals("A-002 - Rossi - 75.00", detail.getText());
	}

	@Test
	public void mainFrame() throws Exception {
		MainFrame frame = onEdt(() -> new MainFrame(() -> List.of()));
		try {
			// texts from MainFrame.properties
			assertEquals("Orders", frame.getTitle());
			JTabbedPane tabs = find(frame, "tabs", JTabbedPane.class);
			assertEquals("Orders", tabs.getTitleAt(0));
			assertEquals("Customers", tabs.getTitleAt(1));
			assertTrue(tabs.getComponentAt(0) instanceof OrdersPanel);
			assertEquals("Ready", find(frame, "lblStatus", JLabel.class).getText());

			// action text "&New customer...\tCtrl+N": text, mnemonic and accelerator
			JMenuItem item = (JMenuItem) frame.getJMenuBar().getMenu(0).getMenuComponent(0);
			assertEquals("File", frame.getJMenuBar().getMenu(0).getText());
			assertEquals("New customer...", item.getText());
			assertEquals(KeyEvent.VK_N, item.getMnemonic());
			assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK), item.getAccelerator());
			assertEquals("Create a customer", item.getToolTipText());

			// the toolbar button shares the action
			JButton toolbarButton = find(frame, "newCustomerButton", JButton.class);
			assertSame(item.getAction(), toolbarButton.getAction());
			assertEquals(900, frame.getWidth());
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
