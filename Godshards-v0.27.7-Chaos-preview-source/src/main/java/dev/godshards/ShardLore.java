package dev.godshards;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.ItemMeta;
import java.util.*;

/** Descriptions of existing mechanics, not a redesign. Values are base values. */
final class ShardLore {
    private record Info(String name,ChatColor color,String domain,String[] passive,String[] active,String ultimate,String effect,String curse) {}
    private static final Map<Godshards.God,Info> INFO=new EnumMap<>(Godshards.God.class);
    static {
        add(Godshards.God.ZEUS,"Zeus",ChatColor.YELLOW,"Thunder",new String[]{"Storm Strength; lightning immunity"},new String[]{"Thunderbolt","Stormcaller"},"Thunderfall","Lightning landing blast","Divine Presence: periodic glow");
        add(Godshards.God.POSEIDON,"Poseidon",ChatColor.AQUA,"Sea",new String[]{"Water breathing; swimming; healing"},new String[]{"Ocean’s Grasp","Flood"},"Wrath of Seven Seas","Whirlpool and resistance","Divine Presence: periodic glow");
        add(Godshards.God.HADES,"Hades",ChatColor.DARK_PURPLE,"Underworld",new String[]{"Fire resistance; night vision; soul healing"},new String[]{"Death’s Domain","Soul Exchange"},"Death’s Judgment","Weakens enemy healing","Divine Presence: periodic glow");
        add(Godshards.God.HERMES,"Hermes",ChatColor.WHITE,"Travel",new String[]{"Speed; attack speed; stamina"},new String[]{"Windstep","Afterimage"},"Divine Acceleration","Speed and lightning bonus hits","Divine Presence: periodic glow");
        add(Godshards.God.ARES,"Ares",ChatColor.RED,"War",new String[]{"Strength; hunger curse"},new String[]{"Disarm","Rage Mode"},"Battlefield of Olympus","Weakness and resistance","Divine Presence: periodic glow");
        add(Godshards.God.DEMETER,"Demeter",ChatColor.GREEN,"Harvest",new String[]{"Regeneration; forest resistance"},new String[]{"Entanglement","Thorn Barrier"},"Toxic Paradise","Poison and allied regeneration","Divine Presence: periodic glow");
        add(Godshards.God.APOLLO,"Apollo",ChatColor.GOLD,"Sunlight",new String[]{"Daytime resistance; healing"},new String[]{"Divine Sunrise","Heavenly Arrow"},"Sun God’s Wrath","Radiant damage and healing","Divine Presence: periodic glow");
        add(Godshards.God.ARTEMIS,"Artemis",ChatColor.GRAY,"Hunt",new String[]{"Nighttime buffs; arrow bonus"},new String[]{"Eternal Hunt","Phantom Moon"},"Eclipse Hunt","Hunting domain and invisibility","Divine Presence: periodic glow");
        add(Godshards.God.CRONUS,"Cronus",ChatColor.DARK_AQUA,"Time",new String[]{"Cooldown reduction; health; attack speed"},new String[]{"Temporal Reversal","Temporal Dominion"},"End of Time","Time domain; no Ascension","Divine Presence: periodic glow");
        add(Godshards.God.CHAOS,"Chaos",ChatColor.DARK_PURPLE,"Primordial void",new String[]{"Primordial Existence: Strength II, Resistance II, Speed II", "+4 hearts; 25% ability damage reduction; 20% cooldown reduction", "Effect duration modifiers; immunity to fall and selected debuffs", "Every tenth melee hit: 5-block void burst"},new String[]{"Black Hole","Collapse"},"END OF REALITY","40-block domain; elemental collapse and divine suppression","Unstable: location reveal, Cronus vulnerability, void particles, no allied healing");
    }
    private static void add(Godshards.God g,String name,ChatColor color,String domain,String[] passive,String[] active,String ultimate,String effect,String curse){INFO.put(g,new Info(name,color,domain,passive,active,ultimate,effect,curse));}
    static void apply(ItemMeta meta,Godshards.God g,Player owner,int favor,int cap){
        Info i=INFO.get(g);meta.setDisplayName(i.color+""+ChatColor.BOLD+i.name+"'s Godshard");
        meta.setCustomModelData(1001+g.ordinal());
        List<String> lore=new ArrayList<>();lore.add(ChatColor.DARK_GRAY+""+ChatColor.ITALIC+i.domain);lore.add("");
        lore.add(ChatColor.GREEN+"PASSIVES");for(String x:i.passive)lore.add(ChatColor.GRAY+"• "+x);
        lore.add("");lore.add(ChatColor.AQUA+"ABILITIES (base)");for(int n=0;n<i.active.length;n++){lore.add(ChatColor.DARK_AQUA+(n==0?"RMB: ":"LMB: ")+ChatColor.WHITE+i.active[n]);}
        
        lore.add("");lore.add(ChatColor.LIGHT_PURPLE+"ULTIMATE — "+i.ultimate);lore.add(ChatColor.GRAY+i.effect);lore.add(ChatColor.DARK_AQUA+"Sneak + RMB to activate");lore.add(ChatColor.DARK_GRAY+(g.primordial()?"10-minute base cooldown":"5-minute base cooldown"));
        if(i.curse!=null){lore.add("");lore.add(ChatColor.RED+"CURSE");lore.add(ChatColor.GRAY+i.curse);}
        lore.add("");if(g==Godshards.God.CHAOS){lore.add(ChatColor.LIGHT_PURPLE+"PRIMORDIAL — No Favor required");}else if(owner!=null){int filled=(int)Math.max(0,Math.min(20,20L*favor/Math.max(1,cap)));lore.add(ChatColor.GOLD+"Favor: "+favor+" / "+cap);lore.add(ChatColor.GREEN+"■".repeat(filled)+ChatColor.DARK_GRAY+"■".repeat(20-filled));lore.add((favor>=cap?ChatColor.GREEN:ChatColor.RED)+"Ultimate: "+(favor>=cap?"Unlocked":"Locked"));}else{lore.add(ChatColor.GRAY+"Collect or recover to activate");}
        if(!g.primordial())lore.add(ChatColor.DARK_AQUA+"Sneak + LMB: Ascension hybrid");lore.add(ChatColor.DARK_GRAY+"/godshard menu • Unique artifact (1 of 1)");meta.setLore(lore);
    }
    static List<String> abilityLines(Godshards.God g){return List.of(INFO.get(g).active);}
    static String ultimate(Godshards.God g){return INFO.get(g).ultimate;}
    static String ultimateEffect(Godshards.God g){return INFO.get(g).effect;}
}
