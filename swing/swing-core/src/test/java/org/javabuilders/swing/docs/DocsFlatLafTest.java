package org.javabuilders.swing.docs;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ListResourceBundle;
import com.formdev.flatlaf.FlatLightLaf;
import org.junit.jupiter.api.Assumptions;
import javax.swing.plaf.metal.MetalLookAndFeel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.LookAndFeel;
import java.awt.image.BufferedImage;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.util.List;
import java.util.Map;

import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextField;

import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.swing.SwingJavaBuilder;
import org.javabuilders.swing.handler.property.FlatLafPropertiesHandler;
import org.junit.jupiter.api.Test;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.ui.FlatStylingSupport;

/**
 * Checks the FlatLaf properties of docs/components.md
 */
class DocsFlatLafTest {

	public static class Texts extends ListResourceBundle {
		@Override
		protected Object[][] getContents() {
			return new Object[][] { { "placeholder.search", "Search customer..." } };
		}
	}

	/** A third-party component with its own "style" property */
	public static class StyledPanel extends JPanel {
		private String style;

		public String getStyle() {
			return style;
		}

		public void setStyle(String style) {
			this.style = style;
		}
	}

	private BuildResult build(String yaml) {
		return Builder.buildFromString(SwingJavaBuilder.getConfig(), this, yaml, new Texts());
	}

	@Test
	void namesAreTheFlatLafClientProperties() {
		Map<String, String> names = FlatLafPropertiesHandler.CLIENT_PROPERTIES;
		assertThat(names.get("style")).isEqualTo(FlatClientProperties.STYLE);
		assertThat(names.get("styleClass")).isEqualTo(FlatClientProperties.STYLE_CLASS);
		assertThat(names.get("placeholderText")).isEqualTo(FlatClientProperties.PLACEHOLDER_TEXT);
		assertThat(names.get("showClearButton")).isEqualTo(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON);
		assertThat(names.get("leadingIcon")).isEqualTo(FlatClientProperties.TEXT_FIELD_LEADING_ICON);
		assertThat(names.get("trailingIcon")).isEqualTo(FlatClientProperties.TEXT_FIELD_TRAILING_ICON);
		assertThat(names.get("selectAllOnFocusPolicy")).isEqualTo(FlatClientProperties.SELECT_ALL_ON_FOCUS_POLICY);
		assertThat(names.get("buttonType")).isEqualTo(FlatClientProperties.BUTTON_TYPE);
		assertThat(names.get("outline")).isEqualTo(FlatClientProperties.OUTLINE);
		assertThat(names.get("minimumWidth")).isEqualTo(FlatClientProperties.MINIMUM_WIDTH);
		assertThat(names.get("roundRect")).isEqualTo(FlatClientProperties.COMPONENT_ROUND_RECT);
		assertThat(names).hasSize(11);
	}

