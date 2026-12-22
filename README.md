<p align="center">
  <img src="app/src/main/assets/ninja-monkey-400.webp" height="72" alt="">
  &nbsp;
  <img src="app/src/main/assets/dart-monkey-002.webp" height="100" alt="">
  &nbsp;
  <img src="app/src/main/assets/mortar-monkey-200.webp" height="72" alt="">
</p>

<h1 align="center">Daily Monkey Widget</h1>

<p align="center">
  Learn one <strong>Bloons TD 6</strong> upgrade a day on your Android home screen.<br>
  <strong>26 towers</strong> &nbsp;·&nbsp; <strong>390 upgrades</strong> &nbsp;·&nbsp; <strong>Works offline</strong>
</p>

<p align="center">
  <a href="https://github.com/ArchKeyboard734/DailyMonkeyWidget/releases/latest/download/DailyBloons.apk"><img src="docs/download.svg" width="238" alt="Download the latest Android APK"></a>
  <br>
  <sub>Android 8 or later &nbsp;·&nbsp; <a href="https://github.com/ArchKeyboard734/DailyMonkeyWidget/releases/latest">Release notes</a> &nbsp;·&nbsp; <a href="#install">Install guide</a></sub>
</p>

<p align="center">
  <img src="docs/compact.png" width="27%" alt="A 2 by 2 widget for Enhanced Eyesight showing range and Camo detection">
  &nbsp;&nbsp;
  <img src="docs/valuable-bananas.png" width="59%" alt="A wide Valuable Bananas widget showing the price per bunch rising from $20 to $25">
</p>

## Install

1. [Download DailyBloons.apk](https://github.com/ArchKeyboard734/DailyMonkeyWidget/releases/latest/download/DailyBloons.apk) on your phone and open the file.
2. Open **Daily Bloons** and tap **Add home screen widget**. You can also find it in your launcher’s widget picker.
3. Long-press the widget and drag the handles to resize it. Tap the card to open the full lesson.

Already using 1.8? Install the new APK over it to keep your widget in place.

## What does that upgrade buy you?

**Bloon Buster** takes a Mortar from **2 → 3 damage**. That extra point lets one blast pop a full Green Bloon. **Spike-o-pult** trades speed for power. It hits harder and pierces more Bloons, but takes longer between shots.

<p align="center">
  <a href="docs/lesson.png"><img src="docs/lesson.png" align="top" width="41%" alt="Bloon Buster gains 50% damage. The lesson suggests pairing it with Artillery Battery."></a>
  &nbsp;&nbsp;
  <a href="docs/trade-offs.png"><img src="docs/trade-offs.png" align="top" width="41%" alt="Spike-o-pult gains damage and pierce in green. Its longer shot interval appears in orange."></a>
</p>

| In the lesson | What to look for |
| --- | --- |
| 🟢 **Improvement** | More damage, higher income or a shorter reload. A percentage shows the relative change when it’s a whole number and there’s room. |
| 🟠 **Tradeoff** | A slower attack or losing the ability to pop Purple Bloons. |
| 🔵 **Behavior change** | A different attack, targeting rule or way to collect income. |
| **How to use it** | A placement, timing or pairing tip. A suggested crosspath can describe a later build. |
| **Other paths** | Tap either alternative to see its stats, rating and total cost at the same tier. Use Back to return. |

### Compare the full cost

Both Farms cost **$2,350** to build on Medium. If you collect every bunch without Monkey Knowledge, **2-0-0** earns **$60 more per round**.

| Banana Farm | Final upgrade | Full build | Cash per round |
| --- | ---: | ---: | ---: |
| 0-2-0 · Valuable Bananas | $800 | $2,350 | $100 |
| 2-0-0 · Greater Production | $600 | $2,350 | **$160** |

Tap the price row for the [step-by-step cost breakdown](docs/costs.png). Totals include the base tower and every upgrade on the selected path. A **+** flags variable costs, merges or sacrifices.

## Pick a size

<img align="right" src="docs/bloonjitsu.png" width="39%" alt="A 4 by 4 Bloonjitsu card with a crosspath tip and both alternatives">

**2×2** &nbsp; Path, portrait, name, price, rating and a short explanation.

**3×2 · 4×2** &nbsp; A key change and the highest-rated alternative when space allows.

**3×3 · 4×3** &nbsp; Compare both other paths, including prices and ratings.

**4×4** &nbsp; Get extra stats, a practical tip and comparison portraits.

Your launcher, screen density and text size determine how much fits. The app uses your local date to choose a shuffled upgrade. Android controls when the home screen refreshes. Use the arrows in the lesson to revisit earlier days.

<br clear="right">

## Behind the widget

<details>
<summary><strong>Game data, strategy and credits</strong></summary>

- The catalog covers the three standard upgrade paths on 26 towers. [StatsNite](https://statsnite.com/btd/api) supplied portraits, prices and footprints. [Bloons Wiki](https://www.bloonswiki.com/) provided additional mechanics and prices.
- The 814 stat and ability changes and base costs incorporate data adapted from [Monkey Intel](https://github.com/Todro5912/btd6-planner) under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). See [sources, balance notes and strategy guides](docs/strategy.md).
- Stats compare the previous tier without buffs or Monkey Knowledge unless stated. Some timings are rounded. Ratings out of seven come from the original widget and editorial estimates. Map, mode, support and balance patches can change the best choice.
- Display headings use [Luckiest Guy](licenses/LuckiestGuy.txt). The widget renders those headings with the bundled font so they keep their lettering across launchers.
- Lessons and portraits are bundled in the APK. Only external links need a connection.

</details>

<details>
<summary><strong>Build the APK on Windows</strong></summary>

Place JDK 17 in `tools/jdk*` and the Android SDK in `tools/android` with platform 35 and Build Tools 35.0.0. From the project root, run

```powershell
powershell -ExecutionPolicy Bypass -File build.ps1
```

The script compiles the Java and resources, packages `DailyBloons.apk` and signs it with a local development key. A new local key creates a separate signing identity from the published APK.

</details>

<details>
<summary><strong>Run the layout and interaction tests</strong></summary>

After building, put Maven 3 on PATH. The first run downloads Robolectric and the Android 14 native graphics runtime.

```powershell
# Quick checks on representative upgrades
powershell -ExecutionPolicy Bypass -File tests/test-widget.ps1

# All 390 upgrades at 23 widget sizes and three expanded layouts
powershell -ExecutionPolicy Bypass -File tests/test-widget.ps1 -Full
```

The suite checks for clipped text, verifies stat colors after Android transfers a widget to its host, resizes an existing widget and exercises the price breakdown, path comparisons and activity recreation. Preview PNGs go into `build/widget-check/screens`.

</details>

---

<p align="center"><sub>Daily Bloons is an unofficial fan project. Bloons TD 6 and its artwork belong to Ninja Kiwi.</sub></p>
