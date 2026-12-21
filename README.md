# Daily Bloons

A standalone Android 8+ home-screen widget. Install `DailyBloons.apk`, open Daily Bloons, and press Add home screen widget, or choose Daily Bloons in the launcher widget picker. The target size is 2×2 cells. Tap the widget for the detailed lesson and alternate paths.

The local date selects a shuffled upgrade from the offline catalog. The launcher refreshes the widget periodically; Android controls exact scheduling. The app does not need network access for the catalog. Source buttons open the corresponding website.

## Data and artwork

- 390 standard path upgrades from 26 towers, from the StatsNite BTD6 API, including level portraits, prices and footprints: https://statsnite.com/btd/api
- More detailed mechanics and revised prices where available from Bloons Wiki: https://www.bloonswiki.com/
- Ratings and use-case notes are subjective, adapted from the supplied Claude widget with additional editorial estimates for previously unrated upgrades. Missing detailed statistics are marked in-app. The game and artwork belong to Ninja Kiwi. This is an unofficial fan learning tool.

## Build

Run `powershell -ExecutionPolicy Bypass -File build.ps1` with the project-local JDK 17 and Android command-line SDK/build tools (API 35). The script compiles Java and resources, packages and signs the APK with a local development signing key.

Display headings use Luckiest Guy, distributed under the license in licenses/LuckiestGuy.txt.

The 1.3 widget adapts to launcher-reported dimensions. Wide sizes show mechanics and footprint, and taller sizes also show alternative paths, base stats and upgrade mechanics as space permits.
