# Tabbuso

A high-performance Minecraft player list renderer with Rust-powered layouts, GPU texture caching and fully customisable tab settings.

Tabbuso is a client-side Fabric mod designed for servers with large player lists. Instead of rebuilding and drawing every name, player head and latency icon on every frame, it caches the rendered tab list on the GPU and refreshes it as needed. A small native Rust engine handles batched player layout calculations.

## Features

- GPU texture caching to reduce the performance cost of keeping the tab list open.
- Rust-backed player layout calculations through JNI or Panama (Foreign Function & Memory API).
- Adjustable player limit, row limit, target column count and adaptive layout.
- Independent tab GUI scale, with optional automatic fitting to the screen.
- Custom headers and footers, or the option to hide them.
- Live configuration reload without restarting Minecraft.
- Optional Mod Menu integration with a single-page configuration screen.
- Client-side commands with autocomplete and coloured feedback.
- No Fabric API or Cloth Config requirement.

## Compatibility

| Requirement | Supported |
| --- | --- |
| Minecraft | 1.21.11 |
| Mod loader | Fabric Loader 0.18.4 or newer |
| Operating system | Linux x86-64 |
| Java | Java 21 recommended for Minecraft 1.21.11 |
| Native backend | JNI on Java 21; Panama on Java 22+ |
| Mod Menu | Optional |

The initial build bundles a Linux x86-64 native library. Windows, macOS and other architectures are not yet packaged. Both native backends have been tested on Linux; JNI was tested in-game on Java 21 and Panama on Java 25. Other mods may not support newer Java versions, so use the runtime recommended for your Minecraft version.

Tabbuso replaces the player list renderer. Remove other tab list replacement mods to avoid conflicts. It does not change the scoreboard, titles or server-side behaviour.

## Installation

1. Install Fabric for Minecraft 1.21.11.
2. Place the Tabbuso JAR in your instance's `mods` directory.
3. Optionally install Mod Menu to configure Tabbuso in-game.
4. Launch Minecraft.

## Configuration

Open **Mods → Tabbuso → Configure** in Mod Menu, or edit `config/tabbuso.properties` in your Minecraft instance. Changes to the file are detected while the tab list is open.

Default configuration:

```properties
tabGuiScale=0
maxCount=0
layoutMode=ROWS
maxRows=40
columns=5
adaptiveDivisor=5
customHeader=
customFooter=
autoFit=true
horizontal=CENTER
vertical=TOP
positionX=-1
positionY=-1
```

| Setting | Description |
| --- | --- |
| `tabGuiScale` | Independent GUI scale, from 0.1 to 8; 0 follows Minecraft's global GUI scale. |
| `maxCount` | Maximum displayed players; 0 displays all available entries up to the native engine limit of 65,536. |
| `layoutMode` | `ROWS`, `COLUMNS` or `ADAPTIVE`. |
| `maxRows` | Maximum rows per column in row mode (1–1,000). |
| `columns` | Target column count in column mode (1–100). |
| `adaptiveDivisor` | Divisor used to calculate the row limit in adaptive mode (1–100). |
| `customHeader` | Empty uses the server header; `null` hides it; other text replaces it. |
| `customFooter` | Empty uses the server footer; `null` hides it; other text replaces it. |
| `autoFit` | Automatically reduces the tab scale when necessary to fit the screen. |
| `horizontal` | `LEFT`, `CENTER` or `RIGHT` alignment. |
| `vertical` | `TOP`, `CENTER` or `BOTTOM` alignment. |

Adaptive mode uses the configured maximum player count, or the available player count when `maxCount=0`, divided by `adaptiveDivisor` to determine the row limit. Column mode targets the requested number of columns; the actual count can be lower when there are fewer players.

## Commands

All commands are handled client-side. Configuration changes are saved persistently.

| Command | Description |
| --- | --- |
| `/tabbuso help` | Display available commands. |
| `/tabbuso config` | Display current settings. |
| `/tabbuso backend` | Display the active native backend, ABI and Java version. |
| `/tabbuso scale 1.5` | Set the tab GUI scale. |
| `/tabbuso maxplayers 800` | Set the player limit. |
| `/tabbuso rows 75` | Set the maximum rows and select row mode. |
| `/tabbuso columns 5` | Set the target columns and select column mode. |
| `/tabbuso adaptive 7` | Set the adaptive divisor and select adaptive mode. |
| `/tabbuso mode rows` | Select a layout mode without changing its saved value. Accepts `rows`, `columns` or `adaptive`. |
| `/tabbuso autofit true` | Toggle automatic fitting using `true` or `false`. |
| `/tabbuso horizontal left` | Choose left, center or right alignment. |
| `/tabbuso vertical bottom` | Choose top, center or bottom alignment. |
| `/tabbuso header Example text` | Replace the header. |
| `/tabbuso footer Example text` | Replace the footer. |
| `/tabbuso clear header` | Restore the server header. |
| `/tabbuso clear footer` | Restore the server footer. |
| `/tabbuso reset` | Restore default settings. |

## Performance

Tabbuso refreshes its player list approximately four times per second during normal operation and reuses a cached GPU texture between refreshes. This avoids repeatedly preparing hundreds of individual GUI elements. Animated text and unsupported rendering conditions can use the direct rendering path to preserve correctness.

## Native backends

The same Rust library is used by both backends. Tabbuso automatically selects JNI on Java 21 and attempts Panama on Java 22 or newer, falling back to JNI if automatic Panama initialisation fails.

Optional JVM arguments:

| Argument | Effect |
| --- | --- |
| `-Dtabbuso.backend=jni` | Force JNI. |
| `-Dtabbuso.backend=panama` | Force Panama on Java 22+. |
| `--enable-native-access=ALL-UNNAMED` | Permit native access for the unnamed Java modules. |
| `-Dtabbuso.textureCache=false` | Disable GPU texture caching for troubleshooting. |
| `-Dtabbuso.profile=false` | Disable tab profiling reports. |

Panama is an alternative native interface, not a separate renderer. No consistent gameplay FPS advantage over JNI has been demonstrated.

## Building from source

The current Linux build uses Rust/Cargo, JDK 21 for the main mod, JDK 25 for the Panama bridge (compiled for Java 22), and the included Gradle wrapper. Configure the JDK installation paths in `gradle.properties` for your machine if required.

```bash
cargo test --manifest-path native/Cargo.toml --locked
./gradlew build
```

The remapped mod JAR is produced in `build/libs/`.

## Versioning

Tabbuso uses `MAJOR.MINOR.PATCH` version numbers independently of Minecraft's version. Patch releases contain compatible fixes and optimisations, minor releases add features or Minecraft version support, and major releases may introduce breaking changes.

## Credits

This project was inspired by [Tabby](https://github.com/jwkerr/Tabby).

The visual configuration editor previews the current player list while connected. Drag the preview to save a proportional position (`positionX` and `positionY`, 0–1; -1 uses the legacy alignment). The GUI scale, rows and columns can be adjusted with sliders.
