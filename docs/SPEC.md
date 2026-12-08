# Specification

The behaviour contract of Clock Warden. Every requirement has an id and a way to check it. A requirement changes only through a pull request that updates this file, and the change is dated.

## Problem

Redstone clocks and lag machines slow modded servers down, and staff have no way to find them on Forge, NeoForge or Fabric. Plugin platforms have plugins that find clocks per position and alert staff; none that we found has a port to a mod loader. The mods in the area either profile ticks per chunk without knowing what a clock is, locate without neutralizing, or throttle silently without telling anyone where. Clock Warden finds anything that oscillates, tells staff where with a clickable teleport, and only on explicit config freezes or breaks it.

## Users

| User | Need |
|---|---|
| Server owner or admin | Know which positions oscillate, without a client mod; choose whether the server acts on its own |
| Staff (moderators with the alerts permission) | Get one alert per incident with coordinates, teleport there, see the flagged blocks |
| Modpack maker | Ship the mod in notify-only mode without breaking anyone's builds |
| Player | Keep useful farms working; never lose an item to the mod |

## Principles

- Server side only. A vanilla client joins and sees everything (chat components, display entities). No client class, no custom packet, no registry entry a client must know.
- Notify only by default. Every action that changes the world has `enabled: false` in the shipped config.
- Never destroy items. A block the mod breaks drops as an item. There is no "delete without drop" option.
- Cheap on the hot path. Counting is constant time per event (a primitive map lookup and an array increment) with no allocation once a key exists, and no world scan on the server thread. What a block state matches (allow list) is cached per state and cleared on `/clockwarden reload` and on a datapack reload (tags change).
- Time is counted in server ticks, never wall-clock time: a server under lag counts the same per tick, which matches how redstone runs. `/tick freeze` (1.20.3 and later) stops the counters with the game.

## Requirements

### Detection (DET)

- `DET-01`: a block state change at a position counts as one unit of activity for that position when the old and new states have the same block id (a property changed), whatever the block's mod. A block replaced by another id (building, mining, a piston moving it) does not count. Changes are observed in `LevelChunk.setBlockState`, which runs on every loader. Verification: core unit test on the counting rule; production-JAR smoke test with a vanilla repeater clock and an observer clock, each counted at its positions in `here`.
- `DET-02`: a scheduled block tick that runs at a position counts as one unit of activity for that position, whatever the block's mod. Fluid ticks do not count. Verification: smoke test, an observer clock's activity in `here` is higher than its state changes alone (core test on the sum).
- `DET-03`: neighbor updates received by blocks of a chunk count toward that chunk's neighbor update total, not per position. Verification: smoke test, `here` in the clock's chunk shows a non-zero neighbor update total; a chunk with no redstone shows zero.
- `DET-04`: changes made during random ticks (crops, plants, ice, fire spread) are not counted. Verification: smoke test, a chunk of growing crops with `randomTickSpeed` 1000 for 60 s opens no incident.
- `DET-05`: activity is summed over a sliding window (default 30 s), a ring of one-second buckets of 20 ticks. A chunk opens one incident when one of its positions reaches the position threshold, or when the chunk's total activity or its neighbor update total reaches the chunk threshold (a machine spread over many blocks). There is one incident per chunk at a time: its main position is the most active position, and the hover lists the top 5. Verification: core tests on windows, thresholds and the single incident per chunk; smoke test with reference scenes (clocks expected over, farms expected under).
- `DET-06`: an incident closes when the chunk stays under every threshold for `incidents.closeAfterSeconds` (default 60). An incident of an unloaded chunk closes for lack of activity, since nothing ticks there. Verification: core test; smoke test, the clock removed with `setblock air`, the incident closes and is logged.
- `DET-07`: blocks on the allow list (block ids, block tags, mod namespaces) are never counted. The shipped list is an open question below. Verification: core test on matching; smoke test, a clock built from an allowed block opens no incident.
- `DET-08`: ignored dimensions (`dimensions.ignored`) and ignored chunks (`ignored.chunks`, filled by `/clockwarden ignore <id>`) are never counted. Verification: smoke test, `ignore` on an open incident, the clock keeps running and no new incident opens for that chunk, also after `reload` and after a restart.
- `DET-09`: hopper clocks and sculk clocks are caught by `DET-01` and `DET-02` through their components that change state (comparator, wire, hopper `enabled`, sculk sensor phase); item moves between hoppers change no state and are not counted. Verification: smoke test with a reference hopper clock and a reference sculk clock; if one is not caught, the store page lists it as a blind spot.
- `DET-10`: position and chunk keys are packed longs computed in the core with the same bit layout as vanilla `BlockPos.asLong` and `ChunkPos.asLong`, one primitive map per dimension. A key with no event for a full window is dropped. At most `tracking.maxKeysPerDimension` (default 100,000) keys are kept per dimension; past the cap, the least recently updated keys are dropped and a warning is logged at most once an hour. Verification: core tests, including key packing against values taken from the game.

### Incidents (INC)

