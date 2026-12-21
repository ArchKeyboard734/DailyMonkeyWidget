# Daily Bloons

Learn one BTD6 upgrade a day on your Android home screen. [Download the latest APK](https://github.com/ArchKeyboard734/DailyMonkeyWidget/releases/latest/download/DailyBloons.apk) for Android 8 or later. Open Daily Bloons and tap **Add home screen widget**, or choose it in your launcher’s widget picker.

![A wide Valuable Bananas widget with a Greater Production comparison](docs/valuable-bananas.png)

## Resize the widget

The widget starts at 2×2. Long-press it and drag the handles to change how much of the lesson fits. The exact space per cell varies by launcher, screen density and text settings.

| Size | Typical contents |
| --- | --- |
| 2×2 | Upgrade path, rating, price, tower portrait, name and a short explanation |
| 3×2 and 4×2 | Placement or footprint and a comparison with the highest-rated other path at the same tier |
| 3×3 and 4×3 | Two alternative paths with costs, ratings and effects as space permits |
| 4×4 | Comparison portraits, a practical tip and base tower stats when they fit |

![A large Bloonjitsu card showing a crosspath tip and two other upgrades](docs/bloonjitsu.png)

Tap a card for the full lesson, previous days, alternative upgrades and sources. A crosspath tip can describe a later build, such as a 3-2-0 Farm, even when today's upgrade is 0-2-0. Prices refer to the displayed upgrade on Medium difficulty. Ratings out of seven are subjective comparisons at the same tier.

The local date selects a shuffled upgrade from the offline catalog. Android controls the timing of launcher refreshes. The app only needs a connection when opening links in a browser.

## Data and artwork

- The catalog includes 390 standard path upgrades from 26 towers. [StatsNite](https://statsnite.com/btd/api) supplied portraits, prices and footprints. [Bloons Wiki](https://www.bloonswiki.com/) supplied additional mechanics and prices where available.
- Each upgrade has a short effect and a practical suggestion. These are editorial summaries informed by the catalog and [tower strategy guides](docs/strategy.md). Performance varies by game version, map, buffs, mode and Monkey Knowledge.
- Ratings come from the supplied Claude widget and additional editorial estimates. Daily Bloons is an unofficial fan learning tool. Ninja Kiwi owns the game and artwork.
- Display headings use [Luckiest Guy](licenses/LuckiestGuy.txt). They are rendered with the bundled font to preserve the lettering on home screens.

## Build

Run `powershell -ExecutionPolicy Bypass -File build.ps1` with the project-local JDK 17 and Android command-line SDK/build tools (API 35). The script compiles Java and resources, packages the APK and signs it with a local development signing key.

## Check the layout

After building, run `powershell -ExecutionPolicy Bypass -File tests/test-widget.ps1` with Maven 3 on PATH. The test uses Robolectric's Android 14 native graphics runtime and downloads test dependencies on first use. A quick run covers selected long names, prices, effects and tips. Add `-Full` to check all 390 upgrades at 11 standard and 12 enlarged-text dimensions. The tests also resize a single host view repeatedly and open the daily lesson. Sample PNG files go into `build/widget-check/screens`.
