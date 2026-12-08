# Changelog

## 2.2.0 (unreleased)

## 2.1.0 (2026-12-08)

### New features

- **onException**: a new property of components and actions, `onException=method`, names the method that
  receives the exceptions of their event methods, also `@DoInBackground` ones, on the event dispatch thread,
  like a `catch (Exception e)`: `method()`, `method(Exception e)` or `method(source, Exception e)`. An `Error`
  is rethrown. Without it nothing changes: the exception is rethrown. See
  [Events](docs/events.md#exceptions-onexception).
- Diagnostics mode: the exceptions of `@DoInBackground` methods are written as `EVENT ERROR` too.
- Diagnostics mode: an event method called outside the event dispatch thread is written as `EVENT THREAD`
  (once per class and method): the application fired the event from another thread.
- Layout debug mode: `JAVABUILDERS_LAYOUT_DEBUG=true` (or `-Djavabuilders.layout.debug`) adds MigLayout's
  `debug` to every layout the builder makes, without touching the YAML files. See
  [Layout](docs/layout.md#debugging-a-layout).
- `tools/layout-fmt` (JBang): formats the MigLayout text layouts of `.yml` files, as a filter for editors
  (e.g. Vim `formatprg`), without changing the layout; `--check` reports the layouts it cannot format and the
  cells out of line. See [Layout](docs/layout.md#formatting-the-text-layout).

### Dependencies

- **commons-lang3 removed**: the library used two of its methods. It was `implementation`, so applications that
  use it declare it already; Gradle no longer raises their version to the library's 3.22.0.

### Project

- The GitHub repository is no longer a fork of `jacek99/javabuilders`: same URL and history, so the jitpack
  coordinates do not change. The README credits the original library and its author.
- `LICENSE` (full Apache 2.0 text) and `NOTICE` (derivation from Javabuilders) are in the `META-INF` of the jars.

## 2.0.0 (2026-12-07)

A modernization release: Java 21, current dependencies, Swing only. The YAML syntax and the controller API
are unchanged, but several mistakes that used to be silent are now build errors, and a few behaviors changed.
Read [Breaking changes](#breaking-changes) and [Upgrading from 1.3.x](#upgrading-from-13x) before upgrading.

### Breaking changes

**Platform and dependencies**

- **Java 21 or later** is required (compiled for 21, also runs on 25).
- **GlazedLists module removed**: `javabuilder-z-swing-glazedlists` is no longer published (its runtime-generated
  lists do not work on Java 21). Applications that use GlazedLists from Java declare it themselves; those that
  use the plugin must stay on 1.3.x.
- **snakeyaml 1.14 -> 2.7** (CVE-2022-1471), exposed as `api`. Differences in reading YAML: global Java tags
  (`!!java.util.ArrayList`) are refused; `08` and `09` are strings (1.14 read them as `8.0` and `9.0`).
  Code using snakeyaml directly must pass `LoaderOptions`/`DumperOptions` to `Constructor`, `Representer`...
  `tools/yaml-compare` compares how the two versions read a set of `.yml` files.
- **slf4j-api 1.7 -> 2.0**: the application needs an slf4j 2.x provider (e.g. logback 1.3+); a 1.7 binding is
  not found and the logging becomes silent.
- **commons-lang 2.6 replaced by commons-lang3**, now `implementation`: applications no longer get
  `org.apache.commons.lang` through the library and must declare what they use.
- **MigLayout 3.7.1 -> 11.4.3** (`com.miglayout:miglayout-swing`, same package `net.miginfocom.swing`). GUIs may
  look slightly different:
  - with FlatLaf, MigLayout 11 lays out the visible edges of components (visual padding), so rows are closer;
  - gaps and sizes follow the FlatLaf scale ([HiDPI](docs/hidpi.md)).

  The library keeps the MigLayout defaults. To turn the visual padding off: `[[novisualpadding]]` in one layout,
  or `SwingComponentWrapper.setVisualPaddingEnabled(false)` for the application ([Layout](docs/layout.md)).
  Not 11.5.x yet: 11.5.0-11.5.2 cut components with a visual padding inside panels with a border
  (mikaelgrev/miglayout#123).

**New build errors** (these GUIs opened with a missing or wrong piece; the message now names the fix)

- Compact form: `: ` or ` #` inside the parentheses (` #` in double quotes silently dropped the component);
  parentheses in a value without double quotes, including the old `(a, b)` list syntax (silently turned into
  brackets): use double quotes or `[a, b]`.
- A property written as a child (`- number: 1` under a component): NullPointerException or silently ignored
  before. Write it on the parent, `JPanel(number=1)`, or in the full form.
- A component declared after the layout (it was not added to the container). Popup menus, windows and children
  set with a method of the parent (JMenuBar) can still be anywhere.
- A binding path that cannot be read: a misspelled property, or a bean or controller class that is not public
  (the binding did nothing). The check stops at a null value, the bean may be set later.
- A name in `validate:` that is not a component or named object (the validation never ran).
- A validation without a field name: before, messages said "null". The field name is now taken from the
  `label` of the validation, the `toolTipText`, or the label linked to the component (a `JLabel` with
  `labelFor`, or a text label at its left in the MigLayout); with none of them it is an error.
- A controller field with the name of a component but an incompatible type (e.g. `JTextField cmbState` for a
  `JComboBox`): it stayed null and failed later with a NullPointerException. Fields of a supertype still work.
- A global variable registered twice (the second value silently replaced the first).
- An `.svg` icon without FlatLaf Extras on the classpath, or that cannot be read (`.svg` was not supported:
  an empty icon, no error).

A component missing from the MigLayout text is still accepted (a GUI under construction): the YAML validator
and the diagnostics mode report it as a warning.

**Changed behavior**

- Validation: an empty mandatory field gets only the "required" message, not also those of its other checks.
- `backgroundTaskEnded` is fired when the background task has really finished (for non-blocking tasks it was
  fired right after the start), also when it fails or cannot start. A custom `IBackgroundProcessingHandler`
  must call the callback when the task has finished; `IBackgroundCallback` has a new default `failed(Throwable)`.
- The progress dialog of a blocking background task is owned by the window that started it: it stays above
  it and is a dialog for the window manager (a tiling window manager such as i3 tiled it as a normal window).
- A `&` that does not mark a mnemonic is kept as text: `Confirm & Validate All` showed no text at all. With a
  mnemonic (`&Save & Close`), only that `&` is removed.
- `.yml` files are always read as UTF-8, whatever the JVM default charset (`-Dfile.encoding=COMPAT` garbled
  non-ASCII characters).
- The bundles passed to `build()` are read in that order, the first one with the key wins (the order was not
  defined).
- A text label at the left of a component in the MigLayout text becomes its `labelFor` (also read by screen
  readers); a trailing `:` is removed when it is used as field name in validation messages.
- With an overloaded setter (e.g. `JXDatePicker.setFormats`), a global variable uses the setter that accepts
  its value (it depended on the order of reflection).
- Removed: the unfinished `Focus` type and `FocusPolicy` (no YAML file could use them), the unused `@Built`
  annotation, and the old SWT, GTK and Vaadin builders (not built nor published).

### New features

- **Comparison validators**: `greaterThan`, `greaterOrEqual`, `lessThan`, `lessOrEqual` compare a field with
  another one (dates, numbers, texts), e.g. `dateTo.date: {label: To, greaterOrEqual: dateFrom.date}`.
  Messages in en, it, de, fr ([Validation](docs/validation.md)).
- **Instance factories** for components whose constructor needs arguments:
  `config.forType(MyComponent.class).factory(ctx -> new MyComponent(...))`; the YAML does not change
  ([Extending](docs/extending.md)).
- **FlatLaf properties** on every component, without a dependency on FlatLaf: `placeholderText` (localizable),
  `showClearButton`, `leadingIcon`, `trailingIcon`, `selectAllOnFocusPolicy`, `buttonType`, `outline`,
  `minimumWidth`, `roundRect`, `style`, `styleClass` ([Components](docs/components.md)).
- **Sharp icons on HiDPI screens**: `.svg` icons (with FlatLaf Extras 2.0+ at runtime) in every icon property
  and in window icons; `name@2x.png` next to `name.png` is used on screens over 100% ([HiDPI](docs/hidpi.md)).
- **YamlValidator**: checks the `.yml` files without building the GUIs (useful when the controllers need a
  database or services), with the same rules as the builder; also from the command line
  (`tools/yaml-validator`, JBang) ([Getting started](docs/getting-started.md)).
- **GuiVerifier**: builds every GUI of a package and reports all the problems, for tests of applications whose
  GUIs can be built in a test.
- **Diagnostics mode**: with `JAVABUILDERS_DIAGNOSTICS` or `-Djavabuilders.diagnostics` set to a file, the
  builder logs the GUIs built, build errors (also when the application catches them), event errors, layout
  warnings and missing resource keys, and checks all the `.yml` files with the YamlValidator at the first build.
  Off by default ([Errors](docs/errors.md)).
- A warning in the log for a list bound to `JTable.model` (still ignored, as before).
- Read-only accessors of the configuration: `BuilderConfig.getTypeAliases()`, `getPrefixes()`, and those of
  `TypeDefinition`.

### Fixes

- `JPanel(width=300, height=200)` failed with a ClassCastException.
- The `List` alias pointed to `java.util.List` instead of `java.awt.List`.
- Braces in validation messages crashed `MessageFormat`.

### Documentation

- New documentation in [docs/](docs/README.md), for people and AI agents ([llms.txt](llms.txt)): every
  statement is checked by a test, the examples are compiled and tested sources, the reference is generated
  from the configuration. The documentation of the original project is in [docs/legacy](docs/legacy/README.md).

### Upgrading from 1.3.x

1. Move the application to Java 21, an slf4j 2.x provider, and commons-lang3 (or declare commons-lang 2.6).
2. If it uses `javabuilder-z-swing-glazedlists`, stay on 1.3.x; if it uses GlazedLists from Java, declare it.
3. Compare how snakeyaml 1.14 and 2.7 read its `.yml` files with `tools/yaml-compare`.
4. Run the YamlValidator on its `.yml` files, or open all its GUIs in diagnostics mode, and fix the errors.
5. Look at the GUIs with FlatLaf: the rows may be closer (MigLayout 11); turn the visual padding off if needed.
6. Look for texts with `&` and for `.yml` files that are not UTF-8.
