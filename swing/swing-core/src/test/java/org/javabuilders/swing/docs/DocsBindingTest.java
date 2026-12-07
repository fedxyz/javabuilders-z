package org.javabuilders.swing.docs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTextField;

import org.javabuilders.BuildException;
import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.swing.SwingJavaBuilder;
import org.javabuilders.swing.docs.examples.StarRating;
import org.jdesktop.beansbinding.BindingGroup;
import org.junit.jupiter.api.Test;

/**
 * Checks the statements of docs/binding.md
 */
public class DocsBindingTest {

	/** A bound bean (fires property changes) */
	public static class Product {
		private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
		private String name = "Chair";
		private String code = "C-1";
		private String note = "first";
		private int rating = 3;

		public String getName() { return name; }
		public void setName(String v) { String o = name; name = v; changes.firePropertyChange("name", o, v); }
		public String getCode() { return code; }
		public void setCode(String v) { String o = code; code = v; changes.firePropertyChange("code", o, v); }
		public String getNote() { return note; }
		public void setNote(String v) { String o = note; note = v; changes.firePropertyChange("note", o, v); }
		public int getRating() { return rating; }
		public void setRating(int v) { int o = rating; rating = v; changes.firePropertyChange("rating", o, v); }
		public void addPropertyChangeListener(PropertyChangeListener l) { changes.addPropertyChangeListener(l); }
		public void removePropertyChangeListener(PropertyChangeListener l) { changes.removePropertyChangeListener(l); }
	}

	/** A plain bean (no property change events) */
	public static class Plain {
		private String value = "v0";
		public String getValue() { return value; }
		public void setValue(String value) { this.value = value; }
	}

	private final Product product = new Product();
	private final Plain plain = new Plain();
	private final List<String> colors = List.of("Red", "Green", "Blue");
	private StarRating stars;

	public Product getProduct() { return product; }
	public Plain getPlain() { return plain; }
	public List<String> getColors() { return colors; }

	private BuildResult build(String yaml) {
		return Builder.buildFromString(SwingJavaBuilder.getConfig(), this, yaml);
	}

	private JTextField field(BuildResult r, String name) {
		return (JTextField) r.get(name);
	}

	@Test
	void readWriteByDefaultUpdatedAsTheUserTypes() {
		BuildResult r = build("JPanel:\n    - JTextField(name=txtName)\nbind:\n    - txtName.text: this.product.name\n");
		assertThat(field(r, "txtName").getText()).isEqualTo("Chair");
		field(r, "txtName").setText("Table");
		assertThat(product.getName()).isEqualTo("Table");
		product.setName("Desk");
		assertThat(field(r, "txtName").getText()).isEqualTo("Desk");
	}

	@Test
	void onFocusLostSuffix() {
		BuildResult r = build("JPanel:\n    - JTextField(name=txtCode)\nbind:\n    - txtCode.text_ON_FOCUS_LOST: this.product.code\n");
		assertThat(field(r, "txtCode").getText()).isEqualTo("C-1");
		field(r, "txtCode").setText("C-2");
		assertThat(product.getCode()).isEqualTo("C-1"); // updated only when the field loses the focus
	}

	@Test
	void readOnly() {
		BuildResult r = build("JPanel:\n    - JTextField(name=txtNote)\nbind:\n    - txtNote.text: [this.product.note, read]\n");
		field(r, "txtNote").setText("typed");
		assertThat(product.getNote()).isEqualTo("first");
		product.setNote("second");
		assertThat(field(r, "txtNote").getText()).isEqualTo("second");
	}

	@Test
	void readOnce() {
		BuildResult r = build("JPanel:\n    - JTextField(name=txtNote)\nbind:\n    - txtNote.text: [this.product.note, readOnce]\n");
		assertThat(field(r, "txtNote").getText()).isEqualTo("first");
		product.setNote("second");
		assertThat(field(r, "txtNote").getText()).isEqualTo("first");
	}

	@Test
	void plainBeanIsNotRefreshed() {
		BuildResult r = build("JPanel:\n    - JTextField(name=txtValue)\nbind:\n    - txtValue.text: this.plain.value\n");
		assertThat(field(r, "txtValue").getText()).isEqualTo("v0");
		field(r, "txtValue").setText("v1");
		assertThat(plain.getValue()).isEqualTo("v1"); // GUI -> bean works
		plain.setValue("v2");
		assertThat(field(r, "txtValue").getText()).isEqualTo("v1"); // bean -> GUI does not
	}

	@Test
	void expressionOfOneObject() {
		BuildResult r = build("JPanel:\n    - JLabel(name=lblTitle)\nbind:\n    - lblTitle.text: \"${this.product.name} (${this.product.code})\"\n");
		assertThat(((JLabel) r.get("lblTitle")).getText()).isEqualTo("Chair (C-1)");
		product.setCode("C-9");
		assertThat(((JLabel) r.get("lblTitle")).getText()).isEqualTo("Chair (C-9)");
	}

	@Test
	void bindToAnotherComponent() {
		BuildResult r = build("""
			JPanel:
			    - JTextField(name=txtName)
			    - JLabel(name=lblGreeting)
			bind:
			    - lblGreeting.text: "Hello ${txtName.text}"
			""");
		field(r, "txtName").setText("Ann");
		assertThat(((JLabel) r.get("lblGreeting")).getText()).isEqualTo("Hello Ann");
	}

