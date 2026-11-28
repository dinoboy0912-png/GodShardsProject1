# Godshards 0.27.5-SNAPSHOT — development preview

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

## 0.27.1 preview additions
- `/godshard give <god> confirm` grants the unique artifact to the executing player only. Requires `godshards.admin.give` (OP by default); hidden from unauthorized tab completion and GUI. `/godshard` → Admin → Give yourself a Godshard → choose god → confirm is equivalent.
- Existing ownership can be reassigned by default. The old identity is revoked and loaded known copies are removed. Offline inventories/unloaded containers can retain inert old items. Favor, Ascension and cooldowns are not reset. No automatic grant of max Favor. Set `admin-give.enabled: false` to disable the feature, or `admin-give.allow-reassign-existing: false` to allow only pending artifacts. Cronus may be granted before the dragon is defeated; the natural Cronus award will not also issue another authenticated artifact.
- All nine artifacts now have stepped volumetric model geometry in the bundled Java 1.21.11 resource pack, including Cronus's custom hourglass egg. Install the updated resource pack on clients; no mods required. Ordinary items use vanilla fallbacks. Existing held shards refresh lore/model data automatically. Use F3+T after replacing the resource pack if needed.
- Static checks and Java syntax parsing passed; Maven build and actual Minecraft appearance/behavior have not been verified here. This is still based on the incomplete 0.27.0 development preview.

## 0.27.3 preview additions
- Bundled the approved Demeter Orb resource pack (storm cloud, trident, skull, wing/orb, war shield and black sword, lily/orb, sun, full moon, dragon egg with golden rings). All nine are 128×128 animated textures with 64 frames. The prior 3D model generator is removed.
- `/godshard resetcooldowns <online player> confirm` requires `godshards.admin.cooldowns` (OP default) and `admin-testing.reset-cooldowns: true`. The staff GUI offers a confirmed self-reset. Resets player timers, shared activation lock and currently held shard timers; does not cancel active effects or alter Favor.
- Domain five-second pulse cadence now tracks each activation instead of a shared clock. Domain healing reduction distinguishes 25%, 30%, and 50%; strongest active reduction wins for overlapping domains. Direct setHealth-based heals are not yet routed through this mechanism.
- Scheduled bonus hits now check the source hit was not cancelled and dealt positive damage. Updated pack verification and Maven clean package workflow.
- Java 21 syntax parser passed all 11 files; static catalog/model checks and YAML parsing passed. Full Maven compilation, API compatibility and server behavior remain unverified. No compiled JAR is included.


## v0.27.3 test-feedback changes
- Public announcements use dimension labels and rounded coordinates, never world seed or raw world name. Cronus claim/reclaim/self-grant broadcasts.
- End of Time shows a title and uppercase chat notification to nearby players (30 blocks). Existing combat mechanics remain a preview.
- Owner-only cooldown action bar; main-hand shard preferred, otherwise rotates through owned shards. In 0.27.5 it displays the god name, optional icon and labeled timers/READY/LOCKED. Staff-only /godshard favor and cooldowns and dashboard panels; own held-shard lore/ability timers remain visible privately.
- Flood now places non-flowing temporary water in loaded, region-permitted air blocks, up to radius 32/depth 8, in batches. It refuses Nether/overlap. It journals before placement and attempts cleanup on expiry, invalidation, disable and later chunk load. Test on a disposable world: interactions with other plugins, fluid physics, lag and abrupt crash recovery remain unverified.
- Divine Sunrise accepts Overworld night casts, sets time to dawn, preserves server daylight-cycle setting (releases the plugin’s own night lock), retains one resurrection charge.
- Artemis: Eternal Hunt uses visible targeted spectral rain pulses, Phantom Moon replaces next five bow shots with region-checked through-block spectral ray hits, Eclipse Hunt adds Darkness. Exact arrow visuals, full equipment invisibility and other advanced behavior are not complete or verified.
- GUI uses consistent framed screens/navigation, private god details and separate primary/secondary icons.
- Java parser and static checks only; no Maven compile or server execution here.

## v0.27.4 — countdown-only HUD
- Shows only active timers in primary, secondary, ultimate, hybrid order, omitting ready and locked abilities. Clears when no eligible timers remain. The old hud.item-icons and hud.show-ready settings are ignored. No resource-pack change is needed.

## v0.27.5 — detailed action bar restored
- God name, optional resource-pack icon, P/S/U/H labels and READY or LOCKED or m:ss. Cronus has no hybrid label. No inventory, hotbar, menu, item model, or resource-pack changes. Only the owner receives the action bar.

