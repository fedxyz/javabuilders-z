package com.example.verify;

import org.javabuilders.swing.SwingJavaBuilder;

/** Like the startup code of an application: package-private, private constructor, instance method */
final class StartupSetup {

	private StartupSetup() {
	}

	void load() {
		SwingJavaBuilder.getConfig().addType(CustomField.class);
	}
}
