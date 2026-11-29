package dev.godshards;

/** Pure routing table, shared by held and equipped items. */
final class MasteryRules {
 static boolean armor(String m){return m.matches("(DIAMOND|NETHERITE)_(HELMET|CHESTPLATE|LEGGINGS|BOOTS)");}
 static boolean tier(String m,String kind){return m.equals("DIAMOND_"+kind)||m.equals("NETHERITE_"+kind);}
 static String model(String god,String m){String specific=switch(god){
  case "ZEUS"->m.equals("TRIDENT")?"lightning_trident":null;
  case "POSEIDON"->m.equals("TRIDENT")?"mastery_poseidon_trident":null;
  case "HADES"->tier(m,"HELMET")?"mastery_hades_helmet":null;
  case "HERMES"->tier(m,"BOOTS")?"mastery_hermes_boots":null;
  case "ARES"->tier(m,"AXE")?"mastery_ares_axe":null;
  case "DEMETER"->tier(m,"HOE")?"mastery_demeter_hoe":null;
  case "APOLLO"->m.equals("BOW")?"mastery_apollo_bow":null;
  case "ARTEMIS"->m.equals("BOW")?"mastery_artemis":m.equals("CROSSBOW")?"mastery_artemis_crossbow":null;
  case "CRONUS"->tier(m,"SWORD")?"titans_sickle":null;
  case "CHAOS"->{String type=m.replaceFirst("^(DIAMOND|NETHERITE)_","");yield (m.startsWith("DIAMOND_")||m.startsWith("NETHERITE_"))&&java.util.Set.of("SWORD","AXE","HOE","PICKAXE","SHOVEL","HELMET","CHESTPLATE","LEGGINGS","BOOTS").contains(type)||java.util.Set.of("TRIDENT","BOW","CROSSBOW").contains(m)?"mastery_chaos_"+type.toLowerCase(java.util.Locale.ROOT):null;}
  default->null;
 };
  if(specific!=null)return specific;
  return tier(m,"SWORD")&&java.util.Set.of("ZEUS","POSEIDON","HADES","HERMES","ARES","DEMETER","APOLLO","ARTEMIS").contains(god)?"mastery_"+god.toLowerCase(java.util.Locale.ROOT)+"_sword":null;
 }
}
