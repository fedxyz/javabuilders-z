/**
 * 
 */
package org.javabuilders.swing.handler.event.background;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Frame;
import java.awt.Window;
import java.io.IOException;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JProgressBar;

import org.javabuilders.BuildException;
import org.javabuilders.BuildResult;
import org.javabuilders.annotations.BuildFile;
import org.javabuilders.event.BackgroundEvent;
import org.javabuilders.event.CancelStatus;
import org.javabuilders.swing.SwingJavaBuilder;
import org.javabuilders.swing.SwingJavaBuilderUtils;
import org.javabuilders.util.BuilderUtils;

/**
 * Background dialog
 * @author Jacek Furmankiewicz
 */
@SuppressWarnings("serial")
@BuildFile("BackgroundDialog.yml")
public class BackgroundDialog extends JDialog {
	
	@SuppressWarnings("unused")
	private JProgressBar progressBar = null;
	private BackgroundEvent event = null;
	private BuildResult result = null;
	private JPanel mainPanel;
	
	/**
	 * Constructor
	 * @throws BuildException 
	 * @throws IOException 
	 */
	public BackgroundDialog(BackgroundEvent event, BuildResult result) throws IOException, BuildException {
		// owned by the window of the source: a dialog without owner is a normal window for the window manager
		// (a tiling one such as i3 tiles it), with an owner it is a dialog above its window
		super(ownerOf(event == null ? null : event.getSource()));
		BuilderUtils.validateNotNullAndNotEmpty("event", event);
		this.event = event;
		this.result = result;
		SwingJavaBuilder.build(this);
		mainPanel.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY));
		setLocationRelativeTo((Component) SwingJavaBuilderUtils.getTopLevelParent(event.getSource())); //centers around source window
		pack();
	}

	/**
	 * The window of a component: through the parents, and through the invoker of a popup menu (a menu item of a
	 * menu or of a popup menu). A window that is not a frame or a dialog (e.g. the heavyweight window of a popup)
	 * is replaced by its owner.
	 * @return the window, or null (the dialog then has the shared hidden owner of Swing, as before)
	 */
	static Window ownerOf(Object source) {
		Component c = source instanceof Component component ? component : null;
		while (c != null && !(c instanceof Window)) {
			c = c instanceof JPopupMenu popup && popup.getInvoker() != null ? popup.getInvoker() : c.getParent();
		}
		Window window = (Window) c;
		while (window != null && !(window instanceof Frame) && !(window instanceof Dialog)) {
			window = window.getOwner();
		}
		return window;
	}

	/**
	 * @return The current background event
	 */
	public BackgroundEvent getEvent() {
		return event;
	}
	
	/**
	 * Requests task to be cancelled.
	 */
	@SuppressWarnings("unused")
	private void requestCancel() {
		int response = JOptionPane.showConfirmDialog(this, result.getResource("message.cancelConfirm"),
				result.getResource("title.cancelTask"), JOptionPane.YES_NO_OPTION);
		
		if (response == JOptionPane.YES_OPTION) {
			getEvent().setCancelStatus(CancelStatus.REQUESTED);
		}
	}

}
