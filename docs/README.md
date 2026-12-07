# javabuilders-z documentation

javabuilders-z builds Swing GUIs from YAML files: the YAML file declares the components, their layout,
data binding, validation and which Java methods the events call; the Java class (the controller) has the
code. Java 21+.

Start with [Getting started](getting-started.md), then keep the [cheat sheet](cheatsheet.md) at hand.

| Page | Content |
|---|---|
| [Getting started](getting-started.md) | how a GUI is built, a first panel, naming rules, the BuildResult, testing |
| [Cheat sheet](cheatsheet.md) | all the syntax on one page |
| [YAML syntax](yaml.md) | the compact `Type(prop=value)` form, special characters, the full form, references |
| [Layout](layout.md) | the MigLayout text layout, components created by the layout, visual padding, CardLayout, FlowLayout |
| [Components](components.md) | windows, containers, menus and actions, tables, lists, property values, custom components |
| [Events](events.md) | event properties, event methods and their signatures, method lists, commands, shortcuts |
| [Data binding](binding.md) | the `bind:` section, update timing, lists, third-party components |
| [Validation](validation.md) | the `validate:` section, all the keys, comparing fields, messages, custom validators |
| [Internationalization](i18n.md) | resource bundles, localizable properties, missing keys |
| [Background tasks](background-tasks.md) | `@DoInBackground`, progress, cancel, threads |
| [HiDPI screens](hidpi.md) | the Java scale and the FlatLaf scale, how to set them, how MigLayout follows them, sharp icons |
| [Extending](extending.md) | new types, constructor arguments and factories, new properties, processors, listeners |
| [Errors](errors.md) | error messages and their fixes, silent mistakes |
| [Reference](reference.md) | generated: all types, properties, events, value formats, prefixes, resource keys |
| [Examples](examples/README.md) | complete, tested examples |

Every example and code block included from a source file is compiled and tested with the library; the
reference is generated from the library's configuration.

The documentation of the original JavaBuilders project is kept in [legacy](legacy/README.md): it is outdated
and not checked, use these pages instead.
