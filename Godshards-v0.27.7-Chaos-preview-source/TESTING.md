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
