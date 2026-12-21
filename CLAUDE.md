# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

The rules shared by the two Sunny & Misty apps, in Kotlin Multiplatform: the iOS app
(tuckercr/weather-iOS, checked out at `~/xcode/cats-dogs-iOS`) and the Android app
(tuckercr/weather-android, at `~/StudioProjects/cats-dogs`). Each app's CLAUDE.md has the product
and house rules; they apply here too. README.md explains what's shared and why.

- One module, `:rules`. Targets: `jvm` (the Android app uses it; the rules need nothing from
  Android), `iosArm64` and `iosSimulatorArm64`, built into the `SunnyMistyRules` XCFramework.
- Packages stay `com.fangjet.weather.domain` and `.util`, as they were in the Android app, so its
  imports didn't change.
- No user-facing text here: return enums and values, and let each app word them (`withRainNow`
  takes the app's words). No locale-bound formatting either (number formats, day names, clock
  times, typography like keeping a unit by its number): see `RainAmount` and `TimeLabel`. The one
  exception is the built-in seasonal themes, whose captions are data in Remote Config's schema.
- Time is `kotlinx-datetime` and epoch seconds, with each city's own UTC offset. Never the phone's
  time zone, except where a rule is about the phone (the review prompt) and as the fallback for a
  reading with no offset (old caches; DECISIONS.md 3).
- Rules must not throw on bad data: on iOS an uncaught Kotlin exception ends the app. Clamp or
  fall back (see `MAX_OFFSET_SECONDS`).
- A rule the apps call must be public: `internal` means this module only.
- DECISIONS.md records where the two apps' rules differed. Changing shared behaviour changes both
  apps: say so in the PR, and keep the apps' READMEs right.

## Commands

`xcode-select` may point at the Command Line Tools, so prefix Gradle with
`DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer` when Kotlin/Native is involved.

```bash
./gradlew allTests                                    # JVM and iOS simulator tests
./gradlew :rules:jvmTest --tests '*WalkAdvisorTest*'  # one class, on the JVM
./gradlew ktlintCheck                                 # or ktlintFormat
./gradlew :rules:assembleSunnyMistyRulesReleaseXCFramework
```

- Test names in backticks can't contain `, . ; : / \ [ ] < >` (Kotlin/Native rejects them).
- Tests use fixed epoch seconds and offsets, never the clock or the machine's zone.

## Using a change in the apps before it's published

- **Android:** builds `../sunny-misty-shared` through a composite build when it's there (unless
  `-PsunnyMisty.rulesFromMaven=true`). Run its tests and lint as its CLAUDE.md says.
- **iOS:** the app's package can point at this checkout; build the XCFramework first, since
  `Package.swift` on `main` uses its local path.

## Releasing (ask first)

The Release workflow (run by hand from `main` with a version like `1.0.0`) builds the XCFramework,
tags a commit whose `Package.swift` points at it, attaches the zip to a GitHub Release, and
publishes the JVM library to GitHub Packages last. `RulesVersion.NAME` comes from that version. Then bump the version in Android's `weather-api/build.gradle.kts` and in the iOS project's
package requirement.

## Working here

Same as the apps: branch from `origin/main`, a PR per change, "Area: what changed" subjects with
the why in the body, PR bodies with `--body-file`, no AI attribution anywhere, and ask before
pushing, releasing or anything else outward-facing. The repo is public: no personal details.
