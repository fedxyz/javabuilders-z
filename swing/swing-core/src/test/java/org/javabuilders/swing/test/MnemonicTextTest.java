package org.javabuilders.swing.test;

import static org.junit.Assert.*;

import java.awt.event.KeyEvent;

import javax.swing.JButton;
import javax.swing.JMenuItem;

import org.javabuilders.BuildResult;
import org.javabuilders.swing.SwingJavaBuilderUtils;
import org.javabuilders.swing.util.SwingYamlBuilder;
import org.javabuilders.swing.SwingJavaBuilderUtils.ActionDefinition;
import org.junit.Test;

/**
 * Texts containing '&amp;', which marks the mnemonic letter (e.g. "&amp;Save").
 * A '&amp;' that is not followed by a valid mnemonic letter or digit must be kept as plain text.
 */
public class MnemonicTextTest {

	@Test
	public void ampersandFollowedByLetterIsMnemonic() {
		ActionDefinition def = SwingJavaBuilderUtils.getActionDefintion("&Save");

		assertEquals("Save", def.getText());
		assertEquals(Integer.valueOf(KeyEvent.VK_S), def.getMnemonic());
	}

	@Test
	public void ampersandFollowedBySpaceIsPlainText() {
		ActionDefinition def = SwingJavaBuilderUtils.getActionDefintion("Confirm & Validate All");

		assertEquals("Confirm & Validate All", def.getText());
		assertNull(def.getMnemonic());
	}

	@Test
	public void ampersandFollowedBySymbolIsPlainText() {
		ActionDefinition def = SwingJavaBuilderUtils.getActionDefintion("R&&D");

		assertEquals("R&&D", def.getText());
		assertNull(def.getMnemonic());
	}

	@Test
	public void ampersandAtTheEndIsPlainText() {
		assertEquals("Save &", SwingJavaBuilderUtils.getActionDefintion("Save &").getText());
	}

	@Test
	public void onlyTheMnemonicAmpersandIsRemoved() {
		ActionDefinition def = SwingJavaBuilderUtils.getActionDefintion("&Save & Close");

		assertEquals("Save & Close", def.getText());
		assertEquals(Integer.valueOf(KeyEvent.VK_S), def.getMnemonic());
	}

	@Test
	public void ampersandAsPlainTextWithAccelerator() {
		ActionDefinition def = SwingJavaBuilderUtils.getActionDefintion("Save & Close\tCtrl+S");

		assertEquals("Save & Close", def.getText());
		assertNull(def.getMnemonic());
		assertNotNull(def.getAccelerator());
	}

	@Test
	public void buttonsAndMenuItemsKeepTextWithAmpersand() {
		BuildResult r = new SwingYamlBuilder("JPanel:") {{
			___("- JButton(name=button1,text='Confirm & Validate All')");
			___("- JButton(name=button2,text='&Save & Close')");
			___("- JMenuItem(name=item1,text='Save & Close')");
		}}.build(this);

		JButton button1 = (JButton) r.get("button1");
		assertEquals("Confirm & Validate All", button1.getText());
		assertEquals(0, button1.getMnemonic());

		JButton button2 = (JButton) r.get("button2");
		assertEquals("Save & Close", button2.getText());
		assertEquals(KeyEvent.VK_S, button2.getMnemonic());

		assertEquals("Save & Close", ((JMenuItem) r.get("item1")).getText());
	}
}
