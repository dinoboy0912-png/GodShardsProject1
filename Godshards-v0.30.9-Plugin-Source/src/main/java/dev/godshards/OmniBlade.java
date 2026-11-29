package dev.godshards;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.*;
import org.bukkit.util.Vector;

/** Server-authoritative single relic. All effects apply only with the authentic main-hand blade. */
final class OmniBlade implements Listener {
 private final Godshards plugin; private final NamespacedKey key;
 private final Map<UUID,Integer> hits=new HashMap<>();
 private final Map<UUID,Long> severed=new HashMap<>(), activeSevered=new HashMap<>(), smashSafe=new HashMap<>();
 private record Hit(UUID attacker,long time){}
 private final Map<UUID,Hit> lastHit=new HashMap<>();
 private final Set<PlayerDeathEvent> omniKills=Collections.newSetFromMap(new WeakHashMap<>());
 boolean wasOmniKill(PlayerDeathEvent e){return omniKills.remove(e);}
 private final Map<UUID,Double> shock=new HashMap<>();
 private final Map<EntityDamageByEntityEvent,Double> pendingSmashes=new WeakHashMap<>();
 private static final Map<String,Integer> ENCHANTS=Map.ofEntries(Map.entry("sharpness",8),Map.entry("smite",5),Map.entry("bane_of_arthropods",5),Map.entry("sweeping_edge",3),Map.entry("fire_aspect",2),Map.entry("looting",3),Map.entry("knockback",2),Map.entry("unbreaking",3),Map.entry("mending",1),Map.entry("density",3),Map.entry("wind_burst",1));
 OmniBlade(Godshards p){plugin=p;key=new NamespacedKey(p,"omniblade");}
 boolean tagged(ItemStack i){return i!=null&&i.hasItemMeta()&&i.getItemMeta().getPersistentDataContainer().has(key,PersistentDataType.STRING);}
 boolean authentic(ItemStack i){return tagged(i)&&(i.getType()==Material.NETHERITE_SWORD||i.getType()==Material.MACE)&&plugin.data.contains("omni.id")&&Objects.equals(plugin.data.getString("omni.id"),i.getItemMeta().getPersistentDataContainer().get(key,PersistentDataType.STRING));}
 boolean possesses(Player p){return plugin.healthy()&&p.getUniqueId().toString().equals(plugin.data.getString("omni.owner"));}
 boolean active(Player p){return possesses(p)&&!p.isDead()&&plugin.combatEnabled(p.getWorld())&&authentic(p.getInventory().getItemInMainHand())&&!hasShard(p);}
 boolean severed(Player p){return severed.getOrDefault(p.getUniqueId(),0L)>System.currentTimeMillis();}
 boolean hasShard(Player p){for(var g:Godshards.God.values())if(plugin.holds(p,g))return true;return false;}
 private int essence(){return Essence.cap(plugin.data.getInt("omni.essence"));}
 boolean activeSevered(Player p){return activeSevered.getOrDefault(p.getUniqueId(),0L)>System.currentTimeMillis();}
 double resistance(Player p){return active(p)?.30:0;}
 private Enchantment density(){return Enchantment.DENSITY;}
 private void polish(ItemStack i){if(i.getType()!=Material.MACE)i.setType(Material.MACE);ItemMeta m=i.getItemMeta();m.setDisplayName(ChatColor.RED+"OmniBlade"+ChatColor.DARK_RED+" — The GodSlayer");m.setCustomModelData(1011);m.setEnchantmentGlintOverride(false);m.setUnbreakable(true);m.getPersistentDataContainer().set(key,PersistentDataType.STRING,plugin.data.getString("omni.id"));
  m.removeAttributeModifier(org.bukkit.attribute.Attribute.ATTACK_DAMAGE);m.removeAttributeModifier(org.bukkit.attribute.Attribute.ATTACK_SPEED);
  m.addAttributeModifier(org.bukkit.attribute.Attribute.ATTACK_DAMAGE,new org.bukkit.attribute.AttributeModifier(NamespacedKey.minecraft("base_attack_damage"),7,org.bukkit.attribute.AttributeModifier.Operation.ADD_NUMBER,EquipmentSlotGroup.MAINHAND));
  m.addAttributeModifier(org.bukkit.attribute.Attribute.ATTACK_SPEED,new org.bukkit.attribute.AttributeModifier(NamespacedKey.minecraft("base_attack_speed"),-2.4,org.bukkit.attribute.AttributeModifier.Operation.ADD_NUMBER,EquipmentSlotGroup.MAINHAND));
  for(var en:new HashMap<>(m.getEnchants()).entrySet()){int cap=ENCHANTS.getOrDefault(en.getKey().getKey().getKey(),0);if(cap==0)m.removeEnchant(en.getKey());else if(en.getValue()>cap)m.addEnchant(en.getKey(),cap,true);}
  int n=essence(),b=Essence.percent(n);m.addEnchant(density(),Essence.density(n),true);m.removeEnchant(Enchantment.SMITE);m.removeEnchant(Enchantment.BANE_OF_ARTHROPODS);m.addEnchant(Enchantment.SHARPNESS,Essence.sharpness(n),true);if(Essence.windBurst(n)>0)m.addEnchant(Enchantment.WIND_BURST,1,true);else m.removeEnchant(Enchantment.WIND_BURST);
  m.setLore(List.of(ChatColor.GOLD+"MYTHIC • UNIQUE",ChatColor.RED+"Divine Essence: "+n+" / 2000 — "+Essence.name(n),ChatColor.GREEN+"+"+b+"% divine damage | "+30+"% divine resistance",ChatColor.LIGHT_PURPLE+"Divine Annihilation",ChatColor.GRAY+"Every 5th hit: suppress divine passives for 10s",ChatColor.GRAY+"Immune to time freeze and divine suppression",ChatColor.LIGHT_PURPLE+"GodSlayer",ChatColor.GRAY+"Smash: 3 hearts true damage to gods within 6 blocks",ChatColor.GRAY+"Shields disabled +5s; +25% damage below 25% HP",ChatColor.GRAY+"Strength II / Speed II near hostile gods (20 blocks)",ChatColor.GRAY+"Immune to divine negative potion effects",ChatColor.DARK_RED+"Forsaken",ChatColor.GRAY+"No shards, divine healing or allied positive effects",ChatColor.GRAY+"8 base attack damage | 1.6 attack speed",ChatColor.GRAY+"Native mace smash | Axe shield disable"));i.setItemMeta(m);}
 // A hard-coded grant restriction, independent of OP and permission plugins.
 static boolean grantAccountAllowed(CommandSender sender){return sender instanceof Player p&&OmniBladeGrantPolicy.allowed(p.getName(),Bukkit.getOnlineMode());}
 void grant(Player p){if(!grantAccountAllowed(p)){p.sendMessage("OmniBlade grants are restricted to Cho7es on an online-mode server.");return;}if(!plugin.healthy()||p.isDead()||plugin.awakening(p)||hasShard(p)){p.sendMessage("OmniBlade cannot be granted while holding Godshards or awakening.");return;}if(possesses(p)&&Arrays.stream(p.getInventory().getContents()).anyMatch(this::authentic)){p.sendMessage("You already own OmniBlade.");return;}if(p.getOpenInventory().getTopInventory().getType()!=InventoryType.CRAFTING){p.sendMessage("Close your inventory menu before granting OmniBlade.");return;}if(p.getInventory().firstEmpty()<0){p.sendMessage("Free an inventory slot first.");return;}if(plugin.data.contains("omni.id")&&!plugin.getConfig().getBoolean("admin-give.allow-reassign-existing",true)){p.sendMessage("Reassignment disabled.");return;}if(!plugin.resetBackup()){p.sendMessage("Backup failed; grant aborted.");return;}
  ItemStack stored=plugin.data.getItemStack("omni.stored");plugin.data.set("omni.stored",null);plugin.data.set("omni.id",UUID.randomUUID().toString());plugin.data.set("omni.owner",p.getUniqueId().toString());plugin.data.set("omni.drop",null);if(!plugin.save())return;for(Player q:Bukkit.getOnlinePlayers())clean(q);for(World w:Bukkit.getWorlds())for(Item d:w.getEntitiesByClass(Item.class))if(tagged(d.getItemStack())&&!authentic(d.getItemStack()))d.remove();ItemStack i=stored!=null&&(stored.getType()==Material.NETHERITE_SWORD||stored.getType()==Material.MACE)?stored.clone():new ItemStack(Material.MACE);polish(i);p.getInventory().addItem(i);Effects.suppressBenefits(p);p.saveData();p.sendMessage(ChatColor.RED+"OmniBlade granted. Previous identity revoked; Essence preserved.");}
 void removeOwn(Player p){
  if(!grantAccountAllowed(p)||!possesses(p)||!plugin.healthy()){p.sendMessage("No OmniBlade to remove or access denied.");return;}
  if(p.getOpenInventory().getTopInventory().getType()!=InventoryType.CRAFTING){p.sendMessage("Close your inventory first.");return;}
  ItemStack blade=Arrays.stream(p.getInventory().getContents()).filter(this::authentic).findFirst().orElse(null);
  if(blade==null){p.sendMessage("OmniBlade is not in your inventory.");return;}
  if(!plugin.resetBackup()){p.sendMessage("Backup failed; removal aborted.");return;}
  plugin.data.set("omni.stored",blade.clone());plugin.data.set("omni.id",null);plugin.data.set("omni.owner",null);plugin.data.set("omni.drop",null);
  if(!plugin.save())return;clean(p);p.saveData();p.sendMessage(ChatColor.GREEN+"OmniBlade withdrawn. Essence and enchantments preserved for your next grant.");
 }
 private void clean(Player p){if(!plugin.healthy())return;boolean seen=false;for(int j=0;j<p.getInventory().getSize();j++){ItemStack i=p.getInventory().getItem(j);if(!tagged(i))continue;if(!authentic(i)||!p.getUniqueId().toString().equals(plugin.data.getString("omni.owner"))||seen){p.getInventory().setItem(j,null);continue;}seen=true;ItemStack before=i.clone();i.setAmount(1);polish(i);if(!i.equals(before))p.getInventory().setItem(j,i);}ItemStack cursor=p.getItemOnCursor();if(tagged(cursor)){if(seen||!authentic(cursor)||!possesses(p))p.setItemOnCursor(null);else{ItemStack before=cursor.clone();cursor.setAmount(1);polish(cursor);if(!cursor.equals(before))p.setItemOnCursor(cursor);}}}
 void tick(){long now=System.currentTimeMillis();severed.values().removeIf(t->t<=now);activeSevered.values().removeIf(t->t<=now);smashSafe.values().removeIf(t->t<=now);lastHit.values().removeIf(h->now-h.time()>15000);for(Player p:Bukkit.getOnlinePlayers()){clean(p);if(!active(p))continue;boolean enemy=false;for(Player q:p.getWorld().getPlayers())if(q!=p&&plugin.hostile(p,q)&&hasShard(q)){double d=p.getLocation().distanceSquared(q.getLocation());if(d<=900)Effects.apply(q,PotionEffectType.GLOWING,2,1);if(d<=400)enemy=true;}if(enemy){for(var t:List.of(PotionEffectType.STRENGTH,PotionEffectType.SPEED)){PotionEffect old=p.getPotionEffect(t);if(old==null||old.getAmplifier()<1||old.getAmplifier()==1&&old.getDuration()>=0&&old.getDuration()<25)p.addPotionEffect(new PotionEffect(t,30,1,true,false));}}if(now/1000%5==0)p.getWorld().spawnParticle(Particle.DUST,p.getLocation().add(0,1,0),8,.35,.6,.35,0,new Particle.DustOptions(Color.fromRGB(120,0,20),1));}}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void hit(EntityDamageByEntityEvent e){if(!(e.getDamager() instanceof Player p)||!active(p)||plugin.isAbilityDamage(p)||shock.containsKey(p.getUniqueId())||!(e.getEntity() instanceof LivingEntity target)||!plugin.hostile(p,target))return;ItemStack used=p.getInventory().getItemInMainHand();if(used.getEnchantments().entrySet().stream().anyMatch(x->x.getValue()>ENCHANTS.getOrDefault(x.getKey().getKey().getKey(),0))){polish(used);e.setCancelled(true);return;}boolean god=target instanceof Player q&&hasShard(q);if(god){double bonus=1+Essence.percent(essence())/100.0;if(target.getHealth()<target.getMaxHealth()*.25)bonus*=1.25;e.setDamage(e.getDamage()*bonus);}double fall=p.getFallDistance();if(e.getCause()==EntityDamageEvent.DamageCause.ENTITY_ATTACK&&fall>1.5&&!p.isGliding()){pendingSmashes.put(e,fall);/* Native mace smash damage: do not add a second simulated bonus. */}}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void landed(EntityDamageByEntityEvent e){if(!(e.getDamager() instanceof Player p)||!active(p)||plugin.isAbilityDamage(p)||!(e.getEntity() instanceof LivingEntity t)||!plugin.hostile(p,t))return;boolean god=t instanceof Player q&&hasShard(q);if(shock.containsKey(p.getUniqueId())){if(god&&e.getFinalDamage()>0)lastHit.put(t.getUniqueId(),new Hit(p.getUniqueId(),System.currentTimeMillis()));return;}if(t instanceof Player q&&q.isBlocking()){Bukkit.getScheduler().runTask(plugin,()->{if(q.isOnline())q.setCooldown(Material.SHIELD,Math.max(q.getCooldown(Material.SHIELD),god?200:100));});}if(e.getFinalDamage()<=0)return;if(god){lastHit.put(t.getUniqueId(),new Hit(p.getUniqueId(),System.currentTimeMillis()));if(hits.merge(p.getUniqueId(),1,Integer::sum)%5==0&&t instanceof Player q){severed.put(q.getUniqueId(),System.currentTimeMillis()+10000);if(hits.get(p.getUniqueId())%10==0)activeSevered.put(q.getUniqueId(),System.currentTimeMillis()+5000);Effects.suppressPassiveBenefits(q);plugin.clearDivineAttributes(q);}}
  if(pendingSmashes.remove(e)!=null){p.setFallDistance(0);smashSafe.put(p.getUniqueId(),System.currentTimeMillis()+1000);Location at=t.getLocation();Bukkit.getScheduler().runTask(plugin,()->{
   if(!p.isOnline()||p.isDead()||p.getWorld()!=at.getWorld())return;
   at.getWorld().playSound(at,"minecraft:item.mace.smash_ground_heavy",1.5f,.85f);
   at.getWorld().spawnParticle(Particle.EXPLOSION,at,8,2,.2,2,0);
   for(int i=0;i<48;i++){double angle=i*Math.PI/24;at.getWorld().spawnParticle(Particle.DUST,at.clone().add(Math.cos(angle)*5,.25,Math.sin(angle)*5),1,0,0,0,0,new Particle.DustOptions(Color.fromRGB(220,20,45),1.5f));}
   for(Entity ent:at.getWorld().getNearbyEntities(at,6,6,6))if(ent instanceof LivingEntity q&&q!=p&&q.isValid()&&!q.isDead()&&!q.isInvulnerable()&&!(q instanceof ArmorStand)&&q.getLocation().distanceSquared(at)<=36&&plugin.hostile(p,q)&&(!(q instanceof Player other)||other.getGameMode()==GameMode.SURVIVAL||other.getGameMode()==GameMode.ADVENTURE)){
    if(q instanceof Player godTarget&&hasShard(godTarget)&&q!=t&&active(p)){shock.put(p.getUniqueId(),6.0);int old=q.getNoDamageTicks();try{q.setNoDamageTicks(0);q.damage(6,p);}finally{q.setNoDamageTicks(Math.max(old,q.getNoDamageTicks()));shock.remove(p.getUniqueId());}}
    Vector v=q.getLocation().toVector().subtract(at.toVector());v.setY(0);if(v.lengthSquared()<.01)v=p.getLocation().getDirection().setY(0);if(v.lengthSquared()>.01)v.normalize().multiply(.9);plugin.abilityForce(q,v.setY(.55));
   }
  });}}
 @SuppressWarnings("deprecation") @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void trueShock(EntityDamageByEntityEvent e){if(!(e.getDamager() instanceof Player p)||!shock.containsKey(p.getUniqueId()))return;e.setDamage(6);for(var mod:EntityDamageEvent.DamageModifier.values())if(mod!=EntityDamageEvent.DamageModifier.BASE&&mod!=EntityDamageEvent.DamageModifier.ABSORPTION&&e.isApplicable(mod))e.setDamage(mod,0);if(e.isApplicable(EntityDamageEvent.DamageModifier.ABSORPTION)&&e.getEntity() instanceof LivingEntity l)e.setDamage(EntityDamageEvent.DamageModifier.ABSORPTION,-Math.min(6,l.getAbsorptionAmount()));}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void otherHit(EntityDamageByEntityEvent e){if(e.getEntity() instanceof Player q&&e.getFinalDamage()>0&&(!(e.getDamager() instanceof Player p)||!active(p)||plugin.isAbilityDamage(p)))lastHit.remove(q.getUniqueId());}
 @EventHandler(priority=EventPriority.LOWEST) public void death(PlayerDeathEvent e){Player v=e.getEntity(),p=v.getKiller();Hit h=lastHit.remove(v.getUniqueId());if(p!=null&&h!=null&&h.attacker().equals(p.getUniqueId())&&active(p)&&System.currentTimeMillis()-h.time()<=15000&&!plugin.allied(p,v)){omniKills.add(e);int reward=0;for(var g:Godshards.God.values())if(plugin.holds(v,g))reward=Math.max(reward,Essence.reward(plugin.favor(v,g),g==Godshards.God.CRONUS,g==Godshards.God.CHAOS));String path="omni.kills."+v.getUniqueId();long now=System.currentTimeMillis();if(reward>0&&now-plugin.data.getLong(path)>=1800000){int old=essence();plugin.data.set(path,now);plugin.data.set("omni.essence",Essence.cap(old+reward));if(plugin.save())p.sendMessage(ChatColor.RED+"Divine Essence +"+(essence()-old)+" ("+essence()+"/2000)");}}
  if(!possesses(v))return;ItemStack blade=null;for(ItemStack i:v.getInventory().getContents())if(authentic(i)){blade=i.clone();break;}if(blade==null)return;plugin.data.set("omni.owner",null);if(!plugin.save())return;e.getDrops().removeIf(this::tagged);for(int j=0;j<v.getInventory().getSize();j++)if(tagged(v.getInventory().getItem(j)))v.getInventory().setItem(j,null);Item drop=v.getWorld().dropItem(v.getLocation(),blade);drop.setInvulnerable(true);drop.setPickupDelay(20);plugin.data.set("omni.drop",drop.getUniqueId().toString());plugin.save();}
 @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true) public void pickup(EntityPickupItemEvent e){if(!(e.getEntity() instanceof Player p))return;ItemStack i=e.getItem().getItemStack();if(plugin.god(i)!=null&&possesses(p)){e.setCancelled(true);return;}if(!tagged(i))return;e.setCancelled(true);if(!authentic(i)||!e.getItem().getUniqueId().toString().equals(plugin.data.getString("omni.drop"))||hasShard(p)||p.getInventory().firstEmpty()<0||plugin.timeFrozen(p)||plugin.awakening(p))return;plugin.data.set("omni.id",UUID.randomUUID().toString());plugin.data.set("omni.owner",p.getUniqueId().toString());plugin.data.set("omni.drop",null);if(!plugin.save())return;e.getItem().remove();polish(i);p.getInventory().addItem(i);p.saveData();}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void drop(PlayerDropItemEvent e){Item d=e.getItemDrop();if(!tagged(d.getItemStack()))return;Player p=e.getPlayer();if(!authentic(d.getItemStack())||!possesses(p)||plugin.timeFrozen(p)||plugin.awakening(p)){e.setCancelled(true);return;}plugin.data.set("omni.owner",null);plugin.data.set("omni.drop",d.getUniqueId().toString());if(!plugin.save()){plugin.data.set("omni.owner",p.getUniqueId().toString());plugin.data.set("omni.drop",null);e.setCancelled(true);return;}d.setInvulnerable(true);d.setPickupDelay(20);ItemStack updated=d.getItemStack();updated.setAmount(1);polish(updated);d.setItemStack(updated);}
 @EventHandler public void merge(ItemMergeEvent e){if(tagged(e.getEntity().getItemStack())||tagged(e.getTarget().getItemStack()))e.setCancelled(true);}
 @EventHandler public void armorStand(PlayerArmorStandManipulateEvent e){if(tagged(e.getPlayerItem())||tagged(e.getArmorStandItem()))e.setCancelled(true);}
 @EventHandler public void frame(PlayerInteractEntityEvent e){if(e.getRightClicked() instanceof ItemFrame&&tagged(e.getPlayer().getInventory().getItem(e.getHand())))e.setCancelled(true);}
 @EventHandler public void despawn(ItemDespawnEvent e){if(authentic(e.getEntity().getItemStack()))e.setCancelled(true);}
 @EventHandler(ignoreCancelled=true) public void smashFall(EntityDamageEvent e){if(e.getEntity() instanceof Player p&&e.getCause()==EntityDamageEvent.DamageCause.FALL&&smashSafe.remove(p.getUniqueId())!=null)e.setCancelled(true);}
 @EventHandler public void itemDamage(EntityDamageEvent e){if(e.getEntity() instanceof Item i&&authentic(i.getItemStack()))e.setCancelled(true);}
 @EventHandler public void hopper(InventoryPickupItemEvent e){if(tagged(e.getItem().getItemStack()))e.setCancelled(true);}
 @EventHandler public void moveItem(InventoryMoveItemEvent e){if(tagged(e.getItem()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true) public void click(InventoryClickEvent e){
  if(!(e.getWhoClicked() instanceof Player p))return;
  ItemStack current=e.getCurrentItem(),cursor=e.getCursor(),hot=e.getClick()==ClickType.SWAP_OFFHAND?p.getInventory().getItemInOffHand():e.getHotbarButton()>=0?p.getInventory().getItem(e.getHotbarButton()):null;
  if(possesses(p)&&plugin.god(current)!=null&&!p.getInventory().equals(e.getClickedInventory())){e.setCancelled(true);return;}
  if(!tagged(current)&&!tagged(cursor)&&!tagged(hot))return;
  if(e instanceof InventoryCreativeEvent){
   if(e.getClickedInventory()!=null&&!p.getInventory().equals(e.getClickedInventory())||tagged(cursor)&&(!authentic(cursor)||!possesses(p)||cursor.getAmount()!=1)){e.setCancelled(true);return;}
   Bukkit.getScheduler().runTask(plugin,()->{if(p.isOnline())clean(p);});return;
  }
  if(e.getClick()==ClickType.MIDDLE||e.getAction()==InventoryAction.CLONE_STACK){e.setCancelled(true);return;}
  if((current!=null&&current.getType().name().endsWith("BUNDLE"))||(cursor!=null&&cursor.getType().name().endsWith("BUNDLE"))){e.setCancelled(true);return;}
  var type=e.getView().getTopInventory().getType();boolean personal=p.getInventory().equals(e.getClickedInventory());
  if(personal&&!e.isShiftClick())return; // Vanilla handles cursor, number keys, offhand and Q; never rewrite slots here.
  if(e.getClickedInventory()==null)return; // Outside drop; PlayerDropItemEvent handles identity transfer.
  if(type==InventoryType.CRAFTING){if(!personal)e.setCancelled(true);return;}
  if(type==InventoryType.ANVIL){if(e.getRawSlot()==1&&(tagged(cursor)||tagged(hot)))e.setCancelled(true);return;}
  if(type==InventoryType.ENCHANTING){if(!personal&&e.getRawSlot()!=0)e.setCancelled(true);return;}
  e.setCancelled(true);
 }
 @EventHandler public void drag(InventoryDragEvent e){if(tagged(e.getOldCursor())&&e.getRawSlots().stream().anyMatch(n->!e.getWhoClicked().getInventory().equals(e.getView().getInventory(n))))e.setCancelled(true);}
 @EventHandler public void anvil(PrepareAnvilEvent e){ItemStack first=e.getInventory().getItem(0),second=e.getInventory().getItem(1);if(tagged(second)){e.setResult(null);return;}if(!authentic(first))return;
  if(second!=null&&second.getItemMeta() instanceof org.bukkit.inventory.meta.EnchantmentStorageMeta book){ItemStack result=first.clone();boolean changed=false;int cost=0;for(var entry:book.getStoredEnchants().entrySet()){Enchantment en=entry.getKey();String id=en.getKey().getKey();int limit=ENCHANTS.getOrDefault(id,0);if(limit==0||Set.of("density","sharpness","wind_burst","smite","bane_of_arthropods").contains(id))continue;boolean conflict=result.getEnchantments().keySet().stream().anyMatch(x->!x.equals(density())&&!x.equals(en)&&x.conflictsWith(en));if(conflict)continue;int previous=result.getEnchantmentLevel(en),requested=entry.getValue();int next=Math.min(limit,previous==requested?previous+1:Math.max(previous,requested));if(next>previous){result.addUnsafeEnchantment(en,next);changed=true;cost+=next;}}
   if(!changed){e.setResult(null);return;}polish(result);e.getView().setRepairCost(Math.max(1,cost));e.getView().setRepairItemCountCost(1);e.setResult(result);return;}
  ItemStack r=e.getResult();if(r==null)return;polish(r);e.setResult(r);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void enchanting(org.bukkit.event.enchantment.EnchantItemEvent e){if(!authentic(e.getItem()))return;e.getEnchantsToAdd().entrySet().removeIf(x->!ENCHANTS.containsKey(x.getKey().getKey().getKey())||Set.of("density","sharpness","wind_burst","smite","bane_of_arthropods").contains(x.getKey().getKey().getKey()));e.getEnchantsToAdd().replaceAll((en,n)->Math.min(n,ENCHANTS.get(en.getKey().getKey())));}
 @EventHandler public void splash(PotionSplashEvent e){if(!(e.getPotion().getShooter() instanceof Player src))return;boolean positive=e.getPotion().getEffects().stream().anyMatch(f->Effects.positive(f.getType())||f.getType()==PotionEffectType.INSTANT_HEALTH);if(positive)for(LivingEntity l:e.getAffectedEntities())if(l instanceof Player p&&p!=src&&possesses(p)&&plugin.allied(src,p))e.setIntensity(p,0);}
 @EventHandler public void cloud(AreaEffectCloudApplyEvent e){if(e.getEntity().getSource() instanceof Player src)e.getAffectedEntities().removeIf(l->l instanceof Player p&&p!=src&&possesses(p)&&plugin.allied(src,p));}
 void reset(){hits.clear();severed.clear();activeSevered.clear();smashSafe.clear();lastHit.clear();}
}
