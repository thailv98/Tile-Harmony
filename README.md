# Tile Harmony

A calm Triple Tile puzzle for Android: collect tiles in a seven-slot tray and match three of a kind.

**Status: Phase 1.** The project, screens, navigation, board and tray UI are in place. The game
rules (picking tiles, matching, winning and losing) are not implemented yet.

## Build

Requires JDK 17 and Android SDK 35.

```bash
./gradlew assembleDebug testDebugUnitTest
```

Gradle 8.7, Android Gradle Plugin 8.5.0, Kotlin 1.8.20, minSdk 21, targetSdk 35.

## Structure

`app/src/main/java/com/frenzy/tileharmony`

| Package | Contents |
| --- | --- |
| `model` | Immutable game data: `Tile`, `Board`, `Tray`, `Level`, `GameSettings` |
| `data` | `LevelRepository` (level layouts), `GamePreferences` (settings, best score) |
| `ui` | One package per screen: an Activity, a ViewModel and a data-bound layout |

Each ViewModel exposes its state and the layout binds to it. On the game screen, `TileBoardView` and
`TrayView` render the `Board` and `Tray` in `GameUiState`, so gameplay only has to publish new states.

- **New level layout:** add a layer map in `LevelRepository`.
- **New motif:** add a `tile_*.xml` vector and an entry in `TileType`.

In debug builds the pause menu has a "Preview win" button, because the win screen cannot be reached
by playing yet.

## Credits

The font is a subset of [Baloo 2](https://github.com/EkType/Baloo2) Bold, used under the
[SIL Open Font License](licenses/Baloo2-OFL.txt). Tile motifs, icons and the logo were drawn for this
project.
