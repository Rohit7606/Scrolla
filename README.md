![Scrolla with Home and Insights](docs/assets/banner-a.webp)

# Scrolla

Scrolla estimates how far you scroll on Android each day. Compare your daily distance with friends on a group leaderboard.

**The less you scroll, the higher you rank.**

![Android 7.0 and up](docs/assets/android.svg) ![Kotlin](docs/assets/kotlin.svg) ![Jetpack Compose](docs/assets/compose.svg) ![Firebase](docs/assets/firebase.svg)

**[Download APK](https://github.com/Rohit7606/scrolla-releases/releases/latest/download/scrolla.apk) · [Installation guide](https://rohit7606.github.io/scrolla-releases/) · [Technical documentation](#documentation)**

[Gallery](#gallery) · [Features](#key-features) · [Measurement](#measurement) · [Architecture](#architecture) · [Setup](#setup) · [Verification](#verification) · [Privacy](#privacy) · [Limitations](#known-limitations)

**Version guide** — This page describes development source. The [1.0.227 source tag](https://github.com/Rohit7606/Scrolla/tree/v1.0.227) predates the account separation, group rules, ranking and persistence changes described below. Check the release notes before installing an APK.

## Gallery

<a href="docs/assets/home-full.webp"><img src="docs/assets/home.webp" width="31%" alt="Home with daily distance and group position"></a>
<a href="docs/assets/insights-full.webp"><img src="docs/assets/insights.webp" width="31%" alt="Insights with daily bars and top apps"></a>
<a href="docs/assets/board-full.webp"><img src="docs/assets/board.webp" width="31%" alt="Leaderboard ordered by distance"></a>

Home, Insights and the group leaderboard, from left to right. Select a screen to enlarge it. These are genuine Compose screens rendered on an Android emulator with synthetic data and networking disabled.

<details>
<summary>Weekly recap</summary>

<a href="docs/assets/recap-full.webp"><img src="docs/assets/recap.webp" width="31%" alt="Weekly recap and sharing action"></a>

</details>

<details>
<summary>Onboarding and privacy</summary>

<a href="docs/assets/signin-full.webp"><img src="docs/assets/signin.webp" width="31%" alt="Google sign-in screen"></a>
<a href="docs/assets/privacy-full.webp"><img src="docs/assets/privacy.webp" width="31%" alt="Privacy and accessibility disclosure"></a>

</details>

## Why distance?

Twenty minutes reading an article and twenty minutes flicking through a feed look identical on a screen-time chart. How much content moved past you?

Scrolla uses Android accessibility events and display density to estimate that distance. It adds up movement on your phone so you can compare days, see which apps contributed most and share a daily total with friends.

## Key Features

| Feature | What you can do |
| --- | --- |
| Daily dashboard | Compare today with yesterday and see your group standing. |
| Insights | Explore seven days of movement, the busiest hour and the apps that contributed most. |
| Group challenges | Create a group, invite friends with a code and switch between boards. |
| Hall of Fame | Look up the lowest qualifying distance from a completed day. |
| Widgets | Check your progress from the Android home screen. |
| Recap and export | Share a weekly summary or export daily totals and today’s top apps as CSV. |
| Tracking health | Check for gaps before treating a quiet day as a personal best. |

## Measurement

[![Four steps from two vertical positions to an estimated 7.62 centimetres](docs/assets/measurement-animated.svg)](docs/assets/measurement.svg)

[Open the static measurement illustration](docs/assets/measurement.svg)

Android sends a scroll event when a participating view moves. Where the app supplies a nonzero vertical position, Scrolla remembers the position for that package and view class. The first sample establishes a baseline. Later samples contribute the magnitude of the change, so reading back up the page also counts.

**Estimated centimetres = |accepted vertical pixels| × 2.54 ÷ reported vertical pixels per inch.**

For example, 1,200 accepted pixels on a display reporting 400 vertical pixels per inch correspond to three inches, or 7.62 cm. A fast fling can carry a page much farther than your finger travelled. The estimate describes the page.

<details>
<summary>What happens when a list recycles its rows?</summary>

A list can jump from a large offset to a small one when it replaces visible items. [ScrollDelta](app/src/main/kotlin/com/scrolla/service/ScrollDelta.kt) discards a negative jump larger than 500 pixels and advances the baseline. At zero position, the service clears the old baseline and uses a reported relative delta where available on Android 9 or later. It ignores zero and the unknown sentinel.

</details>

## Architecture

[![Scroll events flow into Room. Sync exchanges daily aggregates with Firestore. Screens and widgets read local and group data.](docs/assets/architecture.svg)](docs/assets/architecture.svg)

The service groups accepted movement by day, package and hour. A count threshold and a timer limit the time spent waiting for the next write. Room commits a batch and its daily totals together. Screens can read local history while the network is unavailable. Foreground and scheduled work share a sync engine to avoid overlapping uploads.

### Engineering decisions

**A quiet phone can mean two things.** Someone may have scrolled very little, or Android may have stopped the service. The development client checks tracking health before submitting a score. It filters out nonpositive distances and reports outside a two-hour freshness window. Equal distances share rank, so two people tied for first are followed by third place. Today’s results remain provisional. A recent upload cannot prove a full day of observation.

**Restoring daily totals.** A backup restores distance without the original app and hour breakdown. If a restored day starts at 100 cm and the next batch adds 2 cm, the total reaches 102 cm. A regression test covers this case. To qualify for a record, a day also needs local activity spread across enough hours and a late update. The [engineering notes](docs/ENGINEERING.md) explain these checks.

## Technology Stack

| Responsibility | Technology |
| --- | --- |
| Android client | Kotlin, Compose Material 3, ViewModels, StateFlow |
| Local accounting | Room, SQLite, coroutines |
| Background work | AccessibilityService, WorkManager, RemoteViews |
| Accounts and cloud | Google sign-in, Firebase Authentication, Firestore, Crashlytics |

## Setup

Install JDK 21, Android SDK platform 35 and build tools 35.0.0. Set Android SDK and Java environment paths. From a checkout containing this guide, use Python 3 and the Gradle wrapper.

```sh
python3 tools/debug-config.py
bash gradlew --no-configuration-cache :app:assembleDebug
bash gradlew --no-configuration-cache --continue :app:testDebugUnitTest :app:lintDebug
```

On Windows use `python` and `.\gradlew.bat`. The [configuration generator](tools/debug-config.py) creates a non-production Firebase configuration with dummy values for debug builds and local tests. Google sign-in and live synchronization require a separately configured development project.

## Distribution

For an existing build, read the [installation guide](https://rohit7606.github.io/scrolla-releases/) and select a version from [APK releases](https://github.com/Rohit7606/scrolla-releases/releases). Version 1.0.227 uses `scrolla.apk`. Check the source and publisher before installing. Respect Android’s security warnings. Review the disclosure before enabling Scrolla in Accessibility settings. You can turn access off there later.

## Verification

Local debug checks on 22 December 2026 used non-production test settings. The first results column covers a build from the [1.0.227 source tag](https://github.com/Rohit7606/Scrolla/tree/v1.0.227). The published APK was not tested here.

| Check | 1.0.227 source | Development |
| --- | ---: | ---: |
| Debug assembly | Passed | **Passed** |
| JVM tests passed | 222/222 | **236/236** |
| Test suites | 28 | **30** |
| Lint errors | 4 | **0** |
| Lint warnings | 91 | 92 |

The local suite includes Robolectric checks for transaction rollback and restored totals. A separate Firestore emulator test exercised group access and cleanup with synthetic accounts. The [Android workflow](.github/workflows/android.yml) defines debug checks for pull requests and pushes to main. Hosted CI, device behavior and production configuration remain [unverified](docs/VERIFICATION.md#before-release).

## Privacy

Scrolla processes scroll metadata with window retrieval disabled. Package and hour details stay in the app database unless you export or share them. Firebase handles identity, daily backup, group names and scores, tracking status and account-linked diagnostics. Treat invite codes and exported files as private. Older releases have different backup and account-switching behavior. See [data handling](docs/PRIVACY.md) before sharing a device.

## Known Limitations

- **Measurement.** Apps report movement differently, and display density can be inaccurate. Similar views can share a baseline, and the reset filter can discard a real upward fling. Accuracy has not been calibrated.
- **Background tracking.** Android battery restrictions can interrupt collection and leave a day incomplete.
- **Multiple devices.** Concurrent updates from different phones can disagree. Use one active device per account.
- **Persistence.** If Android stops the process before Room commits a batch, the unsaved movement can be lost.

## Sustainability & Social Impact

<img src="docs/assets/wellbeing.svg" alt="Digital wellbeing" width="48" align="left">

Scrolla supports reflection on digital habits, a theme related to [SDG 3, Good Health and Well-Being](https://sdgs.un.org/goals/goal3). Scroll distance describes a usage pattern. No health outcomes have been measured.

## Documentation

- [Engineering notes](docs/ENGINEERING.md) cover event handling, the sync sequence, group membership and recovery.
- [Data handling](docs/PRIVACY.md) explains retention, account separation, diagnostics and deletion.
- [Verification guide](docs/VERIFICATION.md) lists the emulator setup, local evidence and release checks.
- [Firestore rules](firestore/firestore.rules) and [synthetic access tests](firestore/rules.test.mjs) show the proposed authorization boundaries.

## Contributors

| Contributor | Contributions |
| --- | --- |
| [Rohit A](https://github.com/Rohit7606) | Google sign-in, group flows, UI integration, reset handling and tests, backup, synchronization and updates |
| [Monish](https://github.com/monish1929) | Original scroll sensor, relative fallback, batching, daily recomputation and initial cloud synchronization |

Please confirm redistribution rights with the contributors before reusing code or branding.
