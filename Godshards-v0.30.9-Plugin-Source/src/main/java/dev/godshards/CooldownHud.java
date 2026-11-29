package dev.godshards;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import java.util.*;

/** Private action bar only. Never modifies the player's inventory or hotbar. */
final class CooldownHud {
    private final Godshards plugin;
    private final AbilityEngine engine;
    private final Set<UUID> shown = new HashSet<>();
    private int frame;

    CooldownHud(Godshards p, AbilityEngine e) { plugin = p; engine = e; }

    private void append(TextComponent line, String text) {
        for (var component : TextComponent.fromLegacyText(text)) line.addExtra(component);
    }

    private void status(TextComponent line, String label, long seconds, boolean locked, long activeSeconds) {
        String value = locked ? "§7LOCKED" : activeSeconds > 0 ? "§bACTIVE " + DurationTimer.format(activeSeconds) : seconds == 0 ? "§aREADY"
                : "§e" + DurationTimer.format(seconds);
        append(line, " §f" + label + " " + value);
    }

    private void clear(Player p) {
        if (shown.remove(p.getUniqueId())) {
            p.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(""));
        }
    }

    void tick() {
        frame++;
        Set<UUID> online = new HashSet<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            UUID uid = p.getUniqueId();
            online.add(uid);
            long frozen=engine.timeFrozenRemaining(p);
            if (plugin.getConfig().getBoolean("hud.enabled", true) && !p.isDead() && frozen>0) {
                TextComponent freeze=new TextComponent("");
                append(freeze,"§3§lTIME FROZEN §8| §b"+DurationTimer.format(frozen)+" §7remaining");
                p.spigot().sendMessage(ChatMessageType.ACTION_BAR,freeze);
                shown.add(uid);
                continue;
            }
            if (plugin.getConfig().getBoolean("hud.enabled", true) && !p.isDead() && plugin.awakening(p)) {
                long seconds = plugin.awakening.remainingSeconds(p);
                TextComponent fusion = new TextComponent("");
                append(fusion, "§5§lCHAOS FUSION §8| §d" + DurationTimer.format(seconds) + " §7remaining");
                p.spigot().sendMessage(ChatMessageType.ACTION_BAR, fusion);
                shown.add(uid);
                continue;
            }
            var held = Arrays.stream(Godshards.God.values()).filter(g -> plugin.powered(p, g)).toList();
            if (!plugin.getConfig().getBoolean("hud.enabled", true) || p.isDead() || held.isEmpty()) {
                clear(p);
                continue;
            }
            var main = plugin.god(p.getInventory().getItemInMainHand());
            var g = main != null && held.contains(main) ? main : held.get(Math.floorMod(frame / 16, held.size()));
            TextComponent line = new TextComponent("");
            if (plugin.getConfig().getBoolean("hud.item-icons", true)) {
                TextComponent glyph = new TextComponent(String.valueOf((char)(0xE100 + g.ordinal())));
                glyph.setFont("godshards:hud");
                line.addExtra(glyph);
            }
            append(line, " §6" + AbilityEngine.display(g.name()) + " §8|");
            var ids = engine.ids(g);
            String[] labels = {"P", "S"};
            for (int i = 0; i < ids.size() && i < labels.length; i++) {
                status(line, labels[i], engine.remaining(p, g, ids.get(i)), false, engine.activeRemaining(p, ids.get(i)));
            }
            if(!engine.hybridUnlocked(p))status(line, "U", engine.remaining(p, g, "ultimate_" + g.name()),
                    plugin.favor(p, g) < plugin.cap(g), engine.activeRemaining(p, "ultimate_" + g.name()));
            if (!g.primordial()) {
                var pair = plugin.ascendedPair(p);
                boolean matching = pair != null && pair.length == 2 && Arrays.asList(pair).contains(g);
                String key = matching ? Arrays.stream(pair).sorted().map(q -> q.name().toLowerCase(Locale.ROOT))
                        .reduce((a, b) -> a + "_" + b).orElse("") : "";
                boolean unlocked = matching && Arrays.stream(pair).allMatch(q -> plugin.powered(p, q)
                        && plugin.favor(p, q) >= plugin.cap(q))
                        && plugin.getConfig().getBoolean("ascension.hybrids." + key + ".enabled", true);
                long left = matching ? Arrays.stream(pair).mapToLong(q -> engine.remaining(p, q, "hybrid_" + key))
                        .max().orElse(0) : 0;
                status(line, "H", left, !unlocked, matching ? engine.activeRemaining(p, "hybrid_" + key) : 0);
            }
            p.spigot().sendMessage(ChatMessageType.ACTION_BAR, line);
            shown.add(uid);
        }
        shown.retainAll(online);
    }
}
