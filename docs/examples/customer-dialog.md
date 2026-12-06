# Example: customer dialog

A modal dialog to edit a customer: labels and fields created by the layout, data binding to a bean,
validation, OK and Cancel.

What to notice:

- the bean (`customer`) is set **before** `build()` and has a **public getter**, because `bind:` reads
  `this.customer`;
- the bean fires property change events, so changes made in Java are shown too;
- `onAction=[$validate, save, close]`: `save()` and `close()` run only if the validation passes;
- `save()` copies nothing: the binding has already updated the bean as the user typed;
- `btnOk+*=1,btnCancel=1`: both buttons in the last row, right aligned, same size.

`CustomerDialog.yml`:

<!-- include: swing/swing-core/src/test/resources/org/javabuilders/swing/docs/examples/CustomerDialog.yml -->
```yaml
JDialog(name=dialog, title=Customer, modal=true, size=packed, defaultCloseOperation=disposeOnClose):
    - JButton(name=btnOk, text=OK, onAction=[$validate, save, close])
    - JButton(name=btnCancel, text=Cancel, onAction=close)
    - MigLayout: |
        [[insets dialog]]
        [right]           [250,grow]
        "First name:"     txtFirstName
        "Last name:"      txtLastName
        "Email:"          txtEmail
        "Birth date:"     txtBirthDate
        >btnOk+*=1,btnCancel=1                [grow,bottom]
bind:
    - txtFirstName.text: this.customer.firstName
    - txtLastName.text: this.customer.lastName
    - txtEmail.text: this.customer.email
    - txtBirthDate.text: this.customer.birthDate
validate:
    - txtFirstName.text: {label: First name, mandatory: true}
    - txtLastName.text: {label: Last name, mandatory: true, maxLength: 50}
    - txtEmail.text: {label: Email, email: true}
    - txtBirthDate.text: {label: Birth date, dateFormat: dd/MM/yyyy}
```

`CustomerDialog.java`:

<!-- include: swing/swing-core/src/test/java/org/javabuilders/swing/docs/examples/CustomerDialog.java -->
```java
package org.javabuilders.swing.docs.examples;

import java.awt.Frame;

import javax.swing.JDialog;
import javax.swing.JTextField;

import org.javabuilders.BuildResult;
import org.javabuilders.swing.SwingJavaBuilder;

/**
 * Edits a customer. Built from CustomerDialog.yml (same package, same name).
 */
public class CustomerDialog extends JDialog {

	private final Customer customer;
	private boolean saved = false;

	// set by the build: same name as in the YAML file
	private JTextField txtFirstName;
	private final BuildResult result;

	public CustomerDialog(Frame owner, Customer customer) {
		super(owner);
		this.customer = customer; // before build(): the bind: section reads it
		result = SwingJavaBuilder.build(this);
		setLocationRelativeTo(owner);
	}

	// public: used by the bind: section as this.customer
	public Customer getCustomer() {
		return customer;
	}

	/** @return true if the user confirmed with OK */
	public boolean isSaved() {
		return saved;
	}

	public BuildResult getResult() {
		return result;
	}

	// onAction=[$validate, save, close]: runs only if the validation passed
	private void save() {
		// nothing to copy: the bind: section has already updated the customer
		saved = true;
	}

	private void close() {
		setVisible(false);
		dispose();
	}
}
```

`Customer.java`:

<!-- include: swing/swing-core/src/test/java/org/javabuilders/swing/docs/examples/Customer.java -->
```java
package org.javabuilders.swing.docs.examples;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * A bean for data binding: public getters/setters, and property change events so that
 * changes made in Java code are shown in the GUI as well.
 */
public class Customer {

	private final PropertyChangeSupport changes = new PropertyChangeSupport(this);

	private String firstName;
	private String lastName;
	private String email;
	private String birthDate;

	public String getFirstName() {
		return firstName;
	}

	public void setFirstName(String firstName) {
		String old = this.firstName;
		this.firstName = firstName;
		changes.firePropertyChange("firstName", old, firstName);
	}

	public String getLastName() {
		return lastName;
	}

	public void setLastName(String lastName) {
		String old = this.lastName;
		this.lastName = lastName;
		changes.firePropertyChange("lastName", old, lastName);
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		String old = this.email;
		this.email = email;
		changes.firePropertyChange("email", old, email);
	}

	public String getBirthDate() {
		return birthDate;
	}

	public void setBirthDate(String birthDate) {
		String old = this.birthDate;
		this.birthDate = birthDate;
		changes.firePropertyChange("birthDate", old, birthDate);
	}

	public void addPropertyChangeListener(PropertyChangeListener listener) {
		changes.addPropertyChangeListener(listener);
	}

	public void removePropertyChangeListener(PropertyChangeListener listener) {
		changes.removePropertyChangeListener(listener);
	}
}
```

Using it:

```java
CustomerDialog dialog = new CustomerDialog(ownerFrame, customer);
dialog.setVisible(true);          // modal: returns when closed
if (dialog.isSaved()) {
    customerService.save(customer);
}
```
