package dev.godshards;

import java.util.*;
import org.bukkit.*;
import org.bukkit.attribute.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/** Persistent equipment overlays. Only a world drop restores the original appearance. */
final class WeaponMastery implements Listener {
 private final Godshards plugin; private final AbilityEngine engine;
 private final NamespacedKey saved, speed, armor, damage, defaults;
 private final Map<UUID,Integer> hits=new HashMap<>(); private int ticks;
 WeaponMastery(Godshards p,AbilityEngine a){plugin=p;engine=a;saved=new NamespacedKey(p,"mastery_original_model");speed=new NamespacedKey(p,"sickle_speed");armor=new NamespacedKey(p,"mastery_original_equippable");damage=new NamespacedKey(p,"mastery_damage");defaults=new NamespacedKey(p,"mastery_default_attributes");}
 static Material icon(Godshards.God g){return switch(g){case ZEUS,POSEIDON->Material.TRIDENT;case HADES->Material.DIAMOND_HELMET;case HERMES->Material.DIAMOND_BOOTS;case ARES->Material.NETHERITE_AXE;case DEMETER->Material.DIAMOND_HOE;case APOLLO,ARTEMIS->Material.BOW;case CRONUS->Material.DIAMOND_SWORD;case CHAOS->Material.NETHERITE_SWORD;};}
 static List<String> description(Godshards.God g){String gear=switch(g){case ZEUS->"Lightning Trident";case POSEIDON->"Ocean Trident";case HADES->"Underworld Helmet (diamond/netherite)";case HERMES->"Winged Boots (diamond/netherite)";case ARES->"War Axe (diamond/netherite)";case DEMETER->"Harvest Hoe (diamond/netherite)";case APOLLO->"Solar Bow";case ARTEMIS->"Lunar Bow / Crossbow";case CRONUS->"Titan's Sickle (diamond/netherite sword)";case CHAOS->"Void equipment (diamond/netherite, bows and tridents)";};return g==Godshards.God.CRONUS?List.of(gear,"8 base attack damage; every fifth hit: 0.5–1s movement freeze","Keeps appearance until dropped"):List.of(gear,"Equip or hold matching gear with shard active","Diamond/netherite sword also transforms","Keeps appearance until dropped");}
 private boolean eligible(Player p,Godshards.God g){return plugin.healthy()&&!p.isDead()&&plugin.combatEnabled(p.getWorld())&&plugin.powered(p,g)&&!plugin.suppressed(p,true)&&!plugin.omniActive(p);}
 private String model(Player p,ItemStack i){if(i==null||i.getType().isAir()||plugin.omni!=null&&plugin.omni.tagged(i))return null;String material=i.getType().name();if(eligible(p,Godshards.God.CRONUS)&&MasteryRules.tier(material,"SWORD"))return "titans_sickle";if(eligible(p,Godshards.God.ZEUS)&&material.equals("TRIDENT"))return "lightning_trident";for(var g:Godshards.God.values()){if(!eligible(p,g))continue;String result=MasteryRules.model(g.name(),material);if(result!=null)return result;}return null;}
 private boolean marked(ItemStack i){return i!=null&&i.hasItemMeta()&&i.getItemMeta().getPersistentDataContainer().has(saved,PersistentDataType.STRING);}
 private static String original(NamespacedKey k){return k==null?"":k.toString();}
 private static NamespacedKey restore(String s){return s.isEmpty()?null:NamespacedKey.fromString(s);}
 private void strip(ItemStack i){if(!marked(i))return;ItemMeta m=i.getItemMeta();var data=m.getPersistentDataContainer();String old=data.get(saved,PersistentDataType.STRING);m.setItemModel(restore(old));data.remove(saved);
  String oldArmor=data.get(armor,PersistentDataType.STRING);if(oldArmor!=null){if(oldArmor.equals("@default"))m.setEquippable(null);else{var eq=m.getEquippable();eq.setModel(restore(oldArmor));m.setEquippable(eq);}data.remove(armor);}
  if(data.has(defaults,PersistentDataType.BYTE)){m.setAttributeModifiers(null);data.remove(defaults);}else{var mods=m.getAttributeModifiers(Attribute.ATTACK_DAMAGE);if(mods!=null)for(var mod:new ArrayList<>(mods))if(mod.getKey().equals(damage))m.removeAttributeModifier(Attribute.ATTACK_DAMAGE,mod);}
  var mods=m.getAttributeModifiers(Attribute.ATTACK_SPEED);if(mods!=null)for(var mod:new ArrayList<>(mods))if(mod.getKey().equals(speed))m.removeAttributeModifier(Attribute.ATTACK_SPEED,mod);i.setItemMeta(m);
 }
 private void swordStats(ItemStack i,ItemMeta m){if(i.getType()!=Material.DIAMOND_SWORD)return;var data=m.getPersistentDataContainer();var mods=m.getAttributeModifiers(Attribute.ATTACK_DAMAGE);if(data.has(defaults,PersistentDataType.BYTE)||mods!=null&&mods.stream().anyMatch(x->x.getKey().equals(damage)))return;
  if(!m.hasAttributeModifiers()){m.setAttributeModifiers(i.getType().getDefaultAttributeModifiers(EquipmentSlot.HAND));data.set(defaults,PersistentDataType.BYTE,(byte)1);}
  // A native base key displays the total rather than a misleading +modifier.
  if(data.has(defaults,PersistentDataType.BYTE)){m.removeAttributeModifier(Attribute.ATTACK_DAMAGE);m.addAttributeModifier(Attribute.ATTACK_DAMAGE,new AttributeModifier(NamespacedKey.minecraft("base_attack_damage"),7,AttributeModifier.Operation.ADD_NUMBER,EquipmentSlotGroup.MAINHAND));}
  else m.addAttributeModifier(Attribute.ATTACK_DAMAGE,new AttributeModifier(damage,1,AttributeModifier.Operation.ADD_NUMBER,EquipmentSlotGroup.MAINHAND));
 }
 private boolean apply(ItemStack i,String name){if(i==null||name==null)return false;ItemMeta m=i.getItemMeta();if(m==null)return false;boolean already=marked(i);if(already){var data=m.getPersistentDataContainer();boolean changed=false;
   // Upgrade legacy held-only overlays to the appropriate new equipment model.
   NamespacedKey oldModel=m.getItemModel();String oldName=oldModel==null?"":oldModel.getKey();
   if(MasteryRules.armor(i.getType().name())&&!data.has(armor,PersistentDataType.STRING)){var eq=m.getEquippable();data.set(armor,PersistentDataType.STRING,m.hasEquippable()?original(eq.getModel()):"@default");eq.setSlot(i.getType().getEquipmentSlot());eq.setModel(new NamespacedKey("godshards",name));m.setEquippable(eq);m.setItemModel(new NamespacedKey("godshards",name));changed=true;}
   else if(oldName.matches("mastery_(zeus|poseidon|hades|hermes|ares|demeter|apollo|cronus|chaos)")&& !oldName.equals(name)){m.setItemModel(new NamespacedKey("godshards",name));changed=true;}
   if(i.getType()==Material.DIAMOND_SWORD){var mods=m.getAttributeModifiers(Attribute.ATTACK_DAMAGE);if(!data.has(defaults,PersistentDataType.BYTE)&&(mods==null||mods.stream().noneMatch(x->x.getKey().equals(damage)))){swordStats(i,m);changed=true;}}
   if(changed)i.setItemMeta(m);return changed;}
  var data=m.getPersistentDataContainer();data.set(saved,PersistentDataType.STRING,original(m.getItemModel()));m.setItemModel(new NamespacedKey("godshards",name));
  if(MasteryRules.armor(i.getType().name())){var eq=m.getEquippable();data.set(armor,PersistentDataType.STRING,m.hasEquippable()?original(eq.getModel()):"@default");eq.setSlot(i.getType().getEquipmentSlot());eq.setModel(new NamespacedKey("godshards",name));m.setEquippable(eq);}
  swordStats(i,m);i.setItemMeta(m);return true;
 }
 static boolean isSickle(Godshards plugin,ItemStack i){return i!=null&&i.hasItemMeta()&&new NamespacedKey("godshards","titans_sickle").equals(i.getItemMeta().getItemModel())&&i.getItemMeta().getPersistentDataContainer().has(new NamespacedKey(plugin,"mastery_original_model"),PersistentDataType.STRING);}
 private void worn(Player p){var inv=p.getInventory();for(EquipmentSlot s:List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET)){ItemStack i=inv.getItem(s);String name=model(p,i);if(apply(i,name))inv.setItem(s,i);}}
 private void held(Player p,EquipmentSlot slot){var inv=p.getInventory();ItemStack i=inv.getItem(slot);String name=model(p,i);if(apply(i,name))inv.setItem(slot,i);if(name==null||slot!=EquipmentSlot.HAND||ticks%4!=0||p.hasPotionEffect(org.bukkit.potion.PotionEffectType.INVISIBILITY))return;Particle particle=switch(name){case "lightning_trident","mastery_zeus_sword"->Particle.ELECTRIC_SPARK;case "titans_sickle","mastery_artemis","mastery_artemis_crossbow"->Particle.END_ROD;case "mastery_poseidon_trident","mastery_poseidon_sword"->Particle.SPLASH;case "mastery_hades_sword"->Particle.SOUL_FIRE_FLAME;case "mastery_apollo_bow","mastery_ares_axe","mastery_apollo_sword","mastery_ares_sword"->Particle.FLAME;case "mastery_demeter_hoe","mastery_demeter_sword"->Particle.HAPPY_VILLAGER;default->name.startsWith("mastery_chaos")?Particle.PORTAL:Particle.CLOUD;};var at=p.getEyeLocation().add(p.getLocation().getDirection().multiply(.65)).add(0,-.55,0);p.getWorld().spawnParticle(particle,at,3,.15,.15,.15,.025);}
 void tick(){ticks++;for(Player p:Bukkit.getOnlinePlayers()){if(p.isDead()||!plugin.healthy())continue;worn(p);held(p,EquipmentSlot.HAND);held(p,EquipmentSlot.OFF_HAND);}}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void hit(EntityDamageByEntityEvent e){if(!(e.getDamager() instanceof Player p)||!(e.getEntity() instanceof LivingEntity t)||e.getFinalDamage()<=0||plugin.isAbilityDamage(p)||!plugin.hostile(p,t)||!eligible(p,Godshards.God.CRONUS)||!isSickle(plugin,p.getInventory().getItemInMainHand()))return;if(hits.merge(p.getUniqueId(),1,Integer::sum)%5==0)engine.sickleFreeze(t,plugin.favor(p,Godshards.God.CRONUS)>=plugin.cap(Godshards.God.CRONUS)?1000:500);}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void drop(PlayerDropItemEvent e){ItemStack i=e.getItemDrop().getItemStack();if(marked(i)){strip(i);e.getItemDrop().setItemStack(i);}}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void spawn(ItemSpawnEvent e){/* Next tick: do not alter an item returned by a cancelled player drop. */ Bukkit.getScheduler().runTask(plugin,()->{Item entity=e.getEntity();if(!entity.isValid())return;ItemStack i=entity.getItemStack();if(marked(i)){strip(i);entity.setItemStack(i);}});}
 @EventHandler(priority=EventPriority.MONITOR) public void death(PlayerDeathEvent e){if(!e.getKeepInventory())for(ItemStack i:e.getDrops())strip(i);hits.remove(e.getEntity().getUniqueId());}
 @EventHandler public void quit(PlayerQuitEvent e){hits.remove(e.getPlayer().getUniqueId());}
 void cleanup(){hits.clear();}
}
