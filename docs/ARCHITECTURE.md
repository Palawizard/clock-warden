# Architecture

## Overview

```text
core/                         pure Java 17, no Minecraft class, JUnit tests
versions/
  version-matrix.json         bands, loaders, Java and Gradle versions
  shared/band.gradle          build logic applied by every band
  shared/java/                code compiled into every band (mod state, command, mixins)
  common-<mc>/java/           code compiled into the bands of one Minecraft version
  <mc>-<loader>/              one standalone Gradle project per band and loader
testmod/join-bot/             headless vanilla client used by the smoke test
scripts/                      build, smoke and check scripts (PowerShell 5.1 and 7)
```

Each band project adds `core/src/main/java`, `versions/shared/java` and its `versions/common-<mc>/java` as source folders, so the same code is compiled against each band's Minecraft. Only the loader entrypoint lives in the band folder.

## Packages

| Package | Where | Holds |
|---|---|---|
| `fr.palawi.clockwarden.core` | `core/` | logic with no Minecraft class: today the mod identity and its log and command lines |
| `fr.palawi.clockwarden.mc` | `versions/shared`, `versions/common-<mc>` | code that uses Minecraft classes: mod state, the `/clockwarden` command, `Game` (calls whose signature differs between Minecraft versions) |
| `fr.palawi.clockwarden.mixin` | `versions/shared` | mixins, listed in `clockwarden.mixins.json` |
| `fr.palawi.clockwarden.<loader>` | band folder | the loader entrypoint |

## Startup and command

The loader builds the entrypoint (`ClockWardenForge` or `ClockWardenNeoForge`), which passes the mod version to `ClockWardenMod` and logs `[clockwarden] loaded on <loader>, band <band>`. `CommandsMixin` injects at the end of the `Commands` constructor and registers `/clockwarden` on the dispatcher, the same way on every loader.

## Planned components

The SPEC requirements map to these parts, added as they are implemented:

- Core: the counting rule (`DET-01`, `DET-02`), sliding windows of one-second buckets per position and per chunk keyed by packed longs in fastutil maps (`DET-05`, `DET-10`), the allow list and ignored chunks (`DET-07`, `DET-08`), incidents (`INC`, `DET-06`), alert cooldown and server-wide cap (`ALR-02`), the alert message model, the freeze and break decision (`ACT-03`, `ACT-04`), and the config reader (`CFG`).
- Bands: hooks on block state changes in `LevelChunk.setBlockState`, on scheduled block ticks and neighbor updates, with random ticks left out; the freeze through `ServerLevel.shouldTickBlocksAt`; the break action with drops; markers sent as packets; permissions through the loader's `PermissionAPI`.

## Performance and measurements

No measurement yet. `PERF-01` results will be recorded here.
