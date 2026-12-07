package org.javabuilders.swing.docs;

import java.awt.Font;
import java.awt.GraphicsEnvironment;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.util.UIScale;

import net.miginfocom.swing.MigLayout;

/**
 * Run in a separate JVM by DocsHiDpiTest (the Java scale is read when AWT starts): prints the Java scale, the
 * FlatLaf scale and the layout of a text field in a column of 200 pixels with a button.
 * Argument: the size of the default font, or nothing.
 */
public class HiDpiProbe {

	public static void main(String[] args) throws Exception {
		if (args.length > 0) {
			UIManager.put("defaultFont", new Font(Font.SANS_SERIF, Font.PLAIN, Integer.parseInt(args[0])));
		}
		FlatLightLaf.setup();
		SwingUtilities.invokeAndWait(() -> {
			JPanel panel = new JPanel(new MigLayout("", "[200][]"));
			JTextField field = new JTextField();
			JButton button = new JButton("Save");
			panel.add(field, "growx");
			panel.add(button);
			panel.setSize(panel.getPreferredSize());
			panel.doLayout();
			double javaScale = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice()
					.getDefaultConfiguration().getDefaultTransform().getScaleX();
			System.out.println("javaScale=" + javaScale + " flatLafScale=" + UIScale.getUserScaleFactor() + " font="
					+ button.getFont().getSize() + " field=" + field.getWidth() + " gap="
					+ (button.getX() - field.getX() - field.getWidth()) + " button=" + button.getWidth() + "x"
					+ button.getHeight());
		});
		System.exit(0);
	}
}
