# Tile Harmony

A calm Triple Tile puzzle for Android: collect tiles in a seven-slot tray and match three of a kind.

**Status: Phase 3.** 60 levels, a daily challenge, stars, coins and achievements, all offline. Sound and
a use for coins are not implemented yet.

## How to play

- Tap an uncovered tile to move it to the tray. Three of a kind disappear and score 100 points.
- Clear the board to win. The game is lost when all seven slots are filled.
- Undo, Shuffle and Hint can each be used three times per game. Undo also takes back a match, but
  not a shuffle.
- Winning unlocks the next level. Three stars without help, two with up to three uses, otherwise one.
- The daily challenge is the same board for everyone on a given date and changes at local midnight.
- Coins: 20 for completing a level the first time, 10 for every new star, 50 for the daily challenge,
  and a bonus for each achievement. Leaving a game through Pause > Home does not count as a loss.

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
| `engine` | The game rules: `GameEngine`, its immutable `GameState`, and `HintFinder` |
| `progress` | `PlayerProgress`, `Achievement`, and `ProgressRules`, which decides all rewards |
| `data` | Levels (`LevelCatalog`, `BoardGenerator`, `LevelRepository`) and storage: `ProgressRepository` (DataStore), `GamePreferences` (settings) |
| `ui` | One package per screen: an Activity, a ViewModel and a data-bound layout |

Each ViewModel exposes its state and the layout binds to it. On the game screen, `GameActivity` passes
taps to `GameViewModel`, which asks `GameEngine` to apply them and publishes the new `GameState`.
`TileBoardView` and `TrayView` compare it with what they show and animate the difference, so
animations never affect the rules. `GameEngine` has no Android dependencies and is seeded by the
level: the same actions always lead to the same game.

`BoardGenerator` fills a layout by playing it from start to finish, so every level and daily board has a
known solution; the tests replay it for all of them. `GameViewModel` records each finished game once
through `ProgressRepository`, and the result screen shows the `GameSummary` it returns.

- **New level:** add a line to `LevelCatalog`, and for a new outline an entry in `Silhouette`. Changing
  or reordering existing lines changes the boards players already know.
- **New achievement:** add an entry in `Achievement`. Names are saved, so do not rename them.
- **New motif:** add a `tile_*.xml` vector and an entry in `TileType`.

## Credits

The font is a subset of [Baloo 2](https://github.com/EkType/Baloo2) Bold, used under the
[SIL Open Font License](licenses/Baloo2-OFL.txt). Tile motifs, icons and the logo were drawn for this
project.
