package org.javabuilders.swing.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.event.KeyEvent;

import javax.swing.JButton;
import javax.swing.JMenuItem;

import org.javabuilders.BuildResult;
import org.javabuilders.swing.SwingJavaBuilderUtils;
import org.javabuilders.swing.util.SwingYamlBuilder;
import org.junit.jupiter.api.Test;
import org.javabuilders.swing.SwingJavaBuilderUtils.ActionDefinition;

/**
 * Texts containing '&amp;', which marks the mnemonic letter (e.g. "&amp;Save").
 * A '&amp;' that is not followed by a valid mnemonic letter or digit must be kept as plain text.
 */
class MnemonicTextTest {

	@Test
	void ampersandFollowedByLetterIsMnemonic() {
		ActionDefinition def = SwingJavaBuilderUtils.getActionDefintion("&Save");

		assertThat(def.getText()).isEqualTo("Save");
		assertThat(def.getMnemonic()).isEqualTo(Integer.valueOf(KeyEvent.VK_S));
	}

	@Test
	void ampersandFollowedBySpaceIsPlainText() {
		ActionDefinition def = SwingJavaBuilderUtils.getActionDefintion("Confirm & Validate All");

		assertThat(def.getText()).isEqualTo("Confirm & Validate All");
		assertThat(def.getMnemonic()).isNull();
	}

	@Test
	void ampersandFollowedBySymbolIsPlainText() {
		ActionDefinition def = SwingJavaBuilderUtils.getActionDefintion("R&&D");

		assertThat(def.getText()).isEqualTo("R&&D");
		assertThat(def.getMnemonic()).isNull();
	}

	@Test
	void ampersandAtTheEndIsPlainText() {
		assertThat(SwingJavaBuilderUtils.getActionDefintion("Save &").getText()).isEqualTo("Save &");
	}

	@Test
	void onlyTheMnemonicAmpersandIsRemoved() {
		ActionDefinition def = SwingJavaBuilderUtils.getActionDefintion("&Save & Close");

		assertThat(def.getText()).isEqualTo("Save & Close");
		assertThat(def.getMnemonic()).isEqualTo(Integer.valueOf(KeyEvent.VK_S));
	}

	@Test
	void ampersandAsPlainTextWithAccelerator() {
		ActionDefinition def = SwingJavaBuilderUtils.getActionDefintion("Save & Close\tCtrl+S");

		assertThat(def.getText()).isEqualTo("Save & Close");
		assertThat(def.getMnemonic()).isNull();
		assertThat(def.getAccelerator()).isNotNull();
	}

	@Test
	void buttonsAndMenuItemsKeepTextWithAmpersand() {
		BuildResult r = new SwingYamlBuilder("JPanel:") {{
			___("- JButton(name=button1,text='Confirm & Validate All')");
			___("- JButton(name=button2,text='&Save & Close')");
			___("- JMenuItem(name=item1,text='Save & Close')");
		}}.build(this);

		JButton button1 = (JButton) r.get("button1");
		assertThat(button1.getText()).isEqualTo("Confirm & Validate All");
		assertThat(button1.getMnemonic()).isZero();

		JButton button2 = (JButton) r.get("button2");
		assertThat(button2.getText()).isEqualTo("Save & Close");
		assertThat(button2.getMnemonic()).isEqualTo(KeyEvent.VK_S);

		assertThat(((JMenuItem) r.get("item1")).getText()).isEqualTo("Save & Close");
	}
}
