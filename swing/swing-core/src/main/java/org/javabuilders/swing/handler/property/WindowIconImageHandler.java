package org.javabuilders.swing.handler.property;

import java.awt.Image;
import java.awt.Window;
import java.net.URL;

import org.javabuilders.BuildException;
import org.javabuilders.BuildProcess;
import org.javabuilders.BuilderConfig;
import org.javabuilders.Node;
import org.javabuilders.handler.AbstractPropertyHandler;
import org.javabuilders.handler.type.ImageAsValueHandler;
import org.javabuilders.util.BuilderUtils;
import org.javabuilders.util.ImageLoader;

/**
 * iconImage of a window: an .svg file sets the icon in all the sizes the operating system uses
 * (Window.setIconImages), since a window icon does not use the variants of a multi-resolution image.
 * Other files are set as before (Window.setIconImage).
 */
public class WindowIconImageHandler extends AbstractPropertyHandler {

	public static final String ICON_IMAGE = "iconImage";

	private static final WindowIconImageHandler singleton = new WindowIconImageHandler();

	public static WindowIconImageHandler getInstance() {
		return singleton;
	}

	private WindowIconImageHandler() {
		super(ICON_IMAGE);
	}

	public void handle(BuilderConfig config, BuildProcess process, Node node, String key) throws BuildException {
		Window window = (Window) node.getMainObject();
		Object value = node.getProperty(key);
		if (value instanceof Image image) {
			window.setIconImage(image);
			return;
		}
		URL url = BuilderUtils.getResourceURL(process, String.valueOf(value));
		try {
			if (url != null && ImageLoader.isSvg(url)) {
				window.setIconImages(ImageLoader.loadSvgWindowImages(url));
			} else {
				window.setIconImage(ImageAsValueHandler.getInstance().getValue(process, node, key, value));
			}
		} catch (Exception e) {
			// the same message as the other properties
			throw new BuildException(e, "Unable to process property {0}.{1} : {2}", window.getClass().getSimpleName(), key, e.getMessage());
		}
	}

	public Class<?> getApplicableClass() {
		return Window.class;
	}
}
