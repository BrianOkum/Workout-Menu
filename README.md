# Workout Menu

A lightweight Android app for putting a workout together quickly, plus a Garmin watch app that shows the workout while you do it.

- **Phone app** (`app/`): Kotlin + Jetpack Compose. Exercises live in color-coded, collapsible categories. Tap exercises to build a workout, reorder it in a bottom sheet, and save it. Logging stats (weight × reps and/or time) is optional and tucked away. Optional gym locations filter the catalog to what a given gym has.
- **Watch app** (`watch/`): Connect IQ (Monkey C) for the Garmin Enduro 4. Shows the saved workouts as a checklist; checks last for the day. Finishing a workout on the watch updates "Last done" on the phone.

Everything is stored on the phone in one JSON file. There is no account or server.

The Android package id is still `com.workoutbuilder.app` (the app's original working name). Changing it would make Android treat it as a different app and leave saved data behind, so it stays.

## Repository layout

```
app/                     Android app
  src/main/java/com/workoutbuilder/app/
    AppViewModel.kt      App state and actions
    GarminLink.kt        Phone <-> watch messaging (Connect IQ Mobile SDK)
    data/                Model, JSON storage, seed catalog, formatting
    ui/                  Compose screens: Build, Workouts, Stats, Settings
watch/                   Connect IQ watch app
  manifest.xml           App id, supported devices, permissions
  source/                Monkey C source
licenses/                Third-party licenses (Open Sans)
```

## Building the phone app

Requirements: Android Studio (2026.2 or newer). The build uses AGP 9.5, Gradle 9.9, Kotlin 2.5 and compileSdk 37.2.

1. Open the project folder in Android Studio.
2. Connect an Android phone with USB debugging on.
3. Press **Run**.

From the command line: `./gradlew assembleDebug` (set `JAVA_HOME` to Android Studio's `jbr` folder if Java isn't on your path).

## Building the watch app

Requirements: the Connect IQ SDK (via SDK Manager) with the Enduro 4 device files, and a developer key.

Generate a developer key once if you don't have one, and keep it outside the repo. Updates to an installed app must be signed with the same key.

```
monkeyc -f watch/monkey.jungle -o watch/bin/WorkoutMenu.prg -y <path-to-developer_key.der> -d enduro4
```

To install, connect the watch over USB, copy `WorkoutMenu.prg` into `GARMIN/Apps`, and unplug the watch.

## How the phone and watch talk

The watch app and the phone app use the same Connect IQ app id (`watch/manifest.xml` and `GarminLink.WATCH_APP_ID`). Messages pass through the Garmin Connect app on the phone.

| Direction | Message | Meaning |
|---|---|---|
| watch → phone | `{"t": "sync"}` | Sent when the watch app opens; the phone replies with the workouts |
| phone → watch | `{"t": "workouts", "w": [...]}` | Every workout with its exercises (name and category), in order |
| watch → phone | `{"t": "done", "id": "<workout id>"}` | Workout finished on the watch |

The phone also sends the workouts automatically when they change while the app is open, and from **Sync now** on the Workouts page.

## Licenses

Open Sans is bundled under the Apache License 2.0; see `licenses/OpenSans-LICENSE.txt`.