	@Test
	void listModels() {
		BuildResult r = build("""
			JPanel:
			    - JList(name=lstColors)
			    - JComboBox(name=cmbColors)
			bind:
			    - lstColors.model: this.colors
			    - cmbColors.model: this.colors
			""");
		JList<?> list = (JList<?>) r.get("lstColors");
		JComboBox<?> combo = (JComboBox<?>) r.get("cmbColors");
		assertThat(list.getModel().getSize()).isEqualTo(3);
		assertThat(list.getModel().getElementAt(1)).isEqualTo("Green");
		assertThat(combo.getItemCount()).isEqualTo(3);
	}

	@Test
	void bindingGroup() {
		BuildResult r = build("JPanel:\n    - JTextField(name=txtName)\nbind:\n    - txtName.text: this.product.name\n");
		BindingGroup group = (BindingGroup) r.getBindingContext();
		assertThat(group.getBindings()).hasSize(1);
	}

	@Test
	void thirdPartyComponentWithAdapter() {
		BuildResult r = build("JPanel:\n    - StarRating(name=stars)\nbind:\n    - stars.rating: this.product.rating\n");
		assertThat(stars.getRating()).isEqualTo(3);
		stars.setRating(5); // the component's own listener, seen through the adapter
		assertThat(product.getRating()).isEqualTo(5);
		product.setRating(1);
		assertThat(stars.getRating()).isOne();
	}

	@Test
	void onActionOrFocusLostSuffix() {
		BuildResult r = build("JPanel:\n    - JTextField(name=txtCode)\nbind:\n    - txtCode.text_ON_ACTION_OR_FOCUS_LOST: this.product.code\n");
		field(r, "txtCode").setText("C-3");
		assertThat(product.getCode()).isEqualTo("C-1");
		field(r, "txtCode").postActionEvent(); // Enter
		assertThat(product.getCode()).isEqualTo("C-3");
	}

	@Test
	void bindingListenerSeesEveryBinding() {
		java.util.concurrent.atomic.AtomicInteger seen = new java.util.concurrent.atomic.AtomicInteger();
		org.javabuilders.event.IBindingListener<org.jdesktop.beansbinding.Binding<? extends Object, ? extends Object, ? extends Object, ? extends Object>> listener =
				(result, binding) -> seen.incrementAndGet();
		SwingJavaBuilder.getConfig().addBindingListener(listener);
		try {
			build("JPanel:\n    - JTextField(name=txtName)\nbind:\n    - txtName.text: this.product.name\n");
			assertThat(seen.get()).isOne();
		} finally {
			SwingJavaBuilder.getConfig().removeBindingListener(listener);
		}
	}

	/** A controller that is not public: same binding as readWriteByDefaultUpdatedAsTheUserTypes */
	static class HiddenController {
		private final Product product = new Product();

		public Product getProduct() {
			return product;
		}
	}

	@Test
	void controllerThatIsNotPublicIsABuildError() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> Builder.buildFromString(SwingJavaBuilder.getConfig(), new HiddenController(),
					"JPanel:\n    - JTextField(name=txtName)\nbind:\n    - txtName.text: this.product.name\n"))
			.withMessageContaining("bind txtName.text: the source path \"product.name\" cannot be read")
			.withMessageContaining("DocsBindingTest$HiddenController is not public");
	}

	/** A bean class that is not public, in a public controller */
	static class HiddenBean {
		private String name = "Chair";

		public String getName() {
			return name;
		}

		public void setName(String name) {
			this.name = name;
		}
	}

	public static class ControllerWithHiddenBean {
		private final HiddenBean bean = new HiddenBean();

		public HiddenBean getBean() {
			return bean;
		}
	}

	@Test
	void beanThatIsNotPublicIsABuildError() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> Builder.buildFromString(SwingJavaBuilder.getConfig(), new ControllerWithHiddenBean(),
					"JPanel:\n    - JTextField(name=txtName)\nbind:\n    - txtName.text: this.bean.name\n"))
			.withMessageContaining("(at bean.name)")
			.withMessageContaining("DocsBindingTest$HiddenBean is not public");
	}

	@Test
	void misspelledPropertyIsABuildError() {
		assertThatExceptionOfType(BuildException.class)
			.isThrownBy(() -> build("JPanel:\n    - JTextField(name=txtName)\nbind:\n    - txtName.text: this.product.nmae\n"))
			.withMessageContaining("the source path \"product.nmae\" cannot be read (at product.nmae): Product has no readable property \"nmae\"");
		assertThatExceptionOfType(BuildException.class)
			.as("the target too")
			.isThrownBy(() -> build("JPanel:\n    - JTextField(name=txtName)\nbind:\n    - txtName.txet: this.product.name\n"))
			.withMessageContaining("the target path \"txet\" cannot be read: JTextField has no readable property \"txet\"");
		assertThatExceptionOfType(BuildException.class)
			.as("_ON_FOCUS_LOST goes on the component, not on the bean")
			.isThrownBy(() -> build("JPanel:\n    - JTextField(name=txtName)\nbind:\n    - txtName.text: this.product.name_ON_FOCUS_LOST\n"))
			.withMessageContaining("Product has no readable property \"name_ON_FOCUS_LOST\"");
	}

	/** A controller whose bean is set after the build */
	public static class LateController {
		private Product product;

		public Product getProduct() {
			return product;
		}
	}

	@Test
	void nullBeanIsNotChecked() {
		// the bean may be set later: the path after a null value is not checked
		BuildResult r = Builder.buildFromString(SwingJavaBuilder.getConfig(), new LateController(),
				"JPanel:\n    - JTextField(name=txtName)\nbind:\n    - txtName.text: this.product.nmae\n");
		assertThat(field(r, "txtName").getText()).isEmpty();
	}
}
