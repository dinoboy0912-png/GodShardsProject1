package dev.godshards;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.attribute.*;

/** Temporary item-model overlays. Never changes the underlying material or enchantments. */
final class WeaponMastery implements Listener {
 private final Godshards plugin; private final AbilityEngine engine;
 private final NamespacedKey saved, speed; private final Map<UUID,Integer> hits=new HashMap<>(); private int ticks;
 WeaponMastery(Godshards p,AbilityEngine a){plugin=p;engine=a;saved=new NamespacedKey(p,"mastery_original_model");speed=new NamespacedKey(p,"sickle_speed");}
 static Material icon(Godshards.God g){return switch(g){case ZEUS,POSEIDON->Material.TRIDENT;case ARTEMIS,APOLLO->Material.BOW;case CRONUS->Material.DIAMOND_SWORD;case ARES->Material.NETHERITE_AXE;default->Material.NETHERITE_SWORD;};}
 static List<String> description(Godshards.God g){return switch(g){case CRONUS->List.of("Titan's Sickle: diamond or netherite sword","Every fifth successful hit: 0.5–1s movement freeze","Temporary appearance; original equipment retained");case ZEUS->List.of("Lightning Trident: held trident; sword appearance","Electric sparks while held");default->List.of("Divine "+AbilityEngine.display(g.name())+" weapon appearance","Hold matching equipment with the shard active","Elemental particles while held");};}
 private boolean eligible(Player p,Godshards.God g){return plugin.healthy()&&!p.isDead()&&plugin.combatEnabled(p.getWorld())&&plugin.powered(p,g)&&!plugin.suppressed(p,true)&&!plugin.omniActive(p);}
 private String model(Player p,ItemStack i){if(i==null||i.getType().isAir()||plugin.omni!=null&&plugin.omni.tagged(i))return null;Material m=i.getType();if(eligible(p,Godshards.God.CRONUS)&&(m==Material.DIAMOND_SWORD||m==Material.NETHERITE_SWORD))return "titans_sickle";if(eligible(p,Godshards.God.ZEUS)&&m==Material.TRIDENT)return "lightning_trident";for(var g:Godshards.God.values()){if(!eligible(p,g))continue;if(m==Material.NETHERITE_SWORD)return "mastery_"+g.name().toLowerCase(Locale.ROOT);if(m==icon(g))return "mastery_"+g.name().toLowerCase(Locale.ROOT);}return null;}
 private void strip(ItemStack i){if(i==null||!i.hasItemMeta())return;ItemMeta m=i.getItemMeta();String old=m.getPersistentDataContainer().get(saved,PersistentDataType.STRING);if(old==null)return;m.setItemModel(old.isEmpty()?null:NamespacedKey.fromString(old));m.getPersistentDataContainer().remove(saved);var mods=m.getAttributeModifiers(Attribute.ATTACK_SPEED);if(mods!=null)for(var mod:new ArrayList<>(mods))if(mod.getKey().equals(speed))m.removeAttributeModifier(Attribute.ATTACK_SPEED,mod);i.setItemMeta(m);}
 private void apply(ItemStack i,String name){if(i==null||name==null)return;ItemMeta m=i.getItemMeta();NamespacedKey key=new NamespacedKey("godshards",name);if(key.equals(m.getItemModel())&&m.getPersistentDataContainer().has(saved,PersistentDataType.STRING))return;strip(i);m=i.getItemMeta();NamespacedKey old=m.getItemModel();m.getPersistentDataContainer().set(saved,PersistentDataType.STRING,old==null?"":old.toString());m.setItemModel(key);i.setItemMeta(m);}
 static boolean isSickle(Godshards plugin,ItemStack i){return i!=null&&i.hasItemMeta()&&new NamespacedKey("godshards","titans_sickle").equals(i.getItemMeta().getItemModel())&&i.getItemMeta().getPersistentDataContainer().has(new NamespacedKey(plugin,"mastery_original_model"),PersistentDataType.STRING);}
 private boolean marked(ItemStack i){return i!=null&&i.hasItemMeta()&&i.getItemMeta().getPersistentDataContainer().has(saved,PersistentDataType.STRING);}
 private void stripAll(Player p){var inv=p.getInventory();for(int n=0;n<inv.getSize();n++){ItemStack i=inv.getItem(n);if(marked(i)){strip(i);inv.setItem(n,i);}}ItemStack cursor=p.getItemOnCursor();if(marked(cursor)){strip(cursor);p.setItemOnCursor(cursor);}}
 private void afterInventory(Player p,InventoryView view){Bukkit.getScheduler().runTask(plugin,()->{if(!p.isOnline())return;stripAll(p);Inventory top=view.getTopInventory();for(int n=0;n<top.getSize();n++){if(view.getSlotType(n)==InventoryType.SlotType.RESULT)continue;ItemStack i=top.getItem(n);if(marked(i)){strip(i);top.setItem(n,i);}}});}
 void tick(){ticks++;for(Player p:Bukkit.getOnlinePlayers()){var inv=p.getInventory();int held=inv.getHeldItemSlot();for(int n=0;n<inv.getSize();n++){ItemStack i=inv.getItem(n);if(i==null||!i.hasItemMeta())continue;if(n!=held&&i.getItemMeta().getPersistentDataContainer().has(saved,PersistentDataType.STRING)){strip(i);inv.setItem(n,i);}}ItemStack i=inv.getItemInMainHand();String model=model(p,i);if(model==null){if(i.hasItemMeta()&&i.getItemMeta().getPersistentDataContainer().has(saved,PersistentDataType.STRING)){strip(i);inv.setItemInMainHand(i);}continue;}ItemStack before=i.clone();apply(i,model);if(!i.equals(before))inv.setItemInMainHand(i);if(ticks%4==0&&!p.hasPotionEffect(org.bukkit.potion.PotionEffectType.INVISIBILITY)){Particle particle=switch(model){case "lightning_trident","mastery_zeus"->Particle.ELECTRIC_SPARK;case "titans_sickle","mastery_cronus","mastery_artemis"->Particle.END_ROD;case "mastery_hades"->Particle.SOUL_FIRE_FLAME;case "mastery_poseidon"->Particle.SPLASH;case "mastery_apollo","mastery_ares"->Particle.FLAME;case "mastery_demeter"->Particle.HAPPY_VILLAGER;case "mastery_chaos"->Particle.PORTAL;default->Particle.CLOUD;};var at=p.getEyeLocation().add(p.getLocation().getDirection().multiply(.65)).add(0,-.55,0);p.getWorld().spawnParticle(particle,at,3,.15,.15,.15,.025);}}}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void hit(EntityDamageByEntityEvent e){if(!(e.getDamager() instanceof Player p)||!(e.getEntity() instanceof LivingEntity t)||e.getFinalDamage()<=0||plugin.isAbilityDamage(p)||!plugin.hostile(p,t)||!eligible(p,Godshards.God.CRONUS)||!isSickle(plugin,p.getInventory().getItemInMainHand()))return;if(hits.merge(p.getUniqueId(),1,Integer::sum)%5==0)engine.sickleFreeze(t,plugin.favor(p,Godshards.God.CRONUS)>=plugin.cap(Godshards.God.CRONUS)?1000:500);}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void drop(PlayerDropItemEvent e){ItemStack i=e.getItemDrop().getItemStack();if(marked(i)){strip(i);e.getItemDrop().setItemStack(i);}}
 @EventHandler(priority=EventPriority.LOWEST) public void death(PlayerDeathEvent e){for(ItemStack i:e.getDrops())strip(i);stripAll(e.getEntity());hits.remove(e.getEntity().getUniqueId());}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void click(InventoryClickEvent e){if(e.getWhoClicked() instanceof Player p)afterInventory(p,e.getView());}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void drag(InventoryDragEvent e){if(e.getWhoClicked() instanceof Player p)afterInventory(p,e.getView());}
 @EventHandler public void quit(PlayerQuitEvent e){stripAll(e.getPlayer());hits.remove(e.getPlayer().getUniqueId());}
 void cleanup(){for(Player p:Bukkit.getOnlinePlayers())stripAll(p);hits.clear();}
}
