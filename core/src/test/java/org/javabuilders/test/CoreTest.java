package org.javabuilders.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ResourceBundle;

import javax.swing.JButton;
import javax.swing.JPanel;

import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.test.resources.ParentClass;
import org.javabuilders.util.BuilderUtils;
import org.junit.jupiter.api.Test;

/**
 * Tests to ensure the builder correctly handles getting/creating object references
 * @author Jacek Furmankiewicz
 */
class CoreTest {

	@Test
	void existingAndNewInstanceTest() throws Exception {
		ParentClass parentClass = new ParentClass();

		assertThat(parentClass.getEmptyClass()).as("emptyClass is null").isNotNull();
		assertThat(parentClass.getEmptyClass().getConstraint()).as("emptyClass.constraint wrong value").isEqualTo("emptyClass");

		assertThat(parentClass.getCreatedClass()).as("createdClass is null").isNotNull();
		assertThat(parentClass.getCreatedClass().getConstraint()).as("createdClass.constraint wrong value").isEqualTo("createdClass");
	}

	@Test
	void nameGeneration() {
		
		TestBuilderConfig config = new TestBuilderConfig(JPanel.class);
		BuildResult r = new BuildResult(config,this);

		assertThat(BuilderUtils.generateName(r, "\"First Name\"", null, null)).isEqualTo("firstName");
		assertThat(BuilderUtils.generateName(r, "\"First Name\"", "label", null)).isEqualTo("labelFirstName");
		assertThat(BuilderUtils.generateName(r, "\"First Name\"", null, "Label")).isEqualTo("firstNameLabel");

		assertThat(BuilderUtils.generateName(r, "firstName", null, null)).isEqualTo("firstName");
		assertThat(BuilderUtils.generateName(r, "label.name", null, null)).isEqualTo("labelName");
		assertThat(BuilderUtils.generateName(r, "label.firstName", null, null)).isEqualTo("labelFirstName");
		assertThat(BuilderUtils.generateName(r, "First Name", null, null)).isEqualTo("firstName");
	}

	@Test
	void buildContentProvider() {
		TestBuilderConfig config = new TestBuilderConfig(JPanel.class);
		
		String yaml =  "JPanel(name=testPanel)"; 
		
		BuildResult r = Builder.buildFromString(config, this, yaml);
		assertThat(r.get("testPanel")).isNotNull();
		assertThat(r.get("testPanel")).isInstanceOf(JPanel.class);
		
	}

	@Test
	void prototypeControlNameParsing() {
		
		TestBuilderConfig config = new TestBuilderConfig(JButton.class);

		assertThat(config.prototype("JButton(name=test32_3)")).isEqualTo("test32_3");
		assertThat(config.prototype("JButton( name=test32 )")).isEqualTo("test32");
		assertThat(config.prototype("JButton(onAction=sux,name=test4 ))")).isEqualTo("test4");
		assertThat(config.prototype("JButton(onAction=sux,name=test55, tes3t=3 )")).isEqualTo("test55");

		assertThat(config.getPrototype("test32_3")).isEqualTo("JButton(name=test32_3)");
	}

	@Test
	void resourceFallbackWithInternationalization() {
		
		//configure global resource
		TestBuilderConfig config = new TestBuilderConfig(JButton.class,JPanel.class);
		config.forType(JButton.class).localize("text");
		config.forType(JPanel.class).children(JButton.class,0,Integer.MAX_VALUE);
		config.addResourceBundle("org.javabuilders.test.Global");
		
		//build with additional local resource
		String yaml = "JPanel:\n" +
			"    - JButton(name=global,text=button.cancel)\n" +
			"    - JButton(name=local,text=title.cancelTask)\n" +
			"    - JButton(name=jb,text=label.processing)\n" +
			"    - JButton(name=wrong,text=label.wrong)";
		
		BuildResult r = Builder.buildFromString(config, this, yaml, ResourceBundle.getBundle("org.javabuilders.test.Local"));
		
		JButton global = (JButton) r.get("global");
		JButton local = (JButton) r.get("local");
		JButton jb = (JButton) r.get("jb");
		JButton wrong = (JButton) r.get("wrong");

		//each of the labels should have been fetched from different resources and override the base JB one
		assertThat(global.getText()).isEqualTo("Global Cancel");
		assertThat(local.getText()).isEqualTo("Local Cancel Task");
		assertThat(jb.getText()).isEqualTo("Processing...");
		assertThat(wrong.getText()).isEqualTo("label.wrong");
	}

	@Test
	void resourceFallbackWithInternationalizationAndMarkedInvalidKeys() {
		
		//configure global resource
		TestBuilderConfig config = new TestBuilderConfig(JButton.class,JPanel.class);
		config.forType(JButton.class).localize("text");
		config.forType(JPanel.class).children(JButton.class,0,Integer.MAX_VALUE);
		config.addResourceBundle("org.javabuilders.test.Global");
		config.setMarkInvalidResourceBundleKeys(true);
		
		//build with additional local resource
		String yaml = "JPanel:\n" +
			"    - JButton(name=global,text=button.cancel)\n" +
			"    - JButton(name=local,text=title.cancelTask)\n" +
			"    - JButton(name=jb,text=label.processing)\n" +
			"    - JButton(name=wrong,text=label.wrong)";
		
		BuildResult r = Builder.buildFromString(config, this, yaml, ResourceBundle.getBundle("org.javabuilders.test.Local"));
		
		JButton global = (JButton) r.get("global");
		JButton local = (JButton) r.get("local");
		JButton jb = (JButton) r.get("jb");
		JButton wrong = (JButton) r.get("wrong");

		//each of the labels should have been fetched from different resources and override the base JB one
		assertThat(global.getText()).isEqualTo("Global Cancel");
		assertThat(local.getText()).isEqualTo("Local Cancel Task");
		assertThat(jb.getText()).isEqualTo("Processing...");
		assertThat(wrong.getText()).isEqualTo("#label.wrong#");
	}


	@Test
	void resourceFallbackWithoutInternationalization() {
		
		//configure global resource
		TestBuilderConfig config = new TestBuilderConfig(JButton.class,JPanel.class);
		config.forType(JButton.class).localize("text");
		config.forType(JPanel.class).children(JButton.class,0,Integer.MAX_VALUE);
		
		//build with additional local resource
		String yaml = "JPanel:\n" +
			"    - JButton(name=test,text=Button Text)\n";
		
		BuildResult r = Builder.buildFromString(config, this, yaml);

		//label should be unaffected
		JButton global = (JButton) r.get("test");
		assertThat(global.getText()).isEqualTo("Button Text");
	}

	@Test
	void markingOfInvalidResourceKeys() {
		
		//configure global resource
		TestBuilderConfig config = new TestBuilderConfig(JButton.class,JPanel.class);
		config.forType(JButton.class).localize("text");
		config.forType(JPanel.class).children(JButton.class,0,Integer.MAX_VALUE);
		config.addResourceBundle("org.javabuilders.test.Global");
		
		//build with additional local resource
		String yaml = "JPanel:\n" +
			"    - JButton(name=test,text=Button Text)\n";
		
		BuildResult r = Builder.buildFromString(config, this, yaml);

		//label should be unaffected
		JButton global = (JButton) r.get("test");
		assertThat(global.getText()).isEqualTo("Button Text");
		
		//now set it to mark invalid resource keys
		config.setMarkInvalidResourceBundleKeys(true);
		
		BuildResult r2 = Builder.buildFromString(config, this, yaml);

		//label should be unaffected
		JButton global2 = (JButton) r2.get("test");
		assertThat(global2.getText()).isEqualTo("#Button Text#");

	}

}
