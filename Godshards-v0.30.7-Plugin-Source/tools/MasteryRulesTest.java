package dev.godshards;
public class MasteryRulesTest {
 public static void main(String[] args){
  for(String tier:new String[]{"DIAMOND","NETHERITE"}) {
   assert MasteryRules.model("HERMES",tier+"_BOOTS").equals("mastery_hermes_boots");
   assert MasteryRules.model("HADES",tier+"_HELMET").equals("mastery_hades_helmet");
   assert MasteryRules.model("CRONUS",tier+"_SWORD").equals("titans_sickle");
   for(String g:new String[]{"ZEUS","POSEIDON","HADES","HERMES","ARES","DEMETER","APOLLO","ARTEMIS","CHAOS"}) assert MasteryRules.model(g,tier+"_SWORD")!=null;
   for(String a:new String[]{"HELMET","CHESTPLATE","LEGGINGS","BOOTS"}) assert MasteryRules.model("CHAOS",tier+"_"+a)!=null;
  }
  assert MasteryRules.model("ZEUS","TRIDENT").equals("lightning_trident");
  assert MasteryRules.model("POSEIDON","TRIDENT").equals("mastery_poseidon_trident");
  assert MasteryRules.model("APOLLO","BOW").equals("mastery_apollo_bow");
  assert MasteryRules.model("ARTEMIS","CROSSBOW").equals("mastery_artemis_crossbow");
  assert MasteryRules.model("HERMES","DIRT")==null;
  System.out.println("Mastery routing tests passed");
 }
}
