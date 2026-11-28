# Godshards 0.27.0-SNAPSHOT — development preview

This is a partial redesign of the v0.26.2 source, targeting Java 21 and Spigot API 1.21.11 (also intended for Paper). It is not a production release or a compiled JAR. Do not install over your live server yet.

## Build

Run `python3 tools/verify_release.py` and `mvn -B clean package`, or upload this source tree (including `.github/workflows/build.yml`) to a separate branch in your repository and run the Build workflow. Download the resulting JAR only if compilation succeeds. The local environment has Java 21 but not Maven or the Spigot API, so compilation, API compatibility, startup and gameplay are unverified.

## Preview changes

- Existing identity registry, placement, ownership, offerings, quests and persistence retained as the starting point.
- New catalog: 18 standard ability IDs, nine ultimate IDs, 28 non-Cronus hybrid IDs. Six-minute hybrid base cooldown; Favor and Cronus reductions remain. Cronus is still a holdable god.
- Potion effect helper prefers the stronger active amplifier instead of adding levels, caps plugin-applied Strength at II, and leaves distinct effects independent. Passive/ongoing effects refresh while valid; a shorter weaker one-shot request suppressed by a stronger effect is not separately queued.
- Direct ability damage path caps each hit at six hearts, except Heavenly Arrow at eight; no global activation-total cap. Heaven's Judgment retains its explicitly approved six-heart total. Damage cancellation and true damage modifier behavior require integration testing.
- Pantheon Night event removed from active scheduling; Artemis's normal night-related abilities retained. Divine Wrath has replacement timers and health reduction logic.
- `/godshard` opens a 54-slot dashboard with controls, Favor, quests, offerings, allies, cooldowns and hybrid catalog. Staff entries and tab completion are permission-filtered. Player control modes persist. Some staff actions remain command-driven.
- Config includes individual cooldowns, hybrid duration/radius, activation modes, Favor decay, announcements, altars and Wrath settings.

## Incomplete behavior — not a feature-complete implementation

The new combat engine is a first implementation pass, not an exact implementation of all approved designs. Many complex mechanics are represented by simplified domains or hit hooks. In particular, physical temporary flooding/restoration, actual decoy entities and armor-hidden invisibility, block-piercing arrows, targeted marks that persist after leaving domains, exact per-ability damage intervals, Cronus's full time manipulation and freeze, bow/eating/attack-speed modifiers, exact passive and curse behavior, and healing/damage attribution need further implementation. Some ability values are still hard-coded. The GUI is not yet a full administrative editor or live configuration validator; cooldown display refresh is manual, and legacy chat messages remain. Do not treat any of these as tested or complete. Existing cooldown records use legacy IDs; a migration is not yet implemented. A legacy Cronus Ascension record remains preserved but disabled and requires an explicit migration decision before another winner can qualify.

## Upgrade safety

Back up the entire `plugins/Godshards` directory and server world. Use a cloned test server. Preserve `state.yml`, `initialized.marker`, existing shard IDs, and existing placement entries. Merge the new configuration keys into the old config; do not replace placement settings or reset state. Test with the same resource pack. Never run the preview on the live server before compilation and runtime testing.
