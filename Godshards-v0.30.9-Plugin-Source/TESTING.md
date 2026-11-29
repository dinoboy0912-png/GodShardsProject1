# v0.28.8 manual checks (not run on server)

- While frozen by Cronus, eat bread or a golden apple from the hotbar; test main hand and off hand with a shard in the main hand. Confirm food consumption and vanilla effects apply, subject to existing healing modifiers.
- Right-click a chest/door while holding food: the block must not open or activate. Try drinking a non-edible potion, attacking, casting, moving and swapping hands: freeze restrictions remain. Test a Chaos fusion during time freeze: it stays locked.
- Confirm the freeze ends at the existing duration and the caster is unaffected.

# v0.28.7 manual tests (not yet run on a server)

- Cast END OF REALITY with mobs and an allied/enemy player. Watch eight named ultimate phases in order (5–6 seconds each), confirm actual damage and effects, black lunar beams and unchanged 45-second countdown. Test Hades/Artemis marked kills and Hermes third-hit bonus. Verify meteor impacts and Final Judgment remain, and no extra shard cooldowns or world clock changes occur.
- Cast END OF TIME with two or more players, including an ally and a player in another dimension. Confirm all except the caster are position-locked, cannot attack/use abilities, and see the TIME FROZEN timer. Check joining/rejoining during freeze, damage limited to existing local rules, and automatic release on expiry, caster death/logout/shard loss, or full reset. Verify other active abilities are interrupted. Test a simultaneous Chaos fusion and ensure it resumes after release. Confirm all standard/admin commands and previous resource pack work.

# v0.28.6 manual tests (not run in Minecraft)

- Install updated JAR and matching pack in a disposable world; verify ten shard icons and HUD are unchanged. Cast all standard and ultimate abilities and all 28 hybrids. Check circular rings, barrier radius, beam alignment, ground clipping, display lifetime and FPS with concurrent casts.
- Cast END OF REALITY with players and mobs in range. Watch all eight phase announcements and 24-stage cycle; confirm elemental damage, pull, push, temporary disarm, root, healing reductions, speed/invisibility, localized sunrise/night effects and black lunar beams. Test once-per-cast Sunrise rescue after its phase, plus 45-second timer, stored damage, cooldown and reduced friendly fire. Check that the world clock and weather do not change, and Cronus remains independent. Adapted phases do not exactly match standalone casts.
- Enable `terrain-destruction.debug: true` in the actual server config and restart. Test Black Hole and Collapse aimed near exposed dirt or stone, and meteor impacts on open ground. Verify logs report removed counts or explicit skipped reasons. Test protected regions, non-whitelisted blocks, containers and disabled configuration; no destruction in protected locations. Test optional building-block setting only in a backed-up disposable world. Confirm meteor damage is not lost when the display disappears. Verify no chunk loads caused by crater scanning.
- Repeat duration timer tests and `python tools/verify_release.py`; use GitHub Maven workflow for API compilation. The visual changes and domain behavior require real multiplayer testing.

# v0.28.5 timer tests

- Local: `javac -d /tmp/godshards-timer-test src/main/java/dev/godshards/DurationTimer.java tools/DurationTimerTest.java` then `java -cp /tmp/godshards-timer-test dev.godshards.DurationTimerTest`.
- Server (not run here): install the v0.28.5 JAR alone, retain the existing ability pack and state. Use a backed-up test world. Hold Chaos and activate Black Hole; P should count from 0:15 to 0:01, then show cooldown near 2:24 with the 20% Chaos passive. Cast Collapse; S should count 0:07 to 0:01 then cooldown. END OF REALITY should show U ACTIVE 0:45 and transition to approximately 8:00. With Cronus also held, cooldown reduction uses existing nonstacking passive rules; no timer changes to these rules.
- Test an available timed regular ability and hybrid; no ACTIVE timer on genuinely instant actions. Test losing a shard, dying or suppression; old duration should disappear. Switch between held shards; the HUD follows the current main-hand shard, otherwise rotates. OP cooldown menu should show the active time when opened or refreshed. Non-OP sees only their own action bar and still cannot open menu.
- Fusion in a fresh/backed-up test world: run `/godshard give all` before awakening; verify countdown during levitation even when no originals remain, then the usual Chaos/Cronus HUD. Logout/rejoin should follow the restarted cinematic timer. Test low ceilings and reset separately; no stale fusion timer. If already awakened, only reset Chaos in a disposable test world when explicitly desired.

