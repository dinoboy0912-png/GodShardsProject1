package dev.godshards;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.potion.*;
import org.bukkit.attribute.*;
import java.util.*;
import static dev.godshards.Godshards.God.*;
final class PassiveEngine implements Listener {
 private final Godshards plugin;private int tick;private final Map<UUID,Long> movement=new HashMap<>(),water=new HashMap<>();private final Map<String,Integer> hits=new HashMap<>();
 PassiveEngine(Godshards p){plugin=p;Bukkit.getScheduler().runTaskTimer(p,this::tick,20,20);}
 private boolean has(Player p,Godshards.God g){return plugin.combatEnabled(p.getWorld())&&plugin.holds(p,g);}
 private boolean max(Player p,Godshards.God g){return plugin.favor(p,g)>=plugin.cap(g);}
 private void fx(Player p,PotionEffectType t,int level){Effects.apply(p,t,2,level);}
 private boolean day(Player p){return p.getWorld().getTime()<13000;}
 private boolean forest(Player p){return p.getLocation().getBlock().getBiome().toString().toLowerCase(Locale.ROOT).contains("forest");}
 private void attr(Player p,Attribute a,String id,double value,AttributeModifier.Operation op){var i=p.getAttribute(a);if(i==null)return;var key=new NamespacedKey(plugin,id);for(var m:new ArrayList<>(i.getModifiers()))if(m.getKey().equals(key)){if(m.getAmount()==value)return;i.removeModifier(m);}if(value!=0)i.addModifier(new AttributeModifier(key,value,op,org.bukkit.inventory.EquipmentSlotGroup.ANY));if(a==Attribute.MAX_HEALTH&&p.getHealth()>p.getMaxHealth())p.setHealth(p.getMaxHealth());}
 private void tick(){tick++;long now=System.currentTimeMillis();for(Player p:Bukkit.getOnlinePlayers()){if(p.isDead())continue;UUID u=p.getUniqueId();boolean any=false;double attack=0,health=0;for(var g:Godshards.God.values())if(has(p,g)){any=true;int l=max(p,g)?2:1;switch(g){
 case ZEUS->{if(p.getWorld().isThundering())fx(p,PotionEffectType.STRENGTH,l);}
 case POSEIDON->{fx(p,PotionEffectType.WATER_BREATHING,1);fx(p,PotionEffectType.DOLPHINS_GRACE,1);if(p.isInWater()){water.put(u,now);if(l==2)fx(p,PotionEffectType.HASTE,3);if(tick%(l==2?3:5)==0)p.setHealth(Math.min(p.getMaxHealth(),p.getHealth()+2));}if(p.getWorld().hasStorm()&&p.getLocation().getBlockY()>=p.getWorld().getHighestBlockYAt(p.getLocation())){water.put(u,now);fx(p,PotionEffectType.SPEED,l);}if(now-water.computeIfAbsent(u,k->now)>300000)fx(p,PotionEffectType.WEAKNESS,1);}
 case HADES->{fx(p,PotionEffectType.FIRE_RESISTANCE,1);Effects.apply(p,PotionEffectType.NIGHT_VISION,15,1);if(p.getWorld().getEnvironment()==World.Environment.NETHER){fx(p,PotionEffectType.STRENGTH,l);fx(p,PotionEffectType.SPEED,l);if(l==2)fx(p,PotionEffectType.RESISTANCE,1);}}
 case HERMES->{fx(p,PotionEffectType.SPEED,l);attack=Math.max(attack,l==2?.2:.1);if(now-movement.computeIfAbsent(u,k->now)>15000)Effects.apply(p,PotionEffectType.WEAKNESS,30,1);}
 case ARES->fx(p,PotionEffectType.STRENGTH,l);
 case DEMETER->{fx(p,PotionEffectType.REGENERATION,l);if(forest(p))fx(p,PotionEffectType.RESISTANCE,l);String b=p.getLocation().getBlock().getBiome().toString().toLowerCase(Locale.ROOT);if(b.contains("desert")||b.contains("badlands"))fx(p,PotionEffectType.WEAKNESS,1);}
 case APOLLO->{if(day(p)){fx(p,PotionEffectType.RESISTANCE,l);health=Math.max(health,l*2);}else fx(p,PotionEffectType.WEAKNESS,1);}
 case ARTEMIS->{if(!day(p)){fx(p,PotionEffectType.STRENGTH,l);fx(p,PotionEffectType.SPEED,l);fx(p,PotionEffectType.RESISTANCE,l);Effects.apply(p,PotionEffectType.NIGHT_VISION,15,1);health=Math.max(health,l*2);}else fx(p,PotionEffectType.WEAKNESS,1);}
 case CRONUS->{attack=Math.max(attack,l==2?.3:.15);health=Math.max(health,l==2?8:4);p.removePotionEffect(PotionEffectType.SLOWNESS);if(l==2)p.removePotionEffect(PotionEffectType.MINING_FATIGUE);if(p.getWorld().getEnvironment()==World.Environment.THE_END){fx(p,PotionEffectType.SPEED,l);fx(p,PotionEffectType.RESISTANCE,l);}}
 }}attr(p,Attribute.ATTACK_SPEED,"passive_attack_speed",attack,AttributeModifier.Operation.MULTIPLY_SCALAR_1);attr(p,Attribute.MAX_HEALTH,"passive_health",health,AttributeModifier.Operation.ADD_NUMBER);if(any&&plugin.getConfig().getBoolean("curses.divine-presence.enabled",true)){String path="presence."+u;long next=plugin.data.getLong(path);if(next<=now){Effects.apply(p,PotionEffectType.GLOWING,3,1);plugin.data.set(path,now+60000);plugin.save();}}}}
 @EventHandler public void move(PlayerMoveEvent e){if(e.getTo()!=null&&e.getFrom().getWorld()==e.getTo().getWorld()&&e.getFrom().distanceSquared(e.getTo())>.0001)movement.put(e.getPlayer().getUniqueId(),System.currentTimeMillis());}
 @EventHandler(ignoreCancelled=true) public void attack(EntityDamageByEntityEvent e){Player p=e.getDamager() instanceof Player q?q:e.getDamager() instanceof AbstractArrow a&&a.getShooter() instanceof Player q?q:null;if(p==null||plugin.isAbilityDamage(p)||!(e.getEntity() instanceof LivingEntity t)||!plugin.hostile(p,t))return;boolean arrow=e.getDamager() instanceof AbstractArrow;for(var g:List.of(ZEUS,HADES,APOLLO,ARTEMIS,CRONUS))if(has(p,g)&&(g==ARTEMIS?arrow:!arrow)&&hits.merge(p.getUniqueId()+"."+g,1,Integer::sum)%5==0){int l=max(p,g)?2:1;switch(g){case ZEUS->{t.getWorld().strikeLightningEffect(t.getLocation());plugin.addAbilityHitBonus(e,p,t,l*2);}case HADES->p.setHealth(Math.min(p.getMaxHealth(),p.getHealth()+l*2));case APOLLO->plugin.addAbilityHitBonus(e,p,t,l*2);case ARTEMIS->plugin.addAbilityHitBonus(e,p,t,l*2);case CRONUS->Effects.apply(t,PotionEffectType.SLOWNESS,l==2?5:3,l+1);default->{}}}}
 @EventHandler(ignoreCancelled=true) public void damage(EntityDamageEvent e){if(!(e.getEntity() instanceof Player p))return;if(has(p,ZEUS)&&e.getCause()==EntityDamageEvent.DamageCause.LIGHTNING)e.setCancelled(true);if(e.getCause()==EntityDamageEvent.DamageCause.FIRE||e.getCause()==EntityDamageEvent.DamageCause.FIRE_TICK||e.getCause()==EntityDamageEvent.DamageCause.LAVA){double extra=Math.max(has(p,POSEIDON)?.25:0,has(p,DEMETER)?.30:0);if(extra>0)e.setDamage(e.getDamage()*(1+extra));}}
 @EventHandler(ignoreCancelled=true) public void regen(EntityRegainHealthEvent e){if(e.getEntity() instanceof Player p&&has(p,APOLLO))e.setAmount(e.getAmount()*(max(p,APOLLO)?1.3:1.15)*(day(p)?1:.8));}
 @EventHandler(ignoreCancelled=true) public void exhaustion(EntityExhaustionEvent e){if(!(e.getEntity() instanceof Player p))return;if(has(p,HERMES)&&(e.getExhaustionReason()==EntityExhaustionEvent.ExhaustionReason.SPRINT||max(p,HERMES)&&Set.of("JUMP","JUMP_SPRINT","SWIM").contains(e.getExhaustionReason().name())))e.setExhaustion(0);else e.setExhaustion(e.getExhaustion()*(has(p,ARES)?1.3f:has(p,HADES)?1.25f:1));}
 void clear(Player p){attr(p,Attribute.ATTACK_SPEED,"passive_attack_speed",0,AttributeModifier.Operation.MULTIPLY_SCALAR_1);attr(p,Attribute.MAX_HEALTH,"passive_health",0,AttributeModifier.Operation.ADD_NUMBER);}
 void cleanup(){Bukkit.getOnlinePlayers().forEach(this::clear);}
 @EventHandler public void quit(PlayerQuitEvent e){clear(e.getPlayer());UUID u=e.getPlayer().getUniqueId();movement.remove(u);water.remove(u);hits.keySet().removeIf(k->k.startsWith(u.toString()));}
}
