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
        add(Godshards.God.ZEUS,"Zeus",ChatColor.YELLOW,"Thunder",new String[]{"Stormborn: Strength I in thunder; II at max Favor","Static Charge: every 5th melee hit adds 1 heart; 2 at max","Immune to lightning damage"},new String[]{"Thunderbolt","Stormcaller"},"Thunderfall","Lightning landing blast","Divine Presence: periodic glow");
        add(Godshards.God.POSEIDON,"Poseidon",ChatColor.AQUA,"Sea",new String[]{"Oceanborn: Water Breathing and Dolphin’s Grace","At max Favor: Haste III while in water","Ocean Blessing: heal 1 heart every 5s in water; 3s at max","Rainwalker: Speed I in exposed rain; II at max"},new String[]{"Ocean’s Grasp","Flood"},"Wrath of Seven Seas","Whirlpool and resistance","Divine Presence: periodic glow");
        add(Godshards.God.HADES,"Hades",ChatColor.DARK_PURPLE,"Underworld",new String[]{"Underworld Born: Fire Resistance and Night Vision","In Nether: Strength I and Speed I; II at max","At max Favor: Resistance I in Nether","Soul Harvest: every 5th melee hit heals 1 heart; 2 at max"},new String[]{"Death’s Domain","Soul Exchange"},"Death’s Judgment","Weakens enemy healing","Divine Presence: periodic glow");
        add(Godshards.God.HERMES,"Hermes",ChatColor.WHITE,"Travel",new String[]{"Divine Speed: Speed I; II at max Favor","Rapid Strikes: +10% attack speed; +20% at max","Limitless Stamina: sprinting uses no exhaustion","At max: jumping and swimming also use no exhaustion"},new String[]{"Windstep","Afterimage"},"Divine Acceleration","Speed and lightning bonus hits","Divine Presence: periodic glow");
        add(Godshards.God.ARES,"Ares",ChatColor.RED,"War",new String[]{"Warborn: Strength I; II at max Favor"},new String[]{"Disarm","Rage Mode"},"Battlefield of Olympus","Weakness and resistance","Divine Presence: periodic glow");
        add(Godshards.God.DEMETER,"Demeter",ChatColor.GREEN,"Harvest",new String[]{"Nature Blessing: Regeneration I; II at max Favor","Forest Guardian: Resistance I in forest biomes; II at max"},new String[]{"Entanglement","Thorn Barrier"},"Toxic Paradise","Poison and allied regeneration","Divine Presence: periodic glow");
        add(Godshards.God.APOLLO,"Apollo",ChatColor.GOLD,"Sunlight",new String[]{"Radiant Protection: Resistance I by day; II at max Favor","Solar Vitality: +1 heart by day; +2 at max","Divine Medicine: +15% healing; +30% at max (daytime)","Solar Energy: every 5th melee hit adds 1 heart; 2 at max"},new String[]{"Divine Sunrise","Heavenly Arrow"},"Sun God’s Wrath","Radiant damage and healing","Divine Presence: periodic glow");
        add(Godshards.God.ARTEMIS,"Artemis",ChatColor.GRAY,"Hunt",new String[]{"Moonborn: Strength, Speed, Resistance I at night","At max Favor: all three become II","Night Vision at night; +1 heart, +2 at max","Precision Strike: every 5th arrow adds 1 heart; 2 at max"},new String[]{"Eternal Hunt","Phantom Moon"},"Eclipse Hunt","Hunting domain and invisibility","Divine Presence: periodic glow");
        add(Godshards.God.CRONUS,"Cronus",ChatColor.DARK_AQUA,"Time",new String[]{"Temporal Authority: reduced ability cooldowns and damage","Incoming ability reduction: 10%; 20% at max Favor","Eternal Titan: +2 hearts; +4 at max","Attack speed +15%; +30% at max","In End: Speed and Resistance I; II at max","Slowness immunity; Mining Fatigue immunity at max","Every 5th melee: Slowness II for 3s; III for 5s at max"},new String[]{"Temporal Reversal","Temporal Dominion"},"End of Time","45s: freezes all other online players; local damage; no Ascension","Divine Presence: periodic glow");
        add(Godshards.God.CHAOS,"Chaos",ChatColor.DARK_PURPLE,"Primordial void",new String[]{"Primordial Existence: Strength II, Resistance II, Speed II", "+4 hearts; 20% cooldown reduction", "Night Vision, Fire Resistance; immune to fall damage", "Immune to Slowness, Weakness, Blindness and Darkness", "Ordinary positive potion durations +50%; negative -50%", "Every 10th melee hit: 2 hearts in a 5-block void burst"},new String[]{"Black Hole","Collapse"},"END OF REALITY","40-block domain, 45s; divine suppression, eight ultimate phases, meteors, dual beams, Final Judgment","Unstable: location reveal, Cronus vulnerability, void particles, 10s post-ultimate resistance loss, no allied healing");
    }
    static ChatColor color(Godshards.God g){return INFO.get(g).color();}
    private static void add(Godshards.God g,String name,ChatColor color,String domain,String[] passive,String[] active,String ultimate,String effect,String curse){INFO.put(g,new Info(name,color,domain,passive,active,ultimate,effect,curse));}
    static void apply(ItemMeta meta,Godshards.God g,Player owner,int favor,int cap){
        Info i=INFO.get(g);meta.setDisplayName(i.color+""+ChatColor.BOLD+i.name+"'s Godshard");
        ShardModels.apply(meta,g);
        List<String> lore=new ArrayList<>();lore.add(ChatColor.DARK_GRAY+""+ChatColor.ITALIC+i.domain);lore.add("");
        lore.add(ChatColor.GREEN+"PASSIVES");for(String x:i.passive)lore.add(ChatColor.GRAY+"• "+x);
        lore.add("");lore.add(ChatColor.GOLD+"EQUIPMENT MASTERY");for(String line:WeaponMastery.description(g))lore.add(ChatColor.GRAY+line);
        lore.add("");lore.add(ChatColor.AQUA+"ABILITIES (base)");for(int n=0;n<i.active.length;n++){lore.add(ChatColor.DARK_AQUA+(n==0?"RMB: ":"LMB: ")+ChatColor.WHITE+i.active[n]);}
        
        lore.add("");lore.add(ChatColor.LIGHT_PURPLE+"ULTIMATE — "+i.ultimate);lore.add(ChatColor.GRAY+i.effect);lore.add(ChatColor.DARK_AQUA+"Sneak + RMB to activate");lore.add(ChatColor.DARK_GRAY+(g.primordial()?"10-minute base cooldown":"5-minute base cooldown"));
        if(i.curse!=null){lore.add("");lore.add(ChatColor.RED+"CURSE");lore.add(ChatColor.GRAY+i.curse);}
        lore.add("");if(g==Godshards.God.CHAOS){lore.add(ChatColor.LIGHT_PURPLE+"PRIMORDIAL — No Favor required");}else if(owner!=null){int filled=(int)Math.max(0,Math.min(20,20L*favor/Math.max(1,cap)));lore.add(ChatColor.GOLD+"Favor: "+favor+" / "+cap);lore.add(ChatColor.GREEN+"■".repeat(filled)+ChatColor.DARK_GRAY+"■".repeat(20-filled));lore.add((favor>=cap?ChatColor.GREEN:ChatColor.RED)+"Ultimate: "+(favor>=cap?"Unlocked":"Locked"));}else{lore.add(ChatColor.GRAY+"Collect or recover to activate");}
        if(!g.primordial())lore.add(ChatColor.DARK_AQUA+"Sneak + LMB: Ascension hybrid");lore.add(ChatColor.DARK_GRAY+"/abilities • Unique artifact (1 of 1)");meta.setLore(lore);
    }
    static List<String> passiveLines(Godshards.God g){return List.of(INFO.get(g).passive);}
    static List<String> abilityLines(Godshards.God g){return List.of(INFO.get(g).active);}
    static String ultimate(Godshards.God g){return INFO.get(g).ultimate;}
    static String ultimateEffect(Godshards.God g){return INFO.get(g).effect;}
}
