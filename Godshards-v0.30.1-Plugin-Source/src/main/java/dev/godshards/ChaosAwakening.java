package dev.godshards;

import org.bukkit.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.ItemStack;
import java.util.*;
import static dev.godshards.Godshards.God.*;

/** Main-thread, persisted transaction: invalidate all eight identities in one save before removing items. */
final class ChaosAwakening implements Listener {
 private final Godshards plugin;
 private final List<Godshards.God> originals=List.of(ZEUS,POSEIDON,HADES,HERMES,ARES,DEMETER,APOLLO,ARTEMIS);
 private final List<ItemDisplay> displays=new ArrayList<>();
 private UUID animating; private int age, scan;
 private Location anchor; private double lift; private boolean cinematicTeleport;
 ChaosAwakening(Godshards p){plugin=p;}
 private long now(){return System.currentTimeMillis();}
 private boolean pending(Player p){return p.getUniqueId().toString().equals(plugin.data.getString("chaos.pending"));}
 boolean locked(Player p){return plugin.healthy()&&pending(p)&&!plugin.data.getBoolean("chaos.delivery");}
 void tick(){if(!plugin.healthy()){cleanup();return;} if(plugin.data.contains("chaos.pending")){
   Player p=null;try{p=Bukkit.getPlayer(UUID.fromString(plugin.data.getString("chaos.pending")));}catch(Exception ignored){}
   if(p==null||p.isDead()){cleanup();return;}
   if(plugin.timeFrozen(p))return;
   if(plugin.data.getBoolean("chaos.delivery")){deliver(p);return;}
   if(!p.getUniqueId().equals(animating)){plugin.cleanRevoked(p);cleanup();animating=p.getUniqueId();age=0;prepareLift(p);createDisplays(p);}
   animate(p);return;
  }
  if(age!=0||animating!=null)cleanup();
  if(!plugin.getConfig().getBoolean("chaos.enabled",true)||plugin.data.getBoolean("chaos.awakened")||!plugin.shardState(CHAOS).equals("PENDING"))return;
  if(++scan%20!=0)return;
  for(Player p:Bukkit.getOnlinePlayers())if(!p.isDead()&&!plugin.timeFrozen(p)&&originals.stream().allMatch(g->plugin.holds(p,g))){begin(p);break;}
 }
 private void begin(Player p){plugin.backupState();plugin.data.set("chaos.origin",p.getLocation());plugin.data.set("chaos.pending",p.getUniqueId().toString());plugin.data.set("chaos.delivery",false);plugin.data.set("chaos.awakened",true);plugin.data.set("shards.CHAOS","RECOVERY_REQUIRED");
  for(var g:originals){plugin.data.set("shards."+g,"CONSUMED");plugin.data.set("identities."+g,UUID.randomUUID().toString());plugin.data.set("owners."+g,null);plugin.data.set("former-owner."+g,null);plugin.data.set("drop-entity."+g,null);plugin.data.set("pickup-after."+g,null);}
  if(!plugin.save())return;plugin.cleanRevoked(p);p.closeInventory();p.saveData();p.sendTitle(ChatColor.LIGHT_PURPLE+"THE GODS ARE UNITING", "The age of Olympus is ending",10,80,10);
 }
 // Scripted lift, not a levitation potion: movement is locked, and there are no persistent flight/gravity flags.
 private void prepareLift(Player p){
  p.leaveVehicle();p.closeInventory();Location saved=plugin.data.getLocation("chaos.origin");
  anchor=saved!=null&&Objects.equals(saved.getWorld(),p.getWorld())&&clearAt(saved)?saved:p.getLocation();
  lift=0;double desired=Math.max(0,Math.min(6,plugin.getConfig().getDouble("chaos.awakening.levitation-height",3.0)));
  for(double h=.25;h<=desired;h+=.25){if(!clearAt(anchor.clone().add(0,h,0)))break;lift=h;}
 }
 private boolean clearAt(Location at){World w=at.getWorld();if(w==null||at.getY()<w.getMinHeight()||at.getY()+2>=w.getMaxHeight())return false;
  for(double x:new double[]{-.31,.31})for(double z:new double[]{-.31,.31})for(double y:new double[]{0,.9,1.8}){Location c=at.clone().add(x,y,z);if(!w.isChunkLoaded(c.getBlockX()>>4,c.getBlockZ()>>4)||!c.getBlock().isPassable())return false;}return true;
 }
 boolean scriptedTeleport(){return cinematicTeleport;}
 private void placePlayer(Player p,Location at){if(!clearAt(at))return;Location view=p.getLocation();at.setYaw(view.getYaw());at.setPitch(view.getPitch());cinematicTeleport=true;try{p.setVelocity(new org.bukkit.util.Vector());p.teleport(at,PlayerTeleportEvent.TeleportCause.PLUGIN);p.setFallDistance(0);}finally{cinematicTeleport=false;}}
 private static double smooth(double v){v=Math.max(0,Math.min(1,v));return v*v*(3-2*v);}
 private void createDisplays(Player p){for(var g:originals){ItemStack visual=plugin.item(g);var m=visual.getItemMeta();m.getPersistentDataContainer().remove(new NamespacedKey(plugin,"shard"));m.getPersistentDataContainer().remove(new NamespacedKey(plugin,"identity"));visual.setItemMeta(m);ItemDisplay d=p.getWorld().spawn(p.getLocation().add(0,1,0),ItemDisplay.class);d.setItemStack(visual);d.setPersistent(false);d.setInvulnerable(true);d.setTeleportDuration(1);displays.add(d);}}
 private int durationTicks(){return Math.max(5,Math.min(60,plugin.getConfig().getInt("chaos.awakening.duration-seconds",15)))*20;}
 long remainingSeconds(Player p){if(!locked(p))return 0;return DurationTimer.fromTicks(durationTicks()-(p.getUniqueId().equals(animating)?age:0));}
 private void animate(Player p){int total=durationTicks();double progress=(double)age/total;double height=lift*smooth(progress/.30)*smooth((1-progress)/.17);if(anchor!=null)placePlayer(p,anchor.clone().add(0,height,0));Location origin=p.getLocation();for(int i=0;i<displays.size();i++){double angle=i*Math.PI/4+age*(.04+.15*progress);double radius=progress<.15?2.8*progress/.15:progress<.65?2.8:2.8*Math.max(0,(1-progress)/.35);double y=1.1+(progress>.55?4*(progress-.55)/.45:0);Location at=origin.clone().add(Math.cos(angle)*radius,y,Math.sin(angle)*radius);var d=displays.get(i);if(d.isValid()){d.setRotation((float)Math.toDegrees(angle),0);d.teleport(at);}if(age%4==0)origin.getWorld().spawnParticle(i%2==0?Particle.END_ROD:Particle.PORTAL,at,3,.12,.12,.12,.02);}
  if(++age>=total){cleanup();plugin.data.set("chaos.delivery",true);plugin.data.set("shards.CHAOS","HELD");plugin.data.set("owners.CHAOS",p.getUniqueId().toString());if(plugin.save())deliver(p);}
 }
 private void deliver(Player p){plugin.cleanRevoked(p);if(!plugin.holds(p,CHAOS)){int slot=p.getInventory().firstEmpty();if(slot<0){if(age++%100==0)p.sendMessage("Free a slot to receive Chaos.");return;}p.getInventory().setItem(slot,plugin.item(CHAOS));}p.saveData();plugin.data.set("chaos.pending",null);plugin.data.set("chaos.origin",null);plugin.data.set("chaos.delivery",null);plugin.data.set("chaos.next-announcement",now()+1800000);if(!plugin.save())return;plugin.refreshLore(p);p.getWorld().spawnParticle(Particle.PORTAL,p.getLocation().add(0,1,0),150,2,2,2,.6);p.getWorld().playSound(p.getLocation(),Sound.ENTITY_LIGHTNING_BOLT_THUNDER,1,1);for(Player q:Bukkit.getOnlinePlayers())q.sendTitle(ChatColor.DARK_PURPLE+"CHAOS HAS AWAKENED",ChatColor.LIGHT_PURPLE+"The age of Olympus has ended",10,100,20);Bukkit.broadcastMessage(ChatColor.LIGHT_PURPLE+"CHAOS HAS AWAKENED — "+p.getName()+" has united the eight gods.");cleanup();}
 void cleanup(){for(var d:displays)d.remove();displays.clear();if(animating!=null&&anchor!=null){Player p=Bukkit.getPlayer(animating);if(p!=null&&!p.isDead()){placePlayer(p,anchor.clone());p.setFallDistance(0);p.saveData();}}animating=null;anchor=null;lift=0;age=0;}
 @EventHandler(priority=EventPriority.HIGHEST) public void move(PlayerMoveEvent e){if(!cinematicTeleport&&locked(e.getPlayer())&&e.getTo()!=null&&(!Objects.equals(e.getFrom().getWorld(),e.getTo().getWorld())||e.getFrom().distanceSquared(e.getTo())>0)){Location fixed=e.getFrom().clone();fixed.setYaw(e.getTo().getYaw());fixed.setPitch(e.getTo().getPitch());e.setTo(fixed);}}
 @EventHandler(priority=EventPriority.HIGHEST) public void teleport(PlayerTeleportEvent e){if(!cinematicTeleport&&locked(e.getPlayer()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST) public void damage(EntityDamageEvent e){if(e.getEntity() instanceof Player p&&locked(p))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST) public void attack(EntityDamageByEntityEvent e){if(e.getDamager() instanceof Player p&&locked(p))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void click(InventoryClickEvent e){if(e.getWhoClicked() instanceof Player p&&locked(p))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void drop(PlayerDropItemEvent e){if(locked(e.getPlayer()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void interact(PlayerInteractEvent e){if(locked(e.getPlayer()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void drag(InventoryDragEvent e){if(e.getWhoClicked() instanceof Player p&&locked(p))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void pickup(EntityPickupItemEvent e){if(e.getEntity() instanceof Player p&&locked(p))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void swap(PlayerSwapHandItemsEvent e){if(locked(e.getPlayer()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void interactEntity(PlayerInteractEntityEvent e){if(locked(e.getPlayer()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void breakBlock(org.bukkit.event.block.BlockBreakEvent e){if(locked(e.getPlayer()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void placeBlock(org.bukkit.event.block.BlockPlaceEvent e){if(locked(e.getPlayer()))e.setCancelled(true);}
 @EventHandler public void quit(PlayerQuitEvent e){if(pending(e.getPlayer()))cleanup();}
 void reset(CommandSender s,String[] a){if(!plugin.canSeasonReset(s)||!plugin.healthy()){s.sendMessage("Reset unavailable.");return;}if(!Godshards.commandLength(a,2)||!Set.of("chaos","all").contains(a[1].toLowerCase(Locale.ROOT))){s.sendMessage("/godshard reset chaos|all");return;}String type=a[1].toLowerCase(Locale.ROOT);boolean all=type.equals("all");if(!plugin.resetBackup()){s.sendMessage("Reset aborted: backup failed.");return;}cleanup();List<Godshards.God> reset=new ArrayList<>(originals);reset.add(CHAOS);if(all)reset.add(CRONUS);
  // Capture loaded placed copies and drops before invalidating identifiers.
  List<Item> drops=new ArrayList<>();for(World w:Bukkit.getWorlds())for(Item item:w.getEntitiesByClass(Item.class))if(reset.contains(plugin.tagged(item.getItemStack())))drops.add(item);
  Map<org.bukkit.inventory.Inventory,List<Integer>> containers=new HashMap<>();for(var g:reset){String at="placed-at."+g;World w=Bukkit.getWorld(plugin.data.getString(at+".world",""));int x=plugin.data.getInt(at+".x"),y=plugin.data.getInt(at+".y"),z=plugin.data.getInt(at+".z");if(w!=null&&y>=w.getMinHeight()&&y<w.getMaxHeight()&&w.isChunkLoaded(x>>4,z>>4)&&w.getBlockAt(x,y,z).getState() instanceof org.bukkit.block.Container c){var inv=c.getInventory();for(int i=0;i<inv.getSize();i++)if(reset.contains(plugin.tagged(inv.getItem(i))))containers.computeIfAbsent(inv,k->new ArrayList<>()).add(i);}}
  for(var g:reset){plugin.data.set("identities."+g,UUID.randomUUID().toString());plugin.data.set("shards."+g,"PENDING");for(String k:List.of("owners","former-owner","drop-entity","pickup-after","placed-at","wrath"))plugin.data.set(k+"."+g,null);plugin.data.set("cooldowns.shard."+g,null);}
  plugin.data.set("chaos",null);if(all){for(String k:List.of("favor","activity","quests","ascension","cooldowns","kills","selected","wrath-player","presence","sunrise","egg","dragon-world"))plugin.data.set(k,null);}else{var cd=plugin.data.getConfigurationSection("cooldowns");if(cd!=null)for(String k:cd.getKeys(false)){if(k.equals("shard")||k.equals("lock"))continue;var sub=cd.getConfigurationSection(k);if(sub!=null)for(String id:new ArrayList<>(sub.getKeys(false)))if(!id.equals("ultimate_CRONUS")&&!id.equals("temporal_reversal")&&!id.equals("temporal_dominion"))sub.set(id,null);}}
  if(!plugin.save())return;plugin.resetEffects(all);for(var item:drops)item.remove();containers.forEach((inv,slots)->slots.forEach(i->inv.setItem(i,null)));for(Player p:Bukkit.getOnlinePlayers()){plugin.cleanRevoked(p);p.saveData();}plugin.placePending();Bukkit.broadcastMessage(ChatColor.GOLD+"Godshards "+type+" reset by "+s.getName()+". The original gods are available again.");if(all)s.sendMessage("If the original dragon egg is already gone, use the admin self-grant to restore Cronus for the new season.");
 }
}
