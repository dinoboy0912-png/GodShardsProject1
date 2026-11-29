package dev.godshards;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.potion.*;
import org.bukkit.util.Vector;
import java.util.*;
import static dev.godshards.Godshards.God.*;
/** Redesigned gameplay engine. All timers run on the server thread. */
final class AbilityEngine implements Listener {
 private final Godshards plugin;
 private final FloodField flood;
 record Spec(Godshards.God god,String id,int seconds){}
 record Hybrid(String id,String name,int seconds,int radius){}
 record Active(Player p,Godshards.God[] gods,String id,Location center,long end){}
 private final Map<String,Spec> standards=new LinkedHashMap<>();
 private final Map<String,Hybrid> hybrids=new LinkedHashMap<>();
 private final List<Active> active=new ArrayList<>();
 private record AbilityHit(UUID target,double hp){}
 private final Map<UUID,AbilityHit> damage=new HashMap<>();
 private final ImpactEffects impacts;
 private int visualTick,shotVisualTick;
 private boolean debug(){return plugin.getConfig().getBoolean("combat.debug-ability-hits",false);}
 private void debug(String message){if(debug())plugin.getLogger().info("[Ability combat] "+message);}
 private final Map<UUID,Integer> hits=new HashMap<>(), arrows=new HashMap<>();
 private final Map<UUID,Deque<Snapshot>> history=new HashMap<>();
 private final Map<UUID,Long> disarmed=new HashMap<>(), fallSafe=new HashMap<>(), rootedUntil=new HashMap<>();
 private final Map<UUID,Shot> shots=new HashMap<>();
 private record HealBlock(long until,double fraction){}
 private final Map<UUID,HealBlock> healingBlocked=new HashMap<>();
 private final Map<Active,Integer> pulseAge=new HashMap<>();
 private final Map<World,Weather> weather=new HashMap<>();
 private final Map<World,Clock> clocks=new HashMap<>();
 record Weather(boolean storm,boolean thunder,int weatherTicks,int thunderTicks,long end){}
 record Clock(long time,boolean daylight,long end){}
 record Snapshot(long time,Location pos,double health){}
 record Shot(Player owner,Location start,String id,Vector velocity,long expires,Active rain){}
 private record Phase(Player p,Godshards.God[] gods,String id,long until,long cooldownMs,long reserved,World world){}
 private final Map<String,Phase> phases=new HashMap<>();
 private final Map<Active,Map<UUID,Double>> rainDamage=new HashMap<>();
 private String phaseKey(Player p,String id){return p.getUniqueId()+"."+id;}
 private boolean phaseValid(Phase f){return allowed(f.p())&&f.p().getWorld()==f.world()&&Arrays.stream(f.gods()).allMatch(g->plugin.powered(f.p(),g)&&(!(f.id().startsWith("hybrid_")||f.id().startsWith("ultimate_"))||max(f.p(),g)));}
 long activeRemaining(Player p,String id){Phase f=phases.get(phaseKey(p,id));long n=now();return f!=null&&f.until()>n&&phaseValid(f)&&!suppressed(p,false)?DurationTimer.fromMillis(f.until()-n):0;}
 boolean casting(Player p,String id){return activeRemaining(p,id)>0;}
 private boolean reserve(Player p,Godshards.God[] gs,String id,int cd,int duration){long n=now(),ms=Math.max(1,end(p,gs[0],cd)-n),until=n+duration*1000L,reserved=until+ms;if(!plugin.recordHybrid(p,gs,id,reserved))return false;if(duration>0)phases.put(phaseKey(p,id),new Phase(p,gs,id,until,ms,reserved,p.getWorld()));return true;}
 private void finishPhase(Phase f,long finished){if(!phases.remove(phaseKey(f.p(),f.id()),f))return;long deadline=finished+f.cooldownMs();String key=f.p().getUniqueId()+"."+f.id();if(plugin.ready(key)==f.reserved())plugin.data.set("cooldowns."+key,deadline);for(var g:f.gods()){String shard="shard."+g+"."+f.id();if(plugin.ready(shard)==f.reserved())plugin.data.set("cooldowns."+shard,deadline);}plugin.save();}
 private void finishPhase(Player p,String id){Phase f=phases.get(phaseKey(p,id));if(f!=null)finishPhase(f,now());}
 private int duration(String id,boolean m){return switch(id){case "stormcaller","eternal_hunt"->m?180:120;case "flood"->m?120:60;case "deaths_domain","thorn_barrier","rage_mode","disarm"->m?20:15;case "soul_exchange"->10;case "afterimage"->m?20:10;case "oceans_grasp"->3;case "entanglement"->m?5:3;case "windstep"->5;case "phantom_moon"->m?45:30;case "temporal_dominion"->m?25:15;case "heavenly_arrow"->3;case "black_hole"->15;case "collapse"->7;default->0;};}

