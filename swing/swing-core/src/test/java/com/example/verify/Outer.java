package com.example.verify;

import javax.swing.JPanel;

import org.javabuilders.swing.SwingJavaBuilder;

public class Outer {
	/** Built from Outer.InnerPanel.yml */
	public static class InnerPanel extends JPanel {
		public InnerPanel() {
			SwingJavaBuilder.build(this);
		}
	}
}
