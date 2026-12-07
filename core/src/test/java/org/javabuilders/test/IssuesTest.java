package org.javabuilders.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.util.Enumeration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import org.javabuilders.BuildException;
import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.BuilderConfig;
import org.javabuilders.InvalidPropertyException;
import org.javabuilders.NamedObjectProperty;
import org.javabuilders.exception.InvalidFormatException;
import org.javabuilders.exception.UnrecognizedAliasException;
import org.javabuilders.test.resources.LocalBuildFilePanel;
import org.javabuilders.test.resources.GlobalBuildFilePanel;
import org.javabuilders.test.resources.Issue14Class;
import org.javabuilders.test.resources.Issue38Class;
import org.javabuilders.util.YamlBuilder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for reported issues
 * @author Jacek
 *
 */
class IssuesTest {

	private GlobalBuildFilePanel testPanel = null;

	@AfterEach
	void tearDown() {
		testPanel = null;
	}

	@Test
	void issue14EmbeddedParentheses() throws Exception {
		String yamlContent = "Issue14Class(name=test, constraint=\"aaa and (not bbb or ccc)\")";
		BuilderConfig config = new TestBuilderConfig(Issue14Class.class);
		
		BuildResult result = Builder.buildFromString(config, this, yamlContent);
		Issue14Class test = (Issue14Class) result.get("test");

		assertThat(test).as("test returned null").isNotNull();
		assertThat(test.getConstraint()).isEqualTo("aaa and (not bbb or ccc)");
	}

	@Test
	void issue24NamedObjectPropertyHashing() {
		NamedObjectProperty title = new NamedObjectProperty("this","title");
		NamedObjectProperty author = new NamedObjectProperty("this","author");
		
		Map<NamedObjectProperty,String> testMap = new HashMap<NamedObjectProperty, String>();
		testMap.put(title, "title");
		testMap.put(author, "author");

		assertThat(testMap).hasSize(2);

		assertThat(title).as("title != title").isEqualTo(title);
		assertThat(author).as("author != author").isEqualTo(author);
		assertThat(author).as("title = author").isNotEqualTo(title);
	}

	@Test
	void issue34_MissingParentheses() {
		String yaml = " JTextField(name=xDogYearsTF  , columns=3";
		BuilderConfig c = new TestBuilderConfig(JTextField.class);
		assertThatExceptionOfType(InvalidFormatException.class).isThrownBy(() ->
				Builder.buildFromString(c, this, yaml));
	}

	@Test
	void issue34_MissingParenthesesNested() {
		String yaml = "JPanel:\n    JTextField(name=xDogYearsTF  , columns=3";
		BuilderConfig c = new TestBuilderConfig(JPanel.class, JTextField.class);
		assertThatExceptionOfType(InvalidFormatException.class).isThrownBy(() ->
				Builder.buildFromString(c, this, yaml));
	}

	@Test
	void issue36_ImprovedErrorHandling_Tabs() {
		String tabTest = "JPanel:\n\tJLabel(name=test)";
		BuilderConfig c = new TestBuilderConfig(JLabel.class, JPanel.class);
		assertThatExceptionOfType(InvalidFormatException.class).isThrownBy(() ->
				Builder.buildFromString(c, this, tabTest));
	}

	@Test
	void issue36_ImprovedErrorHandling_SpacesBeforeParentheses() {
		String tabTest = "JLabel (name=test)";
		BuilderConfig c = new TestBuilderConfig(JLabel.class, JPanel.class);
		assertThatExceptionOfType(UnrecognizedAliasException.class).isThrownBy(() -> {
			BuildResult r = Builder.buildFromString(c, this, tabTest);
		});
	}

	@Test
	void issue38_NestedStaticClass() {
		Issue38Class.View view = new Issue38Class.View();

		assertThat(view).isNotNull();
		assertThat(view.getLayout()).as("view.label is null").isNotNull();
	}

	@Test
	void issue38_BuildFileLocal() {
		//test a local build file in the same package
		LocalBuildFilePanel p = new LocalBuildFilePanel();
		assertThat(p).isNotNull();
		assertThat(p.getLabel()).isNotNull();
		assertThat(p.getLabel().getText()).isEqualTo("Test");
	}

	@Test
	void issue38_BuildFileGlobal() {
		//test a local build file in a global package
		GlobalBuildFilePanel p = new GlobalBuildFilePanel();
		assertThat(p).isNotNull();
		assertThat(p.getLabel()).isNotNull();
		assertThat(p.getLabel().getText()).isEqualTo("Test");
	}