# v0.28.4 manual test checklist (not run)

- OP: run give zeus, give all, reset chaos, reset all, resetcooldowns, recover and replace with no confirm. Verify old confirm suffix also works, extra arguments fail, non-OP cannot use admin commands, and GUI Cancel still does not execute resets.
- Start before awakening, give all with sufficient slots: eight originals and Cronus appear; automatic fusion consumes originals, grants one Chaos and preserves Cronus. Repeat before and after awakening; check no duplicate IDs or extra items. Verify refusal on insufficient slots, disabled reassignment and during fusion. Verify backup and audit records, including mid-batch save failure behavior.
- In survival, start on flat open ground; verify gradual rise, stationary hovering, orbiting shards, gradual descent, no fall damage and camera rotation. Try walking, jumping, external teleport, inventory drag, pickup, swap, interaction, block placement, attacks and ability casts during fusion. Check low ceiling, unloaded chunks, obstructed landing, logout/rejoin, restart, reset mid-cinematic and compatibility with anti-cheat/teleport protection. Confirm movement resumes and no displays persist.
- Verify no change to v0.28.3 resource pack, combat/visuals, command restrictions or existing data.

# v0.28.3 test checklist

- Compile with Java 21 and Spigot API 1.21.11; install matching resource pack.
- Verify all ten shard icons are flat in GUI, hands, drops, and item frames, and existing shards remain authentic.
- Cast each god's primary, secondary and ultimate; check display geometry and that damage, timings and cooldowns match v0.28.2. Check all 28 hybrid dual-color profiles.
- Test Black Hole rotating core/ring, Collapse aim-following beam, END OF REALITY core/domain rings, golden and black lunar beams, and meteor fall/impact. Test Heavenly Arrow and Artemis projectiles, Demeter barrier, and invisibility cleanup.
- Test logout, death, shard loss, suppression, chunk unload, season reset, server stop, and visual configuration toggles; verify transient entities disappear and no ability items are obtainable.
- Check concurrent casts and low client graphics settings. Custom display cap excludes meteors, which use the existing separate maximum of 32. Verify large-model rendering and model alignment at distance. Confirm terrain restrictions still hold.
- Run `python tools/verify_release.py` for static assertions. Java syntax parsing and YAML parsing are not full compilation or server testing.

## Historical test notes

# Preview verification and required testing

Local checks performed: Java 21 parser accepted all Java source files (syntax only); static catalog check confirmed nine gods, 18 standard IDs, 28 unique hybrid pairs without Cronus, 360-second hybrid defaults, consistent version and rule markers; YAML configuration parsed. No Maven/API compilation, JAR, server boot, or gameplay testing was completed.

Before release:
1. Build on Java 21 with Maven and Spigot 1.21.11 API. Resolve any compiler errors and test on an isolated Paper 1.21.11 server.
2. Compare the approved detailed design with every individual god and hybrid; finish complex mechanics and balancing before acceptance.
3. Verify Strength II + Strength I stays II, equal effects do not add, different effects coexist, expired stronger effects do not prevent ongoing weaker passives, and lost shards stop effects.
4. Verify direct true damage with armor, shields, Resistance, absorption, PvP off, WorldGuard, invulnerability, allies and Cronus resistance. Check repeated hits and Heavenly Arrow distance scaling.
5. Verify all hybrid ownership, favor gates, cooldowns and restart behavior; check legacy cooldown and Cronus Ascension migration.
6. Verify no Pantheon Night event fires, but Artemis can still summon night. Test Wrath timing, immunity, removal and persistence.
7. Test non-op commands, suggestions, manual restricted commands, permission changes, GUI click/drag/shift-click/hotbar swap, controls and shared cooldowns.
8. Test upgrades on backed-up state, ownership/placement, death drops, altar/quest/favor, restarts, announcements, and 50-player load.

