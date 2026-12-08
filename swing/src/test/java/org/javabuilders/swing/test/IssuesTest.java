package org.javabuilders.swing.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.io.IOException;
import java.util.ResourceBundle;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDesktopPane;
import javax.swing.JFrame;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.event.ListSelectionEvent;

import net.miginfocom.swing.MigLayout;

import org.javabuilders.BuildException;
import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.event.BackgroundEvent;
import org.javabuilders.handler.validation.ICustomValidator;
import org.javabuilders.handler.validation.ValidationMessage;
import org.javabuilders.handler.validation.ValidationMessageList;
import org.javabuilders.swing.SwingJavaBuilder;
import org.javabuilders.swing.controls.JBSeparator;
import org.javabuilders.swing.handler.event.background.BackgroundDialog;
import org.javabuilders.swing.test.issues.resources.CustomGenericPanel;
import org.javabuilders.swing.test.issues.resources.Issue10;
import org.javabuilders.swing.test.issues.resources.Issue11;
import org.javabuilders.swing.test.issues.resources.Issue125;
import org.javabuilders.swing.test.issues.resources.Issue12_JPopupMenuException;
import org.javabuilders.swing.test.issues.resources.Issue17_JMenuBarInJDialog;
import org.javabuilders.swing.test.issues.resources.Issue20_DuplicateNames;
import org.javabuilders.swing.test.issues.resources.Issue20_NoYaml;
import org.javabuilders.swing.test.issues.resources.Issue23_Exception;
import org.javabuilders.swing.test.issues.resources.Issue67;
import org.javabuilders.swing.test.issues.resources.Issue7;
import org.javabuilders.swing.test.issues.resources.Issue77;
import org.javabuilders.swing.test.issues.resources.IssueNullValue;
import org.javabuilders.swing.test.issues.resources.IssueNullValue2;
import org.javabuilders.swing.test.issues.resources.issue57.BeanTableModel;
import org.javabuilders.swing.test.issues.resources.issue57.BeanTableModelFrame;
import org.javabuilders.swing.util.SwingYamlBuilder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Tests for all submitted issues
 * @author Jacek Furmankiewicz
 */
class IssuesTest {

	@BeforeEach
	void setUp() {
		SwingJavaBuilder.getConfig().addType(BeanTableModel.class);
	}

	@AfterEach
	void tearDdown() {
		SwingJavaBuilder.getConfig().removeType(BeanTableModel.class);
	}

	@Test
	void issue7Test() throws Exception {
		JPanel panel = new Issue7();
		
		JLabel label = (JLabel)panel.getComponent(0);
		assertThat(label.getName()).isEqualTo("someLabel");
		
		JTextField field = (JTextField)panel.getComponent(1);
		assertThat(field.getName()).isEqualTo("someTextField");
		
		JPanel panel2 = (JPanel)panel.getComponent(2);
		assertThat(panel2.getName()).isEqualTo("childPanel");
		
		JButton button = (JButton)panel2.getComponent(0);
		assertThat(button.getName()).isEqualTo("someButton");
		
	}

	@Test
	void issue10Test() throws Exception {
		@SuppressWarnings("unused")
		JFrame frame = new Issue10();
	}


	@Test
	@Disabled("Ignore for now until we move up to JDK 6")
	void issue11Test() throws Exception {
		Issue11 issue = new Issue11();

		assertThat(issue.getPopup()).as("PopupMenu instance is null").isNotNull();
		assertThat(issue.getJpopup()).as("JPopupMenu instance is null").isNotNull();
	}

	@Test
	void issue12Test() throws Exception {
		Issue12_JPopupMenuException test = new Issue12_JPopupMenuException();
		test.dispose();
	}

	@Test
	void issueNullValueTest() {
		IssueNullValue test = new IssueNullValue();
		test.dispose();
	}

	@Test
	void issueNullValue2Test() {
		IssueNullValue2 test = new IssueNullValue2();
		test.dispose();
	}

