package dev.godshards;
import java.util.*;
import org.bukkit.event.entity.EntityDamageEvent;
final class CombatBudget {
 private record Amount(double base,double bonus,double reduction){}
 private final Map<EntityDamageEvent,Amount> amounts=new WeakHashMap<>();
 void bonus(EntityDamageEvent e,double fraction){adjust(e,fraction,0);}
 void reduction(EntityDamageEvent e,double fraction){adjust(e,0,fraction);}
 private void adjust(EntityDamageEvent e,double bonus,double reduction){
  Amount a=amounts.getOrDefault(e,new Amount(e.getDamage(),0,0));
  double b=Math.min(.35,Math.max(a.bonus(),bonus)),r=Math.min(.30,Math.max(a.reduction(),reduction));
  double value=e.getDamage()+a.base()*(b-a.bonus())*(1-a.reduction());
  e.setDamage(Math.max(0,value*(1-r)/(1-a.reduction())));
  amounts.put(e,new Amount(a.base(),b,r));
 }
}
