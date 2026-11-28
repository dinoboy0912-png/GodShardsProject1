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
 record Spec(Godshards.God god,String id,int seconds){}
 record Hybrid(String id,String name,int seconds,int radius){}
 record Active(Player p,Godshards.God[] gods,String id,Location center,long end){}
 private final Map<String,Spec> standards=new LinkedHashMap<>();
 private final Map<String,Hybrid> hybrids=new LinkedHashMap<>();
 private final List<Active> active=new ArrayList<>();
 private final Map<UUID,Double> damage=new HashMap<>();
 private final Map<UUID,Integer> hits=new HashMap<>(), arrows=new HashMap<>();
 private final Map<UUID,Deque<Snapshot>> history=new HashMap<>();
 private final Map<UUID,Long> disarmed=new HashMap<>(), fallSafe=new HashMap<>();
 private final Map<UUID,Shot> shots=new HashMap<>();
 private final Map<UUID,Long> healingBlocked=new HashMap<>();
 private final Map<World,Weather> weather=new HashMap<>();
 private final Map<World,Clock> clocks=new HashMap<>();
 record Weather(boolean storm,boolean thunder,int weatherTicks,int thunderTicks,long end){}
 record Clock(long time,boolean daylight,long end){}
 record Snapshot(long time,Location pos,double health){}
 record Shot(Player owner,Location start,String id){}
 AbilityEngine(Godshards p){plugin=p;
  add(ZEUS,"thunderbolt",30,"stormcaller",480);add(POSEIDON,"oceans_grasp",65,"flood",180);add(HADES,"deaths_domain",180,"soul_exchange",120);add(HERMES,"windstep",30,"afterimage",120);add(ARES,"disarm",90,"rage_mode",180);add(DEMETER,"entanglement",90,"thorn_barrier",120);add(APOLLO,"divine_sunrise",480,"heavenly_arrow",90);add(ARTEMIS,"eternal_hunt",480,"phantom_moon",180);add(CRONUS,"temporal_reversal",300,"temporal_dominion",180);
  h("zeus_poseidon","Perfect Tempest",25,32);h("zeus_hades","Underworld Tempest",30,25);h("zeus_hermes","Living Lightning",25,15);h("zeus_ares","Thunderous Warfare",20,5);h("zeus_demeter","Stormroot Sanctuary",30,25);h("zeus_apollo","Heaven's Judgment",25,30);h("zeus_artemis","Thunder Moon",120,30);
  h("poseidon_hades","Abyssal Kingdom",30,25);h("poseidon_hermes","Riptide Rush",25,5);h("poseidon_ares","Wrath of the Ocean",30,25);h("poseidon_demeter","Sacred Waters",30,25);h("poseidon_apollo","Blessed Ocean",30,25);h("poseidon_artemis","Lunar Tide",20,25);
  h("hades_hermes","Phantom Reaper",20,10);h("hades_ares","Blood Reaper",25,15);h("hades_demeter","Withered Paradise",30,25);h("hades_apollo","Divine Eclipse",30,25);h("hades_artemis","Soul Hunter",30,40);
  h("hermes_ares","Spartan Blitz",25,5);h("hermes_demeter","Nature's Wind",30,4);h("hermes_apollo","Lightspeed",25,4);h("hermes_artemis","Silent Pursuit",25,40);h("ares_demeter","Thornbound Warrior",30,5);h("ares_apollo","Divine Crusader",30,5);h("ares_artemis","Bloodhunt",30,40);h("demeter_apollo","Garden of Heaven",30,30);h("demeter_artemis","Wild Hunt",30,30);h("apollo_artemis","Celestial Eclipse",30,30);
  Bukkit.getScheduler().runTaskTimer(plugin,this::tick,1,20);
 }
 private void add(Godshards.God g,String a,int ac,String b,int bc){standards.put(a,new Spec(g,a,ac));standards.put(b,new Spec(g,b,bc));}
 private void h(String id,String n,int s,int r){hybrids.put(id,new Hybrid(id,n,s,r));}
 Collection<Hybrid> hybrids(){return Collections.unmodifiableCollection(hybrids.values());}
 List<String> ids(Godshards.God g){return standards.values().stream().filter(x->x.god()==g).map(Spec::id).toList();}
 String ultimateId(Godshards.God g){return switch(g){case ZEUS->"thunderfall";case POSEIDON->"wrath_of_seven_seas";case HADES->"deaths_judgment";case HERMES->"divine_acceleration";case ARES->"battlefield_of_olympus";case DEMETER->"toxic_paradise";case APOLLO->"sun_gods_wrath";case ARTEMIS->"eclipse_hunt";case CRONUS->"end_of_time";};}
 int baseSeconds(String id){Spec s=standards.get(id);return s==null?0:cooldown(s.god(),id,s.seconds());}
 int ultimateSeconds(Godshards.God g){return cooldown(g,ultimateId(g),g==CRONUS?600:300);}
 private int cooldown(Godshards.God g,String id,int n){return Math.max(1,plugin.getConfig().getInt("gods."+g.name().toLowerCase(Locale.ROOT)+".abilities."+id+".cooldown-seconds",n));}
 private long now(){return System.currentTimeMillis();}
 private boolean max(Player p,Godshards.God g){return plugin.favor(p,g)>=plugin.cap(g);}
 private boolean allowed(Player p){return plugin.healthy()&&p.isOnline()&&!p.isDead()&&plugin.combatEnabled(p.getWorld())&&plugin.regions().combat(p,p.getLocation());}
 private boolean valid(Active a){return allowed(a.p())&&a.p().getWorld()==a.center().getWorld()&&Arrays.stream(a.gods()).allMatch(g->plugin.holds(a.p(),g)&&(a.gods().length==1||max(a.p(),g)));}
 private boolean ready(Player p,Godshards.God[] gs,String id){long end=Math.max(plugin.ready("lock."+p.getUniqueId()),plugin.ready(p.getUniqueId()+"."+id));for(var g:gs)end=Math.max(end,plugin.ready("shard."+g+"."+id));if(end>now()){p.sendMessage(ChatColor.RED+"Cooldown: "+((end-now()+999)/1000)+"s");return false;}return true;}
 private long end(Player p,Godshards.God g,int secs){int f=plugin.favor(p,g);double reduction=f>=plugin.cap(g)?.15:f>=600?.10:f>=300?.05:0;if(plugin.holds(p,CRONUS))reduction+=max(p,CRONUS)?.20:.10;double curse=g==APOLLO&&p.getWorld().getTime()>=13000?1.2:1;return now()+Math.round(secs*1000L*(1-reduction)*curse);}
 private void fx(LivingEntity e,PotionEffectType t,int s,int l){Effects.apply(e,t,s,l);}
 private void buff(Player p,int s,int str,int speed,int resist,int regen){fx(p,PotionEffectType.STRENGTH,s,str);fx(p,PotionEffectType.SPEED,s,speed);fx(p,PotionEffectType.RESISTANCE,s,resist);fx(p,PotionEffectType.REGENERATION,s,regen);}
 private List<LivingEntity> targets(Player p,Location c,int r){if(!allowed(p)||p.getWorld()!=c.getWorld())return List.of();return c.getWorld().getNearbyEntities(c,r,r,r).stream().filter(e->e instanceof LivingEntity l&&!(l instanceof ArmorStand)&&!l.isDead()&&plugin.hostile(p,l)&&e.getLocation().distanceSquared(c)<=r*r).map(e->(LivingEntity)e).toList();}
 private List<Player> allies(Player p,Location c,int r){return c.getWorld().getPlayers().stream().filter(q->q.getLocation().distanceSquared(c)<=r*r&&plugin.allied(p,q)&&plugin.regions().combat(q,q.getLocation())).toList();}
 private LivingEntity aimed(Player p,int r){var hit=p.getWorld().rayTraceEntities(p.getEyeLocation(),p.getEyeLocation().getDirection(),r,.4,e->e instanceof LivingEntity l&&plugin.hostile(p,l)&&!(l instanceof ArmorStand));return hit!=null&&hit.getHitEntity() instanceof LivingEntity l&&p.hasLineOfSight(l)?l:null;}
 private void heal(Player p,double hearts){if(!p.isDead())p.setHealth(Math.min(p.getMaxHealth(),p.getHealth()+hearts*2));}
 private void pull(Player p,LivingEntity e,Location c){Vector v=c.toVector().subtract(e.getLocation().toVector());if(v.lengthSquared()>1)e.setVelocity(v.normalize().multiply(.7).setY(.15));}
 private void lightning(Player p,LivingEntity e,double h){e.getWorld().strikeLightningEffect(e.getLocation());hurt(p,e,h,false);}
 private void hurt(Player p,LivingEntity e,double hearts,boolean arrow){if(!allowed(p)||!plugin.hostile(p,e)||e.isDead()||e.isInvulnerable()||damage.containsKey(p.getUniqueId()))return;if(e instanceof Player q&&(q.getGameMode()==GameMode.CREATIVE||q.getGameMode()==GameMode.SPECTATOR))return;double hp=Math.min(arrow?8:6,Math.max(0,hearts))*2;if(e instanceof Player q&&plugin.holds(q,CRONUS))hp*=max(q,CRONUS)?.8:.9;if(hp<=0)return;damage.put(p.getUniqueId(),hp);try{e.damage(hp,p);}finally{damage.remove(p.getUniqueId());}}
 boolean isAbilityDamage(Player p){return damage.containsKey(p.getUniqueId());}
 @SuppressWarnings("deprecation") @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void trueDamage(EntityDamageByEntityEvent e){if(!(e.getDamager() instanceof Player p)||!damage.containsKey(p.getUniqueId()))return;e.setDamage(damage.get(p.getUniqueId()));for(var mod:EntityDamageEvent.DamageModifier.values())if(mod!=EntityDamageEvent.DamageModifier.BASE&&mod!=EntityDamageEvent.DamageModifier.ABSORPTION&&e.isApplicable(mod))e.setDamage(mod,0);if(e.isApplicable(EntityDamageEvent.DamageModifier.ABSORPTION)&&e.getEntity() instanceof LivingEntity l)e.setDamage(EntityDamageEvent.DamageModifier.ABSORPTION,-Math.min(l.getAbsorptionAmount(),e.getDamage()));}
 void addHitBonus(EntityDamageByEntityEvent e,Player p,LivingEntity target,double hp){Bukkit.getScheduler().runTask(plugin,()->hurt(p,target,hp/2,false));}
 private void weather(Player p,int s){World w=p.getWorld();if(w.getEnvironment()!=World.Environment.NORMAL)return;long until=now()+s*1000L;var old=weather.get(w);if(old==null)weather.put(w,new Weather(w.hasStorm(),w.isThundering(),w.getWeatherDuration(),w.getThunderDuration(),until));else weather.put(w,new Weather(old.storm(),old.thunder(),old.weatherTicks(),old.thunderTicks(),Math.max(until,old.end())));w.setStorm(true);w.setThundering(true);w.setWeatherDuration(s*20+40);w.setThunderDuration(s*20+40);}
 private void night(Player p,int s){World w=p.getWorld();if(w.getEnvironment()!=World.Environment.NORMAL)return;long until=now()+s*1000L;var old=clocks.get(w);if(old==null)clocks.put(w,new Clock(w.getTime(),Boolean.TRUE.equals(w.getGameRuleValue(GameRule.ADVANCE_TIME)),until));else clocks.put(w,new Clock(old.time(),old.daylight(),Math.max(old.end(),until)));w.setTime(18000);w.setGameRule(GameRule.ADVANCE_TIME,false);}
 private void start(Player p,Godshards.God[] gs,String id,int secs){active.add(new Active(p,gs,id,p.getLocation().clone(),now()+secs*1000L));}
 private void dash(Player p,int blocks){Vector v=p.getLocation().getDirection().setY(0);if(v.lengthSquared()>0){p.setVelocity(v.normalize().multiply(Math.min(3,blocks/4.0)).setY(.15));fallSafe.put(p.getUniqueId(),now()+5000);}}
 void cast(Player p,String input){String id=input.toLowerCase(Locale.ROOT);Spec s=standards.get(id);if(s==null||!allowed(p)||!plugin.holds(p,s.god())){p.sendMessage("Hold the required Godshard in an enabled area.");return;}var g=s.god();var gs=new Godshards.God[]{g};boolean m=max(p,g);LivingEntity t=null;
  if(Set.of("thunderbolt","oceans_grasp","disarm").contains(id)){t=aimed(p,id.equals("disarm")?(m?36:32):id.equals("thunderbolt")?25:20);if(t==null){p.sendMessage("No valid target.");return;}}
  if(id.equals("stormcaller")&&p.getWorld().getEnvironment()!=World.Environment.NORMAL||id.equals("divine_sunrise")&&(p.getWorld().getEnvironment()!=World.Environment.NORMAL||p.getWorld().getTime()>=13000)){p.sendMessage("This ability needs the appropriate world/time.");return;}
  if(id.equals("divine_sunrise")&&plugin.data.getBoolean("sunrise."+p.getUniqueId())){p.sendMessage("Resurrection already charged.");return;}
  if(!ready(p,gs,id)||!plugin.recordCooldown(p,g,id,end(p,g,id.equals("flood")&&m?210:baseSeconds(id))))return;
  switch(id){
   case "thunderbolt"->lightning(p,t,3);case "stormcaller"->weather(p,m?180:120);
   case "oceans_grasp"->{pull(p,t,p.getLocation());hurt(p,t,2,false);fx(t,PotionEffectType.SLOWNESS,3,2);}case "flood"->start(p,gs,id,m?120:60);
   case "deaths_domain"->start(p,gs,id,m?20:15);case "soul_exchange"->{p.setHealth(Math.max(1,p.getHealth()-(m?2:6)));buff(p,10,2,m?3:2,0,0);}
   case "windstep"->dash(p,m?12:8);case "afterimage"->start(p,gs,id,m?20:10);
   case "disarm"->{disarmed.put(t.getUniqueId(),now()+(m?20:15)*1000L);fx(t,PotionEffectType.WEAKNESS,m?20:15,m?2:1);}case "rage_mode"->start(p,gs,id,m?20:15);
   case "entanglement"->{for(var e:targets(p,p.getLocation(),m?15:10)){hurt(p,e,m?2:1,false);fx(e,PotionEffectType.SLOWNESS,m?5:3,7);}}case "thorn_barrier"->start(p,gs,id,m?20:15);
   case "divine_sunrise"->{plugin.data.set("sunrise."+p.getUniqueId(),true);plugin.save();}case "heavenly_arrow"->{Arrow a=p.launchProjectile(Arrow.class,p.getEyeLocation().getDirection().multiply(m?4.5:3));a.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);shots.put(a.getUniqueId(),new Shot(p,p.getLocation(),id));}
   case "eternal_hunt"->{night(p,m?180:120);start(p,gs,id,m?15:10);}case "phantom_moon"->{arrows.put(p.getUniqueId(),5);start(p,gs,id,m?45:30);}
   case "temporal_reversal"->{var q=history.get(p.getUniqueId());if(q!=null){long time=now()-(m?10000:5000);Snapshot best=q.stream().min(Comparator.comparingLong(x->Math.abs(x.time()-time))).orElse(null);if(best!=null&&best.pos().getWorld()==p.getWorld()&&best.pos().getBlock().isPassable()&&best.pos().clone().add(0,1,0).getBlock().isPassable()&&plugin.regions().movement(p,p.getLocation(),best.pos())){p.teleport(best.pos());p.setHealth(Math.min(p.getMaxHealth(),best.health()));}}}case "temporal_dominion"->start(p,gs,id,m?25:15);
  }p.sendMessage(ChatColor.GOLD+"Activated "+id.replace('_',' '));
 }
 void ultimate(Player p,String input){Godshards.God g;try{g=Godshards.God.valueOf(input.toUpperCase(Locale.ROOT));}catch(Exception e){return;}var gs=new Godshards.God[]{g};String id="ultimate_"+g.name();if(!allowed(p)||!plugin.holds(p,g)||!max(p,g)){p.sendMessage("Ultimate requires maximum Favor and a held shard.");return;}if(active.stream().anyMatch(a->a.p()==p&&a.id().startsWith("ultimate_"))){p.sendMessage("An ultimate is already active.");return;}if(!ready(p,gs,id)||!plugin.recordCooldown(p,g,id,end(p,g,ultimateSeconds(g))))return;int s=switch(g){case ZEUS->10;case POSEIDON->10;case CRONUS->45;default->30;};if(g==ZEUS){p.setVelocity(new Vector(0,1.65,0));fallSafe.put(p.getUniqueId(),now()+10000);}start(p,gs,id,s);p.sendMessage(ChatColor.LIGHT_PURPLE+ultimateId(g).replace('_',' '));}
 void hybrid(Player p){var gs=plugin.ascendedPair(p);if(gs==null||gs.length!=2||!allowed(p)||Arrays.stream(gs).anyMatch(g->g==CRONUS||!plugin.holds(p,g)||!max(p,g))){p.sendMessage("Requires your non-Cronus Ascension pair at maximum Favor.");return;}String id=Arrays.stream(gs).sorted().map(g->g.name().toLowerCase(Locale.ROOT)).reduce((a,b)->a+"_"+b).orElse("");Hybrid h=hybrids.get(id);if(h==null)return;String path="ascension.hybrids."+id;int secs=Math.max(1,plugin.getConfig().getInt(path+".duration-seconds",h.seconds()));if(!plugin.getConfig().getBoolean(path+".enabled",true)||!ready(p,gs,"hybrid_"+id)||!plugin.recordHybrid(p,gs,"hybrid_"+id,end(p,gs[0],Math.max(1,plugin.getConfig().getInt(path+".cooldown-seconds",plugin.getConfig().getInt("ascension.hybrid-default-cooldown-seconds",360))))))return;
  if(id.startsWith("zeus_")&&!id.equals("zeus_artemis"))weather(p,secs);if(id.equals("zeus_artemis")||id.equals("poseidon_artemis"))night(p,id.equals("zeus_artemis")?120:secs);if(id.equals("zeus_artemis"))arrows.put(p.getUniqueId(),5);start(p,gs,id,secs);p.sendMessage(ChatColor.GOLD+h.name()+" activated!");
 }
 private int tickCount;
 private void tick(){tickCount++;long n=now();for(Player p:Bukkit.getOnlinePlayers()){var q=history.computeIfAbsent(p.getUniqueId(),x->new ArrayDeque<>());q.add(new Snapshot(n,p.getLocation().clone(),p.getHealth()));while(q.size()>12)q.remove();if(!plugin.holds(p,APOLLO)&&plugin.data.getBoolean("sunrise."+p.getUniqueId())){plugin.data.set("sunrise."+p.getUniqueId(),null);plugin.save();}}
  disarmed.values().removeIf(x->x<=n);fallSafe.values().removeIf(x->x<=n);healingBlocked.values().removeIf(x->x<=n);shots.entrySet().removeIf(e->Bukkit.getEntity(e.getKey())==null);weather.entrySet().removeIf(e->{if(e.getValue().end()>n)return false;restore(e.getKey(),e.getValue());return true;});clocks.entrySet().removeIf(e->{if(e.getValue().end()>n)return false;restore(e.getKey(),e.getValue());return true;});
  for(var it=active.iterator();it.hasNext();){Active a=it.next();if(a.end()<=n||!valid(a)){heavenDamage.remove(a);it.remove();continue;}pulse(a);if(activeLanding.remove(a))it.remove();}
 }
 private void pulse(Active a){Player p=a.p();String id=a.id();boolean five=tickCount%5==0;Location c=a.center();int r=hybrids.containsKey(id)?Math.max(1,Math.min(64,plugin.getConfig().getInt("ascension.hybrids."+id+".radius-blocks",hybrids.get(id).radius()))):25;int str=0,spd=0,res=0,reg=0;double hit=0;boolean slow=false,weak=false,root=false,pull=false,light=false,poison=false,glow=false,allyHeal=false,blockHeal=false;int allyRes=0;
  switch(id){
   case "flood"->{r=32;pull=true;}case "deaths_domain"->{r=max(p,HADES)?12:12;weak=true;blockHeal=true;reg=2;}case "afterimage"->{fx(p,PotionEffectType.INVISIBILITY,2,1);return;}case "rage_mode"->{str=2;spd=max(p,ARES)?2:1;}case "thorn_barrier"->{c=p.getLocation();r=max(p,DEMETER)?7:5;hit=max(p,DEMETER)?2:1;res=1;}case "eternal_hunt"->{r=max(p,ARTEMIS)?20:15;hit=2;glow=true;}case "phantom_moon"->{return;}case "temporal_dominion"->{r=max(p,CRONUS)?30:20;slow=true;weak=true;}
   case "ultimate_ZEUS"->{if(p.isOnGround()){for(var e:targets(p,p.getLocation(),8))lightning(p,e,e.getLocation().distanceSquared(p.getLocation())<=16?6:3);buff(p,10,0,2,0,0);activeLanding.add(a);}return;}
   case "ultimate_POSEIDON"->{r=15;pull=true;hit=3;res=2;}case "ultimate_HADES"->{r=15;blockHeal=true;glow=true;}case "ultimate_HERMES"->{spd=5;fallSafe.put(p.getUniqueId(),now()+2000);}case "ultimate_ARES"->{r=30;weak=true;blockHeal=true;res=2;}case "ultimate_DEMETER"->{r=25;poison=true;weak=true;blockHeal=true;allyHeal=true;reg=2;}case "ultimate_APOLLO"->{r=30;str=2;spd=2;res=2;reg=3;hit=3;light=true;glow=true;allyHeal=true;fx(p,PotionEffectType.FIRE_RESISTANCE,2,1);}case "ultimate_ARTEMIS"->{r=30;weak=true;glow=true;blockHeal=true;spd=3;res=2;fx(p,PotionEffectType.INVISIBILITY,2,1);}case "ultimate_CRONUS"->{r=30;str=2;spd=4;res=2;slow=true;weak=true;hit=1;}
   case "zeus_poseidon"->{str=2;spd=2;res=2;pull=true;hit=3;light=true;if(p.isInWater()){fx(p,PotionEffectType.HASTE,2,3);if(tickCount%2==0)heal(p,1);}}case "zeus_hades"->{c=p.getLocation();str=2;spd=2;res=1;reg=2;weak=true;blockHeal=true;hit=3;light=true;}case "zeus_hermes"->{spd=4;if(a.end()-now()>15000)fx(p,PotionEffectType.INVISIBILITY,2,1);}case "zeus_ares"->{str=2;}case "zeus_demeter"->{root=true;hit=2;light=true;allyHeal=true;reg=2;}case "zeus_apollo"->{res=2;reg=2;hit=2;light=true;}case "zeus_artemis"->{return;}
   case "poseidon_hades"->{reg=3;weak=true;blockHeal=true;}case "poseidon_hermes"->{spd=4;c=p.getLocation();pull=true;hit=1;fx(p,PotionEffectType.DOLPHINS_GRACE,2,1);}case "poseidon_ares"->{str=2;res=2;}case "poseidon_demeter"->{reg=3;allyHeal=true;root=true;poison=true;}case "poseidon_apollo"->{allyHeal=true;hit=1;for(Player q:allies(p,c,r))for(var t:List.of(PotionEffectType.POISON,PotionEffectType.WITHER,PotionEffectType.SLOWNESS,PotionEffectType.WEAKNESS))q.removePotionEffect(t);}case "poseidon_artemis"->{pull=true;hit=2;}
   case "hades_hermes"->{spd=3;fx(p,PotionEffectType.INVISIBILITY,2,1);}case "hades_ares"->{str=2;blockHeal=true;c=p.getLocation();}case "hades_demeter"->{weak=true;blockHeal=true;allyHeal=true;hit=2;}case "hades_apollo"->{str=2;res=2;reg=3;hit=2;light=true;}case "hades_artemis"->{glow=true;if(a.end()-now()>10000)fx(p,PotionEffectType.INVISIBILITY,2,1);}
   case "hermes_ares"->{str=2;spd=3;}case "hermes_demeter"->{spd=3;c=p.getLocation();slow=true;hit=1;allyHeal=true;}case "hermes_apollo"->{spd=4;res=2;reg=2;c=p.getLocation();hit=1;light=true;}case "hermes_artemis"->{spd=3;glow=true;fx(p,PotionEffectType.INVISIBILITY,2,1);}case "ares_demeter"->{str=2;reg=2;}case "ares_apollo"->{str=2;res=2;fx(p,PotionEffectType.FIRE_RESISTANCE,2,1);}case "ares_artemis"->{glow=true;}case "demeter_apollo"->{reg=3;res=2;allyHeal=true;allyRes=2;hit=2;blockHeal=true;}case "demeter_artemis"->{root=true;poison=true;slow=true;spd=2;fx(p,PotionEffectType.NIGHT_VISION,12,1);}case "apollo_artemis"->{str=2;spd=2;res=2;reg=2;glow=true;allyHeal=true;light=true;hit=1;fx(p,PotionEffectType.NIGHT_VISION,12,1);}
  }
  buff(p,2,str,spd,res,reg);if(allyHeal)for(Player q:allies(p,c,r)){fx(q,PotionEffectType.REGENERATION,2,reg==3?3:2);fx(q,PotionEffectType.RESISTANCE,2,allyRes);}if(!(slow||weak||root||pull||light||poison||glow||blockHeal||hit>0))return;
  for(var e:targets(p,c,r)){if(slow)fx(e,PotionEffectType.SLOWNESS,2,3);if(weak)fx(e,PotionEffectType.WEAKNESS,2,2);if(root&&five)fx(e,PotionEffectType.SLOWNESS,2,7);if(glow)fx(e,PotionEffectType.GLOWING,2,1);if(pull)pull(p,e,c);if(blockHeal)healingBlocked.put(e.getUniqueId(),now()+2000);if(five){if(hit>0){double amount=hit;if(id.equals("zeus_apollo")){var perTarget=heavenDamage.computeIfAbsent(a,k->new HashMap<>());double used=perTarget.getOrDefault(e.getUniqueId(),0.0);amount=Math.min(amount,Math.max(0,6-used));perTarget.put(e.getUniqueId(),used+amount);}if(amount>0){if(light)lightning(p,e,amount);else hurt(p,e,amount,false);}}if(poison)hurt(p,e,1,false);}}
 }
 private final Set<Active> activeLanding=new HashSet<>();
 private final Map<Active,Map<UUID,Double>> heavenDamage=new HashMap<>();
 boolean active(Player p,String id){return active.stream().anyMatch(a->a.p()==p&&a.id().equals(id)&&a.end()>now()&&valid(a));}
 @EventHandler(ignoreCancelled=true) public void melee(EntityDamageByEntityEvent e){Player p=e.getDamager() instanceof Player q?q:e.getDamager() instanceof Projectile a&&a.getShooter() instanceof Player q?q:null;if(p==null||isAbilityDamage(p)||!(e.getEntity() instanceof LivingEntity t))return;if(disarmed.getOrDefault(p.getUniqueId(),0L)>now()){e.setCancelled(true);return;}if(!plugin.hostile(p,t))return;boolean arrow=e.getDamager() instanceof AbstractArrow;int count=hits.merge(p.getUniqueId(),1,Integer::sum);if(active(p,"zeus_hermes")||active(p,"zeus_ares")||active(p,"zeus_poseidon")||active(p,"ultimate_HERMES")){if(!arrow&&count%3==0)addHitBonus(e,p,t,4);}if(active(p,"poseidon_ares")&&!arrow&&count%3==0)addHitBonus(e,p,t,4);if(active(p,"hades_hermes")&&!arrow||active(p,"hades_artemis")&&arrow)heal(p,.5);if(active(p,"hades_ares"))heal(p,e.getFinalDamage()*.1);if(active(p,"ares_apollo")&&!arrow)addHitBonus(e,p,t,2);if(arrow&&active(p,"hades_artemis")||arrow&&active(p,"apollo_artemis"))addHitBonus(e,p,t,2);if(arrow&&(active(p,"zeus_artemis")||active(p,"phantom_moon"))&&arrows.getOrDefault(p.getUniqueId(),0)>0){arrows.merge(p.getUniqueId(),-1,Integer::sum);addHitBonus(e,p,t,6);}if(active(p,"ares_artemis")||active(p,"ultimate_HADES")||arrow&&active(p,"ultimate_ARTEMIS"))plugin.combatBudget.bonus(e,.25);}
 @EventHandler(ignoreCancelled=true) public void shot(EntityShootBowEvent e){if(e.getEntity() instanceof Player p&&disarmed.getOrDefault(p.getUniqueId(),0L)>now())e.setCancelled(true);}
 @EventHandler(ignoreCancelled=true) public void projectile(EntityDamageByEntityEvent e){Shot s=shots.remove(e.getDamager().getUniqueId());if(s==null)return;e.setCancelled(true);if(!(e.getEntity() instanceof LivingEntity t)||!plugin.holds(s.owner(),APOLLO)||s.start().getWorld()!=t.getWorld())return;double d=s.start().distance(t.getLocation());if(d>60)return;double h=d<=5?2:d<=20?2+(d-5)*2/15:d<=40?4+(d-20)*.1:6+(d-40)*.1;Bukkit.getScheduler().runTask(plugin,()->hurt(s.owner(),t,h,true));}
 @EventHandler(ignoreCancelled=true) public void regain(EntityRegainHealthEvent e){if(healingBlocked.getOrDefault(e.getEntity().getUniqueId(),0L)>now())e.setAmount(e.getAmount()*.5);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void incoming(EntityDamageEvent e){if(!(e.getEntity() instanceof Player p))return;if(e.getCause()==EntityDamageEvent.DamageCause.FALL&&fallSafe.getOrDefault(p.getUniqueId(),0L)>now()){e.setCancelled(true);return;}if(e.getFinalDamage()>=p.getHealth()&&plugin.holds(p,APOLLO)&&plugin.data.getBoolean("sunrise."+p.getUniqueId())){plugin.data.set("sunrise."+p.getUniqueId(),null);if(plugin.save()){e.setCancelled(true);p.setHealth(p.getMaxHealth());}}}
 @EventHandler public void quit(PlayerQuitEvent e){UUID id=e.getPlayer().getUniqueId();active.removeIf(a->{if(!a.p().getUniqueId().equals(id))return false;heavenDamage.remove(a);return true;});hits.remove(id);arrows.remove(id);history.remove(id);}
 private void restore(World w,Weather x){w.setStorm(x.storm());w.setThundering(x.thunder());w.setWeatherDuration(x.weatherTicks());w.setThunderDuration(x.thunderTicks());}
 private void restore(World w,Clock x){w.setTime(x.time());w.setGameRule(GameRule.ADVANCE_TIME,x.daylight());}
 void cleanup(){weather.forEach(this::restore);clocks.forEach(this::restore);active.clear();heavenDamage.clear();}
}