## 0.27.1 additions (manual, not yet run)
- Non-OP: ensure `/godshard give` is not suggested, manually entering it fails, and admin self-grant is unavailable in GUI. Repeat with OP then de-OP while confirmation menu is open.
- OP: self-grant pending Zeus; repeat grant and verify no extra item. Full inventory must refuse grant without changing ownership.
- OP: grant a placed/dropped/held shard with explicit confirmation; verify previous item is removed or powerless, ownership saved, Favor and cooldown unchanged. Restart and verify only one authenticated artifact remains.
- Disable admin-give, reload and verify command and menu are hidden/rejected; disable reassignment and verify only pending grants are permitted.
- Verify Cronus grant prevents a second genuine award on dragon defeat. Test the regular dragon egg remains vanilla with new pack.
- Load the 1.21.11 resource pack, inspect nine models in inventory, first/third person, item frames and dropped items. Check F3+T reload and client logs for missing textures or invalid models.

## 0.27.3 additions (manual, not yet run)
- Verify cooldown reset as OP and non-OP, including tab suggestions, confirmation, per-player and per-held-shard persisted timers, and no Favor changes.
- Activate two domains at different times: pulses should be spaced independently. Test 25%, 30%, 50% healing reduction and overlapping domains; also test direct heals, which still need unified handling.
- Cancel a weapon hit via protection plugin and verify the scheduled ability bonus does not apply.
- Load the final animated resource pack; verify all nine custom items, vanilla fallbacks, first/third person rendering, and client animation performance.

## v0.27.3 regression tests (not yet run in Minecraft)
1. On a disposable copy, cast Flood at ordinary air/ground, water, near builds, in protected regions and near unloaded chunks. Verify no non-air blocks are replaced, water never spreads, bucket/sponges/pistons cannot move it, and restoration on expiry, loss, logout, restart. Monitor tick times; lower flood.blocks-per-tick if necessary.
2. Cronus acquisition after first dragon kill, after death pickup, admin give; verify public chat never includes seed or raw world names. Cast End of Time near and far from a second account.
3. Hold each shard, trigger P/S/U/H, switch held shards, and test no-shard clearing.
4. Deop second account; confirm staff-only favor/cooldown commands and GUI entries disappear and other shard private values are not exposed. Owner still sees their own item lore and HUD.
5. At night cast Divine Sunrise and observe normal passage of time; verify one resurrection charge only. Cast after Eternal Hunt and ensure the plugin night lock is released.
6. Test Artemis at base and max Favor: Eternal Hunt night and visible rain, Phantom Moon through wall (five shots), distance limit, region protection, Eclipse Hunt Darkness and buffs. Check ally protection.

## v0.27.4 HUD regression (manual, pending)
- With all abilities ready, action bar is empty. Trigger one ability and verify only m:ss appears. Trigger a second and verify only two numeric timers appear, in ability order. No labels, icons, READY or LOCK should appear.
- Verify timer disappearance on expiry, HUD disable, shard loss and death; verify other players cannot see your timers. Existing item resource pack unchanged.

## v0.27.5 HUD regression (manual, pending)
- Hold Zeus at low Favor: P/S READY, U/H LOCKED. Activate P: its label shows m:ss, then READY at expiry. Max Favor unlocks U; H unlocks only with matching Ascension pair held at max Favor and enabled. Cronus has no H label. Check god switching, no-shard clearing, death and disabled HUD; verify a second player cannot see the owner HUD. Verify inventory contents, hotbar, GUI and resource pack are unchanged.

## v0.27.6 regression tests
1. Apollo: launch horizontally and upward, observe no gravity or drag, then check range (60 blocks), impact cleanup, 2–8-heart damage, protected regions and no friendly damage. Confirm cooldown starts after impact or expiry, not launch.
2. Artemis: right-click in the Overworld at daytime; verify midnight immediately, actual falling spectral arrows even with no hostile entities nearby, 10/15-second rain and 120/180-second night at normal/max Favor. Try open sky, low ceiling, friendly player, hostile mob and protected area. Verify arrows disappear and cannot be collected. Confirm normal time restored, and Apollo Sunrise can interrupt the lock.
3. Cast timed standards, ultimates and hybrids: HUD shows ACTIVE, then full modified cooldown; attempt recast during ACTIVE. Instant casts start immediately. Verify early projectile impact and fifth Phantom Moon shot, logout, shard loss, clean shutdown and crash/restart. Test admin reset during active ability separately.
4. Confirm inventory/hotbar layout and existing resource pack assets are unchanged; HUD still shows names, ability labels, READY and LOCKED.

