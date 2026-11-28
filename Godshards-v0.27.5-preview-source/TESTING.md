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
