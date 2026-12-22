# Sunny & Misty: shared rules

The weather and walk rules behind [Sunny & Misty](https://sunnyandmisty.com), a pet weather app on
the [App Store](https://apps.apple.com/app/id6827945995) and
[Google Play](https://play.google.com/store/apps/details?id=com.fangjet.weather), written once in
Kotlin Multiplatform and used by both apps:

- the iOS app, SwiftUI: [tuckercr/weather-iOS](https://github.com/tuckercr/weather-iOS)
- the Android app, Jetpack Compose: [tuckercr/weather-android](https://github.com/tuckercr/weather-android)

```mermaid
flowchart LR
    subgraph shared["sunny-misty-shared (Kotlin Multiplatform)"]
        rules["Rules: walk times, paw check, pet moods,<br/>seasonal themes, stale readings, rain outlook,<br/>today's tiles, review prompt"]
        models["Models: reading, hourly slots, days, air quality"]
        tests["One test suite, run on the JVM and iOS"]
    end
    rules -- "JVM library (GitHub Packages)" --> android["Android app<br/>Compose, Hilt, WorkManager"]
    rules -- "XCFramework (Swift package)" --> ios["iOS app<br/>SwiftUI, background refresh"]
```

## What's shared, and what isn't

**Shared:** the rules that decide what the apps say, and the models they read.

- **Walk advice:** the best time for a walk and a second option, why now isn't the time, walk
  warnings for storms and hurricane force wind ahead, and the walk rating.
- **Paw Check:** the pavement temperature model and its bands, from icy to dangerously hot.
- **Pet moods and the hero:** which of nine moods the pets show, fog and smoke, and the seasonal
  themes (fixed dates, ranges, nth weekdays), with the built-in themes JSON.
- **Weather rules:** how an old reading is shown, the next rain in the 15-minute forecast, the rain
  outlook, today's tiles (feels like, Fluff Factor, wind, air quality, UV, Misty's View), and today
  and its high and low in the city's own time zone.
- **When to ask for a rating.**

**Not shared,** on purpose:

- **UI.** SwiftUI and Compose stay native, so each app looks and behaves like its platform.
- **Words.** The rules return enums and values, never text; each app keeps its wording in its own
  String Catalog or `strings.xml`. The copy is the same in both, and each platform's translation
  tooling keeps working.
- **Platform work.** Networking, storage, Remote Config fetching, notifications and background
  scheduling (iOS background refresh, Android WorkManager) stay in the apps, which pass the rules
  plain values: epoch seconds, UTC offsets, thresholds read from Remote Config.

## Decisions

- **Rules only, not the whole app.** The rules are where the two apps had to agree and kept
  drifting. The UI is where they should differ.
- **No text in shared code.** Where a rule used to write text with the phone's locale it returns a
  value: a weekday, a rounded rain amount (`RainAmount`), or a time (`TimeLabel`) that each app
  writes in the city's time.
- **`kotlinx-datetime`** in place of `java.time` and Foundation dates, with every city in its own
  time zone whatever the phone's.
- **Binary distribution.** The iOS app pulls a prebuilt XCFramework through Swift Package Manager,
  so its build and CI need no Gradle or JDK. The Android app gets the JVM library from GitHub
  Packages; the rules need nothing from Android, so there's no Android target.
- **Plain Objective-C export,** not SKIE, which doesn't support Kotlin 2.4 yet. The iOS app keeps a
  thin adapter that maps its Swift models and enums to the shared ones.
- **One rule set from two.** Before the move, the Swift and Kotlin versions were compared rule by
  rule. [DECISIONS.md](DECISIONS.md) lists the 14 places they differed and what the shared version
  does, with a test for each one settled.

## In numbers

- About 3,000 lines of rules and 229 tests, run on the JVM and the iOS simulator.
- About 5,100 lines removed from the Android app.

## Building

```bash
# Tests on the JVM and the iOS simulator
./gradlew allTests

# The XCFramework, for the iOS app's local Swift package
./gradlew :rules:assembleSunnyMistyRulesReleaseXCFramework
```

Kotlin/Native needs Xcode: if `xcode-select` points at the Command Line Tools, prefix these with
`DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer`.

**Changing a rule in both apps before it's published:** check this repo out next to the apps.
The Android app builds it from `../sunny-misty-shared` (a Gradle composite build; set
`sunnyMisty.rulesFromMaven=true` to use the published library), and the iOS app can point its
package at the local checkout, whose `Package.swift` uses the XCFramework built above.

**Releasing:** run the Release workflow from `main` with a version like `1.0.0`. It runs the tests,
builds and zips the XCFramework, tags a commit whose `Package.swift` points at it (which the iOS app
resolves by version), attaches the zip to a GitHub Release, and publishes the JVM library to GitHub
Packages last. If it fails after the tag is pushed, delete the tag and release and run it again.
Versions follow semantic versioning, and a change that breaks callers' source (removing a parameter
or a default) is a major version: on the JVM, code compiled against the old version would still link
but get placeholder values (0 for a time) where the default used to be.