## 0.27.7 Chaos integration — required manual tests (not run)
1. Back up a v0.27.6 test server; upgrade and verify schema 2 adds only Chaos, with prior identities, Favor and owners intact. Test fresh startup as well.
2. Grant seven original shards via admin self-give. Verify no awakening. Grant the eighth, without Cronus and without Favor: verify inventory consumption, orbit displays, global title, one Chaos item and no original powers. Repeat with Cronus held; verify he is retained.
3. Disconnect/restart at multiple cinematic stages, including immediately before delivery, after delivery, and with a full inventory. Verify no duplicate authentic artifacts. Confirm consumed items cannot be re-granted or recovered before reset. Test death drop/pickup of Chaos.
4. Test each passive, curse, damage cap, suppression, ally half damage, cooldown start, no Favor and HUD icon. Verify Black Hole and Collapse placement, range, intervals and end effects; test END OF REALITY's 45 seconds, mark release outside radius and effect restoration. Check server performance with multiple targets and other protection plugins.
5. De-op and verify reset commands and GUI hidden/rejected. Test two-stage confirmation, cancel, timeout, backup, Chaos-only reset and full reset. Check normal inventory and world unchanged, stale items inert, configured placement and fresh awakening. Cronus may need admin self-grant after full reset if the vanilla egg is gone.
6. Confirm all previous ability fixes and 28 hybrids still work before awakening. The existing preview's incomplete mechanics remain. No Maven compile or runtime verification locally.

## v0.27.8 END OF REALITY targeted regression
Use a backed-up test server, at least two players and preferably a third ally. Awaken Chaos normally; grant Cronus to the opposing player. Make sure PvP is enabled and perform protected-region tests separately.
1. Activate END OF REALITY. Verify title, chat, fixed 40-block sphere, 45-second ACTIVE HUD, then 8:00 actual cooldown with default 20% passive reduction (10:00 base). Check no Favor needed, no hybrid label.
2. Measure shockwave (6 hearts enemy / 3 ally before target-specific reductions), periodic pulse (1 / 0.5), meteors (3 / 1.5), and solar/lunar beam damage (2 / 1). Use sufficient health and disable unrelated effects for controlled measurements. Confirm no block changes; observe warning rings and falling displays. Test multiple impacts, roof/height limits and unloaded chunks. Confirm clean display removal after end, disconnect, reset and shutdown.
3. Check all eight rotating phases. Water and wind should move targets; roots slow; soul flames and beams visibly differ. Verify personal buffs and maximum Strength II. Compare allied debuff duration/levels and healing reduction (25% ally versus 50% enemy). Creative, spectator, invulnerable and region-protected targets should not be hit or moved.
4. Verify enemy Cronus cannot cast or retain plugin passive benefits within the domain; ally Cronus retains passives but cannot cast. Check ordinary potions, stronger external potion overrides, re-entry, expiry and other plugin interactions. Check suppression cancels active projectiles and timed abilities without resetting cooldowns.
5. Record damage on a marked target, move target outside the 40-block sphere but remain within same world/allowed PvP, deal more damage and verify release of 30% recorded damage capped at 6 hearts (3 allies). Test cancelled hits, absorption, projectile attribution and no second release. Check no release on cancelled ultimate.
6. Verify Chaos's Resistance loss for 10 seconds after expiry and then recovery. Repeat after logout and restart. Test admin reset and resource pack compatibility. Existing preview limitations remain; source syntax checks do not establish runtime success.

## v0.27.9 damage / visual regression (not run)
1. Install on a disposable copy of the server. Add `combat.debug-ability-hits: true` (nested YAML) and restart. Test on a zombie in Survival, then on a non-allied Survival player in a PvP-enabled, unprotected area. Do not use Creative, invulnerable or allied targets for the normal hit test. Use `/godshard resetcooldowns` according to its existing admin syntax if needed.
2. Test Chaos Black Hole: verify pull, 1-heart ticks, ability suppression and 4-heart final impact. Test Collapse: aim at a nearby target, verify beam follows aim and damage per second, then 6-heart impact after the delay. Test END OF REALITY: verify initial shockwave, repeated pulses, elemental damage, meteors, ally scaling, suppression and delayed judgment. Compare health/absorption before and after, rather than particles alone. If health does not change, capture `[Ability combat]` console lines including cancellation and actual health loss.
3. Test with armor, Resistance, absorption, normal melee hurt immunity, protected regions and allied players. Ability damage should respect cancellation and the configured target rules. Confirm ordinary melee does not gain the ability-specific immunity bypass.
4. Enable terrain destruction deliberately on the disposable world. Verify each selected impact removes at most the configured block limit, leaves excluded blocks alone, produces no drops, and respects protection and cancelled break events. Disable the global toggle and repeat to confirm no craters. Test the visuals toggle separately. Monitor server tick times and client frame rate with multiple players and targets.
5. Confirm cooldowns start after timed abilities end, resource pack unchanged, and no persistent meteor display entities remain after reset or server stop.

