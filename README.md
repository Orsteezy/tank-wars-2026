# Tank Wars 2026 (Android)

A modern 2026 native Android reimagining of the classic 1986 artillery game **Tank Wars** (Kenneth Morse), built with **Kotlin** and **Jetpack Compose Canvas**.

## Features
- **Classic 1986 Tank Wars Rules**:
  - 2–6 players (Human pass-and-play + 4 AI bot tiers: Rookie, Marksman, Tactician, Cyborg Ace).
  - Destructible terrain with cascading falling dirt and tank fall physics.
  - Damaged tanks lose maximum firing power, just like the original.
  - Wind (Off / Per-Round / Shifting), Screen Edge modes (Open / Rubber Bounce / Wrap Around), and Gravity modes (Earth / Lunar / Heavy).
  - Between-round **Tactical Armory** shop with 9 weapons (Standard Shell, Heavy Missile, MIRV Cluster, Valley Roller, Mole Digger, Dirt Bomb, Napalm Strike, Railgun Slug, Tactical Nuke) and defenses (Energy Shield, Auto-Parachute, Nano Repair, Fuel Cells).
- **Modern 2026 Tactical 2D Presentation**:
  - 4 atmospheric sky & geological themes (Dawn Tactical, Alpine Ops, Desert Dusk, Night Ops) with parallax mountains and wind-driven clouds.
  - Layered geological terrain strata with scorched crater rims rendered at 60 FPS.
  - Volumetric particle explosions, shockwave rings, recoil kickback, screen shake, floating damage callouts, and procedural PCM sound effects.
  - Translucent glassmorphic tactical HUD + direct touch-and-drag aiming on the battlefield.

## Building in Android Studio
1. Open `/home/antigravity/TankWars2026` in **Android Studio** (Ladybug or newer, JDK 17+).
2. Let Gradle sync dependencies.
3. Run on an Android device or emulator (API 26+, landscape).

## Building from Command Line
```bash
./gradlew testDebugUnitTest assembleDebug
```
The compiled APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.