- `INC-01`: an incident has an id, a dimension, a chunk, a main position, the threshold it broke, the measured value, the time it opened, the actions taken, and a state (open or closed). Ids are short integers that grow from 1 for the server run (`#12`). Incidents live in memory only: a restart clears them. The list keeps the last `incidents.keep` (default 200); older closed ones are dropped first. If the same chunk goes over again after closing, a new incident with a new id opens. Verification: core tests.
- `INC-02`: every incident is logged once when it opens and once when it closes, whatever the alert settings. Verification: smoke test on the log lines.

### Alerts (ALR)

- `ALR-01`: when an incident opens, staff with alerts on get one chat line: `[Clock Warden] #12 clock at minecraft:overworld 120 64 -340: 84 changes in 30 s [Teleport] [Show]`; an incident opened by the chunk total says `busy chunk at <dimension> <x> <y> <z>` with its most active position and the total. The prefix is gold; clicking the coordinates copies them to the clipboard; `[Teleport]` runs `/clockwarden tp <id>` and `[Show]` runs `/clockwarden show <id>`. The hover lists the top 5 positions with their block ids and activity, the chunk coordinates, the thresholds and any action taken. Verification: core test on the message model; smoke test, the join bot (`testmod/join-bot`) with the alerts permission receives the line with both click events.
- `ALR-02`: receivers are the online players who hold `clockwarden.alerts` and have not turned alerts off with `/clockwarden alerts off` (in memory, back on after a restart). The server console and the log always get the line, with the same text without the buttons, plus the chunk coordinates. After a line, nothing more is sent for that chunk during `alerts.cooldownSeconds` (default 300), unless an action is taken, which always sends a line. A server-wide cap of `alerts.maxLinesPerMinute` (default 10) folds the rest into one line: `N more incidents, see /clockwarden list`. Verification: core tests; smoke test, 15 clocks in 15 chunks give at most 10 lines in a minute plus one "more incidents" line.

### Commands (CMD)

- `CMD-01`: the root `/clockwarden` answers the mod version; its subcommands are `status` (config state, counts, open incidents), `list [page]` (10 incidents a page, newest first), `here`, `tp <id>`, `show <id>`, `show off`, `alerts on|off`, `reload`. `here` lists the top 10 positions of the player's chunk with block id and activity over the window, and the chunk totals. Output is a summary line, then at most 10 lines, with ids, coordinates and buttons as in alerts. Verification: smoke test of each subcommand over RCON, and as the join bot (`testmod/join-bot`) for the ones that need a player (`here`, `tp`, `show`, `alerts`).
- `CMD-02`: `/clockwarden ignore <id>` adds the incident's chunk to `ignored.chunks`, writes the config file and closes the incident; `/clockwarden unignore <dimension> <chunkX> <chunkZ>` removes it. While the config file has an error, both refuse with "Config error, fix the file and reload first" and write nothing. Verification: smoke test, the config file holds the chunk after `ignore` and not after `unignore`; with a broken file, both refuse.
- `CMD-03`: `/clockwarden unfreeze <id>` ends a freeze early (`ACT-01`). Verification: smoke test, the clock runs again right after the command.
- `CMD-04`: `/clockwarden tp <id>` moves the player who runs it above the incident's main position (x + 0.5, y + 1, z + 0.5), in the incident's dimension. No safety search and no game mode change: staff choose spectator themselves. An unknown or dropped id answers `No incident #N` and does nothing. Verification: smoke test as the join bot (`testmod/join-bot`).
- `CMD-05`: `/clockwarden show <id>` sends markers to the player who runs it, and only to them: a glowing block display around each flagged position (at most `markers.maxPerShow`, default 16, most active first), and one text display above the main position with the incident id and value, see-through and facing the viewer. Markers are packet-only entities, never added to a level or saved, so a crash leaves nothing in the world. A set lives `markers.lifetimeSeconds` (default 60) and is removed early by `show off`; a new `show` replaces the previous set of that player. Verification: smoke test, the join bot (`testmod/join-bot`) receives the add and then the remove packets.

### Actions (ACT), all off by default

