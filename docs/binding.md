# Data binding

The `bind:` root section keeps component properties and bean properties in sync, using
[Better Beans Binding](https://github.com/fabriziogiudici/betterbeansbinding) (JSR 295).

```yaml
JDialog(name=dialog, title=Customer):
    - JTextField(name=txtFirstName)
    - JTextField(name=txtEmail)
    - JLabel(name=lblTitle)
    - MigLayout: |
        txtFirstName
        txtEmail
        lblTitle
bind:
    - txtFirstName.text: this.customer.firstName
    - txtEmail.text_ON_FOCUS_LOST: this.customer.email
    - lblTitle.text: "${this.customer.firstName} ${this.customer.lastName}"
```

## Syntax

```yaml
bind:
    - target.property: source.path                     # read and write
    - target.property: [source.path, read]             # source -> target only
    - target.property: [source.path, readOnce]         # once, when built
    - target.property: [source.path, readWrite]        # same as the first form
```

- **target** is a named component and one of its properties: `txtFirstName.text`, `chkActive.selected`,
  `lstColors.model`.
- **source** starts with a named object: `this` (the controller) or any `name` of the file, followed by
  a property path: `this.customer.firstName` reads `getCustomer().getFirstName()`. A field of the controller
  works too, also private, if it is not null at build time: `person.surname` reads the field `person`, then
  `getSurname()`.
- The source can also be an expression with `${...}` parts, all on the **same** named object:
  `"${this.customer.firstName} ${this.customer.lastName}"`. Quote it, because of `{`.
- When built, the target gets the value of the source; `read`/`readWrite` then follow the changes.

## What the source needs

The properties of the path are read with public getters and written with public setters, so the
controller needs a **public** getter for the bean (`public Customer getCustomer()`), and **both the
controller class and the bean class must be public**. The build checks every path on the real objects and
fails when a property cannot be read, e.g. `bind txtName.text: the source path "customer.nmae" cannot be read
(at customer.nmae): Customer has no readable property "nmae"`, or `... the class com.example.Customer is not
public`: such a binding would do nothing. The check stops at a `null` value (the bean may be set later), and
paths with `${...}` expressions are not checked.

To see changes made **in Java** after the build (e.g. `customer.setFirstName("Ann")` refreshing the
field), the bean must fire property change events: a `PropertyChangeSupport`,
`addPropertyChangeListener`/`removePropertyChangeListener` methods and `firePropertyChange` in every
setter (see [Customer.java](examples/customer-dialog.md)). With a plain bean the GUI still writes the
values into the bean, but changes made in Java are not shown.

The bean must be assigned **before** `build()`, because the binding reads it immediately.

## When a text field updates the bean

| Target | The bean is updated |
|---|---|
| `txtName.text` | at every change, as the user types |
| `txtName.text_ON_FOCUS_LOST` | when the field loses the focus |
| `txtName.text_ON_ACTION_OR_FOCUS_LOST` | on Enter or when the field loses the focus |

The suffix goes on the **target** (the component side).

## Lists and combo boxes

A `List` can fill a `JList` or a `JComboBox` through their `model`:

```yaml
bind:
    - lstColors.model: this.colors
    - cmbColors.model: this.colors
```

`JTable.model` cannot be bound: the binding is ignored with a warning in the log. Set a `TableModel`
instead, in the YAML (`JTable(name=table): - MyTableModel(name=model)`) or from Java. See
[Components](components.md#tables) and the [orders example](examples/orders-panel.md).

## Binding between components

The source can be another component:

```yaml
bind:
    - lblGreeting.text: "Hello ${txtName.text}"
```

## Third-party components

Binding sees a change only if the component fires a `PropertyChangeEvent` for that property. Most
third-party components do; for those that use their own listener, write a Beans Binding
`BeanAdapterProvider`: an adapter class with the same property (getter, setter) that fires property
change events when the component changes.

This example adapts `StarRating.rating`, which notifies changes with its own listener:

<!-- include: swing/swing-core/src/test/java/org/javabuilders/swing/docs/examples/StarRatingAdapterProvider.java -->
```java
package org.javabuilders.swing.docs.examples;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.function.IntConsumer;

import org.jdesktop.beansbinding.ext.BeanAdapterProvider;

/**
 * Lets data binding see the changes of StarRating.rating. Registered in
 * META-INF/services/org.jdesktop.beansbinding.ext.BeanAdapterProvider
 */
public class StarRatingAdapterProvider implements BeanAdapterProvider {

	private static final String PROPERTY = "rating";

	@Override
	public boolean providesAdapter(Class<?> type, String property) {
		return StarRating.class.isAssignableFrom(type) && PROPERTY.equals(property);
	}

	@Override
	public Object createAdapter(Object source, String property) {
		return new Adapter((StarRating) source);
	}

	@Override
	public Class<?> getAdapterClass(Class<?> type) {
		return StarRating.class.isAssignableFrom(type) ? Adapter.class : null;
	}

	/** Same property as the component (getRating/setRating), plus property change events */
	public static class Adapter {

		private final StarRating component;
		private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
		private final IntConsumer listener;
		private int old;

		public Adapter(StarRating component) {
			this.component = component;
			this.old = component.getRating();
			this.listener = rating -> {
				changes.firePropertyChange(PROPERTY, old, rating);
				old = rating;
			};
		}

		public int getRating() {
			return component.getRating();
		}

		public void setRating(int rating) {
			component.setRating(rating);
		}

		public void addPropertyChangeListener(PropertyChangeListener l) {
			if (changes.getPropertyChangeListeners().length == 0) {
				component.addRatingListener(listener);
			}
			changes.addPropertyChangeListener(l);
		}

		public void removePropertyChangeListener(PropertyChangeListener l) {
			changes.removePropertyChangeListener(l);
			if (changes.getPropertyChangeListeners().length == 0) {
				component.removeRatingListener(listener);
			}
		}
	}
}
```

Register it in a file of the application's resources,
`META-INF/services/org.jdesktop.beansbinding.ext.BeanAdapterProvider`, containing the class name:

```
com.example.StarRatingAdapterProvider
```

Then `stars.rating: this.product.rating` works in both directions.

## Customizing bindings in Java

- `result.getBindingContext()` returns the `BindingGroup` (cast it): add bindings, unbind, read errors.
- `SwingJavaBuilder.getConfig().addBindingListener(...)` is called for every binding before it is bound,
  e.g. to add a `Converter`.
