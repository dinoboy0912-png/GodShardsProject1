package dev.godshards;

import org.bukkit.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemStack;
import java.util.*;

final class Progression implements Listener {
    private final Godshards plugin;
    private final Map<UUID,Long> lastTravel = new HashMap<>();
    Progression(Godshards plugin){this.plugin=plugin;Bukkit.getScheduler().runTaskTimer(plugin,this::showAltars,20,40);}
    private final Map<String,TextDisplay> labels=new HashMap<>();
    private Material core(){Material m=Material.matchMaterial(plugin.getConfig().getString("altars.core-material","LODESTONE"));return m!=null&&m.isBlock()&&m.isSolid()?m:Material.LODESTONE;}
    private boolean validCore(World w,int x,int y,int z){return y>=w.getMinHeight()&&y<w.getMaxHeight()&&w.isChunkLoaded(x>>4,z>>4)&&w.getBlockAt(x,y,z).getType()==core();}
    void cleanup(){labels.values().forEach(Entity::remove);labels.clear();}
    private void showAltars(){
        var section=plugin.data.getConfigurationSection("altars");Set<String> visible=new HashSet<>();
        if(section!=null&&plugin.healthy())for(String k:section.getKeys(false)){String b="altars."+k;World w=Bukkit.getWorld(plugin.data.getString(b+".world",""));if(w==null)continue;
            int x=plugin.data.getInt(b+".x"),y=plugin.data.getInt(b+".y"),z=plugin.data.getInt(b+".z");if(!validCore(w,x,y,z))continue;
            Location l=new Location(w,x+.5,y+1.25,z+.5);if(plugin.getConfig().getBoolean("altars.show-particles",true))w.spawnParticle(Particle.END_ROD,l,8,.35,.5,.35,.01);
            if(!plugin.getConfig().getBoolean("altars.show-label",true))continue;
            // Only display near players and never force-load chunks.
            if(w.getPlayers().stream().noneMatch(p->p.getLocation().distanceSquared(l)<=32*32))continue;
            visible.add(k);TextDisplay old=labels.get(k);Location at=l.clone().add(0,.65,0);
            if(old!=null&&old.isValid()&&old.getWorld()==w&&old.getLocation().distanceSquared(at)<.01)continue;
            if(old!=null)old.remove();
            TextDisplay label=w.spawn(at,TextDisplay.class,t->{t.setPersistent(false);t.setBillboard(Display.Billboard.CENTER);t.setText(ChatColor.GOLD+"Divine Altar\n"+ChatColor.YELLOW+k);t.setSeeThrough(false);t.setShadowed(true);});labels.put(k,label);
        }
        labels.entrySet().removeIf(e->{if(visible.contains(e.getKey()))return false;e.getValue().remove();return true;});
    }
    private static final int[] REWARDS={25,50,100};
    private static final int[] GOALS={10,25,50};
    private String base(Player p,Godshards.God g){return "quests."+p.getUniqueId()+"."+g;}
    private Godshards.God god(String name){try{return Godshards.God.valueOf(name.toUpperCase(Locale.ROOT));}catch(IllegalArgumentException e){return null;}}
    private boolean admin(CommandSender s){return s.hasPermission("godshards.admin.altar");}
    boolean command(CommandSender s,String[] a){
        if(a.length==0)return false;
        if(a[0].equalsIgnoreCase("altar")){
            if(!admin(s)){s.sendMessage("No permission.");return true;}
            if(a.length!=3||!a[2].matches("[A-Za-z0-9_-]{1,32}")){s.sendMessage("/godshard altar create|remove <name>");return true;}
            String path="altars."+a[2];
            if(!plugin.healthy())return true;
            if(a[1].equalsIgnoreCase("remove")){plugin.data.set(path,null);if(plugin.save()){TextDisplay label=labels.remove(a[2]);if(label!=null)label.remove();s.sendMessage("Altar unregistered; block left intact.");}}
            else if(a[1].equalsIgnoreCase("create")&&s instanceof Player p){var block=p.getTargetBlockExact(5);if(block==null||block.getType()!=core()){s.sendMessage("Look directly at a "+core()+" altar block within 5 blocks.");return true;}Location l=block.getLocation();plugin.data.set(path+".world",l.getWorld().getName());plugin.data.set(path+".x",l.getBlockX());plugin.data.set(path+".y",l.getBlockY());plugin.data.set(path+".z",l.getBlockZ());if(plugin.save())s.sendMessage("Physical altar registered. Offerings require the core block to remain in place.");}
            return true;
        }
        if(!(s instanceof Player p))return false;
        if(a[0].equalsIgnoreCase("offer")){
            if(!p.hasPermission("godshards.offer")||!plugin.healthy())return true;
            Godshards.God g=a.length==2?god(a[1]):null;
            if(g==null||!plugin.holds(p,g)||plugin.favor(p,g)>=plugin.cap(g)){p.sendMessage("Select a held god below its Favor cap: /godshard offer <god>");return true;}
            if(!nearAltar(p)){p.sendMessage("Visit a registered divine altar with its core block intact.");return true;}
            ItemStack item=p.getInventory().getItemInMainHand();
            if(!Set.of(Material.DIAMOND_BLOCK,Material.NETHERITE_INGOT,Material.ENCHANTED_GOLDEN_APPLE).contains(item.getType())){p.sendMessage("Hold 5 diamond blocks, 1 netherite ingot, or 1 enchanted golden apple.");return true;}
            int before=item.getAmount();int cost=item.getType()==Material.DIAMOND_BLOCK?5:1;if(before<cost){p.sendMessage("This offering requires "+cost+" items in your main hand.");return true;}item.setAmount(before-cost);plugin.reward(p,g,25);if(!plugin.healthy()){item.setAmount(before);p.getInventory().setItemInMainHand(item);p.sendMessage("Offering failed: state storage unavailable.");}return true;
        }
        if(!a[0].equalsIgnoreCase("quests"))return false;
        if(!p.hasPermission("godshards.quests")||!plugin.healthy())return true;
        Godshards.God g=a.length>=2?god(a[1]):null;
        if(g==Godshards.God.CHAOS||g==null||!plugin.holds(p,g)){p.sendMessage("/godshard quests <held god> [1|2|3]");return true;}
        String b=base(p,g);int active=plugin.data.getInt(b+".active",-1);
        if(a.length==2){p.sendMessage("Mob quests require naturally spawned monsters in Survival.");for(int i=0;i<3;i++)p.sendMessage((i+1)+": "+displayDescription(p,g,i)+" x"+GOALS[i]+" ("+REWARDS[i]+" Favor)");if(active>=0&&active<3)p.sendMessage("Active: "+plugin.data.getInt(b+".progress")+"/"+GOALS[active]);return true;}
        if(active>=0){p.sendMessage("Finish your active quest first.");return true;}
        try{int i=Integer.parseInt(a[2])-1;if(i<0||i>2)return true;plugin.data.set(b+".active",i);plugin.data.set(b+".variant-version",1);plugin.data.set(b+".progress",0);if(plugin.save())p.sendMessage("Quest selected: "+description(g,i)+" (0/"+GOALS[i]+")");}catch(NumberFormatException ignored){}return true;
    }
    @EventHandler public void quit(org.bukkit.event.player.PlayerQuitEvent e){lastTravel.remove(e.getPlayer().getUniqueId());}
    private boolean nearAltar(Player p){var section=plugin.data.getConfigurationSection("altars");if(section==null)return false;for(String k:section.getKeys(false)){String b="altars."+k;if(!p.getWorld().getName().equals(plugin.data.getString(b+".world")))continue;Location l=new Location(p.getWorld(),plugin.data.getInt(b+".x")+.5,plugin.data.getInt(b+".y")+.5,plugin.data.getInt(b+".z")+.5);if(l.distanceSquared(p.getLocation())<=25&&validCore(p.getWorld(),l.getBlockX(),l.getBlockY(),l.getBlockZ()))return true;}return false;}
    String description(Godshards.God g){return switch(g){case ZEUS->"Defeat monsters during thunderstorms";case POSEIDON->"Defeat monsters while swimming";case HADES->"Defeat monsters below Y=0";case HERMES->"Travel on foot (one point per second)";case ARES->"Defeat monsters";case DEMETER->"Harvest mature crops";case APOLLO->"Defeat undead during daytime";case ARTEMIS->"Defeat monsters with a bow";case CRONUS->"Defeat monsters";case CHAOS->"No Favor quests";};}
    String description(Godshards.God g,int i){if(i==0)return description(g);return switch(g){
        case ZEUS -> i==1?"Defeat monsters outdoors in rain":"Defeat monsters outdoors during thunder";
        case POSEIDON -> i==1?"Defeat drowned while swimming":"Defeat monsters with eyes underwater";
        case HADES -> i==1?"Defeat undead below Y=0":"Defeat monsters in the Nether";
        case HERMES -> i==1?"Sprint on foot (one point per second)":"Travel on foot in forests (one point per second)";
        case ARES -> i==1?"Defeat monsters with melee attacks":"Defeat monsters while below half health";
        case DEMETER -> i==1?"Harvest mature wheat":"Harvest mature carrots or potatoes";
        case APOLLO -> i==1?"Defeat skeletons during daytime":"Defeat zombies during daytime outdoors";
        case ARTEMIS -> i==1?"Defeat monsters with long-range arrows (12+ blocks)":"Defeat skeletons with arrows";
        case CHAOS -> "No Favor quests";
        case CRONUS -> i==1?"Defeat monsters at night":"Defeat monsters affected by Slowness";
    };}
    String displayDescription(Player p,Godshards.God g,int i){return active(p,g)==i&&plugin.data.getInt(base(p,g)+".variant-version")==0?description(g):description(g,i);}
    private int variant(Player p,Godshards.God g){return plugin.data.getInt(base(p,g)+".variant-version")==0?0:Math.max(0,active(p,g));}
    int active(Player p,Godshards.God g){return plugin.data.getInt(base(p,g)+".active",-1);}
    int progress(Player p,Godshards.God g){return plugin.data.getInt(base(p,g)+".progress");}
    int goal(int i){return GOALS[i];}
    int reward(int i){return REWARDS[i];}
    private void advance(Player p,Godshards.God g,int amount){if(!plugin.healthy()||!plugin.holds(p,g))return;String b=base(p,g);int i=plugin.data.getInt(b+".active",-1);if(i<0||i>2)return;int n=plugin.data.getInt(b+".progress")+amount;if(n>=GOALS[i]){plugin.data.set(b+".active",-1);plugin.data.set(b+".progress",0);plugin.reward(p,g,REWARDS[i]);if(plugin.healthy())p.sendMessage("Quest complete: "+g);}else{plugin.data.set(b+".progress",n);if(plugin.save())p.sendMessage(ChatColor.AQUA.toString()+g+" quest: "+n+"/"+GOALS[i]);}}
    @EventHandler(ignoreCancelled=true,priority=EventPriority.MONITOR) public void spawned(CreatureSpawnEvent e){
        if(Set.of("SPAWNER","SPAWNER_EGG","DISPENSE_EGG","CUSTOM","COMMAND","TRIAL_SPAWNER").contains(e.getSpawnReason().name()))e.getEntity().addScoreboardTag("godshard_quest_ineligible");
    }
    @EventHandler public void kill(EntityDeathEvent e){Player p=e.getEntity().getKiller();LivingEntity mob=e.getEntity();if(p==null||p.getGameMode()!=GameMode.SURVIVAL||!(mob instanceof Monster)||mob.getScoreboardTags().stream().anyMatch(t->t.toLowerCase(Locale.ROOT).contains("godshard")))return;
        boolean outside=p.getLocation().getBlockY()>=p.getWorld().getHighestBlockYAt(p.getLocation());
        boolean day=p.getWorld().getTime()<12000, arrow=mob.getLastDamageCause() instanceof org.bukkit.event.entity.EntityDamageByEntityEvent hit&&hit.getDamager() instanceof Arrow;
        boolean melee=mob.getLastDamageCause() instanceof org.bukkit.event.entity.EntityDamageByEntityEvent hit&&hit.getDamager() instanceof Player;
        for(var g:Godshards.God.values()){if(active(p,g)<0||!plugin.holds(p,g))continue;int v=variant(p,g);boolean counts=switch(g){
         case ZEUS -> v==0?p.getWorld().isThundering():outside&&(v==1?p.getWorld().hasStorm():p.getWorld().isThundering());
         case POSEIDON -> v==0?p.isSwimming():v==1?p.isSwimming()&&mob instanceof Drowned:p.getEyeLocation().getBlock().getType()==Material.WATER;
         case HADES -> v==0?p.getLocation().getY()<0:v==1?p.getLocation().getY()<0&&Tag.ENTITY_TYPES_UNDEAD.isTagged(mob.getType()):p.getWorld().getEnvironment()==World.Environment.NETHER;
         case ARES -> v==0|| (v==1?melee:p.getHealth()<p.getMaxHealth()*.5);
         case APOLLO -> day&&(v==0?mob instanceof Zombie||mob instanceof Skeleton:v==1?mob instanceof Skeleton:mob instanceof Zombie&&outside);
         case ARTEMIS -> arrow&&(v==0|| (v==1?p.getWorld()==mob.getWorld()&&p.getLocation().distanceSquared(mob.getLocation())>=144:mob instanceof Skeleton));
         case CHAOS -> false;
         case CRONUS -> v==0||(v==1?!day:mob.hasPotionEffect(org.bukkit.potion.PotionEffectType.SLOWNESS));
         default -> false;
        };if(counts)advance(p,g,1);}
    }
    @EventHandler(ignoreCancelled=true,priority=EventPriority.MONITOR) public void harvest(BlockBreakEvent e){if(e.getPlayer().getGameMode()!=GameMode.SURVIVAL)return;if(e.getBlock().getBlockData() instanceof org.bukkit.block.data.Ageable age&&age.getAge()==age.getMaximumAge()&&Set.of(Material.WHEAT,Material.CARROTS,Material.POTATOES,Material.BEETROOTS).contains(e.getBlock().getType())){int v=variant(e.getPlayer(),Godshards.God.DEMETER);Material crop=e.getBlock().getType();if(v==0||v==1&&crop==Material.WHEAT||v==2&&(crop==Material.CARROTS||crop==Material.POTATOES))advance(e.getPlayer(),Godshards.God.DEMETER,1);}}
    @EventHandler(ignoreCancelled=true,priority=EventPriority.MONITOR) public void move(PlayerMoveEvent e){if(e.getPlayer().getGameMode()!=GameMode.SURVIVAL||e instanceof org.bukkit.event.player.PlayerTeleportEvent||e.getTo()==null||e.getFrom().getWorld()!=e.getTo().getWorld()||e.getPlayer().isFlying()||e.getPlayer().isInsideVehicle())return;if(!plugin.holds(e.getPlayer(),Godshards.God.HERMES)||plugin.data.getInt(base(e.getPlayer(),Godshards.God.HERMES)+".active",-1)<0)return; if(e.getFrom().getBlockX()!=e.getTo().getBlockX()||e.getFrom().getBlockZ()!=e.getTo().getBlockZ()){int v=variant(e.getPlayer(),Godshards.God.HERMES);if(v==1&&!e.getPlayer().isSprinting()||v==2&&!e.getTo().getBlock().getBiome().toString().toLowerCase(Locale.ROOT).contains("forest"))return;long now=System.currentTimeMillis();UUID id=e.getPlayer().getUniqueId();if(now-lastTravel.getOrDefault(id,0L)<1000)return;lastTravel.put(id,now);advance(e.getPlayer(),Godshards.God.HERMES,1);}}
}