## v0.28.0 combined visual and terrain regression (runtime checks not run)

- Build with Java 21 and `mvn -B clean package` via existing GitHub workflow. Confirm server startup and no particle/sound API exceptions.
- Back up world/state; merge new config keys; start with destruction off. Test all standards, ultimates and hybrids, verifying particles/sounds do not alter damage, duration, cooldown, Favor, or ally rules. Check stealth after cast and while invisible.
- Check moving auras, fixed domain perimeter, Apollo/Artemis projectiles, Cronus clock pattern, Chaos meteors, and dual-color hybrid animations. Disable `visuals.enhanced` and verify combat is unchanged. Try multiple simultaneous casts and check TPS.
- Enable terrain destruction in a disposable world. Verify each configured attack breaks at most its configured block count, and the aggregate does not exceed the shared wall-clock-second budget. Test on stone/soil, ores, chests, bedrock, water, unloaded chunk boundaries and protected plots. Check cancellation with your claims plugins. Ensure Flood restoration does not recreate or erase unrelated blocks.
- Confirm no destructive effects from Hermes, Demeter, Cronus, healing spells, or unlisted abilities. Verify all old shard identities and resource pack files remain intact. Test damage against survival players and mobs using `combat.debug-ability-hits: true` if health does not change.

## 0.28.1 regression tests (server testing pending)
1. As an operator, open /godshard and hover each artifact, then open its detail page and hover the passive book. Compare the descriptions with the actual implemented passives.
2. De-op an open-menu player from console. Confirm menu closes, no queued action executes and /godshard or /godshards:godshard cannot reopen it. Confirm hidden root and namespaced suggestions. Re-op and check access returns.
3. As non-op, /abilities and /info must display text only; /quests must list held-god quests in chat. Select a quest, make an offering, toggle an alliance and select a held god using short commands. Verify no other player's private Favor or cooldowns is exposed.
4. In BOTH mode test /primary, /secondary, /ultimate, /hybrid, /cast and /ability. Compare mouse/command cooldowns and ownership checks. Test permission denial and MOUSE mode; /controls both must restore commands if server permits.
5. Check command name collisions with installed server plugins; Bukkit fallback namespace remains available for player commands, not the admin root.

## 0.28.2 Floating Relics checks (client/server pending)
1. Replace old pack, reload resources, check client latest.log for missing models/textures. Vanilla amethyst shards and untagged dragon eggs must appear normal.
2. View every god in inventory, operator menu, first/third person in both hands, dropped items and frames. Verify animation, side faces, depth, scale and HUD icons. In particular check Chaos fragments and Cronus rings. Test with other packs disabled first.
3. Existing authentic shards should retain ownership, Favor, quests and cooldowns without admin regrant. On a disposable server test placement, pickup, death drop, self-grant, recovery and Chaos awakening. Test that cosmetic menu icons have no shard identity and cannot be removed from menus.
4. Verify op-only menus and non-op short commands are unchanged. Compare passive lore, all casts and hybrid behavior with 0.28.1.
5. Run Maven CI, then test with several players holding/dropping models. Adjust display scale or geometry if needed; no client FPS claim has been verified.

## v0.28.9 terrain regression (manual, not executed)
1. Back up config, state and world. Upgrade from a config with no terrain section and verify missing toggles are added. Explicit false must remain false.
2. `/godshard terrain status`, then aim at natural stone/dirt within 12 blocks and run `/godshard terrain test`. Verify removed > 0 and visible blocks missing. Repeat on a vertical wall and protected blocks; protected blocks and cancelled break events must remain intact.
3. Test Black Hole and Collapse aimed at a stone wall; wait for the final impact. Test END OF REALITY meteor impacts in a disposable world. Turn on terrain debug and inspect logs. Test with custom models off.
4. Check caps, no drops, disabled worlds, excluded containers/ores/bedrock, and unloaded chunks. Test with other protection plugins. No live Paper server is available in this environment.

