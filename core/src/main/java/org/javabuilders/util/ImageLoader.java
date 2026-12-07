package org.javabuilders.util;

import java.awt.Image;
import java.awt.MediaTracker;
import java.awt.image.BaseMultiResolutionImage;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.net.URI;
import java.net.URL;
import java.util.List;
import java.util.Locale;

import javax.swing.Icon;
import javax.swing.ImageIcon;

import org.javabuilders.BuildException;

/**
 * Loads the icons and images of the YAML files:
 * <ul>
 * <li>{@code .svg} files with FlatSVGIcon of FlatLaf Extras ({@code com.formdev:flatlaf-extras} 2.0 or later), found
 * at runtime: the library does not depend on it. They stay sharp at any scale.</li>
 * <li>other files with {@link ImageIcon}, as always; if a {@code name@2x.ext} file is next to {@code name.ext}, the
 * two make a multi-resolution image: the @2x one is painted on HiDPI screens (scale over 100%).</li>
 * </ul>
 */
public final class ImageLoader {

	private static final String SVG_ICON = "com.formdev.flatlaf.extras.FlatSVGIcon";
	private static final String SVG_UTILS = "com.formdev.flatlaf.extras.FlatSVGUtils";

	private ImageLoader() {
	}

	/** @return true if the URL is an .svg file */
	public static boolean isSvg(URL url) {
		return url.getPath().toLowerCase(Locale.ROOT).endsWith(".svg");
	}

	/**
	 * @param url An image file
	 * @return the icon
	 */
	public static Icon loadIcon(URL url) {
		if (isSvg(url)) {
			return svgIcon(url);
		}
		URL hiRes = hiResVariant(url);
		if (hiRes == null) {
			return new ImageIcon(url);
		}
		ImageIcon base = new ImageIcon(url);
		ImageIcon high = new ImageIcon(hiRes);
		if (high.getImageLoadStatus() != MediaTracker.COMPLETE) {
			throw new BuildException("Unable to read the image {0}", hiRes);
		}
		if (base.getImageLoadStatus() != MediaTracker.COMPLETE) {
			return base; // as without the @2x file
		}
		ImageIcon icon = new ImageIcon(new BaseMultiResolutionImage(base.getImage(), high.getImage()));
		icon.setDescription(base.getDescription());
		return icon;
	}

	/**
	 * @param url An image file
	 * @return the image: for an .svg, a multi-resolution image of its size
	 */
	public static Image loadSvgImage(URL url) {
		Icon icon = svgIcon(url);
		try {
			return (Image) icon.getClass().getMethod("getImage").invoke(icon);
		} catch (ReflectiveOperationException ex) {
			throw new BuildException(ex, "Unable to create the image of {0}", url);
		}
	}

	/**
	 * @param url An .svg file
	 * @return the images of the window icon, in the sizes used by the operating systems (16x16 to 256x256...)
	 */
	@SuppressWarnings("unchecked")
	public static List<Image> loadSvgWindowImages(URL url) {
		svgIcon(url); // checks the file
		try {
			return (List<Image>) svgClass(SVG_UTILS, url).getMethod("createWindowIconImages", URL.class).invoke(null, url);
		} catch (InvocationTargetException ex) {
			throw new BuildException(ex.getCause(), "Unable to read the SVG image {0}: {1}", url, ex.getCause().getMessage());
		} catch (ReflectiveOperationException ex) {
			throw missingExtras(url);
		}
	}

	private static Icon svgIcon(URL url) {
		Icon icon;
		try {
			icon = (Icon) svgClass(SVG_ICON, url).getConstructor(URL.class).newInstance(url);
		} catch (InvocationTargetException ex) {
			throw new BuildException(ex.getCause(), "Unable to read the SVG image {0}: {1}", url, ex.getCause().getMessage());
		} catch (ReflectiveOperationException ex) {
			throw missingExtras(url);
		}
		// getIconWidth() loads the file; FlatSVGIcon reports a file it cannot read only with hasFound()
		boolean read = icon.getIconWidth() > 0 && icon.getIconHeight() > 0;
		try {
			read &= (Boolean) icon.getClass().getMethod("hasFound").invoke(icon);
		} catch (ReflectiveOperationException ex) {
			// not in this version: only the size is checked
		}
		if (!read) {
			throw new BuildException("Unable to read the SVG image {0}", url);
		}
		return icon;
	}

	private static Class<?> svgClass(String name, URL url) throws ClassNotFoundException {
		ClassLoader context = Thread.currentThread().getContextClassLoader();
		try {
			return Class.forName(name, true, ImageLoader.class.getClassLoader());
		} catch (ClassNotFoundException ex) {
			if (context == null) {
				throw ex;
			}
			return Class.forName(name, true, context);
		}
	}

	private static BuildException missingExtras(URL url) {
		return new BuildException("The SVG image {0} needs FlatLaf Extras on the classpath "
				+ "(com.formdev:flatlaf-extras, version 2.0 or later)", url);
	}

	/** @return the URL of name@2x.ext, if it exists */
	static URL hiResVariant(URL url) {
		String s = url.toExternalForm();
		int slash = s.lastIndexOf('/');
		int dot = s.lastIndexOf('.');
		if (dot <= slash || s.substring(slash + 1, dot).endsWith("@2x")) {
			return null;
		}
		try {
			URL variant = URI.create(s.substring(0, dot) + "@2x" + s.substring(dot)).toURL();
			try (InputStream in = variant.openStream()) {
				return variant;
			}
		} catch (IOException | IllegalArgumentException ex) {
			return null;
		}
	}
}
