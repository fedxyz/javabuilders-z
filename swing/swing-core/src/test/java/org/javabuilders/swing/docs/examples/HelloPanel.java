package org.javabuilders.swing.docs.examples;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import org.javabuilders.swing.SwingJavaBuilder;

public class HelloPanel extends JPanel {

	// set by the build: same name as in the YAML file
	private JTextField txtName;
	private JLabel lblGreeting;

	public HelloPanel() {
		SwingJavaBuilder.build(this);
	}

	// called by onAction=greet
	private void greet() {
		lblGreeting.setText("Hello, " + txtName.getText());
	}
}