## v0.29.0 OmniBlade test plan

- Install separate OmniBlade resource pack. Grant sword to admin with no shards; check 8 base damage, 1.6 attack speed, Density I, no extra ordinary sword damage. Regrant must not mint duplicate. Verify `give all` refuses while blade registered to admin.
- Test normal sword melee/sweep, wood mining, shield cooldown (5 seconds normal, 10 against god), and falling attack plus 6-block shockwave. Check protection cancellations and that successful smash cancels fall damage.
- Verify against one authentic shard holder: +10% damage and 10% resistance at 0 Essence; every fifth successful hit removes tracked passive buffs for 10 seconds. Check the active ultimate remains active where appropriate. Verify Strength/Speed II proximity and low-health execution.
- Test Cronus time freeze and Chaos suppression while main-hand blade equipped, then switch slots. Test divine debuffs, allied regeneration, splash/lingering potions, and self-potions.
- Anvil test Sharpness V with Density I; attempt Density II/V and forbidden enchants. Confirm ordinary conflicts remain. Verify enchanting table behavior and anvil result consumption.
- Kill different shard holders with different Favor; check highest-value reward, repeated-victim lock, 2000 cap, and death transfer with keepInventory on/off. Restart and check Essence preserved; verify old identity cannot be picked up after admin regrant.
- Verify no regressions to ten gods, awakening, 28 hybrids, duration HUD, terrain destruction, and eating during END OF TIME.
- Only pure Java Essence/phase/timer tests and Java syntax parsing are run locally. No live Paper or Maven build verified in this environment.

## v0.29.1 grant restriction
- On an online-mode test server, Cho7es (OP, no shards, available slot) can grant OmniBlade. Another OP, even with all permissions, cannot grant or reassign it. Verify both the normal and namespaced command and the legacy trailing confirm. Console is denied.
- Other operators do not see omniblade in give tab completion or usage. Regular shard grants work as before.
- On an offline-mode server all OmniBlade grants must be denied, including Cho7es. Existing authentic blade and Essence remain unchanged. Death transfers still work.
- The pure Java policy tests cover exact-name and online-mode combinations; live command integration and Maven compilation remain pending.

## v0.29.2 — Non-OP command regression (manual)
- On an authenticated server, de-op Cho7es and remove explicit Godshards permission grants. With no shards and a free slot, run `/godshard give omniblade`. Verify the namespaced route also works. Verify tab completion is limited to give/omniblade.
- As Cho7es while de-opped, `/godshard`, `/godshard give all`, `/godshard give zeus`, `/godshard reset all` and `/godshard reload` must not work. Other players including operators cannot grant OmniBlade. Console is denied. Normal operators can still use other admin commands.
- Repeat while holding shards; Forsaken must deny the grant. Offline-mode must deny the grant. Existing identity and Essence rules remain intact. Pure policy checks do not test Bukkit command dispatch.

## v0.29.3 — Dummy and knockback regression

- On Paper 1.21.11, as OP, `/godshard dummy spawn`, verify full diamond Protection IV, 100 hearts, visible live label, and non-OP command denial. Test ordinary melee vs true ability damage, potion effects, healing suppression, defeat/respawn, healing after 8s, stats/reset/remove and disconnect/shutdown cleanup. Check that no armor or experience drops from the mannequin.
- With another real player, cast END OF TIME. Hit the frozen target with ordinary melee, Knockback II, explosions, and ability pushes/pulls. Confirm health can change but position is unchanged. Eating remains allowed; caster and equipped OmniBlade remain exempt. Verify knockback returns after expiry/cancellation. Repeat for Entanglement and hybrid roots, including their expiration and overlap with time freeze. Verify Chaos awakening levitation still proceeds. Dummy can report a simulated freeze but does not exercise real-player event handling.
- Local checks: Java syntax parser, pure Java timer/Essence/phase/grant-policy tests, and static release assertions only; Maven and server testing not available.

