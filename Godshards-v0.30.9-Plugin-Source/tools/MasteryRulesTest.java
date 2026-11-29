package dev.godshards;
public class MasteryRulesTest {public static void main(String[] args){
 String[] gods={"ZEUS","POSEIDON","HADES","HERMES","ARES","DEMETER","APOLLO","ARTEMIS","CRONUS","CHAOS"};
 for(String tier:new String[]{"DIAMOND","NETHERITE"}){String sword=tier+"_SWORD";for(String g:gods){assert (MasteryRules.model(g,sword)!=null)==g.equals("CRONUS");for(String kind:new String[]{"AXE","HOE","PICKAXE","SHOVEL"})assert MasteryRules.model(g,tier+"_"+kind)==null;assert MasteryRules.model(g,"BOW")==null;assert MasteryRules.model(g,"CROSSBOW")==null;assert (MasteryRules.model(g,"TRIDENT")!=null)==g.equals("ZEUS");}for(String g:gods)for(String a:new String[]{"HELMET","CHESTPLATE","LEGGINGS","BOOTS"}){String material=tier+"_"+a;assert MasteryRules.model(g,material)==null;boolean eligible=g.equals("CHAOS")||g.equals("HADES")&&a.equals("HELMET")||g.equals("HERMES")&&a.equals("BOOTS");assert MasteryRules.armorUpgrade(g,material)==eligible;assert (MasteryRules.NETHERITE_ARMOR.equals(MasteryRules.form(g,material)))==(eligible&&tier.equals("DIAMOND"));assert MasteryRules.keep(g,material,MasteryRules.NETHERITE_ARMOR,java.util.Set.of(g))==(eligible&&tier.equals("NETHERITE"));assert !MasteryRules.keep(g,material,MasteryRules.NETHERITE_ARMOR,java.util.Set.of());}}
 assert MasteryRules.form("ARES","DIAMOND_SWORD").equals(MasteryRules.STATS_ONLY);
 assert MasteryRules.keep("CRONUS","DIAMOND_SWORD","titans_sickle",java.util.Set.of("CRONUS"));
 assert !MasteryRules.keep("CRONUS","DIAMOND_SWORD","titans_sickle",java.util.Set.of("ZEUS"));
 assert !MasteryRules.keep("ARES","DIAMOND_AXE","mastery_ares_axe",java.util.Set.of("ARES"));
 assert !MasteryRules.keep("HERMES","DIAMOND_BOOTS","mastery_hermes_boots",java.util.Set.of());
 assert MasteryRules.legacyGod("mastery_chaos_sword").equals("CHAOS");
 System.out.println("Mastery routing and retention tests passed");}}
