package com.example.verify;

import javax.swing.JPanel;

/** Its class cannot even be initialized (e.g. a static connection): the YAML validator must not initialize it */
public class StaticInitPanel extends JPanel {
	static final Object CONNECTION = connect();

	private static Object connect() {
		throw new IllegalStateException("no database");
	}

	private void save() {
	}
}
