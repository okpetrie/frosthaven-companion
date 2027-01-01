# Frosthaven Companion (Android)

A native Android (Kotlin + Jetpack Compose + Material 3) companion app exclusively for **Frosthaven**, combining:

1. **Live Scenario Tracker** — Initiative-sorted hero and monster turns, scenario loader for Frosthaven scenarios, automatic Normal/Elite/Boss stat scaling (Lv 0–7), monster AI card drawing with auto-calculated Move/Attack/Range values, standee HP & condition tracking, character summons, interactive 6-element infusion tracker, round advancement (element aging, condition expiration, auto-shuffling), and multi-step Undo.
2. **Decks & Randomizers** — Monster & Hero Attack Modifier decks (Normal, Frosthaven Advantage/Disadvantage, Bless/Curse, auto-shuffle), scenario-accurate Loot Deck builder & tracker, spoiler-safe Event Decks (Summer/Winter Road & Outpost + Boat), and Battle Goal dealer.
3. **Searchable Rules & Quick Help Guide** — Instant full-text search across Frosthaven rulebook chapters, Quick Help cheat sheets (Round Sequence, Monster Focus & AI Flowchart, Attack & Damage Order with Brittle/Shield/Ward, Scenario Scaling Table, 5-Step Outpost Phase, Resting & Terrain), and all 15 Frosthaven Conditions.
4. **Contextual Help Everywhere** — Tap any condition chip, element bar, scenario level strip, or tracker quick-help pill to pop open its exact Frosthaven rule in a bottom sheet without leaving your game.
5. **Campaign & Outpost Manager** — Calendar week/year & Summer/Winter tracking, Prosperity/Morale/Defense/Inspiration/Soldiers, shared Frosthaven Supply (Lumber, Metal, Hide + all 6 Herbs), Outpost Buildings (upgrade/wreck/repair), Party & Character sheets (all 17 Frosthaven classes with spoiler gating, perks, items, retirement), Scenario progression log, and JSON backup/restore.

## Build & Run

```bash
./gradlew testDebugUnitTest assembleDebug
```

The debug APK is generated at:
`app/build/outputs/apk/debug/app-debug.apk`

## Automated Builds (GitHub Actions)

Every push and pull request to `main` runs `./gradlew testDebugUnitTest assembleDebug` via `.github/workflows/android-ci.yml` and uploads `frosthaven-companion-debug-apk` as a downloadable artifact in the **Actions** tab. Pushing a version tag (e.g. `git tag v1.0.1 && git push origin v1.0.1`) automatically creates a GitHub Release with the built APK attached.

## Data Attribution & License

Frosthaven and all related game properties are owned by [Cephalofair Games](https://cephalofair.com).
Open community game data used to build the bundled JSON assets is adapted from:
- [Cephalofair Creator Pack](https://boardgamegeek.com/thread/1733586/files-creation) (CC BY-NC-SA 4.0)
- [Worldhaven](https://github.com/any2cards/worldhaven)
- [Gloomhaven Secretariat](https://github.com/Lurkars/gloomhavensecretariat) (AGPL-3.0)
