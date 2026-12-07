package org.javabuilders.test.resources;

import java.awt.Component;

import javax.swing.JLabel;
import javax.swing.JPanel;

import org.javabuilders.Builder;
import org.javabuilders.BuilderConfig;
import org.javabuilders.test.TestBuilderConfig;

/** Built from Utf8Panel.yml, saved as UTF-8 with non-ASCII characters */
public class Utf8Panel extends JPanel {

	public static final String TEXT = "Città àèìòù €";

	private JLabel test;

	public Utf8Panel() {
		BuilderConfig config = new TestBuilderConfig(JPanel.class, JLabel.class);
		config.forType(JPanel.class).children(Component.class, 0, Integer.MAX_VALUE);
		Builder.build(config, this);
	}

	public JLabel getLabel() {
		return test;
	}
}
