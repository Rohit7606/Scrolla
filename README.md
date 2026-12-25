[![Scrolla with Home and Insights](docs/assets/banner-a.webp)](docs/assets/banner-a.webp)

# Scrolla

Scrolla estimates your daily scrolling distance on Android and ranks friends on a reverse leaderboard. **The less you scroll, the higher you rank.**

[![Android](docs/assets/android.svg)](app/src/main/AndroidManifest.xml) [![Kotlin](docs/assets/kotlin.svg)](gradle/libs.versions.toml) [![Jetpack Compose](docs/assets/compose.svg)](app/build.gradle.kts) [![Firebase](docs/assets/firebase.svg)](docs/PRIVACY.md)

[Download APK](https://github.com/Rohit7606/scrolla-releases/releases/latest/download/scrolla.apk) · [Installation Guide](https://rohit7606.github.io/scrolla-releases/)

## Compare your day with friends

<a href="docs/assets/home-full.webp"><img src="docs/assets/home.webp" width="31%" alt="Home with daily distance and group position"></a>
<a href="docs/assets/insights-full.webp"><img src="docs/assets/insights.webp" width="31%" alt="Insights with daily bars and top apps"></a>
<a href="docs/assets/board-full.webp"><img src="docs/assets/board.webp" width="31%" alt="Leaderboard ordered by distance"></a>

From left to right, check today’s distance, see which apps contributed most and compare group rankings. These emulator screens use synthetic data.

<details>
<summary>Share a weekly recap</summary>

Review your week before sharing the summary with friends.

<a href="docs/assets/recap-full.webp"><img src="docs/assets/recap.webp" width="31%" alt="Weekly recap and sharing action"></a>

</details>

<details>
<summary>Sign in and review tracking permissions</summary>

Choose your account and read what the accessibility service can observe before enabling it.

<a href="docs/assets/signin-full.webp"><img src="docs/assets/signin.webp" width="31%" alt="Google sign-in screen"></a>
<a href="docs/assets/privacy-full.webp"><img src="docs/assets/privacy.webp" width="31%" alt="Privacy and accessibility disclosure"></a>

</details>

## Why distance?

Twenty minutes reading an article and twenty minutes flicking through a feed look identical on a screen-time chart. How much content moved past you?

Scrolla uses Android accessibility events and display density to estimate that distance. It adds up movement on your phone so you can compare days, see which apps contributed most and share a daily total with friends.

## Key features

| Feature | Description |
| --- | --- |
| Dashboard | Compare today’s distance with yesterday’s and see your group rank. |
| Insights | Find your busiest hour and most active apps across seven days of scrolling. |
| Challenges | Create a group, invite friends by code and switch between leaderboards. |
| Hall of Fame | Find the lowest qualifying distance from a completed day. |
| Widgets | Track progress on the Android home screen. |
| Sharing | Share a weekly recap or export daily totals and today’s top apps as CSV. |
| Tracking health | Spot gaps in tracking before counting a quiet day as a personal best. |

## Measurement

<p align="center"><a href="docs/assets/measurement.svg"><img src="docs/assets/measurement-animated.svg" width="90%" alt="Four steps from two vertical positions to an estimated 7.62 centimetres"></a></p>

Android sends a scroll event when a participating view moves. Where the app supplies a nonzero vertical position, Scrolla remembers the position for that package and view class. The first sample establishes a baseline. Later samples contribute the magnitude of the change, so reading back up the page also counts.

**Estimated centimetres = |accepted vertical pixels| × 2.54 ÷ reported vertical pixels per inch.**

For example, 1,200 accepted pixels on a display reporting 400 vertical pixels per inch correspond to three inches, or 7.62 cm. A fast fling can carry a page much farther than your finger travelled. The estimate describes the page.

<details>
<summary>What happens when a list recycles its rows?</summary>

A list can jump from a large offset to a small one when it replaces visible items. [ScrollDelta](app/src/main/kotlin/com/scrolla/service/ScrollDelta.kt) discards a negative jump larger than 500 pixels and advances the baseline. At zero position, the service clears the old baseline and uses a reported relative delta where available on Android 9 or later. It ignores zero and the unknown sentinel.

</details>

## Architecture

<p align="center"><a href="docs/assets/architecture.svg"><img src="docs/assets/architecture.svg" width="83%" alt="Scroll events flow into Room. Sync exchanges daily aggregates with Firestore. Screens and widgets read local and group data."></a></p>

The service groups accepted movement by day, package and hour. A count threshold and a timer limit the time spent waiting for the next write. Room commits a batch and its daily totals together. Screens can read local history while the network is unavailable. Foreground and scheduled work share a sync engine to avoid overlapping uploads.

### Engineering decisions

**A quiet phone can mean two things.** Someone may have scrolled very little, or Android may have stopped the service. Scrolla checks tracking health before submitting a score. It filters out nonpositive distances and reports outside a two-hour freshness window. Equal distances share rank, so two people tied for first are followed by third place. Today’s results remain provisional. A recent upload cannot prove a full day of observation.

**Restoring daily totals.** A backup restores distance without the original app and hour breakdown. If a restored day starts at 100 cm and the next batch adds 2 cm, the total reaches 102 cm. A regression test covers this case. To qualify for a record, a day also needs local activity spread across enough hours and a late update.

## Technology stack

- **Android client** — Kotlin, Compose Material 3, ViewModels, StateFlow
- **Local accounting** — Room, SQLite, coroutines
- **Background work** — AccessibilityService, WorkManager, RemoteViews
- **Accounts and cloud** — Google sign-in, Firebase Authentication, Firestore, Crashlytics

## Setup

Install JDK 21, Android SDK platform 35 and build tools 35.0.0. Set Android SDK and Java environment paths. Use Python 3 and the Gradle wrapper from the repository root.

```sh
python3 tools/debug-config.py
bash gradlew --no-configuration-cache :app:assembleDebug
bash gradlew --no-configuration-cache --continue :app:testDebugUnitTest :app:lintDebug
```

On Windows use `python` and `.\gradlew.bat`. The [configuration generator](tools/debug-config.py) creates a non-production Firebase configuration with dummy values for debug builds and local tests. Google sign-in and live synchronization require a separately configured development project.

## Installing an APK

The [1.0.227 source tag](https://github.com/Rohit7606/Scrolla/tree/v1.0.227) predates changes to account separation, group permissions, rankings and restored totals. Check the [release notes](https://github.com/Rohit7606/scrolla-releases/releases) for the build you install.

Verify the publisher and respect Android’s security warnings. Read the disclosure before enabling Scrolla in Accessibility settings. You can turn access off there at any time.

## Verification

On 22 December 2026, the debug build passed 236 JVM tests across 30 suites with non-production settings. Lint reported 92 warnings and no errors. The tests cover transaction rollback and restored totals. A separate Firestore emulator check exercised group access and cleanup.

These checks cover source builds. An APK still needs [device and production checks](docs/VERIFICATION.md#before-release).

## Privacy

Scrolla processes scroll metadata with window retrieval disabled. Package and hour details stay in the app database unless you export or share them. Firebase handles identity, daily backup, group names and scores, tracking status and account-linked diagnostics. Treat invite codes and exported files as private.

## Known limitations

- **Measurement.** Apps report movement differently, and display density can be inaccurate. Similar views can share a baseline, and the reset filter can discard a real upward fling. Accuracy has not been calibrated.
- **Background tracking.** Android battery restrictions can interrupt collection and leave a day incomplete.
- **Multiple devices.** Concurrent updates from different phones can disagree. Use one active device per account.
- **Persistence.** If Android stops the process before Room commits a batch, the unsaved movement can be lost.

## Documentation

- **[Engineering notes](docs/ENGINEERING.md)** — Scroll events, group membership, sync and recovery.
- **[Data handling](docs/PRIVACY.md)** — Account separation, retention, diagnostics and deletion.
- **[Verification guide](docs/VERIFICATION.md)** — Emulator setup, device checks and release criteria.
- **[Firestore rules](firestore/firestore.rules)** — Proposed permissions and [access tests](firestore/rules.test.mjs).

## Sustainability & Social Impact

<p><a href="https://sdgs.un.org/goals/goal3"><img src="docs/assets/wellbeing.svg" alt="Heart and pulse" width="48" height="48" align="left"></a><strong><a href="https://sdgs.un.org/goals/goal3">SDG 3 — Good Health and Well-Being</a></strong><br>
Daily distance and app breakdowns help people spot changes in their scrolling habits over time.</p>

## Contributors

[Rohit A](https://github.com/Rohit7606) · [Monish](https://github.com/monish1929)