	@Test
	void issue17Test_JMenuBarInJDialog() {
		Issue17_JMenuBarInJDialog dialog = new Issue17_JMenuBarInJDialog();

		assertThat(dialog.menuBar).as("menu is null").isNotNull();
		assertThat(dialog.getJMenuBar()).as("JDialog,getJMenuBar()is null").isNotNull();
		assertThat(dialog.menuBar).as("dialog.menuBar != dialog.getJMenuBar()").isEqualTo(dialog.getJMenuBar());
	}

	@Test
	void issue19_JBSeparatorTextLocalized() {
		String yaml= "JBSeparator(text=button.ok)";
		JBSeparator sep = new JBSeparator();
		ResourceBundle bundle = ResourceBundle.getBundle("TestResources");
		
		SwingJavaBuilder.build(sep, yaml, bundle);

		assertThat(sep.getText()).as("JBSeparator.text not localized").isEqualTo(bundle.getString("button.ok"));
	}

	@Test
	void issue21_FailToInvokeMethodWithAncestorSignature() {
		String yaml = "JButton(onAction=issue21)";
		JButton button = new JButton("Test") {
			private void issue21(JComponent c, ActionEvent evt) {
			}
		};
		
		SwingJavaBuilder.build(button, yaml);
		button.doClick();
	}

	@Test
	void issue23_Exception() {
		Issue23_Exception frame = new Issue23_Exception();
	}

	/**
	 * If no YAML file found, a proper BuildException should be thrown instead of NullPointerException
	 */
	@Test
	void issue20_NoYaml() {
		assertThatExceptionOfType(BuildException.class).isThrownBy(() -> {
			Issue20_NoYaml panel = new Issue20_NoYaml();
		});
	}

	/**
	 * Properly throw an error if duplicate names are defined in the YAML file
	 */
	@Test
	void issue20_duplicateNames() {
		assertThatExceptionOfType(BuildException.class).isThrownBy(() -> {
			Issue20_DuplicateNames panel = new Issue20_DuplicateNames();

		});

	}

	/**
	 * Test that fetching icons via direct path works
	 */
	@Test
	void issue18_directIconPath() {
		
		String yaml="JButton(name=button,icon=issues/resources/document-new.png)";
		JButton button = (JButton) Builder.buildFromString(SwingJavaBuilder.getConfig(), this, yaml).get("button");
		assertThat(button.getIcon()).as("JButton.icon was null").isNotNull();
	}

	/**
	 * Test that fetching icons via resource bundles works
	 */
	@Test
	void issue18_bundleIconPath() {
		String yaml="JButton(name=button,icon=icon.issue18)";
		JButton button = (JButton) Builder.buildFromString(SwingJavaBuilder.getConfig(), this, yaml, ResourceBundle.getBundle("TestResources")).get("button");
		assertThat(button.getIcon()).as("JButton.icon was null").isNotNull();
	}

	/**
	 * Test that fetching icons via direct path works
	 */
	@Test
	void issue18_directIconImagePath() {
		
		String yaml="JFrame(name=frame,iconImage=issues/resources/document-new.png)";
		JFrame frame= (JFrame) Builder.buildFromString(SwingJavaBuilder.getConfig(), this, yaml).get("frame");
		assertThat(frame.getIconImage()).as("JFrame.image was null").isNotNull();
	}

	/**
	 * Test that fetching icons via resource bundles works
	 */
	@Test
	void issue18_bundleIconImagePath() {
		String yaml="JFrame(name=frame,iconImage=icon.issue18)";
		JFrame frame= (JFrame) Builder.buildFromString(SwingJavaBuilder.getConfig(), this, yaml, ResourceBundle.getBundle("TestResources")).get("frame");
		assertThat(frame.getIconImage()).as("JFrame.image was null").isNotNull();
	}

	@Test
	void issue47_chainedConfirmValidate() {
		String yaml="JButton(name=button,onAction=[$confirm,$validate])";
		JButton button = (JButton) SwingJavaBuilder.build(this, yaml).get("button");
		assertThat(button.getActionListeners()).isNotNull();
		assertThat(button.getActionListeners()).hasSize(1);
	}


