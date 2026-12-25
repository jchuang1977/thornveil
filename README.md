# Thornveil · 荊棘夜幕

Independent offline Android version of PocketArcade Thornveil, built with Kotlin and libGDX. Japanese dark fantasy character art, portrait one-thumb movement, automatic weapons, three maps, permanent upgrades, Traditional Chinese / English, and full battle snapshots.

## Build

JDK 17, Android SDK 36, Android build tools 35+, Gradle 8.11.1 (wrapper). Set your own `sdk.dir` in ignored `local.properties`.

```powershell
.\gradlew.bat :core:test :android:assembleDebug
```

APK: `android/build/outputs/apk/debug/android-debug.apk`; release trial: `android/build/outputs/apk/release/android-release.apk`. Both use the local debug certificate for installable local testing. Package: `com.jchua.thornveil`. Minimum API 23, target API 35, GLES 2.0. No Play upload key or upload is configured; the release trial is not a store-signed release.

## Play

Choose a difficulty and unlocked map, then begin the night. Drag anywhere inside the playfield to move. Weapons fire automatically. Collect blue gems, choose blessings, survive until the Night Lord arrives at ten minutes, then defeat it. Ten minutes alone does not win. Return to the menu to spend coins on lasting upgrades.

Pause before leaving, or let Android pause when switching apps. Continue restores the latest successful snapshot, including enemies, boss, shots, drops, cooldowns and pending upgrades. Up to about five seconds may be lost after an abrupt process kill; background time is not simulated. Each difficulty has its own current run. Starting a replacement run asks for confirmation.

## Structure

- `core/Model.kt`, `Simulation.kt`: pure Kotlin rules, separate from visuals and Android.
- `core/ThornveilGame.kt`: GLES2 rendering, movement input, animation, UI and lifecycle.
- `core/Persistence.kt`: versioned snapshots, integrity check and ordered asynchronous writes.
- `android/AndroidLauncher.kt`: Android launch, atomic private-file storage, CJK system-font rasterization and vibration.
- `assets/art/`: generated anime sprites, menu illustration and ground texture atlas.
- `assets/audio/`: existing local StarGuard effects reused without regeneration. No background music.
- `tools/reference-fixtures.mjs`: reads the original TypeScript with Node 24 and records reference trajectories.
- `core/src/test/`: rules, snapshot continuation, writer ordering and TypeScript reference checks.

See [art provenance](docs/ART.md), [architecture and limitations](docs/IMPLEMENTATION.md) and [verification](docs/VERIFICATION.md).

## Current progress

The installable v0.1.0 trial APK is included in [releases](releases/). It has been installed and launched on an OPPO PCCT00 running Android 12. The checked-in report records 23 passing JVM tests and the emulator checks performed. Android 6 / 2 GB performance, a complete natural device run and prolonged thermal testing remain unverified.

`tools/reference-fixtures.mjs` is an optional maintenance tool that expects the original `pocketarcade_2` project next to this repository. Normal builds and tests use the checked-in fixtures and do not require that project. QA snapshot injection targets only `emulator-5556` and requires `adb` on PATH; do not use it against a personal device.

## License

Ported rules retain the original PocketArcade MIT notice in `LICENSE`. Reused StarGuard effects retain their MIT notice in `docs/licenses/StarGuard-MIT.txt`. Generated images are recorded separately in `docs/ART.md`; the MIT code notice does not imply a separate third-party image license.
