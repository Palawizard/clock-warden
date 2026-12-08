# Clock Warden

### Finds redstone clocks and lag machines on Minecraft servers and alerts staff

[![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1%20%7C%201.21.1-62B47A?logo=minecraft&logoColor=white)](docs/SUPPORT.md)
[![Loaders](https://img.shields.io/badge/Loaders-Forge%20%7C%20NeoForge-2d6a4f)](docs/SUPPORT.md)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

In development. There is no release yet: the current build only loads and answers `/clockwarden` with its version.

## What it will do

Redstone clocks and lag machines slow servers down, and on a modded server staff have no easy way to find them. Clock Warden will watch for blocks that keep switching state, from any mod, and tell staff where a chunk goes over a threshold, with the coordinates and a button that teleports them there.

By default it will only report. Freezing the chunk's redstone for a while, or breaking the blocks that oscillate, are separate actions that stay off until you turn them on in the config. Broken blocks always drop as items.

- Counts block state changes and scheduled ticks per position, and neighbor updates per chunk, over a sliding window.
- Crop growth and other random ticks are not counted, and an allow list and ignored chunks keep farms out.
- Required on the server only. Vanilla clients join.
- Adds no blocks, items or registry entries. No dependencies beyond the loader.

The planned behaviour is in [docs/SPEC.md](docs/SPEC.md).

## Installation

Once a release is out:

1. Download the JAR that matches your Minecraft version and loader (see [docs/SUPPORT.md](docs/SUPPORT.md)).
2. Put it in the server's `mods` folder.
3. Start the server.

## Usage

`/clockwarden` shows the mod version. It needs permission level 2.

## Documentation

- [docs/SPEC.md](docs/SPEC.md): detection, alerts, actions, commands and configuration
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): code layout
- [docs/SUPPORT.md](docs/SUPPORT.md): supported versions and loaders
- [docs/TESTING.md](docs/TESTING.md): test strategy
- [docs/DECISIONS.md](docs/DECISIONS.md): decision records
- [CONTRIBUTING.md](CONTRIBUTING.md)

## License

Distributed under the [MIT License](LICENSE).
