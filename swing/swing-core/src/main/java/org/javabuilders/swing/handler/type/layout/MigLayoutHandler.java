/**
 * 
 */
package org.javabuilders.swing.handler.type.layout;

import java.awt.Component;
import java.awt.Container;
import java.util.Map;

import javax.swing.JLabel;

import net.miginfocom.swing.MigLayout;

import org.javabuilders.BuildException;
import org.javabuilders.BuildProcess;
import org.javabuilders.BuilderConfig;
import org.javabuilders.Node;
import org.javabuilders.layout.mig.AbstractMigLayoutHandler;
import org.javabuilders.swing.SwingJavaBuilderUtils;



/**
 * Mig Layout handler
 * @author Jacek Furmankiewcz
 *
 */
public class MigLayoutHandler extends AbstractMigLayoutHandler {

	private final static MigLayoutHandler singleton = new MigLayoutHandler();
	
	/**
	 * @return Singleton
	 */
	public static MigLayoutHandler getInstance() {
		return singleton;
	}
	
	/**
	 * Constructor
	 */
	private MigLayoutHandler() {
		super(JLabel.class,"text");
	}

	/* (non-Javadoc)
	 * @see org.javabuilders.handler.ITypeHandler#createNewInstance(org.javabuilders.BuilderConfig, org.javabuilders.BuildResult, org.javabuilders.Node, java.lang.String, java.util.Map)
	 */
	public Node createNewInstance(BuilderConfig config, BuildProcess result,
			Node parent, String key, Map<String, Object> typeDefinition) throws BuildException {
		
		MigLayout instance = new MigLayout(); 
		return useExistingInstance(config, result, parent, key, typeDefinition, instance);
	}

	/* (non-Javadoc)
	 * @see org.javabuilders.IKeyValueConsumer#getApplicableClass()
	 */
	public Class<?> getApplicableClass() {
		return MigLayout.class;
	}

	/* (non-Javadoc)
	 * @see org.javabuilders.layout.mig.AbstractMigLayoutHandler#applyControlConstraints(org.javabuilders.BuildResult, org.javabuilders.Node, org.javabuilders.Node, java.util.Map)
	 */
	/**
	 * A label created from a string literal in the layout becomes the label of the component at its right
	 * (JLabel.setLabelFor): used by screen readers and as the field name in validation messages
	 */
	@Override
	protected void linkLabel(Object label, Object component) {
		if (label instanceof javax.swing.JLabel jlabel && component instanceof Component component1
				&& !(component instanceof javax.swing.JLabel)) {
			if (jlabel.getLabelFor() == null) {
				jlabel.setLabelFor(component1);
			}
		}
	}

	@Override
	protected void applyControlConstraints(BuildProcess process, Node node, Node components, Map<String, String> layoutConstraints) throws BuildException {
		Container parentContainer = (Container)node.getParent().getParent().getMainObject();
		for(String componentName : layoutConstraints.keySet()) {
			String componentConstraint = layoutConstraints.get(componentName);
			Component component = SwingJavaBuilderUtils.getComponent(components,String.valueOf(componentName));

			if (component == null) {
				throw new BuildException("Unable to find component for name: {0}",componentName);
			}
			
			if (logger.isDebugEnabled()) {
				logger.debug("MigLayout constraints for " + componentName + " : " + componentConstraint);
			}
			parentContainer.add(component,componentConstraint);
		}
		if (org.javabuilders.Diagnostics.isEnabled()) {
			warnMissingComponents(process, components, parentContainer);
		}
	}

	/**
	 * Diagnostics: a component declared in the container but not in the layout text is not added (accepted in
	 * silence: the GUI may be under construction). Popup menus, windows and children set with a method of the
	 * container (the JMenuBar of a JFrame) are never in the layout.
	 */
	private void warnMissingComponents(BuildProcess process, Node components, Container parentContainer) {
		for (Node child : components.getChildNodes()) {
			if (child.getMainObject() instanceof Component component && component.getParent() == null
					&& component != parentContainer && !(component instanceof java.awt.Window)
					&& !(component instanceof javax.swing.JPopupMenu)
					&& org.javabuilders.TypeDefinition.getTypeAsMethod(process.getConfig(), parentContainer.getClass(),
							component.getClass()) == null) {
				org.javabuilders.Diagnostics.warning(child.getKey()
						+ (component.getName() == null ? "" : "(name=" + component.getName() + ")")
						+ " is declared but not in the MigLayout: it is not shown");
			}
		}
	}

	/* (non-Javadoc)
	 * @see org.javabuilders.layout.mig.AbstractMigLayoutHandler#getComponent(org.javabuilders.BuildResult, org.javabuilders.Node, java.lang.String)
	 */
	@Override
	protected Object getComponent(BuildProcess result, Node components,
			String name) throws BuildException {
		Component component = SwingJavaBuilderUtils.getComponent(components,String.valueOf(name));
		return component;
	}

	/* (non-Javadoc)
	 * @see org.javabuilders.layout.mig.AbstractMigLayoutHandler#setLayout(org.javabuilders.BuildResult, org.javabuilders.Node, java.lang.Object)
	 */
	@Override
	protected void setLayout(BuildProcess result, Node node, Object migLayout) {
		Node parent = node.getParent().getParent();
		Container parentContainer = (Container)parent.getMainObject();
		MigLayout layout = (MigLayout)node.getMainObject();
		parentContainer.setLayout(layout);
	}

	/* (non-Javadoc)
	 * @see org.javabuilders.layout.mig.AbstractMigLayoutHandler#setLayoutConstraints(java.lang.Object, java.lang.String)
	 */
	@Override
	protected void setLayoutConstraints(Object layout, String constraints) {
		((MigLayout)layout).setLayoutConstraints(constraints);
	}

	/* (non-Javadoc)
	 * @see org.javabuilders.layout.mig.AbstractMigLayoutHandler#setRowConstraints(java.lang.Object, java.lang.String)
	 */
	@Override
	protected void setRowConstraints(Object layout, String constraints) {
		((MigLayout)layout).setRowConstraints(constraints);
	}
	
	/* (non-Javadoc)
	 * @see org.javabuilders.layout.mig.AbstractMigLayoutHandler#setColumnConstraints(java.lang.Object, java.lang.String)
	 */
	@Override
	protected void setColumnConstraints(Object layout, String constraints) {
		((MigLayout)layout).setColumnConstraints(constraints);
	}

	/* (non-Javadoc)
	 * @see org.javabuilders.layout.mig.AbstractMigLayoutHandler#setControlName(java.lang.Object, java.lang.String)
	 */
	@Override
	protected void setControlName(Object control, String name) {
		((Component)control).setName(name);
	}

}