	@Test
	void issue48_customValidator() {

		BuildResult r = new SwingYamlBuilder("JPanel:") {{
			___("- JTextField(name=text)");
			validate();
			___("- text.text: {label: Text, mandatory: true}");
			
		}}.build(this);
		
		JTextField text = (JTextField) r.get("text");
		assertThat(text).isNotNull();
		assertThat(r.validate(false)).isFalse(); //validation should fail
		text.setText("TEST");
		assertThat(r.validate(false)).isTrue(); //validation should pass
		
		//add custom validator
		r.getValidators().add(new ICustomValidator() {
			public void validate(ValidationMessageList list) {
				list.add(new ValidationMessage("TEST"));
			}
		});

		assertThat(r.validate(false)).isFalse(); //validation should fail
		ValidationMessageList list = r.getValidationMessages();
		assertThat(list).hasSize(1);
		assertThat(list.get(0).getMessage()).isEqualTo("TEST");

		//validate again, should still be the same
		assertThat(r.validate(false)).isFalse(); //validation should fail
		list = r.getValidationMessages();
		assertThat(list).hasSize(1);
		assertThat(list.get(0).getMessage()).isEqualTo("TEST");
		
		//make both standard and custom fail - we should have 2 error messages
		text.setText(null);

		assertThat(r.validate(false)).isFalse(); //validation should fail
		list = r.getValidationMessages();
		assertThat(list).hasSize(2);
		assertThat(list.get(1).getMessage()).isEqualTo("TEST");
		
		text.setText("");
		assertThat(r.validate(false)).isFalse(); //validation should fail
		list = r.getValidationMessages();
		assertThat(list).hasSize(2);
		assertThat(list.get(1).getMessage()).isEqualTo("TEST");
	}


	//variation where the custom validator is added BEFORE the first validate
	@Test
	void issue48_customValidator2() {

		BuildResult r = new SwingYamlBuilder("JPanel:") {{
			___("- JTextField(name=text)");
			validate();
			___("- text.text: {label: Text, mandatory: true}");
			
		}}.build(this);

		//add custom validator
		r.getValidators().add(new ICustomValidator() {
			public void validate(ValidationMessageList list) {
				if (list.size() > 0) {
					//only add error if another one exists
					list.add(new ValidationMessage("TEST"));
				}
			}
		});
		
		JTextField text = (JTextField) r.get("text");
		assertThat(text).isNotNull();
		assertThat(r.validate(false)).isFalse(); //validation should fail
		ValidationMessageList list = r.getValidationMessages();
		assertThat(list).hasSize(2);
		assertThat(list.get(1).getMessage()).isEqualTo("TEST");
		
		text.setText("TEST");
		assertThat(r.validate(false)).isTrue(); //validation should pass
		assertThat(r.getValidationMessages()).hasSize(0);
	}

	@Test
	void issue50_referenceSuperclassProtectedVariables() {
		CustomGenericPanel panel = new CustomGenericPanel();

		assertThat(panel.getGenericTextField()).as("superclass text field is null").isNotNull();
		assertThat(panel.getCustomTextField()).as("class text field is null").isNotNull();
		
	}

	@Test
	void issue52_onSelectionForJList() {
		BuildResult r = new SwingYamlBuilder("JPanel:") {{
			___("- JList(name=list,onSelection=jlist_selection)");
		}}.build(this);

		JList list = (JList) r.get("list");
		assertThat(list).isNotNull();
		assertThat(list.getListSelectionListeners()).hasSize(1);
	}

	@Test
	void issue52_onSelectionForJListMultiple() {
		BuildResult r = new SwingYamlBuilder("JPanel:") {{
			___("- JList(name=list,onSelection=[jlist_selection,jlist_selection2])");
		}}.build(this);

		JList list = (JList) r.get("list");
		assertThat(list).isNotNull();
		assertThat(list.getListSelectionListeners()).hasSize(1);
	}

