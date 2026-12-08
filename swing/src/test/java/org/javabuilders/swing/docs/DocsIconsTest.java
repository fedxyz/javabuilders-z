package org.javabuilders.swing.docs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.awt.image.MultiResolutionImage;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.List;

import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.LookAndFeel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.plaf.metal.MetalLookAndFeel;

import org.javabuilders.BuildException;
import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.swing.SwingAction;
import org.javabuilders.swing.SwingJavaBuilder;
import org.javabuilders.util.ImageLoader;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.extras.FlatSVGIcon;

/**
 * Checks the icons section of docs/components.md: .svg icons and @2x images for HiDPI screens
 */
class DocsIconsTest {

	private static final int RED = 0xFF0000; // images/hd.png, 16x16
	private static final int BLUE = 0x0000FF; // images/hd@2x.png, 32x32

	/** A component with an Image property other than a window icon */
	public static class Picture extends JPanel {
		private Image image;

		public Image getImage() {
			return image;
		}

		public void setImage(Image image) {
			this.image = image;
		}
	}

	private BuildResult build(String yaml) {
		if (!SwingJavaBuilder.getConfig().getTypeAliases().containsKey("Picture")) {
			SwingJavaBuilder.getConfig().addType(Picture.class);
		}
		return Builder.buildFromString(SwingJavaBuilder.getConfig(), this, yaml);
	}

	private Icon buttonIcon(String path) {
		return ((JButton) build("JPanel:\n    - JButton(name=b, icon=" + path + ")\n").get("b")).getIcon();
	}

	/** Paints the icon as on a screen at the given scale, returns the color of the center */
	private static int paintedColor(Icon icon, int scale) {
		BufferedImage image = new BufferedImage(16 * scale, 16 * scale, BufferedImage.TYPE_INT_RGB);
		var g = image.createGraphics();
		g.scale(scale, scale);
		icon.paintIcon(null, g, 0, 0);
		g.dispose();
		return image.getRGB(8 * scale, 8 * scale) & 0xFFFFFF;
	}

	@Test
	void pngWithoutHiResVariantIsAsBefore() {
		Icon icon = buttonIcon("images/save.png");
		assertThat(icon).isExactlyInstanceOf(ImageIcon.class);
		assertThat(((ImageIcon) icon).getImage()).isNotInstanceOf(MultiResolutionImage.class);
		assertThat(icon.getIconWidth()).isEqualTo(16);
	}

	@Test
	void pngWithHiResVariant() {
		ImageIcon icon = (ImageIcon) buttonIcon("images/hd.png");
		assertThat(icon.getIconWidth()).isEqualTo(16);
		assertThat(icon.getIconHeight()).isEqualTo(16);
		assertThat(icon.getImage()).isInstanceOf(MultiResolutionImage.class);
		assertThat(icon.getDescription()).endsWith("images/hd.png");
		assertThat(paintedColor(icon, 1)).as("100%: the 16x16 image").isEqualTo(RED);
		assertThat(paintedColor(icon, 2)).as("200%: the @2x image").isEqualTo(BLUE);
	}

	@Test
	void svgIcon() {
		Icon icon = buttonIcon("images/star.svg");
		assertThat(icon).isInstanceOf(FlatSVGIcon.class);
		assertThat(icon.getIconWidth()).as("the size of the SVG").isEqualTo(16);
		assertThat(icon.getIconHeight()).isEqualTo(16);
		assertThat(paintedColor(icon, 2)).as("painted at 200%").isNotEqualTo(0x000000);
	}