- `ACT-01` (freeze, `actions.freeze.enabled`): when an incident opens, the chunk's redstone is frozen for `actions.freeze.seconds` (default 60), without losing any scheduled tick. The freeze uses the game's per-chunk switch `ServerLevel.shouldTickBlocksAt`: scheduled ticks and block events are deferred, not lost, and the chunk's block entities and random ticks pause too; the README says so. A freeze lives in memory: a restart ends it. Verification: smoke test, during the freeze the clock's activity stays at zero; after it the clock runs again.
- `ACT-02` (break, `actions.break.enabled`): when an incident opens, the positions of the chunk over the position threshold are broken with their drops (the block's loot and its contents), and the block's own item is dropped when its loot gives nothing; at most `actions.break.maxBlocks` (default 4) per incident, most active first. Allowed blocks are never broken. An incident opened by the chunk total alone breaks nothing. Modded machines that only drop their inventory when a player breaks them may lose it: the allow list by namespace covers them, and the README says so. Verification: smoke test, the observer clock's observer is broken and an observer item lies on the ground; a hopper with items, broken, drops the hopper and its items.
- `ACT-03`: with both actions on, the first incident of a chunk freezes; a new incident in the same chunk within `actions.break.afterFreezeSeconds` (default 600) after the freeze ends breaks. Verification: core test on the decision; smoke test with both on.
- `ACT-04`: actions run on the server thread, in loaded chunks only, never during chunk load or save. At most `actions.maxPerMinute` (default 20) actions a minute server-wide; past it, the incident stays reported and the log says the action was skipped. Every action is logged with the incident id, position, block id and reason, and sends an alert line that the cooldown does not fold. Verification: core test on the cap; smoke test on the log and alert lines.

### Configuration (CFG)

- `CFG-01`: one file, `config/clockwarden.json` in the loader's config folder, written with the defaults when absent. Unknown keys are kept in place, missing keys take their default, and a known key with a wrong type or range is an error that names the key. Keys: `alerts.cooldownSeconds`, `alerts.maxLinesPerMinute`, `markers.lifetimeSeconds`, `markers.maxPerShow`, `incidents.keep`, `incidents.closeAfterSeconds`, `dimensions.ignored`, `tracking.maxKeysPerDimension`, `window.seconds` (30), `thresholds.positionActivity`, `thresholds.chunkActivity`, `thresholds.chunkNeighborUpdates`, `allow.blocks`, `allow.tags`, `allow.namespaces`, `ignored.chunks`, `actions.maxPerMinute`, `actions.freeze.*`, `actions.break.*`. Verification: core tests on reading, defaults, unknown keys kept and errors naming the key.
- `CFG-02`: a file that cannot be read or has an error: the mod logs the error, runs on the defaults (notify only), `status` shows `config error, defaults in use`, and the file is not overwritten. `/clockwarden reload` reads the file again and applies it as a whole, or keeps the previous config and reports the error. Verification: smoke test, a broken file leaves the server in notify-only mode and `status` says so.

### Permissions (PERM)

- `PERM-01`: nodes `clockwarden.alerts` and `clockwarden.command.<subcommand>`. When no permission mod defines a node, the default is op level 2, and op level 3 for `reload`. On Forge and NeoForge the nodes go through the loader's `PermissionAPI` (registered on `PermissionGatherEvent.Nodes` with an op-level default), so LuckPerms and other handlers decide. Verification: smoke test, a player without op gets no alert and cannot run `tp`; with op level 2 they can, `reload` needs level 3.

### Performance (PERF)

- `PERF-01`: on a scripted reference scene (100 repeater and observer clocks in 25 chunks plus a crop farm), the server's mean tick time is measured with the mod and without it on both 0.1.0 bands (the loader's tps command, 3 runs of 2 minutes after a 1 minute warm-up, median), and recorded in ARCHITECTURE. It is a measurement on the maintainer's machine, not a CI gate. Verification: the measurement script and its recorded results.

### Release (REL)

- `REL-01`: 0.1.0 ships for NeoForge 1.21.1 and Forge 1.20.1, one file per band and loader, released by a `v<version>` tag to GitHub, Modrinth and CurseForge, with vanilla clients able to join (Modrinth environment: server required, client unsupported). Verification: the release run, the store pages, and the join bot (`testmod/join-bot`) joining a server running the release JAR.
- `REL-02`: later releases before 1.0.0 add Fabric 1.20.1 and 1.21.1, then 26.x up to the latest release. Verification: the release run of each.

## Constraints

- Java 17 (1.20.1), 21 (1.21.1), 25 (26.x); no runtime dependency; Mojang names; one artifact per band and loader.
- Server side only; vanilla clients from the band's versions join.
- Texts seen by players and staff in English.
- Known blind spots, stated in the README and on the store pages: machines that work hard without changing a block state, moving contraptions that are entities (Create), and flying machines (they move, so their per-position activity stays low; their chunk totals still count).
- Clients from 1.21.6 ask for confirmation before running a clicked command that needs a permission level above 0; the README and the store pages say so.

## Out of scope

- Tick time profiling per chunk or per block entity (existing profilers such as Spark already do it).
- Entity and block limits (the sister mod Chunk Quota does them).
- Deleting a block without dropping it.
- Keeping incidents or freezes across restarts.
- A client part, an in-game config screen, a web page, Discord messages.
- Paper, Spigot and other plugin platforms.

## Open questions

- Default thresholds: proposed starting points 60 per position and 600 per chunk in 30 s, neighbor updates to measure; settled by a calibration table of reference scenes.
- Shipped allow list: proposed `minecraft:water`, `minecraft:lava`, `minecraft:bubble_column`, the furnace family (lit state toggles when automated) and `#minecraft:crops` as a second guard behind `DET-04`.
- `PERF-01` target: proposed at most 5 % more mean tick time on the reference scene.
- Fabric bands: detect a permission API mod at runtime, or op levels only?
- Intermediate bands 1.20.2 to 1.21.11: ported before 1.0.0, or only the bands of `REL-02`?
