# United Dungeons

UnitedDungeons is a plugin for Paper Minecraft servers, first created for UnitedLands (play.unitedlands.net). Its purpose is the creation and management of dungeons (including rooms, mob spawning, loot and other mechanics).

Refer to the [Wiki](https://github.com/United-Lands/UnitedDungeons/wiki) for detailed information.

## Requirements

- Paper 26.2 or newer, Java 25
- UnitedLib (required)
- UnitedLands (optional, see below)

## Integrations

- **UnitedLands**: settlements can be linked to a dungeon with `/uda dungeon register <settlement_name> <dungeon_name | clear>`. A linked settlement shows dungeon information on its info screen and gets a dungeon marker on the UnitedLands map (Pl3xMap or BlueMap). Markers are redrawn whenever the dungeon's state, name or description changes.
- **UnitedPolitics**: listens to `DungeonCompleteEvent` and adjusts reputation for actors that have the completed dungeon marked as hostile or friendly.

## Commands and permissions

- `/ud` (alias `/dungeons`): player commands: `entrance`, `highscores`, `info`, `invite`, `kick`, `leave`, `list`, `party`, `start`.
- `/uda` (alias `/dungeonsadmin`): admin commands to create and edit dungeons, rooms, spawners, loot/lock/supply chests and barriers, plus `reload` and `togglevisualisation`.

| Permission | Default | Description |
|---|---|---|
| `united.dungeons.admin` | op | Access to `/uda`. Exempts from the lock, cooldown, room-order and reset teleports and shows non-public dungeons in `/ud list` and tab completion. |

## Configuration

- `config.yml`: general settings (tick frequency, cooldowns, boss music), editor visualisation particles, and the UnitedLands info screen and map settings (`town-screen`, `map`).
- `messages/en.yml`: all player-facing texts. The file is not merged with new defaults on update, so replace or extend it manually when keys change.

## Data

Each dungeon is stored as `plugins/UnitedDungeons/dungeons/<uuid>.json`. Files are written off the main thread and replaced atomically (temporary file plus move), so an interrupted write cannot leave a truncated file behind. Dungeon cooldowns are persisted and survive restarts; active party locks are not.

## Structure (for developers)

| Area | Classes |
|---|---|
| Data | `Dungeon`, `Room`, `Spawner`, `LootChest`, `LockChest`, `SupplyChest`, `Barrier`, `HighScore` (persisted), `DungeonSession` (live state per dungeon: sleep, lock, party, players) |
| Managers | `DungeonManager` (dungeon registry, edit sessions, loading and saving), `DungeonController` (tick checks, locking and parties, completion, resets), `MobManager`, `LootChestManager`, `EffectsManager` |
| Helpers | `RoomObjectSpawner` (chest and barrier placement), `LootGenerator` (loot parsing and rolls), `DungeonEditor` (room move/shift/expand), `DataWriter` and `JsonUtils` (atomic JSON persistence), `FieldHelper` (admin property setters) |
| Config | `UnitedDungeonsConfig` (typed `@UnitedConfig` for `config.yml`) |

### Events

All events extend the abstract `DungeonEvent` in `org.unitedlands.dungeons.events`:

- `DungeonOpenEvent`, `DungeonCompleteEvent`, `DungeonUpdatedEvent`, `DungeonRemovedEvent`, `HighscoreEvent`
- `PlayerDungeonEvent`: `PlayerEnterDungeonEvent`, `PlayerExitDungeonEvent`
- `RoomEvent` → `PlayerRoomEvent`: `PlayerEnterRoomEvent`, `PlayerExitRoomEvent`
