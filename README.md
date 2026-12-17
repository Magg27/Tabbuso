# Tabbuso

Tabbuso is a highly customisable client-side mod for Minecraft, designed to improve the functionality and performance of the player list.

Tabbuso uses efficient player list processing and GPU texture caching to minimise the performance impact of displaying large numbers of players.

## Features

- High-performance player list rendering.
- Independent GUI scaling for the tab list.
- Configurable player limits, rows and columns.
- Fixed row and column layouts, plus automatic adaptive layout that maximises the fitting scale up to your preferred GUI scale.
- Content-aware player-grid texture caching, with independent header and footer updates.
- Draggable tab positioning.
- Customisable headers and footers.
- Interactive configuration screen with a live preview.
- Automatic scaling to fit the screen.

## Gallery

![Screenshot 1](docs/gallery/image2.webp)
![Screenshot 2](docs/gallery/image1.webp)

## Compatibility

Tabbuso is entirely client-side and does not require installation on the server.

The universal build targets 73 Minecraft releases from 1.7.2 through 26.4 via Fabric or Legacy Fabric, compatible Quilt releases, and 23 NeoForge releases from 1.20.2 through 26.4. Loader and Java requirements depend on the Minecraft version. NeoForge 1.20.1 and regular Forge are not supported by this release. Quilt requires a compatible loader release. Legacy Fabric 1.7.9 may require corrected upstream intermediary mappings; see `multiversion/og/legacy179/README.md`. Fabric API and Mod Menu are not required.

Build the universal JAR with JDK 25 (and Java 17/21 toolchains for the older NeoForge build plugins):

```bash
TABBUSO_USE_UV=1 bash ./gradlew universalJar
```

The output is `build/libs/Tabbuso-1.7.2-26.4-1.3.0.jar`.

For loader-specific distributions, build with:

```bash
TABBUSO_USE_UV=1 bash ./gradlew distributionJars
```

The four JARs are written to `build/libs/distributions/`. Use only the JAR matching your loader:

| Loader | Supported Minecraft releases |
| --- | --- |
| Legacy Fabric | 1.7.2–1.13.2 (selected releases) |
| Fabric | 1.14–26.4 |
| Quilt | 1.14.4–26.3 (compatible releases) |
| NeoForge | 1.20.2–26.4 |

The distribution manifest lists the exact supported versions and file hashes. The universal JAR remains available for direct installation. The splitter is pinned to the verified 1.3.0 universal artifact.

## Configuration

Tabbuso can be configured through Mod Menu or by using `/tabbuso config` in-game.

Configuration is stored in `config/tabbuso.properties`.

## Inspiration

Tabbuso was originally inspired by [Tabby](https://modrinth.com/mod/tabby), with the aim of providing similar customisation capabilities while prioritising performance and efficiency.

## Licence

Tabbuso is licensed under the [GNU General Public License v3.0](LICENSE).

## Profiling

Profiling is disabled by default. To enable performance, renderer and cache diagnostics, add `-Dtabbuso.profile=true` to your Minecraft JVM arguments.
