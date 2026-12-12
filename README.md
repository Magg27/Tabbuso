# Tabbuso

Tabbuso is a highly performant & customisable Fabric mod for Minecraft, designed to improve the functionality and performance of the player list.

Built with Rust and Java, Tabbuso uses native player list processing and GPU texture caching to minimise the performance impact of displaying large numbers of players.

## Features

- High-performance player list rendering.
- Independent GUI scaling for the tab list.
- Configurable player limits, rows and columns.
- Fixed and adaptive layout modes.
- Draggable tab positioning.
- Customisable headers and footers.
- Interactive configuration screen with a live preview.
- Automatic scaling to fit the screen.

## Gallery

![Screenshot 1](docs/gallery/image2.webp)
![Screenshot 2](docs/gallery/image1.webp)

## Compatibility

Tabbuso is entirely client-side and does not require installation on the server.

A single universal JAR includes native libraries for the following platforms:

| Platform | x86-64 | ARM64 |
|---|---|---|
| Linux | ✓ | ?|
| Windows | ✓ | ? |
| macOS | ? | ✓ |
Tabbuso requires Fabric Loader and Java 21 or newer. Fabric API and Mod Menu are not required.

## Configuration

Tabbuso can be configured through Mod Menu or by using `/tabbuso config` in-game.

Configuration is stored in `config/tabbuso.properties`.

## Inspiration

Tabbuso was originally inspired by [Tabby](https://modrinth.com/mod/tabby), with the aim of providing similar customisation capabilities while prioritising performance and efficiency.

## Licence

Tabbuso is licensed under the [GNU General Public License v3.0](LICENSE).