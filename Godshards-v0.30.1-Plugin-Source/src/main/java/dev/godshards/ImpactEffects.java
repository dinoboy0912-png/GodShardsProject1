package dev.godshards;

import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.util.Vector;

/** Cosmetic impacts and small opt-in terrain craters. No vanilla explosion or fire spread. */
final class ImpactEffects {
 private final Godshards plugin;
 final AbilityModels models;
 private long budgetWindow; private int removedThisWindow;
 private static final Color PURPLE=Color.fromRGB(140,45,240), WHITE=Color.fromRGB(230,192,255);
 private static final Set<Material> NATURAL=EnumSet.of(Material.STONE,Material.COBBLESTONE,Material.DEEPSLATE,Material.COBBLED_DEEPSLATE,Material.DIRT,Material.GRASS_BLOCK,Material.COARSE_DIRT,Material.SAND,Material.RED_SAND,Material.GRAVEL,Material.NETHERRACK,Material.END_STONE,Material.ANDESITE,Material.DIORITE,Material.GRANITE,Material.TUFF);
 ImpactEffects(Godshards plugin){this.plugin=plugin;models=new AbilityModels(plugin);}
 private boolean loaded(Location at){World w=at.getWorld();return w!=null&&at.getBlockY()>=w.getMinHeight()&&at.getBlockY()<w.getMaxHeight()&&w.isChunkLoaded(at.getBlockX()>>4,at.getBlockZ()>>4);}
 private boolean enhanced(){return plugin.getConfig().getBoolean("visuals.enhanced",true);}
 void sound(Location at,String sound,float volume,float pitch){if(enhanced()&&loaded(at))at.getWorld().playSound(at,sound,volume,pitch);}
 private void dust(Location at,Color color,float size){if(loaded(at))at.getWorld().spawnParticle(Particle.DUST,at,1,0,0,0,0,new Particle.DustOptions(color,size));}
 void ring(Location at,double radius,Color color,int count,double phase){if(!enhanced())return;for(int i=0;i<count;i++){double angle=2*Math.PI*i/count+phase;dust(at.clone().add(radius*Math.cos(angle),.18,radius*Math.sin(angle)),color,1.35f);}}
 void vortex(Location at,int frame,double radius){if(!enhanced())return;for(int arm=0;arm<3;arm++)for(int i=1;i<=12;i++){double fraction=i/12.0,angle=frame*.32+arm*2*Math.PI/3+fraction*4.8;double rr=radius*fraction;Location point=at.clone().add(rr*Math.cos(angle),.7*Math.sin(angle)+.5,rr*Math.sin(angle));dust(point,i%3==0?WHITE:PURPLE,i%3==0?1.1f:1.7f);} }
 void line(Location from,Location to,Color outer,Color inner){if(!enhanced()||!Objects.equals(from.getWorld(),to.getWorld()))return;Vector v=to.toVector().subtract(from.toVector());double length=Math.min(60,v.length());if(length<.01)return;v.normalize();for(double n=.5;n<=length;n+=1){Location at=from.clone().add(v.clone().multiply(n));if(!loaded(at))break;dust(at,outer,2.2f);dust(at,inner,.8f);}}
 void flash(Location at,Color color,double radius){if(!enhanced()||!loaded(at))return;World w=at.getWorld();w.spawnParticle(Particle.EXPLOSION,at,3,.5,.5,.5,0);w.spawnParticle(Particle.PORTAL,at,60,.8,.8,.8,.18);ring(at,radius,color,48,0);}
 void strike(Player p,Location at,String id,Color color){
  crater(p,at,id); // Gameplay must not depend on the cosmetic renderer.
  if(!loaded(at))return;
  try{flash(at,color,5);models.burst(godFor(color),at,5);sound(at,"minecraft:entity.generic.explode",1.6f,.65f);sound(at,"minecraft:block.amethyst_block.break",1.2f,.55f);}
  catch(RuntimeException ex){terrainLog(id+": visual impact failed: "+ex);}
 }
 private Godshards.God godFor(Color c){for(var g:Godshards.God.values())if(color(g).equals(c))return g;return Godshards.God.CHAOS;}
 // God-specific palette, movement and sounds. Cosmetic only.
 Color color(Godshards.God g){return switch(g){
  case ZEUS->Color.fromRGB(255,220,68);case POSEIDON->Color.fromRGB(30,165,255);
  case HADES->Color.fromRGB(65,218,213);case HERMES->Color.fromRGB(210,239,255);
  case ARES->Color.fromRGB(224,34,48);case DEMETER->Color.fromRGB(83,202,61);
  case APOLLO->Color.fromRGB(255,173,26);case ARTEMIS->Color.fromRGB(156,154,240);
  case CRONUS->Color.fromRGB(231,192,104);case CHAOS->PURPLE;};}
 private Particle particle(Godshards.God g){return switch(g){
  case ZEUS,CRONUS->Particle.END_ROD;case POSEIDON->Particle.SPLASH;case HADES->Particle.SOUL_FIRE_FLAME;
  case HERMES->Particle.CLOUD;case ARES->Particle.CRIT;case DEMETER->Particle.HAPPY_VILLAGER;
  case APOLLO->Particle.FLAME;case ARTEMIS->Particle.END_ROD;case CHAOS->Particle.PORTAL;};}
 private String tone(Godshards.God g){return switch(g){
  case ZEUS->"minecraft:entity.lightning_bolt.thunder";case POSEIDON->"minecraft:entity.player.splash";
  case HADES->"minecraft:entity.blaze.ambient";case HERMES->"minecraft:entity.phantom.flap";
  case ARES->"minecraft:item.mace.smash_ground";case DEMETER->"minecraft:block.azalea_leaves.place";
  case APOLLO->"minecraft:block.beacon.activate";case ARTEMIS->"minecraft:block.amethyst_block.chime";
  case CRONUS->"minecraft:block.note_block.chime";case CHAOS->"minecraft:entity.warden.sonic_charge";};}
 void cast(Player p,Godshards.God god,String id,Location at){
  if(!enhanced()||!loaded(at))return;Color col=color(god);Location origin=p.getLocation();
  if(!p.hasPotionEffect(org.bukkit.potion.PotionEffectType.INVISIBILITY))theme(origin,god,3,0);
  at.getWorld().spawnParticle(particle(god),at.clone().add(0,.8,0),18,.5,.65,.5,.035);
  sound(at,tone(god),1.1f,id.startsWith("ultimate_")?.65f:1.1f);
  if(origin.distanceSquared(at)>2){line(p.getEyeLocation(),at.clone().add(0,1,0),col,Color.WHITE);models.flashBeam(AbilityModels.id(god,AbilityModels.BEAM),p.getEyeLocation(),at.clone().add(0,1,0),.75f);}
 }
 void contact(Player owner,Location at,Godshards.God god){
  if(!enhanced()||!loaded(at))return;
  Location c=at.clone().add(0,.5,0);Color col=color(god);
  if(god==Godshards.God.APOLLO||god==Godshards.God.ARTEMIS){models.flashBeam(AbilityModels.id(god,AbilityModels.BEAM),c.clone().add(0,9,0),c,1.2f);line(c.clone().add(0,9,0),c,col,Color.WHITE);ring(c,1.8,col,16,0);}
  else {c.getWorld().spawnParticle(particle(god),c,12,.35,.5,.35,.035);}
 }
 void projectile(Location at,Godshards.God god){if(!enhanced()||!loaded(at))return;dust(at,color(god),1.35f);at.getWorld().spawnParticle(particle(god),at,2,.08,.08,.08,.015);}
 void aura(Player p,Location center,Godshards.God[] gods,String id,int radius,int frame){
  if(!enhanced()||!loaded(center)||gods.length==0)return;
  // No bright player-following trails during invisibility abilities.
  if(p.hasPotionEffect(org.bukkit.potion.PotionEffectType.INVISIBILITY))return;
  boolean mobile=Set.of("windstep","rage_mode","soul_exchange","thorn_barrier","phantom_moon","ultimate_HERMES","ultimate_ZEUS","zeus_hermes","zeus_ares","zeus_hades","poseidon_hermes","hades_ares","hermes_ares","hermes_demeter","hermes_apollo","ares_demeter","ares_apollo").contains(id);
  Location c=mobile?p.getLocation():center; if(!loaded(c))return;
  String key=p.getUniqueId()+":"+id;
  double rr=mobile?2.4:Math.max(2,Math.min(radius,12));
  for(int k=0;k<gods.length;k++)theme(c,gods[k],rr,frame+k*7);
  if(id.equals("thorn_barrier")||id.equals("ares_demeter"))models.barrier(key+":thorns",Godshards.God.DEMETER,c,radius,frame*.12f);
 }
 // All shapes are cosmetic; no weather changes, entity damage, blocks or fire.
 private void theme(Location c,Godshards.God god,double r,int f){
  if(!enhanced()||!loaded(c))return;World w=c.getWorld();Color col=color(god);double phase=f*.24;
  switch(god){
   case ZEUS->{Location sky=c.clone().add(0,6,0);w.spawnParticle(Particle.CLOUD,sky,26,r*.55,.65,r*.55,.015);w.spawnParticle(Particle.ELECTRIC_SPARK,sky,10,r*.65,.6,r*.65,.08);
    if(f%4==0){for(int b=0;b<3;b++){double a=phase+b*2.094,rr=r*(.3+.18*b);Location ground=c.clone().add(Math.cos(a)*rr,0,Math.sin(a)*rr),last=ground.clone().add(.6,6,.4);for(int i=1;i<=6;i++){Location next=ground.clone().add(Math.sin(i*4.1+b+phase)*.7*(6-i)/6,6-i,Math.cos(i*3.3+b)*.55*(6-i)/6);line(last,next,col,Color.WHITE);last=next;}w.spawnParticle(Particle.ELECTRIC_SPARK,ground,12,.35,.45,.35,.07);}if(f%12==0)sound(c,"minecraft:entity.lightning_bolt.thunder",.55f,1.3f);}}
   case POSEIDON->{for(int i=0;i<26;i++){double a=i*.5+phase,rr=r*(.25+.65*i/26.0);Location q=c.clone().add(Math.cos(a)*rr,.65+1.15*Math.abs(Math.sin(a+phase)),Math.sin(a)*rr);dust(q,col,1.6f);if(i%3==0)w.spawnParticle(Particle.SPLASH,q,4,.2,.3,.2,.03);}}
   case HADES->{for(int i=0;i<12;i++){double a=i*2.399+phase*.2,rr=r*(.3+.6*(i%4)/3.0);Location q=c.clone().add(Math.cos(a)*rr,.35,Math.sin(a)*rr);w.spawnParticle(Particle.SOUL_FIRE_FLAME,q,3,.12,.65,.12,.015);if(i%3==0)w.spawnParticle(Particle.SOUL,q.clone().add(0,1,0),2,.15,.3,.15,.02);}}
   case HERMES->{for(int arm=0;arm<3;arm++)for(int i=0;i<10;i++){double a=phase+arm*2.094+i*.25;Location q=c.clone().add(Math.cos(a)*r*.6,.3+i*.22,Math.sin(a)*r*.6);dust(q,col,1);if(i%3==0)w.spawnParticle(Particle.CLOUD,q,2,.12,.1,.12,.03);}}
   case ARES->{for(int arm=0;arm<4;arm++)for(int i=0;i<7;i++){double a=arm*Math.PI/2+phase*.2,rr=r*i/7;Location q=c.clone().add(Math.cos(a)*rr,.15+(i%3)*.25,Math.sin(a)*rr);dust(q,col,1.8f);if(i%3==0)w.spawnParticle(Particle.CRIT,q,3,.2,.35,.2,.1);}}
   case DEMETER->{for(int arm=0;arm<5;arm++)for(int i=0;i<6;i++){double a=arm*1.256+Math.sin(i*.65+phase)*.26,rr=r*i/6;Location q=c.clone().add(Math.cos(a)*rr,.15+i*.22,Math.sin(a)*rr);dust(q,i%2==0?col:Color.fromRGB(172,233,98),1.5f);if(i==5)w.spawnParticle(Particle.HAPPY_VILLAGER,q,3,.18,.3,.18,.03);}}
   case APOLLO->{Location sun=c.clone().add(0,5,0);w.spawnParticle(Particle.FLAME,sun,12,.55,.55,.55,.02);for(int i=0;i<8;i++){double a=i*Math.PI/4+phase*.2;Location q=c.clone().add(Math.cos(a)*r,.3,Math.sin(a)*r);line(sun,q,col,Color.WHITE);}}
   case ARTEMIS->{for(int i=0;i<20;i++){double a=-Math.PI*.65+i*Math.PI*1.3/19;Location q=c.clone().add(Math.cos(a+phase*.12)*r*.65,2+Math.sin(a)*1.5,Math.sin(a+phase*.12)*r*.65);dust(q,col,1.5f);if(i%4==0)w.spawnParticle(Particle.END_ROD,q,1,.05,.05,.05,.02);}}
   case CRONUS->{for(int i=0;i<12;i++){double a=i*Math.PI/6;Location q=c.clone().add(Math.cos(a)*r*.7,2+Math.sin(a)*r*.35,0);dust(q,col,1.45f);}for(int i=1;i<=8;i++){double a=-phase;dust(c.clone().add(Math.cos(a)*r*i/12,2+Math.sin(a)*r*i/24,0),Color.WHITE,1.2f);}w.spawnParticle(Particle.END_ROD,c.clone().add(0,2,0),6,.2,.6,.2,.01);}
   case CHAOS->vortex(c.clone().add(0,1,0),f,r*.7);
  }
 }
 private record Debris(org.bukkit.entity.BlockDisplay display,Location start,Location end,long born){}
 private final List<Debris> debris=new ArrayList<>();
 void clearDebris(){for(Debris d:debris)d.display().remove();debris.clear();}
 void tickDebris(){long now=System.currentTimeMillis();for(var it=debris.iterator();it.hasNext();){var d=it.next();double f=(now-d.born())/650.0;if(f>=1||!d.display().isValid()||!loaded(d.end())){d.display().remove();it.remove();continue;}Location at=d.start().clone().add(d.end().toVector().subtract(d.start().toVector()).multiply(Math.max(0,f)));if(loaded(at))d.display().teleport(at);else{d.display().remove();it.remove();}}}
 int absorb(Player p,Location center,Location focus,int radius,int cap,boolean ultimate){
  var cfg=plugin.getConfig();String path="terrain-destruction."+(ultimate?"reality-absorption":"black-hole-absorption");
  if(!cfg.getBoolean("terrain-destruction.enabled",true)||!cfg.getBoolean(path+".enabled",true)||!cfg.getBoolean("terrain-destruction."+(ultimate?"reality-meteor":"black-hole")+".enabled",true)||!plugin.combatEnabled(p.getWorld())||p.getWorld()!=center.getWorld()||!plugin.regions().build(p,p.getLocation())||!plugin.regions().combat(p,center))return 0;
  long window=System.currentTimeMillis()/1000;if(window!=budgetWindow){budgetWindow=window;removedThisWindow=0;}
  int limit=Math.min(Math.max(0,Math.min(12,cfg.getInt(path+".blocks-per-second",ultimate?8:6))),Math.min(cap,Math.max(0,Math.min(160,cfg.getInt("terrain-destruction.max-blocks-per-second",80))-removedThisWindow)));
  int count=0;Set<Block> checked=new HashSet<>();
  for(int i=0;i<48&&count<limit;i++){
   double a=Math.random()*Math.PI*2,r=i<12?Math.random()*3:Math.sqrt(Math.random())*radius;Location loc=center.clone().add(Math.cos(a)*r,4,Math.sin(a)*r);
   for(int depth=0;depth<24&&loaded(loc);depth++,loc.subtract(0,1,0)){
    Block b=loc.getBlock();if(b.isPassable())continue;
    Material m=b.getType();if(!checked.add(b)||!breakable(m)||!plugin.regions().build(p,b.getLocation())||!plugin.regions().combat(p,b.getLocation()))break;
    var data=b.getBlockData();BlockBreakEvent event=new BlockBreakEvent(b,p);event.setDropItems(false);event.setExpToDrop(0);Bukkit.getPluginManager().callEvent(event);if(event.isCancelled()||b.getType()!=m)break;
    Location start=b.getLocation().add(.15,.15,.15);b.setType(Material.AIR,false);removedThisWindow++;count++;
    if(enhanced()&&models.enabled()&&debris.size()<24)try{var display=start.getWorld().spawn(start,org.bukkit.entity.BlockDisplay.class,d->{d.setBlock(data);d.setPersistent(false);d.setInvulnerable(true);d.setTeleportDuration(2);d.setTransformation(new org.bukkit.util.Transformation(new org.joml.Vector3f(),new org.joml.Quaternionf(),new org.joml.Vector3f(.65f),new org.joml.Quaternionf()));});debris.add(new Debris(display,start,focus.clone(),System.currentTimeMillis()));}catch(RuntimeException ignored){}
    break;
   }
  }
  if(count>0)terrainLog("vortex absorbed "+count+" blocks");return count;
 }
 private void terrainLog(String message){if(plugin.getConfig().getBoolean("terrain-destruction.debug",false))plugin.getLogger().info("[Ability terrain] "+message);}
 private String report(String message){terrainLog(message);return message;}
 private boolean breakable(Material m){if(NATURAL.contains(m))return true;if(!plugin.getConfig().getBoolean("terrain-destruction.allow-common-building-blocks",false))return false;String n=m.name();return n.endsWith("_PLANKS")||Set.of(Material.STONE_BRICKS,Material.BRICKS,Material.SMOOTH_STONE,Material.COBBLESTONE,Material.SANDSTONE,Material.RED_SANDSTONE).contains(m);}
 String crater(Player p,Location impact,String id){
  String path="terrain-destruction."+id;var cfg=plugin.getConfig();
  if(!cfg.getBoolean("terrain-destruction.enabled",false)||!cfg.getBoolean(path+".enabled",false)){return report(id+": disabled in config (check global and per-ability toggles)");}
  if(!plugin.combatEnabled(p.getWorld())||p.getWorld()!=impact.getWorld()||!plugin.regions().build(p,p.getLocation())){return report(id+": caster/world protected");}
  int radius=Math.max(1,Math.min(3,cfg.getInt(path+".radius",2))),limit=Math.max(0,Math.min(40,cfg.getInt(path+".max-blocks",16)));long window=System.currentTimeMillis()/1000;
  if(window!=budgetWindow){budgetWindow=window;removedThisWindow=0;}int global=Math.max(0,Math.min(160,cfg.getInt("terrain-destruction.max-blocks-per-second",80)));limit=Math.min(limit,Math.max(0,global-removedThisWindow));if(limit==0){return report(id+": destruction budget exhausted");}
  if(!loaded(impact))return report(id+": impact outside loaded world bounds");
  // Search each column for its exposed surface; a single ineligible center no longer vetoes the entire impact.
  // Never load a chunk or tunnel through the first solid block.
  Set<Block> candidates=new LinkedHashSet<>();int depth=Math.max(1,Math.min(32,cfg.getInt("terrain-destruction.surface-search-depth",24)));
  for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++){
   if(x*x+z*z>radius*radius)continue;Location at=impact.clone().add(x,0,z);
   for(int d=0;d<=depth&&loaded(at);d++,at.subtract(0,1,0)){
    Block b=at.getBlock();if(b.isPassable())continue;if(breakable(b.getType()))candidates.add(b);break;
   }
  }
  // Add exposed wall faces near the impact as well as downward surface columns.
  // Stop at the first solid block on each ray; never tunnel through protected or excluded material.
  for(int x=-radius;x<=radius;x++)for(int y=-radius;y<=radius;y++)for(int z=-radius;z<=radius;z++){
   if(x*x+y*y+z*z>radius*radius)continue;
   Location at=impact.clone().add(x,y,z);if(!loaded(at))continue;
   Block b=at.getBlock();if(!breakable(b.getType()))continue;
   for(int[] face:new int[][]{{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}}){
    Location near=at.clone().add(face[0],face[1],face[2]);if(loaded(near)&&near.getBlock().isPassable()){candidates.add(b);break;}
   }
  }
  List<Block> sorted=new ArrayList<>(candidates);sorted.sort(Comparator.comparingDouble(b->b.getLocation().distanceSquared(impact)));int count=0,denied=0;
  for(Block b:sorted){if(count>=limit)break;Material material=b.getType();Location at=b.getLocation();if(!breakable(material)||!plugin.regions().build(p,at)||!plugin.regions().combat(p,at)){denied++;continue;}
   BlockBreakEvent event=new BlockBreakEvent(b,p);event.setDropItems(false);event.setExpToDrop(0);Bukkit.getPluginManager().callEvent(event);if(event.isCancelled()||b.getType()!=material){denied++;continue;}
   b.setType(Material.AIR,false);count++;removedThisWindow++;
   // A second layer is eligible only after the exposed block was actually removed.
   if(count<limit){Location below=at.clone().subtract(0,1,0);if(loaded(below)){Block lower=below.getBlock();Material low=lower.getType();if(breakable(low)&&plugin.regions().build(p,below)&&plugin.regions().combat(p,below)){BlockBreakEvent lowerEvent=new BlockBreakEvent(lower,p);lowerEvent.setDropItems(false);lowerEvent.setExpToDrop(0);Bukkit.getPluginManager().callEvent(lowerEvent);if(!lowerEvent.isCancelled()&&lower.getType()==low){lower.setType(Material.AIR,false);count++;removedThisWindow++;}else denied++;}}}
  }
  return report(id+": removed="+count+", candidates="+sorted.size()+", denied="+denied+", budget="+limit+", impact="+impact.getBlockX()+","+impact.getBlockY()+","+impact.getBlockZ());
 }
}