	@Test
	void issue44_customComponentInstantiation() {
		testPanel = new GlobalBuildFilePanel();
		testPanel.getLabel().setText("ISSUE_44");
		
		BuilderConfig c = new TestBuilderConfig(JPanel.class);
		c.forType(JPanel.class).children(JPanel.class, 0, Integer.MAX_VALUE);
		
		YamlBuilder bld = new YamlBuilder("JPanel(name=panel):") {{
				___("- GlobalBuildFilePanel(name=testPanel)");
				___("- GlobalBuildFilePanel(name=testPanel2)");
		}};
		BuildResult r = Builder.buildFromString(c, this, bld.toString());
		
		//existing name should refer to existing instance
		GlobalBuildFilePanel gp = (GlobalBuildFilePanel) r.get("testPanel");
		assertThat(gp).isNotNull();
		assertThat(gp).isSameAs(testPanel);
		assertThat(gp.getLabel().getText()).isEqualTo("ISSUE_44");
		
		//non-existant name should create new instance
		GlobalBuildFilePanel gp2 = (GlobalBuildFilePanel) r.get("testPanel2");
		assertThat(gp2).isNotNull();
		assertThat(gp2).isNotSameAs(testPanel);
		assertThat(gp2.getLabel().getText()).isNotEqualTo(gp.getLabel().getText());
	}

	@Test
	void issue50_quotesValidation() {
		BuilderConfig c = new TestBuilderConfig(JButton.class);
		String yaml = "JButton(text=\"text)";
		assertThatExceptionOfType(InvalidFormatException.class).isThrownBy(() -> {
			BuildResult r = Builder.buildFromString(c, this, yaml);
		});
	}

	@Test
	void issue50_tabValidation() {
		BuilderConfig c = new TestBuilderConfig(JButton.class);
		String yaml = "JButton(text=Ok)\t";
		assertThatExceptionOfType(InvalidFormatException.class).isThrownBy(() -> {
			BuildResult r = Builder.buildFromString(c, this, yaml);
		});
	}

	@Test
	void issue50_parenthesesValidation() {
		BuilderConfig c = new TestBuilderConfig(JButton.class);
		String yaml = "JButton(onAction=(save,test)";
		assertThatExceptionOfType(InvalidFormatException.class).isThrownBy(() -> {
			BuildResult r = Builder.buildFromString(c, this, yaml);
		});
	}

	@Test
	void issue64_frenchResources() {
		
		ResourceBundle base = ResourceBundle.getBundle(Builder.RESOURCE_BUNDLE);
		Enumeration<String> en = base.getKeys();
		Locale.setDefault(Locale.FRANCE);
		for(String key : base.keySet()) {
			String english = base.getString(key);
			String french = ResourceBundle.getBundle(Builder.RESOURCE_BUNDLE).getString(key);
			
			if (!key.equals("title.confirmation")) {
				assertThat(french).as("Key is not translated into french: " + key).isNotEqualTo(english);
			}
		}
	}

	@Test
	void issue80_betterErrorMessageOnMissingParentheses() {
		assertThatExceptionOfType(BuildException.class).isThrownBy(() -> {
			BuilderConfig c = new TestBuilderConfig(JPanel.class);
			c.forType(JPanel.class).children(JPanel.class, 0, Integer.MAX_VALUE);
			//missing ":" after line
			String yaml = """
					JPanel(name=toto)
					    - JPanel(name=titi)""";
			BuildResult r = Builder.buildFromString(c, this, yaml);
		}).withMessage("\":\" is missing after \"JPanel(name=toto)\", as list is started on next line");
	}

	@Test
	void issue79_betterErrorMessageOnListAsRoot() {
		assertThatExceptionOfType(BuildException.class).isThrownBy(() -> {
			BuilderConfig c = new TestBuilderConfig(JPanel.class);
			c.forType(JPanel.class).children(JPanel.class, 0, Integer.MAX_VALUE);
			//missing ":" after line
			String yaml = "- JPanel(name=toto)";
			BuildResult r = Builder.buildFromString(c, this, yaml);
		}).withMessage("Yaml cannot start with a List as root: [{JPanel={name=toto}}]");
	}

	@Test
	void issue132_germanResources() {
		
		try {
			ResourceBundle base = ResourceBundle.getBundle(Builder.RESOURCE_BUNDLE);
			Enumeration<String> en = base.getKeys();
			Locale.setDefault(Locale.GERMAN);
			for(String key : base.keySet()) {
				String english = base.getString(key);
				String german = ResourceBundle.getBundle(Builder.RESOURCE_BUNDLE).getString(key);
				
				if (!key.equals("title.confirmation")) {
					assertThat(german).as("Key is not translated into German: " + key).isNotEqualTo(english);
				}
			}
		} finally {
			Locale.setDefault(Locale.ENGLISH);
		}
	}

	
	
}
