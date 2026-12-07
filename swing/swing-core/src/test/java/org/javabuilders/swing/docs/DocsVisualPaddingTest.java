package org.javabuilders.swing.docs;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Component;
import java.awt.GraphicsEnvironment;
import javax.swing.JPanel;
import javax.swing.LookAndFeel;
import javax.swing.UIManager;

import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.swing.SwingJavaBuilder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.formdev.flatlaf.FlatIntelliJLaf;
import com.formdev.flatlaf.FlatLightLaf;

import net.miginfocom.swing.SwingComponentWrapper;

/** Checks the visual padding section of docs/layout.md, with FlatLaf. */
class DocsVisualPaddingTest {

	private LookAndFeel previous;

	@BeforeEach
	void flatLaf() throws Exception {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
		previous = UIManager.getLookAndFeel();
		UIManager.setLookAndFeel(new FlatIntelliJLaf());
	}

	@AfterEach
	void restore() throws Exception {
		SwingComponentWrapper.setVisualPaddingEnabled(true);
		UIManager.setLookAndFeel(previous);
	}

	/** The y of the two text fields and their height, laid out at their preferred size */
	private int[] rows(String layoutConstraints) {
		BuildResult r = Builder.buildFromString(SwingJavaBuilder.getConfig(), this, """
			JPanel(name=root):
			    - MigLayout: |
			""" + layoutConstraints + """
			        txtFirst
			        txtSecond
			""");
		JPanel root = (JPanel) r.get("root");
		root.setSize(root.getPreferredSize());
		root.doLayout();
		Component first = (Component) r.get("txtFirst"), second = (Component) r.get("txtSecond");
		return new int[] {first.getY(), second.getY(), first.getHeight()};
	}

	@Test
	void visibleEdgesAreLaidOut() {
		// FlatIntelliJLaf: focus width 2 around a field 28 high, insets and gap 6 measured from the visible edges
		assertThat(rows("")).containsExactly(4, 34, 28);
	}

	@Test
	void noVisualPaddingInOneLayout() {
		assertThat(rows("        [[novisualpadding]]\n")).containsExactly(6, 40, 28);
	}

	@Test
	void noVisualPaddingInTheApplication() {
		SwingComponentWrapper.setVisualPaddingEnabled(false);
		assertThat(rows("")).containsExactly(6, 40, 28);
	}

	@Test
	void noFocusWidthNoPadding() throws Exception {
		UIManager.setLookAndFeel(new FlatLightLaf());
		assertThat(UIManager.getInt("Component.focusWidth")).isZero();
		assertThat(rows("")).containsExactly(6, 36, 24);
	}
}
