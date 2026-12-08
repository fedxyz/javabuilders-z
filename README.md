# javabuilders-z

It builds Swing GUIs from YAML files. It is derived from [Javabuilders](https://github.com/jacek99/javabuilders)
(see [Credits](#credits)) and supports Swing only.

I maintain it for my own projects: it evolves with their needs, with no promise of support or new features
for other uses. It is published in case it is useful to others. See [CHANGELOG.md](CHANGELOG.md) for the changes.

## Gradle

The project's artifacts are published on [![](https://jitpack.io/v/fedxyz/javabuilders-z.svg)](https://jitpack.io/#fedxyz/javabuilders-z)

```
    repositories {
       ...
      maven { url 'https://jitpack.io' }
    }

    dependencies {
      ...

      implementation 'com.github.fedxyz.javabuilders-z:javabuilder-z-swing:<last version>'
    }

```

Requires **Java 21** or later.

## Documentation

- [Documentation](docs/README.md): getting started, YAML syntax, layout, components, events, binding,
  validation, internationalization, background tasks, extending, errors, examples.
- [llms.txt](llms.txt) and [llms-full.txt](llms-full.txt): the same documentation for AI agents.
- [AGENTS.md](AGENTS.md): working on the library itself.

## Using a local build (without jitpack)

Publish the jars (with sources) to the local Maven repository `~/.m2`:

```
./gradlew publishToMavenLocal
```

They are published with the same coordinates as on jitpack, with the version set in `build.gradle`
(e.g. `2.2.0-SNAPSHOT`). In the application, add `mavenLocal()` before the other repositories and
use that version:

```
    repositories {
      mavenLocal()
      ...
      maven { url 'https://jitpack.io' }
    }

    dependencies {
      implementation 'com.github.fedxyz.javabuilders-z:javabuilder-z-swing:2.2.0-SNAPSHOT'
    }
```

To build the library you need a JDK 21 (used by the Gradle toolchain); Gradle itself needs Java 17 or later to start.

## Tests

Most Swing tests need a display. The `samples` test builds the samples frame without showing it,
renders every tab and saves a screenshot of each one in `samples/build/samples-screenshots`.

The documentation of the original project (outdated) is in [docs/legacy](docs/legacy/README.md).

## Credits

Based on [Javabuilders](https://github.com/jacek99/javabuilders) by Jacek Furmankiewicz, who created the original
library: the YAML syntax, the layout DSL and the builder engine are his work. javabuilders-z continues it for Swing.

## License

Apache License, Version 2.0: see [LICENSE](LICENSE) and [NOTICE](NOTICE).