## v0.29.4 — Manual regression tests
1. On an online-mode server de-op Cho7es. Grant then withdraw OmniBlade, verify it is removed and can be regranted with the same Essence and enchantments. Try with another OP and console; deny. Verify other admin commands remain denied to non-OP.
2. Hit a mannequin during a fall greater than 1.5 blocks, watch for the red impact ring, mace sound, launch of nearby entities and correct fall-damage cancellation. Use another Godshard holder to test divine shock damage.
3. In a disposable world cast Black Hole and END OF REALITY. Check continuous lift, inward pull and visible flying debris, radius growth, timers and damage caps. Check collision, protected blocks, disabled absorption and global destruction budget. Frozen/rooted targets must not be moved.
4. Use Demeter + Apollo or another hybrid; the merged ring/core should show both colors on one mesh. Verify textures, cleanup and server/client performance.

### 0.30.4 shard shattering and tab
- Confirm OmniBlade kills with one, two and three shards, with keepInventory enabled and disabled. No ordinary shard drops, no victim respawn return, old ordinary IDs revoked, each normal shard returns to its configured chest when loaded and with free space. Restart before placement and verify exactly one replacement.
- Cronus and Chaos must never shatter: verify the original identities remain valid, their normal protected death drops occur, and neither the dragon egg nor Chaos awakening nor consumed original shards are reset. Test a mixed loadout (ordinary + primordial) and preserve unrelated shards and player Favor/cooldowns.
- Normal PvP and environmental deaths still create registered protected drops. Test normal drop cancellation and recovery as before.
- Verify tab name colors for every god, first active shard selection, losing last shard, rejoining and plugin disable. Other tab plugins may override.

## v0.30.6 Cronus clock
- Install matching resource pack; activate End of Time with Cronus at max Favor on a flat area. Verify the gold hands sweep, stop, then resume briefly at expiry; all three layers disappear afterward. Confirm global freeze and existing exemptions are unchanged.
- Repeat with `visuals.cronus-clock: false`, caster logout/death, world change, reset and restart. Verify no leftover display entities. Check uneven ground, visibility distance and display limit. Vanilla alpha handling and terrain occlusion require live testing.

## 0.30.7 regression checks (manual, not yet executed)
1. In survival, equip diamond and netherite Hermes boots, Hades helmets and Chaos armor while the appropriate shard is active. Verify worn and inventory appearance, durability, trims and enchants.
2. Hold each god's matching weapon and switch slots; appearance persists. Drop each item and verify the base appearance and base attributes return; re-equip with active shard to transform again.
3. Move OmniBlade and each shard with mouse clicks, number keys and offhand swap in survival. Verify identity and quantity remain singular. Test drop/pickup of OmniBlade; shard manual drop policy is unchanged. Creative unique-item writes remain blocked.
4. Verify OmniBlade and ordinary transformed diamond swords have base attack damage 8; test without potion or enchantment modifiers. Confirm Cronus sickle faces forward in both hands.
5. Confirm all previous assets load, including Cronus clock and OmniBlade serpent. Review latest.log for errors.

## 0.30.8 live regression checklist
- In Creative and Survival, move OmniBlade and a shard across empty/occupied hotbar and storage slots with mouse and number keys; confirm exactly one authentic item remains after closing inventory. Verify clone attempts, stale IDs and unauthorized owners cannot retain duplicates.
- Remove or reassign Zeus/Cronus/Hermes/Hades/Chaos shard with gear equipped and in non-selected slots: base model, attributes and worn armor must restore within two ticks. Test an item on cursor and two simultaneous active shards.
- Check all non-Zeus/Cronus weapons use vanilla appearance; diamond sword bonus is removed on loss of active shard. Verify Cronus fifth-hit freeze no longer activates.
- Drop transformed gear and pick it up without shard: original appearance, enchantments, durability and stats preserved.

## 0.30.9 live regression checklist (not yet run)
- Equip diamond helmet with Hades, boots with Hermes, full diamond set with Chaos; confirm vanilla netherite item and worn appearances. Unrelated armor and existing netherite remain unchanged.
- Verify upgrade attributes, enchantments, trim, damage and custom names. Move between slots; drop or remove the corresponding shard and confirm material reverts to diamond. Verify prior custom armor overlays migrate; test death drops, inventory transfer, repair and crafting interfaces, and two simultaneous active shards.
