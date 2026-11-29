package dev.godshards;

/** Only Zeus and Cronus have divine weapon models. Armor upgrades use vanilla netherite; sword stats are separate. */
final class MasteryRules {
 static final String STATS_ONLY="@sword_stats", NETHERITE_ARMOR="@netherite_armor";
 static boolean armor(String m){return m.matches("(DIAMOND|NETHERITE)_(HELMET|CHESTPLATE|LEGGINGS|BOOTS)");}
 static boolean tier(String m,String kind){return m.equals("DIAMOND_"+kind)||m.equals("NETHERITE_"+kind);}
 static String model(String god,String m){return switch(god){
  case "ZEUS"->m.equals("TRIDENT")?"lightning_trident":null;
  case "CRONUS"->tier(m,"SWORD")?"titans_sickle":null;
  default->null;
 };}
 static boolean armorUpgrade(String god,String m){return armor(m)&&switch(god){case "HADES"->tier(m,"HELMET");case "HERMES"->tier(m,"BOOTS");case "CHAOS"->true;default->false;};}
 static String form(String god,String m){if(m.startsWith("DIAMOND_")&&armorUpgrade(god,m))return NETHERITE_ARMOR;String model=model(god,m);return model!=null?model:m.equals("DIAMOND_SWORD")&&java.util.Set.of("ZEUS","POSEIDON","HADES","HERMES","ARES","DEMETER","APOLLO","ARTEMIS","CHAOS").contains(god)?STATS_ONLY:null;}
 static boolean particle(String god,String m){if(model(god,m)!=null||tier(m,"SWORD"))return true;return switch(god){case "POSEIDON"->m.equals("TRIDENT");case "ARES"->tier(m,"AXE");case "DEMETER"->tier(m,"HOE");case "APOLLO"->m.equals("BOW");case "ARTEMIS"->m.equals("BOW")||m.equals("CROSSBOW");case "CHAOS"->m.equals("BOW")||m.equals("CROSSBOW")||m.equals("TRIDENT")||java.util.List.of("AXE","HOE","PICKAXE","SHOVEL").stream().anyMatch(k->tier(m,k));default->false;};}
 static String legacyGod(String model){if(model==null)return null;if(model.equals("lightning_trident"))return "ZEUS";if(model.equals("titans_sickle"))return "CRONUS";for(String g:java.util.List.of("ZEUS","POSEIDON","HADES","HERMES","ARES","DEMETER","APOLLO","ARTEMIS","CRONUS","CHAOS")){String prefix="mastery_"+g.toLowerCase(java.util.Locale.ROOT);if(model.equals(prefix)||model.startsWith(prefix+"_"))return g;}return null;}
 static boolean keep(String god,String material,String stored,java.util.Set<String> active){return god!=null&&stored!=null&&active.contains(god)&&(NETHERITE_ARMOR.equals(stored)?material.startsWith("NETHERITE_")&&armorUpgrade(god,material):stored.equals(form(god,material)));}
}