	@Test
	void issue52_onSelectionForJListInvalid() {
		assertThatExceptionOfType(BuildException.class).isThrownBy(() ->
			new SwingYamlBuilder("JPanel:") {{
				___("- JList(name=list,onSelection=jlist2_selection)"); //wrong method name
			}}.build(this));
	}

	//needed for a test
	private void jlist_selection(ListSelectionEvent evt) {
		//do nothing
	}

	//needed for a test
	private void jlist_selection2(ListSelectionEvent evt) {
		//do nothing
	}

	@Test
	void issue53_noActionsUnderJPanel() {

		BuildResult r = new SwingYamlBuilder("JPanel:") {{
			___("- Action(name=text)");
		}}.build(this);

	}

	@Test
	void issue57_NPEonCustomTableModel() {
		BeanTableModelFrame frame = new BeanTableModelFrame();
	}

	@Test
	void issue59_JSpinnerResize() {
		
		JPanel test = new JPanel();
		
		BuildResult r = new SwingYamlBuilder("JPanel:") {{
			___("- JSpinner(name=spinner)");
			___("- MigLayout: |");
			___("    [grow]");
			___("    spinner");
		}}.build(test);
		
		JPanel panel = (JPanel) r.getRoot();
		assertThat(panel).isNotNull();
		JSpinner spinner = (JSpinner) r.get("spinner");
		assertThat(spinner).isNotNull();
		MigLayout layout = (MigLayout) panel.getLayout();
		String c = (String) layout.getComponentConstraints(spinner);
		assertThat(c).contains("growx");
	}

	@Test
	void issue58_mnemonicsAndAcceleratorsOnAbstractButtons() {
		BuildResult r = new SwingYamlBuilder("JFrame:") {{
			___("- JMenuBar:");
			_____("- JMenuItem(name=menu1,text='&New...\\tCtrl+N')");
			_____("- JMenuItem(name=menu2,text='&New')");
			_____("- JMenuItem(name=menu3,text='New...\\tCtrl+N')");
			_____("- JMenuItem(name=menu4,text='New')");
			_____("- JMenuItem(name=menu5,text='New...\\tF1')");
			___("- JPanel:");
			_____("- JButton(name=button1,text='New')");
			_____("- JButton(name=button2,text='&New')");
		}}.build(this);
		
		KeyStroke ctrlN = KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK);
		KeyStroke f1 = KeyStroke.getKeyStroke("F1");
		
		//mnemonics and accelerator
		JMenuItem item = (JMenuItem) r.get("menu1");
		assertThat(item.getText()).isEqualTo("New...");
		assertThat(item.getMnemonic()).isEqualTo(KeyEvent.VK_N);
		assertThat(item.getAccelerator()).isEqualTo(ctrlN);
		
		//mnemonnic only
		item = (JMenuItem) r.get("menu2");
		assertThat(item.getText()).isEqualTo("New");
		assertThat(item.getMnemonic()).isEqualTo(KeyEvent.VK_N);
		assertThat(item.getAccelerator()).isNull();
		
		//accelerator only
		item = (JMenuItem) r.get("menu3");
		assertThat(item.getText()).isEqualTo("New...");
		assertThat(item.getMnemonic()).isZero();
		assertThat(item.getAccelerator()).isEqualTo(ctrlN);
		
		//text only
		item = (JMenuItem) r.get("menu4");
		assertThat(item.getText()).isEqualTo("New");
		assertThat(item.getMnemonic()).isZero();
		assertThat(item.getAccelerator()).isNull();
		
		//text with F1 accelerator
		item = (JMenuItem) r.get("menu5");
		assertThat(item.getText()).isEqualTo("New...");
		assertThat(item.getMnemonic()).isZero();
		assertThat(item.getAccelerator()).isEqualTo(f1);
		
		//buttons with just text
		JButton button = (JButton) r.get("button1");
		assertThat(button.getText()).isEqualTo("New");
		assertThat(button.getMnemonic()).isZero();

