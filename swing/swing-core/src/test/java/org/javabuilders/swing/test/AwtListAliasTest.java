package org.javabuilders.swing.test;

import static org.assertj.core.api.Assertions.assertThat;

import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.swing.SwingJavaBuilder;
import org.junit.jupiter.api.Test;

/**
 * The "List" alias is the AWT list component (it used to point to the java.util.List interface)
 */
class AwtListAliasTest {

	@Test
	void listAliasIsTheAwtComponent() {
		assertThat(SwingJavaBuilder.getConfig().getClassType("List")).isEqualTo(java.awt.List.class);

		BuildResult r = Builder.buildFromString(SwingJavaBuilder.getConfig(), this,
				"JPanel:\n    - List(name=items, multipleMode=true)\n");
		java.awt.List items = (java.awt.List) r.get("items");
		assertThat(items.isMultipleMode()).isTrue();
	}
}
