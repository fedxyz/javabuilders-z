package org.javabuilders.swing.test;

import static org.junit.Assert.*;

import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.swing.SwingJavaBuilder;
import org.junit.Test;

/**
 * The "List" alias is the AWT list component (it used to point to the java.util.List interface)
 */
public class AwtListAliasTest {

	@Test
	public void listAliasIsTheAwtComponent() {
		assertEquals(java.awt.List.class, SwingJavaBuilder.getConfig().getClassType("List"));

		BuildResult r = Builder.buildFromString(SwingJavaBuilder.getConfig(), this,
				"JPanel:\n    - List(name=items, multipleMode=true)\n");
		java.awt.List items = (java.awt.List) r.get("items");
		assertTrue(items.isMultipleMode());
	}
}
