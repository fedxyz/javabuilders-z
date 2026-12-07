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
