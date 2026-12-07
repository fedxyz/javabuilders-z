package org.javabuilders.swing.docs.examples;

import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.JTextComponent;

import org.javabuilders.BuildException;
import org.javabuilders.BuildProcess;
import org.javabuilders.BuilderConfig;
import org.javabuilders.Node;
import org.javabuilders.handler.AbstractPropertyHandler;

/**
 * A new property for text components: upperCase=true turns what the user types into upper case.
 * Registered with: SwingJavaBuilder.getConfig().forType(JTextComponent.class).propertyHandler(new UpperCaseHandler());
 */
public class UpperCaseHandler extends AbstractPropertyHandler {

	public static final String UPPER_CASE = "upperCase";

	public UpperCaseHandler() {
		super(UPPER_CASE); // the property names this handler takes care of
	}

	@Override
	public void handle(BuilderConfig config, BuildProcess process, Node node, String key) throws BuildException {
		JTextComponent component = (JTextComponent) node.getMainObject();
		Object value = node.getProperties().get(key); // already converted: true/false
		if (Boolean.TRUE.equals(value)) {
			((AbstractDocument) component.getDocument()).setDocumentFilter(new DocumentFilter() {
				@Override
				public void insertString(FilterBypass fb, int offset, String text, AttributeSet attr)
						throws BadLocationException {
					super.insertString(fb, offset, text.toUpperCase(), attr);
				}

				@Override
				public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
						throws BadLocationException {
					super.replace(fb, offset, length, text == null ? null : text.toUpperCase(), attrs);
				}
			});
		}
	}
}