## v0.27.6 preview — straight arrows, Eternal Hunt and cooldown phases
- Heavenly Arrow uses a gravity-free projectile with its original launch velocity maintained each tick, up to 60 blocks. Projectile impact, range expiry or interruption begins the cooldown; the original 2–8 heart distance scaling remains. Managed arrows cannot be picked up and are removed on impact/expiry.
- Eternal Hunt immediately sets the Overworld to midnight and maintains its existing 120/180-second night lock (normal/max Favor); its first 10/15 seconds spawn actual downward spectral arrows in a 15/20-block area. Rain uses region checks, hostile/ally checks, a per-target 4/6-heart rain budget, and bounded entity counts. Low ceilings can obstruct rain. Divine Sunrise can interrupt the night lock while leaving the rain phase to finish.
- Standard, ultimate and hybrid cooldown deadlines reserve effect time plus the configured, modified cooldown. The owner-only action bar shows ACTIVE during the effect, then the countdown; instantaneous effects start immediately. Heavenly Arrow and Phantom Moon can finish early. The persistent deadline prevents ordinary logout/restart bypass; after a crash the reserved maximum deadline is retained. An indefinite Sunrise resurrection charge is not a timed active effect. Cooldown reset remains a staff testing override, but an active phase prevents recasting until it finishes.
- Existing inventory layout, item models, textures and ability controls are unchanged. Only the GUI timer text reflects ACTIVE. Existing cooldowns are not migrated or reset. Some existing mechanics are approximations; cooldown phases are based on configured/implemented durations, not every individual lingering potion or environmental effect.
- Source-only preview: Java syntax/static checks are not Maven compilation or live Minecraft tests.

## v0.27.7 — Chaos integration preview (current)
- Ten unique Godshards; model 1010 and HUD glyph U+E109. Existing nine artifact IDs retained; schema-1 state migrates by adding Chaos and upgrading to schema 2.
- The eight original gods (not Cronus) are required simultaneously; no Favor requirement. Awakening saves a pending transaction and invalidates all eight identities before inventory cleanup; ItemDisplay entities orbit for 15 seconds, then Chaos is delivered. A disconnected player resumes the sequence upon returning. The display entities are nonpersistent and cannot be picked up. No actual block damage. Consumed gods and 28 hybrids become unavailable until reset. The pre-existing Ascension winner is retained for a Chaos-only reset.
- Chaos has no progression/offerings/quests; the code treats its unlock check as satisfied rather than creating Favor records. Primordial Existence includes the approved strength, resistance, speed, extra health, cooldown modifier, immunities and every tenth melee hit burst. The curse, location reveal, Black Hole, Collapse and End of Reality are implemented as server-side effects. END OF REALITY has 50% friendly-fire damage, suppresses enemy casts/passive refresh and includes rotating elemental effects, telegraphed meteor impacts and stored damage. Some visuals are approximations (particles rather than distinct physical meteors or custom beams). Potion-duration adjustment is for supported non-plugin effects; ongoing plugin buffs are still duration-managed by the engine. Divine suppression does not instantly remove every already-applied effect. Cronus vulnerability is attributed to the Cronus damage pulse rather than simply holding Cronus. Allied direct heal paths in the older engine still need review. These are not complete, verified gameplay mechanics.
- `/godshard reset chaos` then `/godshard reset chaos confirm` within 30 seconds: revoke Chaos and all original IDs, return original shards to pending configured placement, preserve Favor, quests and Ascension; Cronus ownership and timers preserved. `/godshard reset all` then `/godshard reset all confirm`: also reset Cronus and player progression, without deleting regular items, builds or worlds. A fresh state backup is required. If the original dragon egg is already gone, use admin self-give for Cronus. Offline inventories may contain revoked artifacts until their next online cleanup; unloaded chest copies are inert. Configured placement requires loaded chests and free slots. `/godshard reset cancel` cancels a pending confirmation. Admin GUI equivalents are available. `godshards.admin.reset` defaults to OP. Chaos cannot be granted directly before awakening; self-give can reassign it afterward.
- Base cooldowns: Black Hole 180s, Collapse 180s, END OF REALITY 600s; 20% personal reduction means 144s, 144s and 480s respectively, starting after effect completion. No hybrid for either Titan. Existing HUD and resource pack mappings preserved.
- No JAR produced in this environment. Java 21 syntax parsing and static consistency checks are not Maven compilation or runtime tests. Upgrade ONLY on a cloned server after backing up world and plugin data. Previous preview limitations still apply.
