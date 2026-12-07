# HiDPI screens

On a screen scaled over 100% (e.g. 150% or 200%) a GUI can be enlarged in two different ways: by **Java** or by
**FlatLaf**. They are not the same thing, and they combine differently with MigLayout. This page shows what each
one does; the values are measured by `DocsHiDpiTest` (with FlatLaf and with MigLayout 3.7.1 and 11).

## The Java scale

Java (9 and later) paints the whole window enlarged by a factor, as a magnifying glass:

- the components keep their sizes in **logical pixels**: a MigLayout column `[200]`, a `size=800x600`, the gaps,
  the fonts are the same numbers as at 100%, and on the screen they are all twice as big at 200%. Everything
  stays **in proportion**, with any MigLayout version;
- texts are drawn at the resolution of the screen and stay sharp; **PNG/GIF icons are enlarged and blurred**
  (`./gradlew :swing:swing-samples:testHiDpi` saves the samples painted at 200%): use
  `.svg` icons or `@2x` images (see [Icons on HiDPI screens](components.md#icons-on-hidpi-screens));
- FlatLaf does not scale again: its own scale stays 1.

How the factor is set:

| Where | How |
|---|---|
| Windows, macOS | automatically from the display settings (according to the JDK, JEP 263; the tests run on Linux and do not check it) |
| Linux | environment variable `GDK_SCALE=2`, or the option `-Dsun.java2d.uiScale=2`; **only whole numbers**: `1.5` is ignored (scale 1) |
| any system, to force a value | the option `-Dsun.java2d.uiScale=2` |

## The FlatLaf scale

FlatLaf can enlarge the GUI by itself, with `-Dflatlaf.uiScale=1.5` or with a bigger default font
(`UIManager.put("defaultFont", ...)` before `FlatLightLaf.setup()`, as a "large fonts" option does):

- Java still paints at scale 1: FlatLaf makes the **fonts** and the components it paints bigger (e.g. the
  height of the buttons); fractions like `1.5` work, on Linux too;
- the sizes written in pixels by the application are **not** enlarged by FlatLaf: with MigLayout 3.7.1 a column
  `[200]` and the gaps stay as they are, so fixed-width fields look narrow next to the bigger texts.
  MigLayout 11 enlarges them too (see below);
- set together with the Java scale, the two **multiply** (Java 2 x FlatLaf 1.5 = 3): don't use a FlatLaf scale
  or larger fonts to make up for a HiDPI screen, Java already does it.

## Measured values

A text field in a MigLayout column `[200]`, next to a button (logical pixels):

| Setting | MigLayout 3.7.1 | MigLayout 11 |
|---|---|---|
| none | field 200 | field 200 |
| Java scale 2 (`-Dsun.java2d.uiScale=2`) | field 200 (400 on the screen), everything in proportion | the same |
| `-Dflatlaf.uiScale=1.5` | field **200**, same gaps; bigger font and button | field **300**, gaps x1.5 |
| default font 20 instead of 13 | field **200**, same gaps; bigger font and button | field **250**, bigger gaps |

With the Java scale the MigLayout version makes no difference. MigLayout 11 follows the FlatLaf scale and, less
than proportionally, the size of the font: this matters for an application with a "large fonts" option.
The library uses MigLayout 3.7.1, because newer versions change the default gaps of existing layouts.

## Setting the scale without changing the application

Java reads the environment variable `JAVA_TOOL_OPTIONS` when it starts, before the application:

```
JAVA_TOOL_OPTIONS=-Dsun.java2d.uiScale=2
```

- It applies to **every** Java program started with that environment, and each one prints
  `Picked up JAVA_TOOL_OPTIONS: ...` on the standard error.
- If the application has its own launcher (a `.bat`/`.sh` script, a native launcher), the option is cleaner
  there: `java -Dsun.java2d.uiScale=2 ...`.
