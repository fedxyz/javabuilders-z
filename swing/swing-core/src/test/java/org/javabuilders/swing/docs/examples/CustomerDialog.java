package org.javabuilders.swing.docs.examples;

import java.awt.Frame;

import javax.swing.JDialog;
import javax.swing.JTextField;

import org.javabuilders.BuildResult;
import org.javabuilders.swing.SwingJavaBuilder;

/**
 * Edits a customer. Built from CustomerDialog.yml (same package, same name).
 */
public class CustomerDialog extends JDialog {

	private final Customer customer;
	private boolean saved = false;

	// set by the build: same name as in the YAML file
	private JTextField txtFirstName;
	private final BuildResult result;

	public CustomerDialog(Frame owner, Customer customer) {
		super(owner);
		this.customer = customer; // before build(): the bind: section reads it
		result = SwingJavaBuilder.build(this);
		setLocationRelativeTo(owner);
	}

	// public: used by the bind: section as this.customer
	public Customer getCustomer() {
		return customer;
	}

	/** @return true if the user confirmed with OK */
	public boolean isSaved() {
		return saved;
	}

	public BuildResult getResult() {
		return result;
	}

	// onAction=[$validate, save, close]: runs only if the validation passed
	private void save() {
		// nothing to copy: the bind: section has already updated the customer
		saved = true;
	}

	private void close() {
		setVisible(false);
		dispose();
	}
}