	@Test
	void svgInEveryIconProperty() {
		BuildResult r = build("""
			JPanel:
			    - Action(name=saveAction, text=Save, icon=images/star.svg)
			    - JTextField(name=txtSearch, leadingIcon=images/star.svg)
			    - JTabbedPane(name=tabs):
			        - JPanel(name=tabGeneral, tabTitle=General, tabIcon=images/star.svg)
			""");
		assertThat(((SwingAction) r.get("saveAction")).getIcon()).isInstanceOf(FlatSVGIcon.class);
		assertThat(((JTextField) r.get("txtSearch")).getClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON))
			.isInstanceOf(FlatSVGIcon.class);
		assertThat(((JTabbedPane) r.get("tabs")).getIconAt(0)).isInstanceOf(FlatSVGIcon.class);
	}

	@Test
	void svgImageProperty() {
		Image image = ((Picture) build("JPanel:\n    - Picture(name=p, image=images/star.svg)\n").get("p")).getImage();
		assertThat(image).isInstanceOf(MultiResolutionImage.class);
		assertThat(image.getWidth(null)).isEqualTo(16);
	}

	@Test
	void disabledIcons() throws Exception {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
		LookAndFeel previous = UIManager.getLookAndFeel();
		try {
			for (LookAndFeel laf : new LookAndFeel[] { new MetalLookAndFeel(), new FlatLightLaf() }) {
				UIManager.setLookAndFeel(laf);
				SwingUtilities.invokeAndWait(() -> {
					for (String path : new String[] { "images/hd.png", "images/star.svg" }) {
						JButton button = (JButton) build("JPanel:\n    - JButton(name=b, enabled=false, icon=" + path + ")\n").get("b");
						Icon disabled = button.getDisabledIcon();
						assertThat(disabled).as(laf.getName() + " " + path).isNotNull();
						assertThat(disabled.getIconWidth()).as(laf.getName() + " " + path).isEqualTo(16);
					}
				});
			}
		} finally {
			UIManager.setLookAndFeel(previous);
		}
	}

	@Test
	void brokenSvgIsAnError() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> buttonIcon("images/broken.svg"))
			.withMessageContaining("Unable to read the SVG image")
			.withMessageContaining("broken.svg");
	}

	@Test
	void missingFileIsAnErrorAsBefore() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> buttonIcon("images/missing.svg"))
			.withMessageContaining("Unable to find Icon defined by path: images/missing.svg");
	}

	@Test
	void svgWithoutFlatLafExtrasIsAnError() throws Exception {
		// ImageLoader loaded by a class loader that sees the library but not FlatLaf Extras
		URL core = ImageLoader.class.getProtectionDomain().getCodeSource().getLocation();
		URL svg = DocsIconsTest.class.getResource("images/star.svg");
		ClassLoader previous = Thread.currentThread().getContextClassLoader();
		try (URLClassLoader isolated = new URLClassLoader(new URL[] { core }, ClassLoader.getPlatformClassLoader())) {
			Thread.currentThread().setContextClassLoader(isolated);
			Class<?> loader = isolated.loadClass(ImageLoader.class.getName());
			assertThatExceptionOfType(InvocationTargetException.class)
				.isThrownBy(() -> loader.getMethod("loadIcon", URL.class).invoke(null, svg))
				.satisfies(ex -> assertThat(ex.getCause().getMessage())
					.contains("needs FlatLaf Extras on the classpath (com.formdev:flatlaf-extras, version 2.0 or later)"));
		} finally {
			Thread.currentThread().setContextClassLoader(previous);
		}
	}

	@Test
	void windowIconImage() throws Exception {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
		SwingUtilities.invokeAndWait(() -> {
			JFrame png = (JFrame) build("JFrame(name=frame, iconImage=images/save.png):\n    - JLabel(name=l1, text=A)\n").get("frame");
			JFrame svg = (JFrame) build("JFrame(name=frame, iconImage=images/star.svg):\n    - JLabel(name=l1, text=A)\n").get("frame");
			try {
				assertThat(png.getIconImages()).as("a PNG: one image, as before").hasSize(1);
				List<Image> images = svg.getIconImages();
				assertThat(images).as("an SVG: the sizes of the window icons").hasSizeGreaterThan(1);
				assertThat(images.stream().map(i -> i.getWidth(null))).contains(16, 32);
			} finally {
				png.dispose();
				svg.dispose();
			}
		});
	}

	@Test
	void windowIconMissingFileMessageIsAsBefore() throws Exception {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
		SwingUtilities.invokeAndWait(() -> assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> build("JFrame(name=frame, iconImage=images/missing.png):\n    - JLabel(name=l1, text=A)\n"))
			.withMessageContaining("Unable to process property JFrame.iconImage : Unable to find Image defined by path: images/missing.png"));
	}
}
