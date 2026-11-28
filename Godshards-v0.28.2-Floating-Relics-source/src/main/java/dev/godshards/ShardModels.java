package dev.godshards;

import org.bukkit.inventory.meta.ItemMeta;

/** Cosmetic model IDs only. Authenticity remains in Godshards' persistent identity data. */
final class ShardModels {
    private ShardModels() {}
    static int id(Godshards.God god) {
        return switch(god) {
            case ZEUS -> 1001; case POSEIDON -> 1002; case HADES -> 1003;
            case HERMES -> 1004; case ARES -> 1005; case DEMETER -> 1006;
            case APOLLO -> 1007; case ARTEMIS -> 1008; case CRONUS -> 1009; case CHAOS -> 1010;
        };
    }
    static void apply(ItemMeta meta, Godshards.God god) { meta.setCustomModelData(id(god)); }
    static int menuId(String title) {
        return switch(title) { case "Offerings" -> 1101; case "Make an offering" -> 1102; case "Ascension" -> 1103; default -> 0; };
    }
}
