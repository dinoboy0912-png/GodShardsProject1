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

/** Persistent equipment overlays. Overlays persist across slots, but require their matching active shard. */
final class WeaponMastery implements Listener {
 private final Godshards plugin; private final AbilityEngine engine;
 private final NamespacedKey saved, speed, armor, damage, defaults, source, form, originalMaterial;
 private final Map<UUID,Integer> hits=new HashMap<>(); private int ticks;
 WeaponMastery(Godshards p,AbilityEngine a){plugin=p;engine=a;saved=new NamespacedKey(p,"mastery_original_model");speed=new NamespacedKey(p,"sickle_speed");armor=new NamespacedKey(p,"mastery_original_equippable");damage=new NamespacedKey(p,"mastery_damage");defaults=new NamespacedKey(p,"mastery_default_attributes");source=new NamespacedKey(p,"mastery_source");form=new NamespacedKey(p,"mastery_form");originalMaterial=new NamespacedKey(p,"mastery_original_material");}
 static Material icon(Godshards.God g){return switch(g){case ZEUS,POSEIDON->Material.TRIDENT;case HADES->Material.DIAMOND_HELMET;case HERMES->Material.DIAMOND_BOOTS;case ARES->Material.NETHERITE_AXE;case DEMETER->Material.DIAMOND_HOE;case APOLLO,ARTEMIS->Material.BOW;case CRONUS->Material.DIAMOND_SWORD;case CHAOS->Material.NETHERITE_SWORD;};}
 static List<String> description(Godshards.God g){String gear=switch(g){case ZEUS->"Lightning Trident (custom model)";case HADES->"Diamond helmet temporarily becomes Netherite";case HERMES->"Diamond boots temporarily become Netherite";case CRONUS->"Titan's Sickle (diamond/netherite sword)";case CHAOS->"Diamond armor temporarily becomes Netherite";default->"Vanilla weapon appearance";};return g==Godshards.God.CRONUS?List.of(gear,"8 base attack damage; every fifth hit: 0.5–1s movement freeze","Reverts on drop or loss of active shard"):List.of(gear,"Diamond swords gain +1 base damage; god passives unchanged","Reverts on drop or loss of active shard");}
 private boolean eligible(Player p,Godshards.God g){return plugin.healthy()&&!p.isDead()&&plugin.combatEnabled(p.getWorld())&&plugin.powered(p,g)&&!plugin.suppressed(p,true)&&!plugin.omniActive(p);}
 private record Choice(Godshards.God god,String form){}
 private Choice choice(Player p,ItemStack i,Set<Godshards.God> active){if(i==null||i.getType().isAir()||plugin.omni!=null&&plugin.omni.tagged(i))return null;String material=i.getType().name();
  for(var g:List.of(Godshards.God.CRONUS,Godshards.God.ZEUS,Godshards.God.HADES,Godshards.God.HERMES,Godshards.God.CHAOS,Godshards.God.POSEIDON,Godshards.God.ARES,Godshards.God.DEMETER,Godshards.God.APOLLO,Godshards.God.ARTEMIS)){if(!active.contains(g))continue;String name=MasteryRules.form(g.name(),material);if(name!=null)return new Choice(g,name);}return null;
 }
 private boolean marked(ItemStack i){return i!=null&&i.hasItemMeta()&&i.getItemMeta().getPersistentDataContainer().has(saved,PersistentDataType.STRING);}
 private static String original(NamespacedKey k){return k==null?"":k.toString();}
 private static NamespacedKey restore(String s){return s.isEmpty()?null:NamespacedKey.fromString(s);}
 private ItemStack strip(ItemStack i){if(!marked(i))return i;ItemMeta m=i.getItemMeta();var data=m.getPersistentDataContainer();String base=data.get(originalMaterial,PersistentDataType.STRING);data.remove(originalMaterial);String old=data.get(saved,PersistentDataType.STRING);m.setItemModel(restore(old));data.remove(saved);data.remove(source);data.remove(form);
  String oldArmor=data.get(armor,PersistentDataType.STRING);if(oldArmor!=null){if(oldArmor.equals("@default"))m.setEquippable(null);else{var eq=m.getEquippable();eq.setModel(restore(oldArmor));m.setEquippable(eq);}data.remove(armor);}
  if(data.has(defaults,PersistentDataType.BYTE)){m.setAttributeModifiers(null);data.remove(defaults);}else{var mods=m.getAttributeModifiers(Attribute.ATTACK_DAMAGE);if(mods!=null)for(var mod:new ArrayList<>(mods))if(mod.getKey().equals(damage))m.removeAttributeModifier(Attribute.ATTACK_DAMAGE,mod);}
  var mods=m.getAttributeModifiers(Attribute.ATTACK_SPEED);if(mods!=null)for(var mod:new ArrayList<>(mods))if(mod.getKey().equals(speed))m.removeAttributeModifier(Attribute.ATTACK_SPEED,mod);i.setItemMeta(m);
  if(base!=null&&MasteryRules.armor(base)&&base.startsWith("DIAMOND_")&&i.getType().name().equals(base.replace("DIAMOND_","NETHERITE_")))return convert(i,Material.valueOf(base));return i;
 }
 private ItemStack convert(ItemStack i,Material target){ItemStack result=new ItemStack(target,i.getAmount());ItemMeta meta=i.getItemMeta();if(meta instanceof org.bukkit.inventory.meta.Damageable d&&d.getDamage()>=target.getMaxDurability())d.setDamage(target.getMaxDurability()-1);result.setItemMeta(meta);return result;}
 private void swordStats(ItemStack i,ItemMeta m){if(i.getType()!=Material.DIAMOND_SWORD)return;var data=m.getPersistentDataContainer();var mods=m.getAttributeModifiers(Attribute.ATTACK_DAMAGE);if(data.has(defaults,PersistentDataType.BYTE)||mods!=null&&mods.stream().anyMatch(x->x.getKey().equals(damage)))return;
  if(!m.hasAttributeModifiers()){m.setAttributeModifiers(i.getType().getDefaultAttributeModifiers(EquipmentSlot.HAND));data.set(defaults,PersistentDataType.BYTE,(byte)1);}
  // A native base key displays the total rather than a misleading +modifier.
  if(data.has(defaults,PersistentDataType.BYTE)){m.removeAttributeModifier(Attribute.ATTACK_DAMAGE);m.addAttributeModifier(Attribute.ATTACK_DAMAGE,new AttributeModifier(NamespacedKey.minecraft("base_attack_damage"),7,AttributeModifier.Operation.ADD_NUMBER,EquipmentSlotGroup.MAINHAND));}
  else m.addAttributeModifier(Attribute.ATTACK_DAMAGE,new AttributeModifier(damage,1,AttributeModifier.Operation.ADD_NUMBER,EquipmentSlotGroup.MAINHAND));
 }
 private ItemStack apply(ItemStack i,Choice c){if(i==null||c==null||marked(i))return i;ItemMeta m=i.getItemMeta();if(m==null)return i;String name=c.form();var data=m.getPersistentDataContainer();data.set(saved,PersistentDataType.STRING,original(m.getItemModel()));data.set(source,PersistentDataType.STRING,c.god().name());data.set(form,PersistentDataType.STRING,name);
  if(MasteryRules.NETHERITE_ARMOR.equals(name)){data.set(originalMaterial,PersistentDataType.STRING,i.getType().name());m.setItemModel(null);var eq=m.getEquippable();data.set(armor,PersistentDataType.STRING,m.hasEquippable()?original(eq.getModel()):"@default");if(m.hasEquippable()){eq.setModel(NamespacedKey.minecraft("netherite"));m.setEquippable(eq);}i.setItemMeta(m);return convert(i,Material.valueOf(i.getType().name().replace("DIAMOND_","NETHERITE_")));}
  if(!MasteryRules.STATS_ONLY.equals(name))m.setItemModel(new NamespacedKey("godshards",name));
  swordStats(i,m);i.setItemMeta(m);return i;
 }
 // Inspect every slot, including inactive hotbar and storage slots. Old overlays are migrated once.
 private ItemStack reconcile(ItemStack i,Set<String> active){if(!marked(i))return null;ItemMeta m=i.getItemMeta();var data=m.getPersistentDataContainer();String owner=data.get(source,PersistentDataType.STRING),stored=data.get(form,PersistentDataType.STRING);
  if(owner==null||stored==null){NamespacedKey k=m.getItemModel();String legacy=k!=null&&k.getNamespace().equals("godshards")?MasteryRules.legacyGod(k.getKey()):null;i=strip(i);if(legacy!=null&&active.contains(legacy)){String next=MasteryRules.form(legacy,i.getType().name());if(next!=null&&!MasteryRules.NETHERITE_ARMOR.equals(next))i=apply(i,new Choice(Godshards.God.valueOf(legacy),next));}return i;}
  if(!MasteryRules.keep(owner,i.getType().name(),stored,active)){return strip(i);}return null;
 }
 static boolean isSickle(Godshards plugin,ItemStack i){return i!=null&&i.hasItemMeta()&&new NamespacedKey("godshards","titans_sickle").equals(i.getItemMeta().getItemModel())&&i.getItemMeta().getPersistentDataContainer().has(new NamespacedKey(plugin,"mastery_original_model"),PersistentDataType.STRING);}
 private void equipped(Player p,EquipmentSlot slot,Set<Godshards.God> active){var inv=p.getInventory();ItemStack i=inv.getItem(slot);Choice c=choice(p,i,active);if(c!=null&&MasteryRules.NETHERITE_ARMOR.equals(c.form())&&(slot==EquipmentSlot.HAND||slot==EquipmentSlot.OFF_HAND))c=null;if(i==null||i.getType().isAir()||plugin.omni!=null&&plugin.omni.tagged(i))return;boolean changed=false;
  if(c!=null&&marked(i)){String old=i.getItemMeta().getPersistentDataContainer().get(form,PersistentDataType.STRING);if(!c.form().equals(old)){i=strip(i);changed=true;}}
  if(c!=null&&!marked(i)){i=apply(i,c);changed=true;}if(changed)inv.setItem(slot,i);
  if(slot!=EquipmentSlot.HAND||ticks%4!=0||p.hasPotionEffect(org.bukkit.potion.PotionEffectType.INVISIBILITY))return;
  String heldMaterial=i.getType().name();Godshards.God particleGod=c!=null?c.god():active.stream().filter(g->MasteryRules.particle(g.name(),heldMaterial)).findFirst().orElse(null);if(particleGod==null)return;
  Particle particle=switch(particleGod){case ZEUS->Particle.ELECTRIC_SPARK;case CRONUS,ARTEMIS->Particle.END_ROD;case POSEIDON->Particle.SPLASH;case HADES->Particle.SOUL_FIRE_FLAME;case APOLLO,ARES->Particle.FLAME;case DEMETER->Particle.HAPPY_VILLAGER;case CHAOS->Particle.PORTAL;default->Particle.CLOUD;};var at=p.getEyeLocation().add(p.getLocation().getDirection().multiply(.65)).add(0,-.55,0);p.getWorld().spawnParticle(particle,at,3,.15,.15,.15,.025);
 }
 void tick(){ticks++;for(Player p:Bukkit.getOnlinePlayers()){if(p.isDead())continue;Set<Godshards.God> active=EnumSet.noneOf(Godshards.God.class);if(plugin.healthy())active.addAll(plugin.activeShards(p));Set<String> keep=new HashSet<>();for(var g:active)keep.add(g.name());
  // A legitimate shard on the cursor is in transit, not lost; don't destroy its overlay mid-click.
  var cursorGod=plugin.ownedCursorShard(p);if(cursorGod!=null&&keep.size()<2)keep.add(cursorGod.name());
  var inv=p.getInventory();for(int j=0;j<inv.getSize();j++){ItemStack i=reconcile(inv.getItem(j),keep);if(i!=null)inv.setItem(j,i);}ItemStack cursor=reconcile(p.getItemOnCursor(),keep);if(cursor!=null)p.setItemOnCursor(cursor);
  if(!keep.contains("CRONUS"))hits.remove(p.getUniqueId());
  active.removeIf(g->!eligible(p,g));for(var slot:List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET,EquipmentSlot.HAND,EquipmentSlot.OFF_HAND))equipped(p,slot,active);
 }}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void hit(EntityDamageByEntityEvent e){if(!(e.getDamager() instanceof Player p)||!(e.getEntity() instanceof LivingEntity t)||e.getFinalDamage()<=0||plugin.isAbilityDamage(p)||!plugin.hostile(p,t)||!eligible(p,Godshards.God.CRONUS)||!isSickle(plugin,p.getInventory().getItemInMainHand()))return;if(hits.merge(p.getUniqueId(),1,Integer::sum)%5==0)engine.sickleFreeze(t,plugin.favor(p,Godshards.God.CRONUS)>=plugin.cap(Godshards.God.CRONUS)?1000:500);}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void drop(PlayerDropItemEvent e){ItemStack i=e.getItemDrop().getItemStack();if(marked(i)){e.getItemDrop().setItemStack(strip(i));}}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void spawn(ItemSpawnEvent e){/* Next tick: do not alter an item returned by a cancelled player drop. */ Bukkit.getScheduler().runTask(plugin,()->{Item entity=e.getEntity();if(!entity.isValid())return;ItemStack i=entity.getItemStack();if(marked(i)){entity.setItemStack(strip(i));}});}
 @EventHandler(priority=EventPriority.MONITOR) public void death(PlayerDeathEvent e){if(!e.getKeepInventory()){var drops=e.getDrops();for(int j=0;j<drops.size();j++)if(marked(drops.get(j)))drops.set(j,strip(drops.get(j)));}hits.remove(e.getEntity().getUniqueId());}
 @EventHandler public void quit(PlayerQuitEvent e){hits.remove(e.getPlayer().getUniqueId());}
 void cleanup(){hits.clear();}
}