 AbilityEngine(Godshards p){plugin=p;flood=new FloodField(p);impacts=new ImpactEffects(p);
  add(ZEUS,"thunderbolt",30,"stormcaller",480);add(POSEIDON,"oceans_grasp",65,"flood",180);add(HADES,"deaths_domain",180,"soul_exchange",120);add(HERMES,"windstep",30,"afterimage",120);add(ARES,"disarm",90,"rage_mode",180);add(DEMETER,"entanglement",90,"thorn_barrier",120);add(APOLLO,"divine_sunrise",480,"heavenly_arrow",90);add(ARTEMIS,"eternal_hunt",480,"phantom_moon",180);add(CRONUS,"temporal_reversal",300,"temporal_dominion",180);add(CHAOS,"black_hole",180,"collapse",180);
  h("zeus_poseidon","Perfect Tempest",25,32);h("zeus_hades","Underworld Tempest",30,25);h("zeus_hermes","Living Lightning",25,15);h("zeus_ares","Thunderous Warfare",20,5);h("zeus_demeter","Stormroot Sanctuary",30,25);h("zeus_apollo","Heaven's Judgment",25,30);h("zeus_artemis","Thunder Moon",120,30);
  h("poseidon_hades","Abyssal Kingdom",30,25);h("poseidon_hermes","Riptide Rush",25,5);h("poseidon_ares","Wrath of the Ocean",30,25);h("poseidon_demeter","Sacred Waters",30,25);h("poseidon_apollo","Blessed Ocean",30,25);h("poseidon_artemis","Lunar Tide",20,25);
  h("hades_hermes","Phantom Reaper",20,10);h("hades_ares","Blood Reaper",25,15);h("hades_demeter","Withered Paradise",30,25);h("hades_apollo","Divine Eclipse",30,25);h("hades_artemis","Soul Hunter",30,40);
  h("hermes_ares","Spartan Blitz",25,5);h("hermes_demeter","Nature's Wind",30,4);h("hermes_apollo","Lightspeed",25,4);h("hermes_artemis","Silent Pursuit",25,40);h("ares_demeter","Thornbound Warrior",30,5);h("ares_apollo","Divine Crusader",30,5);h("ares_artemis","Bloodhunt",30,40);h("demeter_apollo","Garden of Heaven",30,30);h("demeter_artemis","Wild Hunt",30,30);h("apollo_artemis","Celestial Eclipse",30,30);
  Bukkit.getScheduler().runTaskTimer(plugin,this::tick,1,20);
  Bukkit.getScheduler().runTaskTimer(plugin,this::tickShots,1,1);
  Bukkit.getScheduler().runTaskTimer(plugin,this::tickMeteors,1,1);
  Bukkit.getScheduler().runTaskTimer(plugin,this::tickVisuals,1,4);
  Bukkit.getScheduler().runTaskTimer(plugin,this::tickTimeFreeze,1,1);
  Bukkit.getScheduler().runTaskTimer(plugin,this::tickVortices,1,1);
 }
 private void add(Godshards.God g,String a,int ac,String b,int bc){standards.put(a,new Spec(g,a,ac));standards.put(b,new Spec(g,b,bc));}
 private void h(String id,String n,int s,int r){hybrids.put(id,new Hybrid(id,n,s,r));}
 Collection<Hybrid> hybrids(){return Collections.unmodifiableCollection(hybrids.values());}
 List<String> ids(Godshards.God g){return standards.values().stream().filter(x->x.god()==g).map(Spec::id).toList();}
 String ultimateId(Godshards.God g){return switch(g){case ZEUS->"thunderfall";case POSEIDON->"wrath_of_seven_seas";case HADES->"deaths_judgment";case HERMES->"divine_acceleration";case ARES->"battlefield_of_olympus";case DEMETER->"toxic_paradise";case APOLLO->"sun_gods_wrath";case ARTEMIS->"eclipse_hunt";case CRONUS->"end_of_time";case CHAOS->"end_of_reality";};}
 int baseSeconds(String id){Spec s=standards.get(id);return s==null?0:cooldown(s.god(),id,s.seconds());}
 int ultimateSeconds(Godshards.God g){return cooldown(g,ultimateId(g),g.primordial()?600:300);}
 private int cooldown(Godshards.God g,String id,int n){return Math.max(1,plugin.getConfig().getInt("gods."+g.name().toLowerCase(Locale.ROOT)+".abilities."+id+".cooldown-seconds",n));}
 private long now(){return System.currentTimeMillis();}
 private boolean max(Player p,Godshards.God g){return plugin.favor(p,g)>=plugin.cap(g);}
 private boolean allowed(Player p){return plugin.healthy()&&p.isOnline()&&!p.isDead()&&!plugin.awakening(p)&&plugin.combatEnabled(p.getWorld())&&plugin.regions().combat(p,p.getLocation());}
 private boolean valid(Active a){return allowed(a.p())&&a.p().getWorld()==a.center().getWorld()&&Arrays.stream(a.gods()).allMatch(g->plugin.powered(a.p(),g)&&((a.gods().length==1&&!a.id().startsWith("ultimate_"))||max(a.p(),g)));}
 private boolean ready(Player p,Godshards.God[] gs,String id){if(phases.values().stream().anyMatch(f->f.id().equals(id)&&(f.p().equals(p)||Arrays.stream(gs).anyMatch(g->Arrays.asList(f.gods()).contains(g))))){p.sendMessage(ChatColor.AQUA+"Ability is still active.");return false;}long end=Math.max(plugin.ready("lock."+p.getUniqueId()),plugin.ready(p.getUniqueId()+"."+id));for(var g:gs)end=Math.max(end,plugin.ready("shard."+g+"."+id));if(end>now()){p.sendMessage(ChatColor.RED+"Cooldown: "+((end-now()+999)/1000)+"s");return false;}return true;}
 private long end(Player p,Godshards.God g,int secs){int f=plugin.favor(p,g);double reduction=g==CHAOS?0:f>=plugin.cap(g)?.15:f>=600?.10:f>=300?.05:0;double passive=Math.max(plugin.powered(p,CRONUS)?(max(p,CRONUS)?.20:.10):0,plugin.powered(p,CHAOS)?.20:0);reduction+=passive;double curse=g==APOLLO&&p.getWorld().getTime()>=13000?1.2:1;return now()+Math.round(secs*1000L*(1-reduction)*curse);}
 private void fx(LivingEntity e,PotionEffectType t,int s,int l){if(e instanceof Player q&&Effects.positive(t)&&suppressed(q,false))return;Effects.applyActive(e,t,s,l);}
 private void buff(Player p,int s,int str,int speed,int resist,int regen){fx(p,PotionEffectType.STRENGTH,s,str);fx(p,PotionEffectType.SPEED,s,speed);fx(p,PotionEffectType.RESISTANCE,s,resist);fx(p,PotionEffectType.REGENERATION,s,regen);}
 private List<LivingEntity> targets(Player p,Location c,int r){if(!allowed(p)||p.getWorld()!=c.getWorld())return List.of();return c.getWorld().getNearbyEntities(c,r,r,r).stream().filter(e->e instanceof LivingEntity l&&!(l instanceof ArmorStand)&&!l.isDead()&&plugin.hostile(p,l)&&e.getLocation().distanceSquared(c)<=r*r).map(e->(LivingEntity)e).toList();}
 private List<Player> allies(Player p,Location c,int r){return c.getWorld().getPlayers().stream().filter(q->q.getLocation().distanceSquared(c)<=r*r&&plugin.allied(p,q)&&plugin.regions().combat(q,q.getLocation())).toList();}
 private LivingEntity aimed(Player p,int r){var hit=p.getWorld().rayTraceEntities(p.getEyeLocation(),p.getEyeLocation().getDirection(),r,.4,e->e instanceof LivingEntity l&&plugin.hostile(p,l)&&!(l instanceof ArmorStand));return hit!=null&&hit.getHitEntity() instanceof LivingEntity l&&p.hasLineOfSight(l)?l:null;}
 private void heal(Player p,double hearts){if(!p.isDead()&&!plugin.omniOwned(p))p.setHealth(Math.min(p.getMaxHealth(),p.getHealth()+reducedHealing(p,hearts*2)));}
 double reducedHealing(Entity e,double hp){if(e instanceof Player p&&plugin.omniActive(p))return Math.max(0,hp);HealBlock b=healingBlocked.get(e.getUniqueId());return Math.max(0,hp)*(b!=null&&b.until()>now()?1-b.fraction():1);}
 List<String> dummyEffects(LivingEntity e){List<String> result=new ArrayList<>();UUID id=e.getUniqueId();long n=now();long root=rootedUntil.getOrDefault(id,0L);if(root>n)result.add("Rooted ("+DurationTimer.fromMillis(root-n)+"s; no knockback)");long freeze=freezeRemaining(e);if(freeze>0)result.add("Time frozen ("+freeze+"s; no knockback)");long disarm=disarmed.getOrDefault(id,0L);if(disarm>n)result.add("Disarmed ("+DurationTimer.fromMillis(disarm-n)+"s)");HealBlock b=healingBlocked.get(id);if(b!=null&&b.until()>n)result.add("Healing reduction "+Math.round(b.fraction()*100)+"% ("+DurationTimer.fromMillis(b.until()-n)+"s)");for(var entry:judgment.entrySet())if(entry.getValue().containsKey(id)&&entry.getKey().end()>n)result.add("Final Judgment marked ("+String.format(Locale.ROOT,"%.2f",entry.getValue().get(id))+" stored hearts)");return result;}
 void clearDummyEffects(LivingEntity e){UUID id=e.getUniqueId();disarmed.remove(id);rootedUntil.remove(id);healingBlocked.remove(id);for(var marks:judgment.values())marks.remove(id);}
 private void pull(Player p,LivingEntity e,Location c){if(e instanceof Player q&&plugin.omniActive(q))return;Vector v=c.toVector().subtract(e.getLocation().toVector());if(v.lengthSquared()>1)force(e,v.normalize().multiply(.7).setY(.15));}
 private void lightning(Player p,LivingEntity e,double h){e.getWorld().strikeLightningEffect(e.getLocation());hurt(p,e,h,false);}
 private void hurt(Player p,LivingEntity e,double hearts,boolean arrow){
  if(!allowed(p)||timeFrozen(p)||(!plugin.hostile(p,e)&&!friendlyChaos(p,e))||e.isDead()||!e.isValid()||e.isInvulnerable()||damage.containsKey(p.getUniqueId())){debug("Skipped hit: "+p.getName()+" -> "+e.getName()+" (invalid, protected, allied or recursive)");return;}
  if(e instanceof Player q&&(q.getGameMode()==GameMode.CREATIVE||q.getGameMode()==GameMode.SPECTATOR||plugin.awakening(q))){debug("Skipped immune player: "+q.getName());return;}
  double hp=Math.min(arrow?8:6,Math.max(0,hearts))*2;
  if(e instanceof Player q){hp*=1-(plugin.omni==null?0:plugin.omni.resistance(q));double reduction=suppressed(q,true)?0:(plugin.powered(q,CRONUS)?(max(q,CRONUS)?.20:.10):0);hp*=1-reduction;if(plugin.powered(q,CHAOS)&&damageOrigin==CRONUS)hp*=1.2;}
  hp=Math.min(arrow?16:12,hp);if(hp<=0)return;
  double before=e.getHealth(),absorption=e.getAbsorptionAmount();int oldDelay=e.getNoDamageTicks();
  damage.put(p.getUniqueId(),new AbilityHit(e.getUniqueId(),hp));
  // Make distinct ability hits independent of vanilla melee hurt immunity; never bypass a cancelled event.
  try{e.setNoDamageTicks(0);e.damage(hp,p);}finally{e.setNoDamageTicks(Math.max(oldDelay,e.getNoDamageTicks()));damage.remove(p.getUniqueId());}
  debug(p.getName()+" -> "+e.getName()+" requested="+hp+" HP, health loss="+(before-e.getHealth())+", absorption loss="+(absorption-e.getAbsorptionAmount()));
 }
 boolean isAbilityDamage(Player p){return damage.containsKey(p.getUniqueId());}
 @SuppressWarnings("deprecation") @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void trueDamage(EntityDamageByEntityEvent e){
  if(!(e.getDamager() instanceof Player p))return;AbilityHit hit=damage.get(p.getUniqueId());if(hit==null||!hit.target().equals(e.getEntity().getUniqueId()))return;
  e.setDamage(hit.hp());for(var mod:EntityDamageEvent.DamageModifier.values())if(mod!=EntityDamageEvent.DamageModifier.BASE&&mod!=EntityDamageEvent.DamageModifier.ABSORPTION&&e.isApplicable(mod))e.setDamage(mod,0);
  if(e.isApplicable(EntityDamageEvent.DamageModifier.ABSORPTION)&&e.getEntity() instanceof LivingEntity l)e.setDamage(EntityDamageEvent.DamageModifier.ABSORPTION,-Math.min(l.getAbsorptionAmount(),e.getDamage()));
 }
 @EventHandler(priority=EventPriority.MONITOR) public void traceAbilityDamage(EntityDamageByEntityEvent e){if(!debug()||!(e.getDamager() instanceof Player p))return;AbilityHit hit=damage.get(p.getUniqueId());if(hit!=null&&hit.target().equals(e.getEntity().getUniqueId()))debug("Event: "+e.getEntity().getName()+" cancelled="+e.isCancelled()+" final="+e.getFinalDamage()+" HP");}
 void addHitBonus(EntityDamageByEntityEvent e,Player p,LivingEntity target,double hp){Bukkit.getScheduler().runTask(plugin,()->{if(!e.isCancelled()&&e.getFinalDamage()>0&&target.isValid()&&!suppressed(p,true))hurt(p,target,hp/2,false);});}
 private void weather(Player p,int s){World w=p.getWorld();if(w.getEnvironment()!=World.Environment.NORMAL)return;long until=now()+s*1000L;var old=weather.get(w);if(old==null)weather.put(w,new Weather(w.hasStorm(),w.isThundering(),w.getWeatherDuration(),w.getThunderDuration(),until));else weather.put(w,new Weather(old.storm(),old.thunder(),old.weatherTicks(),old.thunderTicks(),Math.max(until,old.end())));w.setStorm(true);w.setThundering(true);w.setWeatherDuration(s*20+40);w.setThunderDuration(s*20+40);}
 private void night(Player p,int s){World w=p.getWorld();if(w.getEnvironment()!=World.Environment.NORMAL)return;long until=now()+s*1000L;var old=clocks.get(w);if(old==null)clocks.put(w,new Clock(w.getTime(),Boolean.TRUE.equals(w.getGameRuleValue(GameRule.ADVANCE_TIME)),until));else clocks.put(w,new Clock(old.time(),old.daylight(),Math.max(old.end(),until)));w.setTime(18000);w.setGameRule(GameRule.ADVANCE_TIME,false);}
 private void start(Player p,Godshards.God[] gs,String id,int secs){Active a=new Active(p,gs,id,p.getLocation().clone(),now()+secs*1000L);active.add(a);if(Set.of("flood","zeus_poseidon","poseidon_hades","poseidon_ares").contains(id))flood.begin(p,a.center(),id.equals("flood")||id.equals("zeus_poseidon")?32:25,8,a.end(),()->valid(a));}
 private void dash(Player p,int blocks){if(immobilized(p))return;Vector v=p.getLocation().getDirection().setY(0);if(v.lengthSquared()>0){p.setVelocity(v.normalize().multiply(Math.min(3,blocks/4.0)).setY(.15));fallSafe.put(p.getUniqueId(),now()+5000);}}
 void cast(Player p,String input){String id=input.toLowerCase(Locale.ROOT);Spec s=standards.get(id);if(s==null||!allowed(p)||suppressed(p,false)||!plugin.powered(p,s.god())){p.sendMessage("Hold the required Godshard in an enabled area.");return;}var g=s.god();var gs=new Godshards.God[]{g};boolean m=max(p,g);LivingEntity t=null;
  if(Set.of("thunderbolt","oceans_grasp","disarm").contains(id)){t=aimed(p,id.equals("disarm")?(m?36:32):id.equals("thunderbolt")?25:20);if(t==null){p.sendMessage("No valid target.");return;}}
  if(Set.of("stormcaller","divine_sunrise","eternal_hunt").contains(id)&&p.getWorld().getEnvironment()!=World.Environment.NORMAL){p.sendMessage("This ability requires the Overworld.");return;}
  if(id.equals("flood")&&!flood.canStart(p)){p.sendMessage("Flood unavailable here (protected area, Nether, or overlapping flood).");return;}
  // A charged resurrection remains single-use, but does not prevent the sunrise cast.
  if(!ready(p,gs,id)||!reserve(p,gs,id,id.equals("flood")&&m?210:baseSeconds(id),duration(id,m)))return;
  impacts.cast(p,g,id,t==null?p.getLocation():t.getLocation());
  switch(id){
   case "thunderbolt"->{lightning(p,t,3);impacts.strike(p,t.getLocation(),"thunderbolt",impacts.color(ZEUS));}case "stormcaller"->weather(p,m?180:120);
   case "oceans_grasp"->{pull(p,t,p.getLocation());hurt(p,t,2,false);fx(t,PotionEffectType.SLOWNESS,3,2);impacts.strike(p,t.getLocation(),"oceans-grasp",impacts.color(POSEIDON));}case "flood"->start(p,gs,id,m?120:60);
   case "deaths_domain"->start(p,gs,id,m?20:15);case "soul_exchange"->{p.setHealth(Math.max(1,p.getHealth()-(m?2:6)));buff(p,10,2,m?3:2,0,0);}
   case "windstep"->dash(p,m?12:8);case "afterimage"->start(p,gs,id,m?20:10);
   case "disarm"->{disarmed.put(t.getUniqueId(),now()+(m?20:15)*1000L);fx(t,PotionEffectType.WEAKNESS,m?20:15,m?2:1);}case "rage_mode"->start(p,gs,id,m?20:15);
   case "entanglement"->{for(var e:targets(p,p.getLocation(),m?15:10)){root(e,m?5:3);hurt(p,e,m?2:1,false);}}case "thorn_barrier"->start(p,gs,id,m?20:15);
   case "divine_sunrise"->{World w=p.getWorld();Clock old=clocks.remove(w);if(old!=null){w.setGameRule(GameRule.ADVANCE_TIME,old.daylight());for(Phase f:new ArrayList<>(phases.values()))if(f.world()==w&&f.id().equals("eternal_hunt")){long rainEnd=active.stream().filter(a->a.p().equals(f.p())&&a.id().equals("eternal_hunt")).mapToLong(Active::end).max().orElse(now());if(rainEnd<=now())finishPhase(f,now());else phases.put(phaseKey(f.p(),f.id()),new Phase(f.p(),f.gods(),f.id(),rainEnd,f.cooldownMs(),f.reserved(),f.world()));}}w.setTime(0);plugin.data.set("sunrise."+p.getUniqueId(),true);plugin.save();}case "heavenly_arrow"->{Location from=p.getEyeLocation();Vector velocity=from.getDirection().normalize().multiply(m?4.5:3);Arrow a=p.launchProjectile(Arrow.class,velocity);a.setGravity(false);a.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);a.setPersistent(false);shots.put(a.getUniqueId(),new Shot(p,from,id,velocity,now()+3000,null));}
   case "eternal_hunt"->{night(p,m?180:120);start(p,gs,id,m?15:10);rain(active.get(active.size()-1),m?20:15);p.sendMessage(ChatColor.LIGHT_PURPLE+"ETERNAL HUNT — Night summoned; arrows rain around you!");}case "phantom_moon"->{arrows.put(p.getUniqueId(),5);start(p,gs,id,m?45:30);}
   case "temporal_reversal"->{var q=history.get(p.getUniqueId());if(q!=null){long time=now()-(m?10000:5000);Snapshot best=q.stream().min(Comparator.comparingLong(x->Math.abs(x.time()-time))).orElse(null);if(best!=null&&best.pos().getWorld()==p.getWorld()&&best.pos().getBlock().isPassable()&&best.pos().clone().add(0,1,0).getBlock().isPassable()&&plugin.regions().movement(p,p.getLocation(),best.pos())){p.teleport(best.pos());p.setHealth(Math.min(p.getMaxHealth(),best.health()));}}}case "temporal_dominion"->start(p,gs,id,m?25:15);case "black_hole"->{LivingEntity target=aimed(p,30);Location c=target==null?aimPoint(p,30):target.getLocation().add(0,1,0);active.add(new Active(p,gs,id,c,now()+15000));impacts.sound(c,"minecraft:entity.warden.sonic_charge",1.5f,.6f);}case "collapse"->start(p,gs,id,7);
  }p.sendMessage(ChatColor.GOLD+"Activated "+display(id));
 }
 boolean hasActiveCast(Player p){return phases.values().stream().anyMatch(f->f.p().equals(p)&&f.until()>now());}
 boolean hybridUnlocked(Player p){var pair=plugin.ascendedPair(p);return pair!=null&&pair.length==2&&Arrays.stream(pair).allMatch(g->plugin.powered(p,g)&&max(p,g))&&plugin.getConfig().getBoolean("ascension.hybrids."+pairKey(pair)+".enabled",true);}
 private String pairKey(Godshards.God[] pair){return Arrays.stream(pair).sorted().map(g->g.name().toLowerCase(Locale.ROOT)).reduce((a,b)->a+"_"+b).orElse("");}
 void ultimate(Player p,String input){Godshards.God g;try{g=Godshards.God.valueOf(input.toUpperCase(Locale.ROOT));}catch(Exception e){return;}var gs=new Godshards.God[]{g};String id="ultimate_"+g.name();if(!allowed(p)||suppressed(p,false)||!plugin.powered(p,g)||!max(p,g)){p.sendMessage("Ultimate requires maximum Favor and a held shard.");return;}if(hybridUnlocked(p)&&Arrays.asList(plugin.ascendedPair(p)).contains(g)){if(p.hasPermission("godshards.hybrid"))hybrid(p);else p.sendMessage("Hybrid permission required.");return;}if(active.stream().anyMatch(a->a.p()==p&&a.id().startsWith("ultimate_"))){p.sendMessage("An ultimate is already active.");return;}int s=switch(g){case ZEUS->10;case POSEIDON->10;case CRONUS,CHAOS->45;default->30;};if(!ready(p,gs,id)||!reserve(p,gs,id,ultimateSeconds(g),g==ZEUS?s+10:s))return;if(g==ZEUS){if(!immobilized(p))p.setVelocity(new Vector(0,1.65,0));fallSafe.put(p.getUniqueId(),now()+10000);}start(p,gs,id,s);impacts.cast(p,g,id,p.getLocation());if(g==CHAOS){Active a=active.get(active.size()-1);impacts.flash(a.center(),VOID,12);impacts.sound(a.center(),"minecraft:entity.ender_dragon.growl",2f,.55f);impacts.sound(a.center(),"minecraft:entity.generic.explode",2f,.65f);debug("END OF REALITY targets="+chaosTargets(a,vortexRadius(a),true).size());for(var t:chaosTargets(a,vortexRadius(a),true)){mark(a,t);blockHealing(t,.5*factor(p,t),1500);if(t instanceof Player q){if(factor(p,t)==1){Effects.suppressBenefits(q);plugin.clearDivineAttributes(q);}else Effects.suppressActiveBenefits(q);}chaosHurt(p,t,6,true);}for(Player q:p.getWorld().getPlayers())if(q.getLocation().distanceSquared(p.getLocation())<=1600){q.sendTitle(ChatColor.DARK_PURPLE+"END OF REALITY",ChatColor.LIGHT_PURPLE+"The last remnants of Olympus have been unleashed",10,70,15);q.sendMessage(ChatColor.DARK_PURPLE+"END OF REALITY — "+p.getName());}}if(g!=CHAOS)p.sendMessage(ChatColor.LIGHT_PURPLE+(g==CRONUS?"END OF TIME":display(ultimateId(g))));if(g==CRONUS){for(Player q:Bukkit.getOnlinePlayers()){q.sendTitle(ChatColor.DARK_PURPLE+"END OF TIME",ChatColor.GRAY+p.getName()+" has unleashed temporal power",10,70,15);if(!q.equals(p))q.sendMessage(ChatColor.DARK_PURPLE+"END OF TIME — "+p.getName()+" has activated Cronus's ultimate!");}}}
 void hybrid(Player p){
  if(!hybridUnlocked(p)||!allowed(p)||suppressed(p,false)){p.sendMessage("Equip your unlocked Ascension pair at maximum Favor.");return;}
  var gs=plugin.ascendedPair(p);String id=pairKey(gs);Hybrid h=hybrids.get(id);if(h==null)return;
  if(active.stream().anyMatch(a->a.p().equals(p)&&(a.id().startsWith("ultimate_")||a.id().startsWith("fusion_")))){p.sendMessage("An ultimate is already active.");return;}
  for(var g:gs)if(!ready(p,new Godshards.God[]{g},"ultimate_"+g.name()))return;
  String path="ascension.hybrids."+id;int secs=36;String cdId="hybrid_"+id;
  if(!ready(p,gs,cdId)||!reserve(p,gs,cdId,Math.max(1,plugin.getConfig().getInt(path+".cooldown-seconds",360)),secs))return;
  long end=now()+secs*1000L;Location center=p.getLocation().clone();
  for(var g:gs){String ultimate="ultimate_"+g.name();long deadline=now()+secs*1000L+(long)ultimateSeconds(g)*1000;plugin.data.set("cooldowns."+p.getUniqueId()+"."+ultimate,deadline);plugin.data.set("cooldowns.shard."+g+"."+ultimate,deadline);active.add(new Active(p,gs,ultimate,center.clone(),g==ZEUS?now()+12000:end));if(g==ZEUS&&!immobilized(p)){p.setVelocity(new Vector(0,1.65,0));fallSafe.put(p.getUniqueId(),now()+12000);}}
  plugin.save();active.add(new Active(p,gs,"fusion_"+id,center,end));impacts.models.hybridCore("fusion:"+p.getUniqueId(),gs[0],gs[1],center.clone().add(0,1,0),5,0);p.sendTitle(ChatColor.GOLD+h.name(),ChatColor.LIGHT_PURPLE+"Divine ultimate convergence",10,50,10);
 }
 static String display(String id){return Arrays.stream(id.toLowerCase(Locale.ROOT).split("_")).map(x->x.isEmpty()?x:Character.toUpperCase(x.charAt(0))+x.substring(1)).reduce((a,b)->a+" "+b).orElse(id);}
 long remaining(Player p,Godshards.God g,String id){if(casting(p,id))return 0;return Math.max(0,(Math.max(plugin.ready(p.getUniqueId()+"."+id),plugin.ready("shard."+g+"."+id))-now()+999)/1000);}
 private int tickCount;
 private void tick(){tickCount++;long n=now();for(Player p:Bukkit.getOnlinePlayers()){var q=history.computeIfAbsent(p.getUniqueId(),x->new ArrayDeque<>());q.add(new Snapshot(n,p.getLocation().clone(),p.getHealth()));while(q.size()>12)q.remove();if(!plugin.powered(p,APOLLO)&&plugin.data.getBoolean("sunrise."+p.getUniqueId())){plugin.data.set("sunrise."+p.getUniqueId(),null);plugin.save();}}
  unstableUntil.values().removeIf(x->x<=n);disarmed.values().removeIf(x->x<=n);fallSafe.values().removeIf(x->x<=n);healingBlocked.values().removeIf(x->x.until()<=n);weather.entrySet().removeIf(e->{if(e.getValue().end()>n)return false;restore(e.getKey(),e.getValue());return true;});clocks.entrySet().removeIf(e->{if(e.getValue().end()>n)return false;restore(e.getKey(),e.getValue());return true;});
  for(var it=active.iterator();it.hasNext();){Active a=it.next();boolean valid=valid(a);if(a.end()<=n||!valid||suppressed(a.p(),false)){if(a.id().equals("ultimate_CHAOS")){if(a.end()<=n&&valid&&!suppressed(a.p(),false))finishChaos(a);judgment.remove(a);unstableUntil.put(a.p().getUniqueId(),n+10000);Effects.suppressBenefit(a.p(),PotionEffectType.RESISTANCE);}if(valid&&!suppressed(a.p(),false)&&a.id().equals("black_hole"))blackHoleEnd(a);if(valid&&!suppressed(a.p(),false)&&a.id().equals("collapse"))collapseEnd(a);collapseImpact.remove(a);if(a.id().equals("phantom_moon"))arrows.remove(a.p().getUniqueId());heavenDamage.remove(a);rainDamage.remove(a);pulseAge.remove(a);it.remove();if(a.id().equals("ultimate_CHAOS")||a.id().equals("black_hole")||a.id().equals("collapse")||!valid||suppressed(a.p(),false))finishPhase(a.p(),a.id().startsWith("fusion_")?"hybrid_"+a.id().substring(7):hybrids.containsKey(a.id())?"hybrid_"+a.id():a.id());continue;}Godshards.God prior=damageOrigin;damageOrigin=a.id().startsWith("ultimate_")?Godshards.God.valueOf(a.id().substring(9)):a.gods()[0];try{pulse(a);}finally{damageOrigin=prior;}if(activeLanding.remove(a)){pulseAge.remove(a);it.remove();Phase f=phases.get(phaseKey(a.p(),a.id()));if(f!=null)phases.put(phaseKey(a.p(),a.id()),new Phase(f.p(),f.gods(),f.id(),n+10000,f.cooldownMs(),f.reserved(),f.world()));}}
  for(Phase f:new ArrayList<>(phases.values()))if(!phaseValid(f)||suppressed(f.p(),false)||f.until()<=n)finishPhase(f,Math.min(n,f.until()));
  // Keep the Artemis lock authoritative during the timed night, unless Sunrise cancels it.
  for(var it=clocks.entrySet().iterator();it.hasNext();){var e=it.next();World w=e.getKey();boolean ongoing=phases.values().stream().anyMatch(f->f.world()==w&&Set.of("eternal_hunt","hybrid_zeus_artemis","hybrid_poseidon_artemis").contains(f.id())&&phaseValid(f)&&f.until()>n);if(!ongoing){restore(w,e.getValue());it.remove();}else if(w.getEnvironment()==World.Environment.NORMAL){w.setTime(18000);w.setGameRule(GameRule.ADVANCE_TIME,false);}}
 }
 private void pulse(Active a){Player p=a.p();String id=a.id();if(id.startsWith("fusion_"))return;if(Set.of("black_hole","collapse","ultimate_CHAOS").contains(id)){chaosPulse(a);return;}int age=pulseAge.merge(a,1,Integer::sum);boolean five=(age-1)%5==0;Location c=a.center();int r=hybrids.containsKey(id)?Math.max(1,Math.min(64,plugin.getConfig().getInt("ascension.hybrids."+id+".radius-blocks",hybrids.get(id).radius()))):25;int str=0,spd=0,res=0,reg=0;double hit=0;boolean slow=false,weak=false,root=false,pull=false,light=false,poison=false,glow=false,allyHeal=false,blockHeal=false;int allyRes=0;
  switch(id){
   case "flood"->{r=32;pull=true;}case "deaths_domain"->{r=max(p,HADES)?12:12;weak=true;blockHeal=true;reg=2;}case "afterimage"->{fx(p,PotionEffectType.INVISIBILITY,2,1);return;}case "rage_mode"->{str=2;spd=max(p,ARES)?2:1;}case "thorn_barrier"->{c=p.getLocation();r=max(p,DEMETER)?7:5;hit=max(p,DEMETER)?2:1;res=1;}case "eternal_hunt"->{rain(a,max(p,ARTEMIS)?20:15);return;}case "phantom_moon"->{return;}case "temporal_dominion"->{r=max(p,CRONUS)?30:20;slow=true;weak=true;}
   case "ultimate_ZEUS"->{if(p.isOnGround()){impacts.strike(p,p.getLocation(),"thunderfall",impacts.color(ZEUS));for(var e:targets(p,p.getLocation(),a.gods().length==2?10:8))lightning(p,e,e.getLocation().distanceSquared(p.getLocation())<=16?6:a.gods().length==2?3.6:3);buff(p,10,0,2,0,0);activeLanding.add(a);}return;}
   case "ultimate_POSEIDON"->{r=15;pull=true;hit=3;res=2;}case "ultimate_HADES"->{r=15;blockHeal=true;glow=true;}case "ultimate_HERMES"->{spd=5;fallSafe.put(p.getUniqueId(),now()+2000);}case "ultimate_ARES"->{r=30;weak=true;blockHeal=true;res=2;}case "ultimate_DEMETER"->{r=25;poison=true;weak=true;blockHeal=true;allyHeal=true;reg=2;}case "ultimate_APOLLO"->{r=30;str=2;spd=2;res=2;reg=3;hit=3;light=true;glow=true;allyHeal=true;fx(p,PotionEffectType.FIRE_RESISTANCE,2,1);}case "ultimate_ARTEMIS"->{r=30;weak=true;glow=true;blockHeal=true;spd=3;res=2;fx(p,PotionEffectType.INVISIBILITY,2,1);for(var e:targets(p,c,r))fx(e,PotionEffectType.DARKNESS,2,1);}case "ultimate_CRONUS"->{r=30;str=2;spd=4;res=2;slow=true;weak=true;hit=1;}
   case "zeus_poseidon"->{str=2;spd=2;res=2;pull=true;hit=3;light=true;if(p.isInWater()){fx(p,PotionEffectType.HASTE,2,3);if(tickCount%2==0)heal(p,1);}}case "zeus_hades"->{c=p.getLocation();str=2;spd=2;res=1;reg=2;weak=true;blockHeal=true;hit=3;light=true;}case "zeus_hermes"->{spd=4;if(a.end()-now()>15000)fx(p,PotionEffectType.INVISIBILITY,2,1);}case "zeus_ares"->{str=2;}case "zeus_demeter"->{root=true;hit=2;light=true;allyHeal=true;reg=2;}case "zeus_apollo"->{res=2;reg=2;hit=2;light=true;}case "zeus_artemis"->{return;}
   case "poseidon_hades"->{reg=3;weak=true;blockHeal=true;}case "poseidon_hermes"->{spd=4;c=p.getLocation();pull=true;hit=1;fx(p,PotionEffectType.DOLPHINS_GRACE,2,1);}case "poseidon_ares"->{str=2;res=2;}case "poseidon_demeter"->{reg=3;allyHeal=true;root=true;poison=true;}case "poseidon_apollo"->{allyHeal=true;hit=1;for(Player q:allies(p,c,r))for(var t:List.of(PotionEffectType.POISON,PotionEffectType.WITHER,PotionEffectType.SLOWNESS,PotionEffectType.WEAKNESS))q.removePotionEffect(t);}case "poseidon_artemis"->{pull=true;hit=2;}
   case "hades_hermes"->{spd=3;fx(p,PotionEffectType.INVISIBILITY,2,1);}case "hades_ares"->{str=2;blockHeal=true;c=p.getLocation();}case "hades_demeter"->{weak=true;blockHeal=true;allyHeal=true;hit=2;}case "hades_apollo"->{str=2;res=2;reg=3;hit=2;light=true;}case "hades_artemis"->{glow=true;if(a.end()-now()>10000)fx(p,PotionEffectType.INVISIBILITY,2,1);}
   case "hermes_ares"->{str=2;spd=3;}case "hermes_demeter"->{spd=3;c=p.getLocation();slow=true;hit=1;allyHeal=true;}case "hermes_apollo"->{spd=4;res=2;reg=2;c=p.getLocation();hit=1;light=true;}case "hermes_artemis"->{spd=3;glow=true;fx(p,PotionEffectType.INVISIBILITY,2,1);}case "ares_demeter"->{str=2;reg=2;}case "ares_apollo"->{str=2;res=2;fx(p,PotionEffectType.FIRE_RESISTANCE,2,1);}case "ares_artemis"->{glow=true;}case "demeter_apollo"->{reg=3;res=2;allyHeal=true;allyRes=2;hit=2;blockHeal=true;}case "demeter_artemis"->{root=true;poison=true;slow=true;spd=2;fx(p,PotionEffectType.NIGHT_VISION,12,1);}case "apollo_artemis"->{str=2;spd=2;res=2;reg=2;glow=true;allyHeal=true;light=true;hit=1;fx(p,PotionEffectType.NIGHT_VISION,12,1);}
  }
  if(a.gods().length==2&&id.startsWith("ultimate_")){r=(int)Math.ceil(r*1.2);hit*=1.2;}if(age==1){String terrain=switch(id){case "ultimate_POSEIDON"->"wrath-of-seven-seas";case "deaths_domain"->"deaths-domain";case "ultimate_ARES"->"battlefield-of-olympus";case "ultimate_APOLLO"->"sun-gods-wrath";case "zeus_ares"->"thunderous-warfare";case "hades_apollo"->"divine-eclipse";default->null;};if(terrain!=null)impacts.strike(p,c,terrain,impacts.color(a.gods()[0]));}
  buff(p,2,str,spd,res,reg);if(allyHeal)for(Player q:allies(p,c,r)){if(q.equals(p)||!plugin.powered(q,CHAOS))fx(q,PotionEffectType.REGENERATION,2,reg==3?3:2);fx(q,PotionEffectType.RESISTANCE,2,allyRes);}if(!(slow||weak||root||pull||light||poison||glow||blockHeal||hit>0))return;
  int contacts=0;for(var e:targets(p,c,r)){if(slow)fx(e,PotionEffectType.SLOWNESS,2,3);if(weak)fx(e,PotionEffectType.WEAKNESS,2,2);if(root&&five)root(e,2);if(glow)fx(e,PotionEffectType.GLOWING,2,1);if(pull)pull(p,e,c);if(blockHeal){double fraction=switch(id){case "ultimate_ARES","ultimate_DEMETER","demeter_apollo"->.25;case "ultimate_ARTEMIS"->.30;default->.50;};long until=now()+2000;healingBlocked.merge(e.getUniqueId(),new HealBlock(until,fraction),(old,next)->old.until()>now()&&old.fraction()>next.fraction()?old:next);}if(five){if(hit>0){double amount=hit;if(id.equals("zeus_apollo")){var perTarget=heavenDamage.computeIfAbsent(a,k->new HashMap<>());double used=perTarget.getOrDefault(e.getUniqueId(),0.0);amount=Math.min(amount,Math.max(0,6-used));perTarget.put(e.getUniqueId(),used+amount);}if(amount>0){if(contacts++<8){impacts.contact(p,e.getLocation(),a.gods()[0]);if(a.gods().length>1)impacts.contact(p,e.getLocation(),a.gods()[1]);}if(light)lightning(p,e,amount);else hurt(p,e,amount,false);}}if(poison)hurt(p,e,1,false);}}
 }
 private final Map<Active,Integer> absorbed=new HashMap<>();
 private final Map<Active,Set<UUID>> captured=new HashMap<>();
 private int vortexTick;
 private boolean vortex(Active a){return a.id().equals("black_hole")||a.id().equals("ultimate_CHAOS");}
 private int vortexRadius(Active a){return VortexGrowth.radius(a.id().equals("ultimate_CHAOS"),absorbed.getOrDefault(a,0));}
 private double vortexPower(Active a){return VortexGrowth.power(absorbed.getOrDefault(a,0));}
 private int domainSquared(Active a){int r=vortexRadius(a);return r*r;}
 private Location vortexFocus(Active a){return a.center().clone().add(0,a.id().equals("ultimate_CHAOS")?7:4,0);}
 private void tickVortices(){
  vortexTick++;impacts.tickDebris();absorbed.keySet().retainAll(active);captured.keySet().retainAll(active);
  for(Active a:active){if(!vortex(a)||a.end()<=now()||!valid(a)||suppressed(a.p(),false)){captured.remove(a);continue;}
   boolean ult=a.id().equals("ultimate_CHAOS");int r=vortexRadius(a);Location focus=vortexFocus(a);
   if(vortexTick%20==0){int total=absorbed.getOrDefault(a,0);int cap=Math.max(0,Math.min(320,plugin.getConfig().getInt("terrain-destruction."+(ult?"reality-absorption":"black-hole-absorption")+".max-total",ult?160:80)));int gained=impacts.absorb(a.p(),a.center(),focus,r,Math.max(0,cap-total),ult);absorbed.put(a,total+gained);}
   Set<UUID> victims=captured.computeIfAbsent(a,k->new HashSet<>());
   if(vortexTick%4==0||victims.isEmpty())for(var t:chaosTargets(a,r,ult))victims.add(t.getUniqueId());
   for(var it=victims.iterator();it.hasNext();){Entity ent=Bukkit.getEntity(it.next());if(!(ent instanceof LivingEntity t)||t.getWorld()!=focus.getWorld()||!eligibleChaos(a.p(),t,ult)||t.getLocation().distanceSquared(a.center())>(r+8)*(r+8)){it.remove();continue;}if(immobilized(t)||t instanceof Player q&&plugin.omniActive(q))continue;
    Vector delta=focus.toVector().subtract(t.getLocation().toVector());double dist=delta.length(),f=ult?factor(a.p(),t):1,power=vortexPower(a);Vector motion=dist>.45?delta.normalize().multiply(Math.min(1.5,.35+dist*.10)*power*f):new Vector();
    motion.setY(Math.max(-.65,Math.min(.95, motion.getY()+ (dist<1?.08:.22)*f)));force(t,motion);t.setFallDistance(0);
   }
  }
 }
 private final Map<Active,Map<UUID,Double>> judgment=new HashMap<>();
 private final Map<Active,Location> collapseImpact=new HashMap<>();
 private final Map<UUID,Long> unstableUntil=new HashMap<>();
 private boolean chaosFriendly=false;
 
 private boolean judgmentRelease=false;
 private Godshards.God damageOrigin;
 boolean unstable(Player p){return unstableUntil.getOrDefault(p.getUniqueId(),0L)>now();}
 private boolean friendlyChaos(Player p,LivingEntity e){return chaosFriendly&&e instanceof Player q&&!p.equals(q)&&plugin.allied(p,q)&&p.getWorld()==q.getWorld()&&p.getWorld().getPVP()&&plugin.regions().combat(p,p.getLocation())&&plugin.regions().combat(p,q.getLocation());}
 private boolean eligibleChaos(Player p,LivingEntity e,boolean friends){if(e.isDead()||!e.isValid()||e.isInvulnerable()||e instanceof ArmorStand||e instanceof Player q&&(q.getGameMode()==GameMode.CREATIVE||q.getGameMode()==GameMode.SPECTATOR||plugin.awakening(q)))return false;if(plugin.hostile(p,e))return true;if(!friends)return false;return e instanceof Player q&&!p.equals(q)&&plugin.allied(p,q)&&p.getWorld()==q.getWorld()&&p.getWorld().getPVP()&&plugin.regions().combat(p,p.getLocation())&&plugin.regions().combat(p,q.getLocation())&&q.getGameMode()!=GameMode.CREATIVE&&q.getGameMode()!=GameMode.SPECTATOR;}
 private List<LivingEntity> chaosTargets(Active a,int radius,boolean friends){return a.center().getWorld().getNearbyEntities(a.center(),radius,radius,radius).stream().filter(e->e instanceof LivingEntity l&&!(l instanceof ArmorStand)&&!l.isDead()&&e.getLocation().distanceSquared(a.center())<=radius*radius&&eligibleChaos(a.p(),l,friends)).map(e->(LivingEntity)e).toList();}
 private double factor(Player p,LivingEntity e){return e instanceof Player q&&plugin.allied(p,q)?.5:1;}
 private void chaosHurt(Player p,LivingEntity e,double h,boolean friends){boolean old=chaosFriendly;chaosFriendly=friends;try{hurt(p,e,h*(friends?factor(p,e):1),false);}finally{chaosFriendly=old;}}
 boolean suppressed(Player p,boolean passive){if(plugin.omni!=null&&(passive?plugin.omni.severed(p):plugin.omni.activeSevered(p)))return true;if(plugin.omniActive(p))return false;if(plugin.omniOwned(p))return true;if(!passive&&timeFrozen(p))return true;for(Active a:active){if(a.end()<=now()||a.p().equals(p)||!valid(a)||a.center().getWorld()!=p.getWorld())continue;boolean ult=a.id().equals("ultimate_CHAOS");if(!ult&&!a.id().equals("black_hole"))continue;if(passive&&(!ult||plugin.allied(a.p(),p)))continue;if(p.getLocation().distanceSquared(a.center())<=domainSquared(a)&&eligibleChaos(a.p(),p,ult))return true;}return false;}
 private Location aimPoint(Player p,int range){Location from=p.getEyeLocation();Vector dir=from.getDirection().normalize();Location last=from;for(double i=.5;i<=range;i+=.5){Location at=from.clone().add(dir.clone().multiply(i));if(!flightAllowed(p,at))break;last=at;if(!at.getBlock().isPassable())break;}return last;}
 String testTerrain(Player p){if(!allowed(p)||timeFrozen(p))return "Terrain test unavailable while frozen, awakening or in a protected world.";return impacts.crater(p,aimPoint(p,12),"black-hole");}
 private void mark(Active a,LivingEntity t){judgment.computeIfAbsent(a,k->new HashMap<>()).putIfAbsent(t.getUniqueId(),0.0);}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void storeChaosDamage(EntityDamageByEntityEvent e){
  if(judgmentRelease||!(e.getEntity() instanceof LivingEntity t))return;
  Player p=e.getDamager() instanceof Player q?q:e.getDamager() instanceof Projectile projectile&&projectile.getShooter() instanceof Player q?q:null;
  if(p==null)return;
  for(var a:active){if(!a.id().equals("ultimate_CHAOS")||!a.p().equals(p)||!valid(a)||a.end()<=now())continue;
   var marks=judgment.get(a);if(marks!=null&&marks.containsKey(t.getUniqueId())){double amount=Math.min(t.getHealth(),Math.max(0,e.getFinalDamage()))*.15;marks.computeIfPresent(t.getUniqueId(),(key,old)->Math.min(6,old+amount));}
  }
 }
 private void finishChaos(Active a){
  judgmentRelease=true;try{for(var entry:new HashMap<>(judgment.getOrDefault(a,Map.of())).entrySet()){
   Entity entity=Bukkit.getEntity(entry.getKey());if(entity instanceof LivingEntity t&&eligibleChaos(a.p(),t,true)){
    double f=factor(a.p(),t),hearts=Math.min(6*f,entry.getValue());
    if(hearts>0){t.getWorld().spawnParticle(Particle.PORTAL,t.getLocation().add(0,1,0),30,.4,.8,.4,.12);chaosHurt(a.p(),t,hearts/f,true);}
   }
  }}finally{judgmentRelease=false;}
 }
 private void blackHoleEnd(Active a){impacts.strike(a.p(),a.center(),"black-hole",VOID);for(var t:chaosTargets(a,vortexRadius(a),false)){hurt(a.p(),t,4*vortexPower(a),false);Vector v=t.getLocation().toVector().subtract(a.center().toVector());if(v.lengthSquared()>.01)force(t,v.normalize().multiply(1.2).setY(.35));}a.center().getWorld().spawnParticle(Particle.PORTAL,a.center(),100,2,2,2,.5);}
 private void collapseEnd(Active a){Location c=collapseImpact.get(a);if(c==null)return;impacts.strike(a.p(),c,"collapse",VOID);for(var t:targets(a.p(),c,10)){hurt(a.p(),t,6,false);fx(t,PotionEffectType.WEAKNESS,10,2);}c.getWorld().spawnParticle(Particle.PORTAL,c,120,2,2,2,.5);}
 private void chaosPulse(Active a){Player p=a.p();String id=a.id();int age=pulseAge.merge(a,1,Integer::sum);Location c=a.center();World w=c.getWorld();
  if(id.equals("collapse")){
   if(age<=5){Location eye=p.getEyeLocation(),at=aimPoint(p,60);Vector dir=at.toVector().subtract(eye.toVector());double length=dir.length();
    if(length>.01){dir.normalize();var hit=w.rayTraceEntities(eye,dir,length,.7,e->e instanceof LivingEntity l&&!(l instanceof ArmorStand)&&plugin.hostile(p,l));
     if(hit!=null&&hit.getHitEntity() instanceof LivingEntity t){at=hit.getHitPosition().toLocation(w);hurt(p,t,1,false);}
     collapseImpact.put(a,at);impacts.line(eye,at,VOID,Color.fromRGB(230,186,255));
    }else collapseImpact.put(a,at);
   }else if(collapseImpact.containsKey(a)){Location at=collapseImpact.get(a);impacts.ring(at,Math.min(10,2+age),VOID,32,age*.25);impacts.sound(at,"minecraft:block.respawn_anchor.charge",.8f,.65f);}
   return;
  }
  if(id.equals("ultimate_CHAOS")){realityPulse(a,age);return;}
  w.spawnParticle(Particle.PORTAL,c.clone().add(0,1,0),60,2,2,2,.2);
  for(var t:chaosTargets(a,vortexRadius(a),false)){fx(t,PotionEffectType.SLOWNESS,2,3);fx(t,PotionEffectType.DARKNESS,2,1);if(age%3==0)hurt(p,t,vortexPower(a),false);}
 }
 // END OF REALITY uses distinct attacks, bounded meteor waves and a fixed domain.
 private record Meteor(Active owner,Location impact,Location top,Display visual,int age){}
 private final List<Meteor> meteors=new ArrayList<>();
 private static final Color VOID=Color.fromRGB(133,38,219), LUNAR=Color.fromRGB(22,8,35), SOLAR=Color.fromRGB(255,194,42), VINES=Color.fromRGB(75,190,55);
 private void dust(Location at,Color color,float size,int count,double spread){at.getWorld().spawnParticle(Particle.DUST,at,count,spread,spread,spread,0,new Particle.DustOptions(color,size));}
 private void beam(Player p,Location at,Color outer,Color inner){Location top=at.clone();for(int y=1;y<=12;y++){Location next=at.clone().add(0,y,0);if(!flightAllowed(p,next))break;top=next;}impacts.models.flashBeam(outer.equals(LUNAR)?AbilityModels.BLACK_LUNAR:AbilityModels.id(APOLLO,AbilityModels.BEAM),at,top,2.4f);for(int y=0;y<=12;y++){Location point=at.clone().add(0,y,0);if(!flightAllowed(p,point))break;dust(point,outer,1.6f,3,.18);dust(point,inner,.8f,1,.03);}}
 // One domain-adapted ultimate for each original god; no separate ownership or cooldowns.
 private static final Godshards.God[] OLYMPUS={ZEUS,POSEIDON,HADES,HERMES,ARES,DEMETER,APOLLO,ARTEMIS};
 private static final String[] OLYMPUS_NAMES={"Thunderfall","Wrath of the Seven Seas","Death's Judgment","Divine Acceleration","Battlefield of Olympus","Toxic Paradise","Sun God's Wrath","Eclipse Hunt"};
 private boolean olympusActive(Player p,Godshards.God god){return active.stream().anyMatch(a->a.p().equals(p)&&a.id().equals("ultimate_CHAOS")&&a.end()>now()&&valid(a)&&!suppressed(p,false)&&p.getLocation().distanceSquared(a.center())<=domainSquared(a)&&pulseAge.getOrDefault(a,0)>0&&OLYMPUS[OlympusCycle.phase(pulseAge.get(a))]==god);}
 private boolean olympusMarked(Player p,LivingEntity t,Godshards.God god){return olympusActive(p,god)&&active.stream().anyMatch(a->a.p().equals(p)&&a.id().equals("ultimate_CHAOS")&&a.center().getWorld()==t.getWorld()&&t.getLocation().distanceSquared(a.center())<=domainSquared(a)&&judgment.getOrDefault(a,Map.of()).containsKey(t.getUniqueId()));}
 private void realityPulse(Active a,int age){
  Player p=a.p();Location c=a.center();World w=c.getWorld();buff(p,2,2,4,3,3);
  int stage=OlympusCycle.phase(age);var god=OLYMPUS[stage];boolean first=OlympusCycle.starts(age);
  boolean inside=p.getLocation().distanceSquared(c)<=domainSquared(a);
  Location focus=c.clone().add(0,4,0);String key=p.getUniqueId()+":olympus";
  impacts.models.core(key,god,focus,3.5f,age*.6f,1400);
  impacts.models.ring(key+":ring",god,c.clone().add(0,.35,0),24,age*.14f,1200);
  if(first){p.sendMessage(ChatColor.LIGHT_PURPLE+"Death of Olympus: "+god.name()+" — "+OLYMPUS_NAMES[stage]);impacts.sound(c,"minecraft:block.beacon.activate",1f,.75f);impacts.models.burst(god,c.clone().add(0,1,0),5);if(god==ZEUS){w.strikeLightningEffect(c);impacts.strike(p,c,"thunderfall",impacts.color(ZEUS));}if(god==POSEIDON)impacts.strike(p,c,"wrath-of-seven-seas",impacts.color(POSEIDON));if(god==ARES)impacts.strike(p,c,"battlefield-of-olympus",impacts.color(ARES));if(god==APOLLO)impacts.strike(p,c,"sun-gods-wrath",impacts.color(APOLLO));}
  if(inside)switch(god){
   case ZEUS->fallSafe.put(p.getUniqueId(),now()+3000);
   case POSEIDON->{fx(p,PotionEffectType.RESISTANCE,2,3);fx(p,PotionEffectType.WATER_BREATHING,2,1);}
   case HERMES->{fx(p,PotionEffectType.SPEED,2,5);fallSafe.put(p.getUniqueId(),now()+3000);}
   case ARES->fx(p,PotionEffectType.RESISTANCE,2,3);
   case DEMETER,APOLLO->{fx(p,PotionEffectType.REGENERATION,2,3);if(god==APOLLO)fx(p,PotionEffectType.FIRE_RESISTANCE,2,1);}
   case ARTEMIS->{fx(p,PotionEffectType.INVISIBILITY,2,1);fx(p,PotionEffectType.NIGHT_VISION,2,1);}
   default->{}
  }
  List<LivingEntity> victims=chaosTargets(a,vortexRadius(a),true);if(age%5==0)debug("Reality pulse targets="+victims.size());
  int visuals=0;
  for(var t:victims){if(t.isDead())continue;double f=factor(p,t);int seconds=f<1?1:2;mark(a,t);
   
   fx(t,PotionEffectType.SLOWNESS,seconds,f<1?2:3);fx(t,PotionEffectType.DARKNESS,seconds,1);fx(t,PotionEffectType.WEAKNESS,seconds,f<1?1:2);
   blockHealing(t,.5*f,1500);if(t instanceof Player q){if(f==1){Effects.suppressBenefits(q);plugin.clearDivineAttributes(q);}else Effects.suppressActiveBenefits(q);}
   if(age%5==0)chaosHurt(p,t,vortexPower(a),true);
   if(t.isDead())continue;Location at=t.getLocation().add(0,.5,0);boolean show=visuals++<8;
   switch(god){
    case ZEUS->{if(first){if(show){w.strikeLightningEffect(at);impacts.models.flashBeam(AbilityModels.id(ZEUS,AbilityModels.BEAM),at.clone().add(0,9,0),at,1.3f);impacts.models.burst(ZEUS,at,4);}chaosHurt(p,t,t.getLocation().distanceSquared(c)<=16?6:3,true);pushFrom(t,c,.9*f);}}
    case POSEIDON->{pullToward(t,c,1.0*f);if(show)impacts.models.ring(key+":wave:"+t.getUniqueId(),POSEIDON,at,3,age*.3f,900);if(first)chaosHurt(p,t,3,true);}
    case HADES->{fx(t,PotionEffectType.GLOWING,seconds,1);if(show&&first)impacts.models.burst(HADES,at,3);}
    case HERMES->{if(show&&first)impacts.models.burst(HERMES,at,2);}
    case ARES->{fx(t,PotionEffectType.WEAKNESS,seconds,f<1?1:2);if(show&&first)impacts.models.burst(ARES,at,3);}
    case DEMETER->{if(show&&first)impacts.models.burst(DEMETER,at,3);if(f==1)fx(t,PotionEffectType.POISON,2,2);if(first)chaosHurt(p,t,1,true);/* Allies receive scaled true damage rather than unscaled poison. */}
    case APOLLO->{fx(t,PotionEffectType.GLOWING,seconds,1);if(first){if(show)beam(p,at,SOLAR,Color.fromRGB(255,247,193));chaosHurt(p,t,3,true);}}
    case ARTEMIS->{fx(t,PotionEffectType.GLOWING,seconds,1);if(first){if(show)beam(p,at,LUNAR,VOID);chaosHurt(p,t,2,true);}}
    default->{}
   }
  }
  if(age%5==0&&a.end()-now()>1100)meteorWave(a,victims);
 }
 @EventHandler(priority=EventPriority.MONITOR) public void olympusKill(EntityDeathEvent e){Player p=e.getEntity().getKiller();if(p!=null&&plugin.hostile(p,e.getEntity())&&(olympusMarked(p,e.getEntity(),HADES)||olympusMarked(p,e.getEntity(),ARTEMIS)))heal(p,3);}
 private void pullToward(LivingEntity t,Location center,double strength){Vector v=center.toVector().subtract(t.getLocation().toVector());if(v.lengthSquared()>.1)force(t,v.normalize().multiply(strength).setY(.12*strength));}
 private void pushFrom(LivingEntity t,Location center,double strength){Vector v=t.getLocation().toVector().subtract(center.toVector());if(v.lengthSquared()>.1)force(t,v.normalize().multiply(strength).setY(.18*strength));}
 private void blockHealing(LivingEntity target,double fraction,long ms){long end=now()+ms;var old=healingBlocked.get(target.getUniqueId());if(old!=null&&old.until()>now()&&old.fraction()>fraction)return;healingBlocked.put(target.getUniqueId(),new HealBlock(end,fraction));}
 private void meteorWave(Active a,List<LivingEntity> victims){
  // At most eight separated impact locations per wave, including empty-space impacts.
  List<Location> sites=new ArrayList<>();for(var t:victims){if(sites.size()>=8)break;Location at=t.getLocation();if(!t.isDead()&&sites.stream().noneMatch(l->l.distanceSquared(at)<64)&&spawnMeteor(a,at))sites.add(at);}
  for(int attempts=0;attempts<20&&sites.size()<4;attempts++){double angle=Math.random()*Math.PI*2,dist=8+Math.random()*27;Location at=a.center().clone().add(Math.cos(angle)*dist,0,Math.sin(angle)*dist);if(!flightAllowed(a.p(),at))continue;for(int d=0;d<6&&flightAllowed(a.p(),at.clone().add(0,-1,0))&&at.clone().add(0,-1,0).getBlock().isPassable();d++)at.subtract(0,1,0);if(sites.stream().noneMatch(l->l.distanceSquared(at)<64)&&spawnMeteor(a,at))sites.add(at);}
 }
 private boolean spawnMeteor(Active a,Location impact){
  if(meteors.size()>=32||!flightAllowed(a.p(),impact))return false;Location top=impact.clone().add(0,12,0);while(top.getY()>impact.getY()+2&&!flightAllowed(a.p(),top))top.subtract(0,1,0);if(top.getY()<=impact.getY()+2)return false;
  Display display=null;try{display=impacts.models.meteor(top);}catch(RuntimeException ex){debug("Meteor model unavailable: "+ex.getMessage());}meteors.add(new Meteor(a,impact.clone(),top,display,0));return true;
 }
 private void tickMeteors(){
  for(var it=meteors.listIterator();it.hasNext();){Meteor m=it.next();Active a=m.owner();Player p=a.p();int age=m.age()+1;
   if(!active.contains(a)||a.end()<=now()||!valid(a)||suppressed(p,false)||!flightAllowed(p,m.impact())){if(m.visual()!=null)m.visual().remove();it.remove();continue;}
   if(age>=20){if(m.visual()!=null)m.visual().remove();it.remove();Location at=m.impact();impacts.strike(p,at,"reality-meteor",VOID);dust(at,VOID,2.5f,35,1.2);at.getWorld().spawnParticle(Particle.PORTAL,at,45,.8,.8,.8,.15);for(Entity e:at.getWorld().getNearbyEntities(at,5,5,5))if(e instanceof LivingEntity l&&eligibleChaos(p,l,true)&&l.getLocation().distanceSquared(at)<=25&&l.getLocation().distanceSquared(a.center())<=domainSquared(a)){mark(a,l);chaosHurt(p,l,3*vortexPower(a),true);}continue;}
   Location at=m.top().clone().add(m.impact().toVector().subtract(m.top().toVector()).multiply(Math.max(0,(age-8)/12.0)));if(!flightAllowed(p,at)){if(m.visual()!=null)m.visual().remove();it.remove();continue;}if(m.visual()!=null&&m.visual().isValid())m.visual().teleport(at);dust(at,VOID,1.8f,3,.24);if(age%4==0)for(int i=0;i<16;i++){double angle=i*Math.PI/8;Location warning=m.impact().clone().add(5*Math.cos(angle),.15,5*Math.sin(angle));if(flightAllowed(p,warning))dust(warning,VOID,1.3f,1,0);}it.set(new Meteor(a,m.impact(),m.top(),m.visual(),age));
  }
 }
 // Cosmetic only: the clock never decides who is frozen or how long the ultimate lasts.
 private final Map<UUID,Active> clockVisuals=new HashMap<>();
 private void tickCronusClocks(){
  long n=now();boolean enabled=impacts.models.enabled()&&plugin.getConfig().getBoolean("visuals.cronus-clock",true);
  if(!enabled){for(UUID id:clockVisuals.keySet())impacts.models.removeClock("cronus-clock:"+id);clockVisuals.clear();return;}
  Set<UUID> running=new HashSet<>();
  for(Active a:active){if(!a.id().equals("ultimate_CRONUS")||a.end()<=n||!valid(a)||suppressed(a.p(),false))continue;
   UUID id=a.p().getUniqueId();running.add(id);clockVisuals.put(id,a);
   float intro=(float)Math.max(0,Math.min(1,(a.end()-n-44200)/800.0));
   // One quick cosmetic sweep at cast, then the hands hold absolutely still.
   float turn=(float)(2*Math.PI*intro);impacts.models.cronusClock("cronus-clock:"+id,a.center(),30,-.30f+turn*.5f,-1.25f+turn);
  }
  for(var it=clockVisuals.entrySet().iterator();it.hasNext();){var entry=it.next();if(running.contains(entry.getKey()))continue;
   Active a=entry.getValue();String key="cronus-clock:"+entry.getKey();long elapsed=n-a.end();
   if(elapsed>=0&&elapsed<1000&&valid(a)&&!suppressed(a.p(),false)){
    float turn=(float)(2*Math.PI*elapsed/1000.0);impacts.models.cronusClock(key,a.center(),30,-.30f-turn*.5f,-1.25f-turn);
   }else{impacts.models.removeClock(key);it.remove();}
  }
 }
 private void tickVisuals(){
  tickCronusClocks();
  if(!plugin.getConfig().getBoolean("visuals.enhanced",true))return;
  visualTick++;int rendered=0;for(Active a:active){if(rendered>=12)break;if(a.end()<=now()||!valid(a)||suppressed(a.p(),false))continue;
   Location c=a.center().clone();if(a.gods().length==2&&a.id().startsWith("ultimate_"))continue;if(a.id().startsWith("fusion_")){rendered++;String k="fusion:"+a.p().getUniqueId();impacts.aura(a.p(),c,a.gods(),a.id(),36,visualTick);continue;}switch(a.id()){
    case "black_hole"->{rendered++;String k=a.p().getUniqueId()+":black-hole";impacts.models.core(k,CHAOS,vortexFocus(a),(float)(7*vortexPower(a)),visualTick*.23f);impacts.models.ring(k+":domain",CHAOS,c,vortexRadius(a),visualTick*.08f,700);impacts.vortex(c,visualTick,4);if(visualTick%5==0)impacts.ring(c,vortexRadius(a),VOID,40,visualTick*.12);}
    case "collapse"->{rendered++;Location at=collapseImpact.get(a);if(at!=null){if(pulseAge.getOrDefault(a,0)<=5){impacts.models.beam(a.p().getUniqueId()+":collapse",AbilityModels.id(CHAOS,AbilityModels.BEAM),a.p().getEyeLocation(),at,2.8f,700);impacts.line(a.p().getEyeLocation(),at,VOID,Color.fromRGB(230,186,255));}else {impacts.models.remove(a.p().getUniqueId()+":collapse");impacts.models.ring(a.p().getUniqueId()+":collapse-impact",CHAOS,at,10,visualTick*.15f,700);impacts.ring(at,10,VOID,32,visualTick*.15);}}}
    case "ultimate_CRONUS"->{rendered++;if(!impacts.models.enabled()||!plugin.getConfig().getBoolean("visuals.cronus-clock",true))impacts.aura(a.p(),c,a.gods(),a.id(),30,visualTick);else if(visualTick%5==0)impacts.ring(c,30,Color.fromRGB(76,150,255),40,visualTick*.025);}
    case "ultimate_CHAOS"->{rendered++;String k=a.p().getUniqueId()+":reality";impacts.models.core(k,CHAOS,vortexFocus(a),(float)(9*vortexPower(a)),visualTick*.1f);impacts.models.ring(k+":outer",CHAOS,c,vortexRadius(a),visualTick*.03f,700);impacts.models.ring(k+":inner",CHAOS,c.clone().add(0,3,0),12,-visualTick*.13f,700);impacts.vortex(c.clone().add(0,2,0),visualTick,6);if(visualTick%5==0){impacts.ring(c,vortexRadius(a),VOID,64,visualTick*.06);impacts.sound(c,"minecraft:block.portal.ambient",.8f,.55f);}}
    default->{rendered++;int radius=hybrids.containsKey(a.id())?hybrids.get(a.id()).radius():switch(a.id()){case "flood"->32;case "deaths_domain"->12;case "thorn_barrier"->7;case "eternal_hunt"->20;case "temporal_dominion","ultimate_ARES","ultimate_APOLLO","ultimate_ARTEMIS","ultimate_CRONUS"->30;case "ultimate_POSEIDON","ultimate_HADES"->15;case "ultimate_DEMETER"->25;default->4;};impacts.aura(a.p(),c,a.gods(),a.id(),radius,visualTick);}
   }
  }
  for(Phase f:phases.values()){if(rendered>=12)break;if(f.until()<=now()||!phaseValid(f)||suppressed(f.p(),false)||active.stream().anyMatch(a->a.p().equals(f.p())&&(a.id().equals(f.id())||("hybrid_"+a.id()).equals(f.id())||a.id().startsWith("fusion_")&&f.id().equals("hybrid_"+a.id().substring(7)))))continue;rendered++;impacts.aura(f.p(),f.p().getLocation(),f.gods(),f.id(),4,visualTick);}
 }
 private void clearMeteors(){for(Meteor m:meteors)if(m.visual()!=null)m.visual().remove();meteors.clear();}

 private final Set<Active> activeLanding=new HashSet<>();
 private final Map<Active,Map<UUID,Double>> heavenDamage=new HashMap<>();
 boolean active(Player p,String id){return !suppressed(p,false)&&active.stream().anyMatch(a->a.p()==p&&a.id().equals(id)&&a.end()>now()&&valid(a));}
 // END OF TIME: freeze all other online players across dimensions, independently of PvP damage.
 long timeFrozenRemaining(Player p){if(plugin.omniActive(p))return 0;long n=now(),left=0;for(Active a:active)if(a.id().equals("ultimate_CRONUS")&&!a.p().equals(p)&&a.end()>n&&valid(a))left=Math.max(left,a.end()-n);return DurationTimer.fromMillis(left);}
 boolean timeFrozen(Player p){return timeFrozenRemaining(p)>0;}
 // Roots block movement but do not block attacks, food or other actions.
 void sickleFreeze(LivingEntity e,long millis){if(e.isDead()||e instanceof Player p&&(plugin.omniActive(p)||plugin.powered(p,CHAOS)&&!suppressed(p,true)))return;rootedUntil.merge(e.getUniqueId(),now()+millis,Math::max);stopMotion(e);}
 private void root(LivingEntity e,int seconds){if(e.isDead()||e instanceof Player p&&(plugin.omniActive(p)||plugin.powered(p,CHAOS)&&!suppressed(p,true)))return;rootedUntil.merge(e.getUniqueId(),now()+seconds*1000L,Math::max);fx(e,PotionEffectType.SLOWNESS,seconds,7);stopMotion(e);}
 private long freezeRemaining(LivingEntity e){if(e instanceof Player p)return timeFrozenRemaining(p);if(!e.getScoreboardTags().contains(TrainingDummy.TAG))return 0;long n=now(),left=0;for(Active a:active)if(a.id().equals("ultimate_CRONUS")&&a.end()>n&&valid(a))left=Math.max(left,a.end()-n);return DurationTimer.fromMillis(left);}
 boolean immobilized(LivingEntity e){if(e instanceof Player p&&plugin.omniActive(p))return false;return freezeRemaining(e)>0||rootedUntil.getOrDefault(e.getUniqueId(),0L)>now()||e instanceof Player q&&plugin.awakening(q);}
 void force(LivingEntity e,Vector v){if(!immobilized(e))e.setVelocity(v);}
 void stopMotion(LivingEntity e){if(e.getVelocity().lengthSquared()>.0001)e.setVelocity(new Vector());e.setFallDistance(0);}
 private void tickTimeFreeze(){long n=now();rootedUntil.values().removeIf(until->until<=n);for(Player p:Bukkit.getOnlinePlayers())if(!p.isDead()&&immobilized(p)){if(p.isInsideVehicle())p.leaveVehicle();stopMotion(p);}for(UUID id:new ArrayList<>(rootedUntil.keySet())){Entity e=Bukkit.getEntity(id);if(e instanceof LivingEntity l&&!(l instanceof Player)&&l.isValid()&&immobilized(l))stopMotion(l);}}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void frozenKnockback(EntityKnockbackEvent e){if(immobilized(e.getEntity()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void frozenVelocity(PlayerVelocityEvent e){if(immobilized(e.getPlayer())&&e.getVelocity().lengthSquared()>.0001)e.setVelocity(new Vector());}
 @EventHandler public void frozenDeath(EntityDeathEvent e){rootedUntil.remove(e.getEntity().getUniqueId());}
 @EventHandler(priority=EventPriority.HIGHEST) public void freezeMove(PlayerMoveEvent e){if(immobilized(e.getPlayer())&&!plugin.awakening(e.getPlayer())&&e.getTo()!=null&&(!Objects.equals(e.getFrom().getWorld(),e.getTo().getWorld())||e.getFrom().distanceSquared(e.getTo())>0)){Location fixed=e.getFrom().clone();fixed.setYaw(e.getTo().getYaw());fixed.setPitch(e.getTo().getPitch());e.setTo(fixed);}}
 @EventHandler(priority=EventPriority.HIGHEST) public void freezeTeleport(PlayerTeleportEvent e){if(timeFrozen(e.getPlayer())&&!plugin.awakening.scriptedTeleport())e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void freezeAttack(EntityDamageByEntityEvent e){Player p=e.getDamager() instanceof Player q?q:e.getDamager() instanceof Projectile projectile&&projectile.getShooter() instanceof Player q?q:null;if(p!=null&&timeFrozen(p))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void freezeInteract(PlayerInteractEvent e){if(!timeFrozen(e.getPlayer()))return;
  // Permit the food item only, not the clicked block (chests, doors, etc.).
  var action=e.getAction();
  if(!plugin.awakening(e.getPlayer())&&e.getItem()!=null&&e.getItem().getType().isEdible()&&(action==org.bukkit.event.block.Action.RIGHT_CLICK_AIR||action==org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK)){
   e.setUseInteractedBlock(Event.Result.DENY);return;
  }
  e.setCancelled(true);
 }
 @EventHandler(priority=EventPriority.LOWEST) public void freezeInteractEntity(PlayerInteractEntityEvent e){if(timeFrozen(e.getPlayer()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void freezeShoot(EntityShootBowEvent e){if(e.getEntity() instanceof Player p&&timeFrozen(p))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void freezeLaunch(ProjectileLaunchEvent e){if(e.getEntity().getShooter() instanceof Player p&&timeFrozen(p))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void freezeConsume(PlayerItemConsumeEvent e){if(timeFrozen(e.getPlayer())&&(plugin.awakening(e.getPlayer())||!e.getItem().getType().isEdible()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void freezeDrop(PlayerDropItemEvent e){if(timeFrozen(e.getPlayer()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void freezePickup(EntityPickupItemEvent e){if(e.getEntity() instanceof Player p&&timeFrozen(p))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void freezeSwap(PlayerSwapHandItemsEvent e){if(timeFrozen(e.getPlayer()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void freezeClick(org.bukkit.event.inventory.InventoryClickEvent e){if(e.getWhoClicked() instanceof Player p&&timeFrozen(p))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void freezeDrag(org.bukkit.event.inventory.InventoryDragEvent e){if(e.getWhoClicked() instanceof Player p&&timeFrozen(p))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void freezeBreak(org.bukkit.event.block.BlockBreakEvent e){if(timeFrozen(e.getPlayer()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void freezePlace(org.bukkit.event.block.BlockPlaceEvent e){if(timeFrozen(e.getPlayer()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void freezeMount(org.bukkit.event.vehicle.VehicleEnterEvent e){if(e.getEntered() instanceof Player p&&immobilized(p))e.setCancelled(true);}
 @EventHandler(ignoreCancelled=true) public void melee(EntityDamageByEntityEvent e){Player p=e.getDamager() instanceof Player q?q:e.getDamager() instanceof Projectile a&&a.getShooter() instanceof Player q?q:null;if(p==null||managedArrow(e.getDamager())||isAbilityDamage(p)||!(e.getEntity() instanceof LivingEntity t))return;if(!plugin.omniActive(p)&&disarmed.getOrDefault(p.getUniqueId(),0L)>now()){e.setCancelled(true);return;}if(!plugin.hostile(p,t))return;boolean arrow=e.getDamager() instanceof AbstractArrow;int count=hits.merge(p.getUniqueId(),1,Integer::sum);if(active(p,"zeus_hermes")||active(p,"zeus_ares")||active(p,"zeus_poseidon")||active(p,"ultimate_HERMES")||olympusActive(p,HERMES)){if(!arrow&&count%3==0)addHitBonus(e,p,t,4);}if(active(p,"poseidon_ares")&&!arrow&&count%3==0)addHitBonus(e,p,t,4);if(active(p,"hades_hermes")&&!arrow||active(p,"hades_artemis")&&arrow)heal(p,.5);if(active(p,"hades_ares"))heal(p,e.getFinalDamage()*.1);if(active(p,"ares_apollo")&&!arrow)addHitBonus(e,p,t,2);if(arrow&&active(p,"hades_artemis")||arrow&&active(p,"apollo_artemis"))addHitBonus(e,p,t,2);if(arrow&&active(p,"zeus_artemis")&&!active(p,"phantom_moon")&&arrows.getOrDefault(p.getUniqueId(),0)>0){arrows.merge(p.getUniqueId(),-1,Integer::sum);addHitBonus(e,p,t,6);}if(active(p,"ares_artemis")||active(p,"ultimate_HADES")||arrow&&active(p,"ultimate_ARTEMIS")||olympusMarked(p,t,HADES)||arrow&&olympusMarked(p,t,ARTEMIS))plugin.combatBudget.bonus(e,.25);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void shot(EntityShootBowEvent e){if(!(e.getEntity() instanceof Player p))return;if(!plugin.omniActive(p)&&disarmed.getOrDefault(p.getUniqueId(),0L)>now()){e.setCancelled(true);return;}if(!active(p,"phantom_moon")||arrows.getOrDefault(p.getUniqueId(),0)<=0)return;
  // Replace the next five bow shots with spectral ray-traced arrows. Respect region boundaries.
  if(!(e.getProjectile() instanceof AbstractArrow a))return;boolean m=max(p,ARTEMIS);Location from=p.getEyeLocation();Vector dir=a.getVelocity().clone();if(dir.lengthSquared()<.001)dir=from.getDirection();dir.normalize();int range=m?75:50;var result=p.getWorld().rayTraceEntities(from,dir,range,.35,entity->entity instanceof LivingEntity l&&!(l instanceof ArmorStand)&&plugin.hostile(p,l));double length=result==null?range:result.getHitPosition().distance(from.toVector());for(int i=1;i<=length;i++){Location at=from.clone().add(dir.clone().multiply(i));if(!at.getWorld().isChunkLoaded(at.getBlockX()>>4,at.getBlockZ()>>4)||!plugin.regions().combat(p,at))return;}
  e.setCancelled(true);arrows.merge(p.getUniqueId(),-1,Integer::sum);impacts.models.flashBeam(AbilityModels.id(ARTEMIS,AbilityModels.BEAM),from,from.clone().add(dir.clone().multiply(length)),.75f);impacts.line(from,from.clone().add(dir.clone().multiply(length)),impacts.color(ARTEMIS),Color.fromRGB(225,228,255));for(int i=1;i<=length;i+=2)p.getWorld().spawnParticle(Particle.END_ROD,from.clone().add(dir.clone().multiply(i)),1,0,0,0,0);if(result!=null&&result.getHitEntity() instanceof LivingEntity target){Location impact=target.getLocation();Bukkit.getScheduler().runTask(plugin,()->{if(!active(p,"phantom_moon"))return;impacts.strike(p,impact,"phantom-moon",impacts.color(ARTEMIS));for(var t:targets(p,impact,m?5:3)){hurt(p,t,m?3:2,false);fx(t,PotionEffectType.SLOWNESS,m?5:3,m?2:1);}});}p.sendMessage(ChatColor.LIGHT_PURPLE+"Phantom Moon: "+arrows.get(p.getUniqueId())+" spectral arrows remaining.");if(arrows.get(p.getUniqueId())==0)Bukkit.getScheduler().runTask(plugin,()->{active.removeIf(x->{if(!x.p().equals(p)||!x.id().equals("phantom_moon"))return false;pulseAge.remove(x);return true;});arrows.remove(p.getUniqueId());finishPhase(p,"phantom_moon");});}
 private boolean flightAllowed(Player p,Location at){return at.getWorld()!=null&&at.getBlockY()>=at.getWorld().getMinHeight()&&at.getBlockY()<at.getWorld().getMaxHeight()&&at.getWorld().isChunkLoaded(at.getBlockX()>>4,at.getBlockZ()>>4)&&plugin.regions().combat(p,at);}
 private void rain(Active a,int radius){Player p=a.p();Location center=a.center();var nearby=targets(p,center,radius);int spawned=0;for(var t:nearby){if(spawned>=16)break;Location at=t.getLocation().add(0,1,0);if(rainArrow(a,at))spawned++;}for(int i=spawned;i<6;i++){double angle=Math.random()*Math.PI*2,dist=Math.sqrt(Math.random())*radius;Location at=center.clone().add(Math.cos(angle)*dist,1,Math.sin(angle)*dist);rainArrow(a,at);}}
 private boolean rainArrow(Active a,Location at){Player p=a.p();if(shots.size()>=512||!flightAllowed(p,at))return false;Location top=at.clone();for(int i=0;i<7;i++){Location next=top.clone().add(0,1,0);if(!flightAllowed(p,next)||!next.getBlock().isPassable())break;top=next;}if(top.getY()-at.getY()<2)return false;SpectralArrow arrow=top.getWorld().spawnArrow(top,new Vector(0,-1,0),1.4f,0f,SpectralArrow.class);arrow.setShooter(p);arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);arrow.setPersistent(false);shots.put(arrow.getUniqueId(),new Shot(p,top,"eternal_hunt",null,now()+1800,a));return true;}
 private void finishShot(UUID key){impacts.models.remove("shot:"+key);Shot s=shots.remove(key);if(s==null)return;Entity e=Bukkit.getEntity(key);if(e!=null)e.remove();if(s.id().equals("heavenly_arrow"))finishPhase(s.owner(),s.id());}
 private void tickShots(){long n=now();int trailBudget=48;shotVisualTick++;for(var entry:new ArrayList<>(shots.entrySet())){UUID key=entry.getKey();Shot s=entry.getValue();Entity e=Bukkit.getEntity(key);boolean solar=s.id().equals("heavenly_arrow");if(e==null||!e.isValid()||n>=s.expires()||!allowed(s.owner())||suppressed(s.owner(),false)||!plugin.powered(s.owner(),solar?APOLLO:ARTEMIS)||e.getWorld()!=s.start().getWorld()||!flightAllowed(s.owner(),e.getLocation())||(!solar&&(s.rain()==null||!valid(s.rain())||!active.contains(s.rain())))){finishShot(key);continue;}if(shotVisualTick%3==0&&trailBudget-->0){impacts.models.projectile(key,e.getLocation(),e.getVelocity(),solar?APOLLO:ARTEMIS);impacts.projectile(e.getLocation(),solar?APOLLO:ARTEMIS);}if(solar){double distance=s.start().distance(e.getLocation());if(distance>=60){finishShot(key);continue;}Vector v=s.velocity().clone();v.multiply(Math.min(1,(60-distance)/v.length()));boolean safe=true;for(double d=1;d<=v.length()+.99;d++){Location at=e.getLocation().add(v.clone().normalize().multiply(Math.min(d,v.length())));if(!flightAllowed(s.owner(),at)){safe=false;break;}}if(!safe){finishShot(key);continue;}e.setVelocity(v);}}}
 boolean managedArrow(Entity e){return shots.containsKey(e.getUniqueId());}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void projectile(EntityDamageByEntityEvent e){Shot s=shots.get(e.getDamager().getUniqueId());if(s==null)return;e.setCancelled(true);UUID key=e.getDamager().getUniqueId();if(!(e.getEntity() instanceof LivingEntity t)){finishShot(key);return;}boolean solar=s.id().equals("heavenly_arrow");double d=s.start().distance(t.getLocation());double h=solar?(d<=5?2:d<=20?2+(d-5)*2/15:d<=40?4+(d-20)*.1:6+(d-40)*.1):(max(s.owner(),ARTEMIS)?2:1);if(solar&&d>60){finishShot(key);return;}if(!solar){if(s.rain()==null||!valid(s.rain())||!active.contains(s.rain())||!plugin.hostile(s.owner(),t)){finishShot(key);return;}var used=rainDamage.computeIfAbsent(s.rain(),x->new HashMap<>());double old=used.getOrDefault(t.getUniqueId(),0.0);h=Math.min(h,Math.max(0,(max(s.owner(),ARTEMIS)?6:4)-old));used.put(t.getUniqueId(),old+h);}double amount=h;finishShot(key);if(amount>0)Bukkit.getScheduler().runTask(plugin,()->{if(plugin.powered(s.owner(),solar?APOLLO:ARTEMIS)&&!suppressed(s.owner(),false)&&t.isValid()&&plugin.hostile(s.owner(),t)){if(solar)impacts.strike(s.owner(),t.getLocation(),"heavenly-arrow",impacts.color(APOLLO));else impacts.projectile(t.getLocation(),ARTEMIS);hurt(s.owner(),t,amount,solar);}});}
 @EventHandler(priority=EventPriority.MONITOR) public void projectileHit(ProjectileHitEvent e){UUID key=e.getEntity().getUniqueId();if(!shots.containsKey(key))return;if(e.getHitBlock()!=null||e.isCancelled()){Shot shot=shots.get(key);if(!e.isCancelled()&&e.getHitBlock()!=null&&shot!=null&&shot.id().equals("heavenly_arrow")&&allowed(shot.owner())&&plugin.powered(shot.owner(),APOLLO)&&!suppressed(shot.owner(),false))impacts.strike(shot.owner(),e.getHitBlock().getLocation().add(.5,.5,.5),"heavenly-arrow",impacts.color(APOLLO));finishShot(key);}else Bukkit.getScheduler().runTask(plugin,()->finishShot(key));}
 @EventHandler(ignoreCancelled=true) public void regain(EntityRegainHealthEvent e){e.setAmount(reducedHealing(e.getEntity(),e.getAmount()));}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void incoming(EntityDamageEvent e){if(!(e.getEntity() instanceof Player p))return;if(e.getCause()==EntityDamageEvent.DamageCause.FALL&&!suppressed(p,false)&&fallSafe.getOrDefault(p.getUniqueId(),0L)>now()){e.setCancelled(true);return;}if(e.getFinalDamage()>=p.getHealth()&&!suppressed(p,true)&&plugin.powered(p,APOLLO)&&plugin.data.getBoolean("sunrise."+p.getUniqueId())){plugin.data.set("sunrise."+p.getUniqueId(),null);if(plugin.save()){e.setCancelled(true);p.setHealth(p.getMaxHealth());}}}
 @EventHandler public void quit(PlayerQuitEvent e){UUID id=e.getPlayer().getUniqueId();active.removeIf(a->{if(!a.p().getUniqueId().equals(id))return false;judgment.remove(a);collapseImpact.remove(a);if(a.id().equals("ultimate_CHAOS")){unstableUntil.put(id,now()+10000);Effects.suppressBenefit(a.p(),PotionEffectType.RESISTANCE);}heavenDamage.remove(a);rainDamage.remove(a);pulseAge.remove(a);return true;});hits.remove(id);arrows.remove(id);history.remove(id);for(Phase f:new ArrayList<>(phases.values()))if(f.p().getUniqueId().equals(id))finishPhase(f,now());for(var entry:new ArrayList<>(shots.entrySet()))if(entry.getValue().owner().getUniqueId().equals(id))finishShot(entry.getKey());}
 private void restore(World w,Weather x){w.setStorm(x.storm());w.setThundering(x.thunder());w.setWeatherDuration(x.weatherTicks());w.setThunderDuration(x.thunderTicks());}
 private void restore(World w,Clock x){w.setTime(x.time());w.setGameRule(GameRule.ADVANCE_TIME,x.daylight());}
 void seasonReset(boolean all){impacts.clearDebris();absorbed.clear();captured.clear();rootedUntil.clear();impacts.models.clear();clockVisuals.clear();clearMeteors();disarmed.clear();fallSafe.clear();activeLanding.clear();active.removeIf(a->all||Arrays.stream(a.gods()).anyMatch(g->g!=CRONUS));phases.entrySet().removeIf(e->all||Arrays.stream(e.getValue().gods()).anyMatch(g->g!=CRONUS));for(UUID key:new ArrayList<>(shots.keySet()))finishShot(key);flood.cleanup();weather.forEach(this::restore);weather.clear();clocks.forEach(this::restore);clocks.clear();pulseAge.keySet().retainAll(active);heavenDamage.clear();rainDamage.clear();judgment.clear();collapseImpact.clear();unstableUntil.clear();healingBlocked.clear();arrows.clear();hits.clear();}
 void cleanup(){impacts.clearDebris();absorbed.clear();captured.clear();rootedUntil.clear();impacts.models.clear();clockVisuals.clear();clearMeteors();for(UUID key:new ArrayList<>(shots.keySet()))finishShot(key);for(Phase f:new ArrayList<>(phases.values()))finishPhase(f,now());rainDamage.clear();flood.cleanup();weather.forEach(this::restore);clocks.forEach(this::restore);active.clear();heavenDamage.clear();pulseAge.clear();healingBlocked.clear();judgment.clear();collapseImpact.clear();unstableUntil.clear();}
}
