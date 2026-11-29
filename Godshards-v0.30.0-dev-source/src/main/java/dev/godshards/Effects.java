package dev.godshards;
import org.bukkit.entity.*;
import org.bukkit.potion.*;
import java.util.*;
/** Strongest-effect policy; tracks plugin-issued positive effects for Chaos suppression. */
final class Effects {
 static OmniBlade omni;
 private record Grant(PotionEffect applied,long expires,PotionEffect prior,long priorExpires,boolean active){}
 private static final Map<UUID,Map<PotionEffectType,Grant>> grants=new HashMap<>();
 static boolean positive(PotionEffectType t){return Set.of(PotionEffectType.STRENGTH,PotionEffectType.SPEED,PotionEffectType.RESISTANCE,PotionEffectType.REGENERATION,PotionEffectType.FIRE_RESISTANCE,PotionEffectType.NIGHT_VISION,PotionEffectType.HASTE,PotionEffectType.WATER_BREATHING,PotionEffectType.DOLPHINS_GRACE,PotionEffectType.INVISIBILITY,PotionEffectType.JUMP_BOOST,PotionEffectType.SLOW_FALLING,PotionEffectType.ABSORPTION).contains(t);}
 private static boolean same(PotionEffect current,Grant g,long now){return current!=null&&current.getAmplifier()==g.applied().getAmplifier()&&current.isAmbient()==g.applied().isAmbient()&&current.hasParticles()==g.applied().hasParticles()&&current.getDuration()>=0&&Math.abs(current.getDuration()-(g.expires()-now)/50)<=40;}
 static void apply(LivingEntity e,PotionEffectType type,int seconds,int level){apply(e,type,seconds,level,false);}
 static void applyActive(LivingEntity e,PotionEffectType type,int seconds,int level){apply(e,type,seconds,level,true);}
 private static void apply(LivingEntity e,PotionEffectType type,int seconds,int level,boolean active){
  if(e.isDead()||seconds<=0||level<=0)return;
  if(e instanceof Player p&&omni!=null&&((positive(type)&&omni.possesses(p))||(!positive(type)&&omni.active(p))))return;
  int amp=(type.equals(PotionEffectType.STRENGTH)?Math.min(2,level):level)-1;
  var old=e.getPotionEffect(type);int ticks=seconds*20;
  if(old!=null&&(old.getAmplifier()>amp||old.getAmplifier()==amp&&(old.getDuration()<0||old.getDuration()>=ticks)))return;
  PotionEffect effect=new PotionEffect(type,ticks,amp,true,false);long now=System.currentTimeMillis();
  if(e instanceof Player p&&positive(type)){
   var map=grants.computeIfAbsent(p.getUniqueId(),k->new HashMap<>());Grant g=map.get(type);PotionEffect prior=old;long priorEnd=old==null?0:old.getDuration()<0?Long.MAX_VALUE:now+old.getDuration()*50L;
   if(g!=null&&same(old,g,now)){prior=g.prior();priorEnd=g.priorExpires();}
   if(e.addPotionEffect(effect))map.put(type,new Grant(effect,now+ticks*50L,prior,priorEnd,active));
  }else e.addPotionEffect(effect);
 }
 static void suppressBenefit(Player p,PotionEffectType type){var map=grants.get(p.getUniqueId());if(map==null)return;Grant g=map.remove(type);if(map.isEmpty())grants.remove(p.getUniqueId());if(g==null)return;long now=System.currentTimeMillis();if(!same(p.getPotionEffect(type),g,now))return;p.removePotionEffect(type);if(g.prior()!=null&&g.priorExpires()>now){PotionEffect old=g.prior();int remaining=g.priorExpires()==Long.MAX_VALUE?-1:(int)Math.max(1,(g.priorExpires()-now)/50);p.addPotionEffect(new PotionEffect(type,remaining,old.getAmplifier(),old.isAmbient(),old.hasParticles(),old.hasIcon()));}}
 static void suppressBenefits(Player p){var map=grants.get(p.getUniqueId());if(map!=null)for(var type:new ArrayList<>(map.keySet()))suppressBenefit(p,type);}
 static void suppressPassiveBenefits(Player p){var map=grants.get(p.getUniqueId());if(map!=null)for(var entry:new ArrayList<>(map.entrySet()))if(!entry.getValue().active())suppressBenefit(p,entry.getKey());}
 static void suppressActiveBenefits(Player p){var map=grants.get(p.getUniqueId());if(map!=null)for(var entry:new ArrayList<>(map.entrySet()))if(entry.getValue().active())suppressBenefit(p,entry.getKey());}
 static void forget(Player p){grants.remove(p.getUniqueId());}
 static void clear(){grants.clear();}
}
