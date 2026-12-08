# AGENTS.md

Instructions for working **on** the javabuilders-z library. To **use** the library (write GUIs with it),
read [llms.txt](llms.txt) and [docs/](docs/README.md).

## What it is

A fork of JavaBuilders, maintained for Swing only: it builds Swing GUIs from YAML files. It is the base of a
legacy management application with about 200 GUIs, which is modernized together with the library.

Supporting other toolkits is not a goal (the original project also tried others). Swing/AWT code is fine
in `core` too. Remove abstractions that exist only for other toolkits when you touch that code for another
reason, not in a dedicated refactoring. The name (javabuilders-z) and the packages (`org.javabuilders`) stay.

## Compatibility (most important rule)

- **Fixed:** the YAML syntax, the public API used by controllers, the visible behavior of the GUIs. The
  existing `.yml` files and controllers must keep working unchanged.
- New features are additions (new keys, classes, methods). A fix that changes visible behavior is a
  decision for the maintainer: ask first.
- MigLayout is 11.4.3, not 11.5.x: 11.5.0-11.5.2 cut components with a visual padding (FlatLaf) in panels with
  a border (mikaelgrev/miglayout#123). The tests also run with a newer version (`testMigLayoutNext`). The library
  never changes the MigLayout defaults (e.g. visual padding): that is a choice of the application.

## Modules

| Module | Content |
|---|---|
| `core` | the engine: YAML parsing, building, layout DSL, validation, binding abstraction (`org.javabuilders`) |
| `swing/swing-core` | the Swing configuration and handlers (`org.javabuilders.swing`), published as `javabuilder-z-swing` |
| `swing/swing-samples` | a demo application showing every feature (`./gradlew :swing:swing-samples:run`) |
| `swing/swing-sample-person-app` | a small demo application |
| `tools/yaml-compare` | compares how two SnakeYAML versions read a set of .yml files |

## Build and test

- Toolchain Java 21 (compiled for 21, must also run on 25). Gradle 9 itself needs a JDK 17+ to start:
  set `JAVA_HOME` to a JDK 21 if the default is older.
- `./gradlew build`: compile, all tests, docs check.
- `./gradlew :swing:swing-core:test --tests '*ValidationsTest*'`: one test class.
- `./gradlew publishToMavenLocal`: jars (with sources) in `~/.m2`, version from `build.gradle`.
- Tests use JUnit Jupiter (JUnit 6) and AssertJ: `assertThat(actual).isEqualTo(expected)`, exceptions with
  `assertThatExceptionOfType(BuildException.class).isThrownBy(() -> ...).withMessageContaining(...)`,
  `.as("description")` rather than `withFailMessage`. Tests that need a display start with
  `Assumptions.assumeFalse(GraphicsEnvironment.isHeadless())`.
- Most Swing tests need a display (they are skipped or fail when headless; use `xvfb-run` on a server).
- Tests run with locale `en_US` and default charset ISO-8859-1, to catch dependencies on them.
- `swing-samples` test: renders every tab of the samples and saves screenshots in
  `swing/swing-samples/build/samples-screenshots` (and `...-miglayout-next`, and `...-hidpi` painted at 200% by
  `testHiDpi`). Compare them before and after
  a change that could affect layouts.

## Documentation

- `docs/` (Markdown, English) is the documentation for users and agents; `llms.txt` is its index;
  `llms-full.txt` is generated. `docs/legacy/` is the outdated documentation of the original project
  (PDF, reStructuredText sources, original README), kept for reference only: don't use or update it.
- **Every statement in the docs is backed by a test** in `swing/swing-core/src/test/java/org/javabuilders/swing/docs/`
  (`Docs*Test`). Change the docs and the tests together.
- Complete examples are real sources in `.../swing/docs/examples/` (Java) and the same package in
  `src/test/resources` (YAML, properties). Pages include them with `<!-- include: path -->` before a code
  block: run `./gradlew syncDocs` after changing them.
- `docs/reference.md` is generated from the Swing configuration: `./gradlew :swing:swing-core:generateDocsReference`.
- `./gradlew build` fails if the includes, `llms-full.txt` (`checkDocs`) or the reference (`DocsReferenceTest`) are out of
  date, or a relative link is broken.

## Conventions

- Git flow: branch from `develop` (snake_case names, e.g. `comparison_validators`), merge back with
  `--no-ff`. Releases on `release_x_y_z` branches. Don't push or touch `master` without being asked.
- Some sources use CRLF line endings and some tabs vs spaces: keep the style of the file you edit (don't
  convert whole files).
- `Resources_it.properties` and `Resources_fr.properties` are ISO-8859-1: write non-ASCII characters as
  `\uXXXX` escapes in all the `.properties` files.
- Comments and commit messages in English.
