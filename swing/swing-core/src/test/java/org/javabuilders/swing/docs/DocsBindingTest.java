package org.javabuilders.swing.docs;

import static org.junit.Assert.*;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTextField;

import org.javabuilders.BuildResult;
import org.javabuilders.Builder;
import org.javabuilders.swing.SwingJavaBuilder;
import org.javabuilders.swing.docs.examples.StarRating;
import org.jdesktop.beansbinding.BindingGroup;
import org.junit.Test;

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
	public void readWriteByDefaultUpdatedAsTheUserTypes() {
		BuildResult r = build("JPanel:\n    - JTextField(name=txtName)\nbind:\n    - txtName.text: this.product.name\n");
		assertEquals("Chair", field(r, "txtName").getText());
		field(r, "txtName").setText("Table");
		assertEquals("Table", product.getName());
		product.setName("Desk");
		assertEquals("Desk", field(r, "txtName").getText());
	}

	@Test
	public void onFocusLostSuffix() {
		BuildResult r = build("JPanel:\n    - JTextField(name=txtCode)\nbind:\n    - txtCode.text_ON_FOCUS_LOST: this.product.code\n");
		assertEquals("C-1", field(r, "txtCode").getText());
		field(r, "txtCode").setText("C-2");
		assertEquals("C-1", product.getCode()); // updated only when the field loses the focus
	}

	@Test
	public void readOnly() {
		BuildResult r = build("JPanel:\n    - JTextField(name=txtNote)\nbind:\n    - txtNote.text: [this.product.note, read]\n");
		field(r, "txtNote").setText("typed");
		assertEquals("first", product.getNote());
		product.setNote("second");
		assertEquals("second", field(r, "txtNote").getText());
	}

	@Test
	public void readOnce() {
		BuildResult r = build("JPanel:\n    - JTextField(name=txtNote)\nbind:\n    - txtNote.text: [this.product.note, readOnce]\n");
		assertEquals("first", field(r, "txtNote").getText());
		product.setNote("second");
		assertEquals("first", field(r, "txtNote").getText());
	}

	@Test
	public void plainBeanIsNotRefreshed() {
		BuildResult r = build("JPanel:\n    - JTextField(name=txtValue)\nbind:\n    - txtValue.text: this.plain.value\n");
		assertEquals("v0", field(r, "txtValue").getText());
		field(r, "txtValue").setText("v1");
		assertEquals("v1", plain.getValue()); // GUI -> bean works
		plain.setValue("v2");
		assertEquals("v1", field(r, "txtValue").getText()); // bean -> GUI does not
	}

	@Test
	public void expressionOfOneObject() {
		BuildResult r = build("JPanel:\n    - JLabel(name=lblTitle)\nbind:\n    - lblTitle.text: \"${this.product.name} (${this.product.code})\"\n");
		assertEquals("Chair (C-1)", ((JLabel) r.get("lblTitle")).getText());
		product.setCode("C-9");
		assertEquals("Chair (C-9)", ((JLabel) r.get("lblTitle")).getText());
	}

	@Test
	public void bindToAnotherComponent() {
		BuildResult r = build("JPanel:\n" +
			"    - JTextField(name=txtName)\n" +
			"    - JLabel(name=lblGreeting)\n" +
			"bind:\n" +
			"    - lblGreeting.text: \"Hello ${txtName.text}\"\n");
		field(r, "txtName").setText("Ann");
		assertEquals("Hello Ann", ((JLabel) r.get("lblGreeting")).getText());
	}

	@Test
	public void listModels() {
		BuildResult r = build("JPanel:\n" +
			"    - JList(name=lstColors)\n" +
			"    - JComboBox(name=cmbColors)\n" +
			"bind:\n" +
			"    - lstColors.model: this.colors\n" +
			"    - cmbColors.model: this.colors\n");
		JList<?> list = (JList<?>) r.get("lstColors");
		JComboBox<?> combo = (JComboBox<?>) r.get("cmbColors");
		assertEquals(3, list.getModel().getSize());
		assertEquals("Green", list.getModel().getElementAt(1));
		assertEquals(3, combo.getItemCount());
	}

	@Test
	public void bindingGroup() {
		BuildResult r = build("JPanel:\n    - JTextField(name=txtName)\nbind:\n    - txtName.text: this.product.name\n");
		BindingGroup group = (BindingGroup) r.getBindingContext();
		assertEquals(1, group.getBindings().size());
	}

	@Test
	public void thirdPartyComponentWithAdapter() {
		BuildResult r = build("JPanel:\n    - StarRating(name=stars)\nbind:\n    - stars.rating: this.product.rating\n");
		assertEquals(3, stars.getRating());
		stars.setRating(5); // the component's own listener, seen through the adapter
		assertEquals(5, product.getRating());
		product.setRating(1);
		assertEquals(1, stars.getRating());
	}

	@Test
	public void onActionOrFocusLostSuffix() {
		BuildResult r = build("JPanel:\n    - JTextField(name=txtCode)\nbind:\n    - txtCode.text_ON_ACTION_OR_FOCUS_LOST: this.product.code\n");
		field(r, "txtCode").setText("C-3");
		assertEquals("C-1", product.getCode());
		field(r, "txtCode").postActionEvent(); // Enter
		assertEquals("C-3", product.getCode());
	}

	@Test
	public void bindingListenerSeesEveryBinding() {
		java.util.concurrent.atomic.AtomicInteger seen = new java.util.concurrent.atomic.AtomicInteger();
		org.javabuilders.event.IBindingListener<org.jdesktop.beansbinding.Binding<? extends Object, ? extends Object, ? extends Object, ? extends Object>> listener =
				(result, binding) -> seen.incrementAndGet();
		SwingJavaBuilder.getConfig().addBindingListener(listener);
		try {
			build("JPanel:\n    - JTextField(name=txtName)\nbind:\n    - txtName.text: this.product.name\n");
			assertEquals(1, seen.get());
		} finally {
			SwingJavaBuilder.getConfig().removeBindingListener(listener);
		}
	}
}
