package dev.godshards;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.potion.*;
import java.util.*;
/** Requests never add amplifiers; a weaker request can resume after a stronger one expires. */
final class Effects {
 static void apply(LivingEntity e,PotionEffectType type,int seconds,int level){
  if(e.isDead()||seconds<=0||level<=0)return;
  int amp=(type.equals(PotionEffectType.STRENGTH)?Math.min(2,level):level)-1;
  var old=e.getPotionEffect(type);int ticks=seconds*20;
  if(old!=null&&(old.getAmplifier()>amp||old.getAmplifier()==amp&&old.getDuration()>=ticks))return;
  e.addPotionEffect(new PotionEffect(type,ticks,amp,true,false));
 }
}