	@Test
	void propertiesSetTheClientProperties() {
		BuildResult r = build("""
			JPanel:
			    - JTextField(name=txtSearch, placeholderText=placeholder.search, showClearButton=true, leadingIcon=images/save.png, selectAllOnFocusPolicy=always, outline=error, minimumWidth=120, roundRect=true, style=arc:8;borderWidth:2, styleClass=large)
			    - JButton(name=btnHelp, buttonType=help)
			""");
		JTextField search = (JTextField) r.get("txtSearch");
		assertThat(search.getClientProperty(FlatClientProperties.PLACEHOLDER_TEXT)).isEqualTo("Search customer...");
		assertThat(search.getClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON)).isEqualTo(Boolean.TRUE);
		assertThat(search.getClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON)).isInstanceOf(Icon.class);
		assertThat(search.getClientProperty(FlatClientProperties.SELECT_ALL_ON_FOCUS_POLICY)).isEqualTo("always");
		assertThat(search.getClientProperty(FlatClientProperties.OUTLINE)).isEqualTo("error");
		assertThat(search.getClientProperty(FlatClientProperties.MINIMUM_WIDTH)).isEqualTo(120);
		assertThat(search.getClientProperty(FlatClientProperties.COMPONENT_ROUND_RECT)).isEqualTo(Boolean.TRUE);
		assertThat(search.getClientProperty(FlatClientProperties.STYLE)).isEqualTo("arc:8;borderWidth:2");
		assertThat(search.getClientProperty(FlatClientProperties.STYLE_CLASS)).isEqualTo("large");
		assertThat(((JButton) r.get("btnHelp")).getClientProperty(FlatClientProperties.BUTTON_TYPE)).isEqualTo("help");
	}

	@Test
	void styleWithoutSpacesIsValidForFlatLaf() {
		// ": " cannot be used in the compact form: FlatLaf accepts the style without spaces
		Map<String, Object> style = FlatStylingSupport.parse("arc:8;borderWidth:2");
		assertThat(style).containsEntry("arc", 8).containsEntry("borderWidth", 2);
	}

	@Test
	void styleWithSpacesInTheFullForm() {
		BuildResult r = build("""
			JPanel:
			    - JTextField: {name: txtCode, style: "arc: 8; borderWidth: 2"}
			""");
		assertThat(((JTextField) r.get("txtCode")).getClientProperty(FlatClientProperties.STYLE)).isEqualTo("arc: 8; borderWidth: 2");
	}

	@Test
	void aRealPropertyOfTheComponentWins() {
		BuildResult r = build("""
			JPanel:
			    - StyledPanel(name=pnlStyled, style=dark)
			""");
		StyledPanel panel = (StyledPanel) r.get("pnlStyled");
		assertThat(panel.getStyle()).isEqualTo("dark");
		assertThat(panel.getClientProperty(FlatClientProperties.STYLE)).isNull();
	}

	private StyledPanel pnlStyled;

	@Test
	void placeholderIsTranslatedOnce() {
		SwingJavaBuilder.getConfig().setMarkInvalidResourceBundleKeys(true); // a second translation would show #...#
		try {
			for (String yaml : new String[] {
					"JPanel:\n    - JTextField(name=t, placeholderText=placeholder.search)\n",
					"JPanel:\n    - JTextField(name=t, showClearButton=true, placeholderText=placeholder.search, outline=error)\n" }) {
				JTextField t = (JTextField) build(yaml).get("t");
				assertThat(t.getClientProperty(FlatClientProperties.PLACEHOLDER_TEXT)).isEqualTo("Search customer...");
			}
		} finally {
			SwingJavaBuilder.getConfig().setMarkInvalidResourceBundleKeys(false);
		}
	}

	@Test
	void documentedValuesAreTheFlatLafOnes() {
		assertThat(List.of("help", "square", "roundRect", "tab", "toolBarButton", "borderless")).containsExactly(
				FlatClientProperties.BUTTON_TYPE_HELP, FlatClientProperties.BUTTON_TYPE_SQUARE,
				FlatClientProperties.BUTTON_TYPE_ROUND_RECT, FlatClientProperties.BUTTON_TYPE_TAB,
				FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON, FlatClientProperties.BUTTON_TYPE_BORDERLESS);
		assertThat(List.of("error", "warning", "success")).containsExactly(FlatClientProperties.OUTLINE_ERROR,
				FlatClientProperties.OUTLINE_WARNING, FlatClientProperties.OUTLINE_SUCCESS);
		assertThat(List.of("never", "once", "always")).containsExactly(
				FlatClientProperties.SELECT_ALL_ON_FOCUS_POLICY_NEVER, FlatClientProperties.SELECT_ALL_ON_FOCUS_POLICY_ONCE,
				FlatClientProperties.SELECT_ALL_ON_FOCUS_POLICY_ALWAYS);
	}

	@Test
	void worksWithFlatLafAndWithAnotherLookAndFeel() throws Exception {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
		LookAndFeel previous = UIManager.getLookAndFeel();
		try {
			for (LookAndFeel laf : new LookAndFeel[] { new FlatLightLaf(), new MetalLookAndFeel() }) {
				UIManager.setLookAndFeel(laf);
				SwingUtilities.invokeAndWait(() -> {
					JPanel panel = (JPanel) build("""
						JPanel:
						    - JTextField(name=t, placeholderText=placeholder.search, showClearButton=true, style=arc:8;borderWidth:2, outline=error)
						    - JButton(name=b, text=Help, buttonType=help)
						""").getRoot();
					panel.setSize(300, 60);
					panel.doLayout();
					BufferedImage image = new BufferedImage(300, 60, BufferedImage.TYPE_INT_ARGB);
					Graphics2D g = image.createGraphics();
					panel.paint(g); // FlatLaf reads (and parses) the client properties while painting
					g.dispose();
				});
			}
		} finally {
			UIManager.setLookAndFeel(previous);
		}
	}
}
