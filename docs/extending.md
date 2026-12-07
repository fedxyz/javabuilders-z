# Extending

All the configuration is in `SwingJavaBuilder.getConfig()`. Change it once, at startup (in `main()`,
before building any window): it applies to every build.

## Your own component types

```java
SwingJavaBuilder.getConfig().addType(StarRating.class);              // alias StarRating
SwingJavaBuilder.getConfig().addType("Stars", StarRating.class);     // alias Stars
```

A class also works without registration if the controller has a field of that type with the same name
(see [Components](components.md#custom-and-third-party-components)).

## Components with constructor arguments

By default a component is created with its no-argument constructor. When it needs arguments (a service, a
configuration), there are two ways.

**Create it in the controller before `build()`.** If a field with the same name as in the YAML is already
set, the builder uses that instance and applies the YAML properties to it:

```java
public class MainFrame extends JFrame {
    private final OrdersPanel ordersPanel;

    public MainFrame(OrderService service) {
        ordersPanel = new OrdersPanel(service);     // before build()
        SwingJavaBuilder.build(this);
    }
}
```

```yaml
- JTabbedPane(name=tabs):
    - OrdersPanel(name=ordersPanel, tabTitle=Orders)
```

**Register a factory**, when the same component appears in many files:

```java
SwingJavaBuilder.getConfig()
    .addType(OrdersPanel.class)
    .forType(OrdersPanel.class)
    .factory(ctx -> new OrdersPanel(ctx.getCaller(MainFrame.class).getService()));
```

The factory receives an `InstanceFactoryContext`: `getCaller()` (the controller), `getParentObject()`,
`getName()` and `getProperties()` (the YAML values, already converted). The YAML file does not change; after
the factory the build goes on as usual (properties, children, events). A factory applies to its exact
class, not to subclasses; a field already set before `build()` wins over the factory.

## A new property

An `IPropertyHandler` adds a property to a type and its subclasses. This one adds `upperCase=true` to text
components:

<!-- include: swing/swing-core/src/test/java/org/javabuilders/swing/docs/examples/UpperCaseHandler.java -->
```java
package org.javabuilders.swing.docs.examples;

import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.JTextComponent;

import org.javabuilders.BuildException;
import org.javabuilders.BuildProcess;
import org.javabuilders.BuilderConfig;
import org.javabuilders.Node;
import org.javabuilders.handler.AbstractPropertyHandler;

/**
 * A new property for text components: upperCase=true turns what the user types into upper case.
 * Registered with: SwingJavaBuilder.getConfig().forType(JTextComponent.class).propertyHandler(new UpperCaseHandler());
 */
public class UpperCaseHandler extends AbstractPropertyHandler {

	public static final String UPPER_CASE = "upperCase";

	public UpperCaseHandler() {
		super(UPPER_CASE); // the property names this handler takes care of
	}

	@Override
	public void handle(BuilderConfig config, BuildProcess process, Node node, String key) throws BuildException {
		JTextComponent component = (JTextComponent) node.getMainObject();
		Object value = node.getProperties().get(key); // already converted: true/false
		if (Boolean.TRUE.equals(value)) {
			((AbstractDocument) component.getDocument()).setDocumentFilter(new DocumentFilter() {
				@Override
				public void insertString(FilterBypass fb, int offset, String text, AttributeSet attr)
						throws BadLocationException {
					super.insertString(fb, offset, text.toUpperCase(), attr);
				}

				@Override
				public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
						throws BadLocationException {
					super.replace(fb, offset, length, text == null ? null : text.toUpperCase(), attrs);
				}
			});
		}
	}
}
```

```java
SwingJavaBuilder.getConfig().forType(JTextComponent.class).propertyHandler(new UpperCaseHandler());
```

```yaml
- JTextField(name=txtPlate, upperCase=true)
```

## Code for every component of a type

An after-creation processor runs for each new component of a type (and subclasses), before its properties
are applied:

```java
SwingJavaBuilder.getConfig().forType(JTextField.class).afterCreationProcessor(
        (config, process, node, key, properties) -> {
            JTextField field = (JTextField) node.getMainObject();
            field.addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    field.selectAll();
                }
            });
        });
```

`finishProcessor(...)` is the same, but runs after the children have been added.

## Commands, prototypes, global variables

- `addCustomCommand("$name", (result, source) -> true/false)`: a command for event lists.
  See [Events](events.md#commands).
- `prototype("JButton(name=btnAdd, text=Add, onAction=add)")`: a component created by `$btnAdd` in layouts.
  See [Layout](layout.md#prototypes-shared-components).
- `addGlobalVariable("$${name}", value)`: an object usable as `$${name}` in any file. Each name can be
  registered only once (a second time is an error).
  See [YAML](yaml.md#references-in-values).

## Build listeners

```java
SwingJavaBuilder.getConfig().addBuildListener(new BuildAdapter() {
    @Override
    public void buildEnded(BuildEvent event) {
        Object root = event.getResult().getRoot();   // the object built from the file
    }
});
```

`buildStarted(event)` has the controller in `event.getSource()`.

## Type handlers

For full control over how a type is created and filled, implement `ITypeHandler` (usually extending
`AbstractTypeHandler`) and register it with `forType(MyType.class).typeHandler(handler)`. The library's own
handlers (for `JTable` columns, `MigLayout`, `Action`...) are examples. Prefer the simpler mechanisms above
when they are enough.
