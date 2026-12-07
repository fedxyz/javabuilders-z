package com.example.verify;

import javax.swing.JPanel;

import org.javabuilders.swing.SwingJavaBuilder;

/** Needs a service in its constructor */
public class ServicePanel extends JPanel {
	private final String service;

	public ServicePanel(String service) {
		this.service = service;
		SwingJavaBuilder.build(this);
	}

	public String getService() {
		return service;
	}
}