		//buttons with mnemonics
		button = (JButton) r.get("button2");
		assertThat(button.getText()).isEqualTo("New");
		assertThat(button.getMnemonic()).isEqualTo(KeyEvent.VK_N);
		
	}

	@Test
	void issue62_JInternalFrame() {
		BuildResult r = new SwingYamlBuilder("JFrame(name=main,title=Main Frame):") {{
			___("- JDesktopPane(name=desktop):");
			_____("- JInternalFrame(name=frame1,title='Frame 1')");
			_____("- JInternalFrame(name=frame2,title='Frame 2')");
		}}.build(this);
		
		JFrame f = (JFrame) r.getRoot();
		JDesktopPane desktop = (JDesktopPane) f.getContentPane();
		assertThat(desktop).isNotNull();
		
		JInternalFrame frame1 = (JInternalFrame) desktop.getComponent(0);
		assertThat(frame1).isNotNull();
		JInternalFrame frame2 = (JInternalFrame) desktop.getComponent(1);
		assertThat(frame2).isNotNull();

	}

	@Test
	void issue65_NPEOnKeyReleased() {
		BuildResult r = new SwingYamlBuilder("JFrame(name=keyBug):") {{
			___("- JLabel(name=bugLabel, text=\"Press key to illustrate the bug\")");
			___("- JTextField(name=bugTextField, columns=15, onKeyReleased=hello)");
		}}.build(this);
		
		JTextField bugTextField = (JTextField) r.get("bugTextField");
		KeyListener kl = bugTextField.getKeyListeners()[0];
		assertThat(kl).isNotNull();
		
		kl.keyPressed(null);
			  
	}

	@Test
	void issue71_UnderscoresInNames() {
		BuildResult r = new SwingYamlBuilder("JFrame(name=keyBug):") {{
			___("- JLabel(name=bug_label)");
			___("- MigLayout: bug_label");
		}}.build(this);
	}

	@Test
	void issue72_JPasswordField() {
		BuildResult r = new SwingYamlBuilder("JFrame(name=keyBug):") {{
			___("- JPasswordField(name=password)");
		}}.build(this);
		
		JPasswordField jpf = (JPasswordField) r.get("password");
		assertThat(jpf).isNotNull();
		
	}

	@Test
	void issue70_componentSizeInMigLayoutDsl() {
		BuildResult r = new SwingYamlBuilder("JPanel:") {{
			___("- JLabel(name=label)");
			___("- JTextField(name=text)");
			___("- JButton(name=button)");
			___("- MigLayout: label< text> button|");
		}}.build(this);
	}

	@Test
	void issue67_fileNameInErrors() {
		assertThatExceptionOfType(BuildException.class).isThrownBy(() -> {
			Issue67 panel = new Issue67();
		}).withMessageStartingWith("Errors found in file: Issue67.yml");

	}

	@Test
	void issue66_parenthesesInCommentsCounted() {
		BuildResult r = new SwingYamlBuilder("JPanel:") {{
			___("- JLabel(name=label) #this is a comment)\"");
			___("- JTextField(name=text)");
			___("- JButton(name=button)");
		}}.build(this);
	}

	@Test
	void issue77_JSeparatorFailsToVerticalAlign() {
		Issue77 p = new Issue77();
		assertThat(p.getSepConstraints()).isEqualTo("cell 0 1, growx, aligny center");
	}

	@Test
	void issue80_betterErrorOnMissingColon() {
		assertThatExceptionOfType(BuildException.class).isThrownBy(() ->
			new SwingYamlBuilder("JPanel(name=toto)") {{
				___("- JLabel(name=label)");
			}}.build(this))
			.withMessage("\":\" is missing after \"JPanel(name=toto)\", as list is started on next line");
	}

	@Test
	void issue109_actionNameNotFound() {
		//no internationalization
		BuildResult r = new SwingYamlBuilder("JFrame:") {{
			___("- Action(name=ablageSearchAction, text=search.text, onAction=hello, enabled=true)");
			___("- JPanel(name=ablageButtons):");
			_____("- JButton(name=ablageSearchButton, action=ablageSearchAction)");
		}}.build(this);
		
		//add internationalization without marking of invalid resources - should still work, with warnings
		BuildResult r2 = new SwingYamlBuilder("JFrame:") {{
			___("- Action(name=ablageSearchAction, text=search.text, onAction=hello, enabled=true)");
			___("- JPanel(name=ablageButtons):");
			_____("- JButton(name=ablageSearchButton, action=ablageSearchAction)");
		}}.build(this, ResourceBundle.getBundle("TestResources"));

		//add internationalization WITH marking of invalid resources - should still work, with warnings
		try {
			SwingJavaBuilder.getConfig().setMarkInvalidResourceBundleKeys(true);
			
			BuildResult r3 = new SwingYamlBuilder("JFrame:") {{
				___("- Action(name=ablageSearchAction, text=search.text, onAction=hello, enabled=true)");
				___("- JPanel(name=ablageButtons):");
				_____("- JButton(name=ablageSearchButton, action=ablageSearchAction)");
			}}.build(this, ResourceBundle.getBundle("TestResources"));
		} finally {
			SwingJavaBuilder.getConfig().setMarkInvalidResourceBundleKeys(false);
		}
 
	}

	/**
	 * Ensure background dialog works regardless of YAML extension
	 * @throws IOException 
	 * @throws BuildException 
	 */
	@Test
	void issue114_supportYamlExtensionAndBackgroundDialog() throws Exception {
		BuildResult r = new SwingYamlBuilder("JFrame:") {{
			___("- Action(name=ablageSearchAction, text=search.text, onAction=hello, enabled=true)");
			___("- JPanel(name=ablageButtons):");
			_____("- JButton(name=ablageSearchButton, action=ablageSearchAction)");
		}}.build(this);
		BackgroundDialog dialog = new BackgroundDialog(new BackgroundEvent(this,this,true,  r), r);
		
		//change extension and ensure it still works
		String ext = SwingJavaBuilder.getConfig().getYamlExtension();
		try {
			SwingJavaBuilder.getConfig().setYamlExtension(".something");
			BackgroundDialog dialog2 = new BackgroundDialog(new BackgroundEvent(this,this,true,  r), r);
		} finally {
			SwingJavaBuilder.getConfig().setYamlExtension(ext);
		}
	}

	@Test
	void issue118_multipleEmbeddedStringWithSameValue() {
		BuildResult r = new SwingYamlBuilder("JPanel:") {{
			___("- MigLayout: |\n            \"miles\" \"miles\"");
		}}.build(this);

		assertThat(r.get("lblMiles")).isNotNull();
		assertThat(r.get("lblMiles").getClass()).isEqualTo(JLabel.class);
		assertThat(r.get("lblMiles2").getClass()).isEqualTo(JLabel.class);
	}

	@Test
	void issue115_defaultValuesForEmbeddedStrings() {
		try {
			//set a default value for JLabel
			SwingJavaBuilder.getConfig().forType(JLabel.class).defaultValue("font", "Monospace 14pt bold");
			
			BuildResult r = new SwingYamlBuilder("JPanel:") {{
				___("- MigLayout: |\n            \"miles\" ");
			}}.build(this);

			assertThat(r.get("lblMiles")).as(r.entrySet().toString()).isNotNull();
			assertThat(r.get("lblMiles").getClass()).isEqualTo(JLabel.class);

			JLabel label = (JLabel) r.get("lblMiles");
			assertThat(label.getFont().getName()).isEqualTo("Monospace");
			assertThat(label.getFont().getSize()).isEqualTo(14);
			assertThat(label.getFont().isBold()).isTrue();
			assertThat(label.getFont().isItalic()).isFalse();
			assertThat(label.getFont().isPlain()).isFalse();
			
		} finally {
			SwingJavaBuilder.getConfig().forType(JLabel.class).defaultValue("font", null);
		}
	}

	@Test
	void issue125_absoluteBuildFileLocation() {
		Issue125 issue = new Issue125();
		assertThat(issue.someButton).as("Components were not build correctly").isNotNull();
		
	}
	
	//internal test method
	private void hello() {}


}
