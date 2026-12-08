package com.example.verify;

import javax.swing.JPanel;

import org.javabuilders.swing.SwingJavaBuilder;

/** Its YAML calls a method that does not exist */
public class BrokenPanel extends JPanel {
	public BrokenPanel() {
		SwingJavaBuilder.build(this);
	}
}
