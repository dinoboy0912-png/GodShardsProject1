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
