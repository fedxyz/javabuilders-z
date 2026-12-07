package com.example.devmode;

import javax.swing.JLabel;
import javax.swing.JPanel;

import org.javabuilders.swing.SwingJavaBuilder;

/**
 * A controller of an application (the development mode is ignored for the library's own classes, in the
 * org.javabuilders packages). Built from DevModePanel.yml: the classpath copy, or the one in javabuilders.dev.src
 */
public class DevModePanel extends JPanel {

	private JLabel lblMessage;

	public DevModePanel() {
		SwingJavaBuilder.build(this);
	}

	public String getMessage() {
		return lblMessage.getText();
	}
}
