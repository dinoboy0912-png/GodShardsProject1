package dev.godshards;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Non-colliding, non-persistent visuals only. Gameplay never depends on these displays. */
final class AbilityModels {
 static final int RING=0, BEAM=1, CORE=2, BARRIER=3, BOLT=4, BLACK_LUNAR=1300, METEOR=1301, CLOCK_FACE=1630, CLOCK_HOUR=1631, CLOCK_MINUTE=1632;
 private final Godshards plugin;
 private record Visual(ItemDisplay display, int model, long until){}
 private final Map<String,Visual> live=new HashMap<>();
 private long serial;
 AbilityModels(Godshards plugin){this.plugin=plugin; Bukkit.getScheduler().runTaskTimer(plugin,this::sweep,1,2);}
 static int id(Godshards.God god,int shape){return 1200+god.ordinal()*10+shape;}
 boolean enabled(){return plugin.getConfig().getBoolean("visuals.enhanced",true)&&plugin.getConfig().getBoolean("visuals.custom-models",true);}
 private boolean loaded(Location at){World w=at.getWorld();return w!=null&&at.getY()>=w.getMinHeight()&&at.getY()<w.getMaxHeight()&&w.isChunkLoaded(at.getBlockX()>>4,at.getBlockZ()>>4);}
 private int limit(){return Math.max(8,Math.min(160,plugin.getConfig().getInt("visuals.max-model-displays",96)));}
 private static ItemStack stack(int model){ItemStack i=new ItemStack(Material.AMETHYST_SHARD);var m=i.getItemMeta();m.setCustomModelData(model);i.setItemMeta(m);return i;}
 private ItemDisplay spawn(Location at,int model){return at.getWorld().spawn(at,ItemDisplay.class,d->{d.setItemStack(stack(model));d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);d.setPersistent(false);d.setInvulnerable(true);d.setGravity(false);d.setBrightness(new Display.Brightness(15,15));d.setViewRange(2.0f);d.setInterpolationDuration(4);d.setTeleportDuration(3);});}
 private void sweep(){long n=System.currentTimeMillis();live.values().removeIf(v->{if(!enabled()||v.until()<n||!v.display().isValid()){v.display().remove();return true;}return false;});}
 void clear(){live.values().forEach(v->v.display().remove());live.clear();}
 void remove(String key){Visual v=live.remove(key);if(v!=null)v.display().remove();}
 private void place(String key,int model,Location at,Vector3f scale,Quaternionf rotation,long ms){
  if(!enabled()||!loaded(at)){remove(key);return;}
  // Reset location yaw/pitch so model orientation is controlled only by its transform.
  at=at.clone();at.setYaw(0);at.setPitch(0);
  Visual v=live.get(key);if(v!=null&&(!v.display().isValid()||v.model()!=model||v.display().getWorld()!=at.getWorld())){remove(key);v=null;}
  if(v==null&&live.size()>=limit())return;
  try{ItemDisplay d=v==null?spawn(at,model):v.display();if(v==null)live.put(key,new Visual(d,model,System.currentTimeMillis()+ms));else d.teleport(at);
   float extent=Math.max(scale.y,Math.max(scale.x,scale.z))+2;d.setDisplayWidth(extent);d.setDisplayHeight(extent);d.setInterpolationDelay(0);d.setTransformation(new Transformation(new Vector3f(),rotation,scale,new Quaternionf()));live.put(key,new Visual(d,model,System.currentTimeMillis()+ms));
  }catch(RuntimeException ex){remove(key);}
 }
 /** Clock layers share a world-space pivot and use distinct heights to avoid z-fighting. */
 void cronusClock(String key,Location center,double radius,float hour,float minute){
  float size=(float)(radius*2);Vector3f scale=new Vector3f(size,1,size);
  place(key+":face",CLOCK_FACE,center.clone().add(0,.18,0),scale,new Quaternionf(),700);
  place(key+":hour",CLOCK_HOUR,center.clone().add(0,.25,0),scale,new Quaternionf().rotateY(hour),700);
  place(key+":minute",CLOCK_MINUTE,center.clone().add(0,.32,0),scale,new Quaternionf().rotateY(minute),700);
 }
 void removeClock(String key){remove(key+":face");remove(key+":hour");remove(key+":minute");}
 void ring(String key,Godshards.God god,Location at,double radius,float phase,long ms){float size=(float)Math.max(.5,Math.min(100,radius*2));place(key,id(god,RING),at.clone().add(0,.16,0),new Vector3f(size,.8f,size),new Quaternionf().rotateY(phase),ms);}
 static int hybridId(Godshards.God a,Godshards.God b,int shape){int i=Math.min(a.ordinal(),b.ordinal()),k=Math.max(a.ordinal(),b.ordinal());return 1400+(i*8+k)*4+shape;}
 void hybridRing(String key,Godshards.God a,Godshards.God b,Location at,double radius,float phase){float size=(float)Math.max(.5,Math.min(100,radius*2));place(key,hybridId(a,b,RING),at.clone().add(0,.16,0),new Vector3f(size,.8f,size),new Quaternionf().rotateY(phase),700);}
 void hybridCore(String key,Godshards.God a,Godshards.God b,Location at,float size,float phase){place(key,hybridId(a,b,CORE),at,new Vector3f(size),new Quaternionf().rotateY(phase).rotateZ(.2f),700);}
 void hybridBarrier(String key,Godshards.God a,Godshards.God b,Location at,double radius,float phase){float size=(float)Math.min(30,2*radius);place(key,hybridId(a,b,BARRIER),at.clone().add(0,1.4,0),new Vector3f(size,2.8f,size),new Quaternionf().rotateY(phase),700);}
 void burst(Godshards.God god,Location at,double radius){String k="burst:"+(serial++);ring(k,god,at,radius,0,450);place(k+":core",id(god,CORE),at.clone().add(0,1,0),new Vector3f(2.3f),new Quaternionf().rotateY(.7f),450);}
 void core(String key,Godshards.God god,Location at,float size,float phase){core(key,god,at,size,phase,700);}
 void core(String key,Godshards.God god,Location at,float size,float phase,long ms){place(key,id(god,CORE),at,new Vector3f(size),new Quaternionf().rotateY(phase).rotateZ(.2f),ms);}
 void barrier(String key,Godshards.God god,Location at,double radius,float phase){float size=(float)Math.min(30,2*radius);place(key,id(god,BARRIER),at.clone().add(0,1.4,0),new Vector3f(size,2.8f,size),new Quaternionf().rotateY(phase),700);}
 void beam(String key,int model,Location from,Location to,float width,long ms){if(!Objects.equals(from.getWorld(),to.getWorld()))return;Vector v=to.toVector().subtract(from.toVector());double len=v.length();if(len<.05)return;Vector n=v.clone().normalize();Location mid=from.clone().add(v.clone().multiply(.5));Quaternionf q=new Quaternionf().rotationTo(0,1,0,(float)n.getX(),(float)n.getY(),(float)n.getZ());place(key,model,mid,new Vector3f(width,(float)len,width),q,ms);}
 void flashBeam(int model,Location from,Location to,float width){beam("beam:"+(serial++),model,from,to,width,480);}
 void projectile(UUID uuid,Location at,Vector v,Godshards.God god){if(v.lengthSquared()<.001)return;Vector n=v.clone().normalize();place("shot:"+uuid,id(god,BOLT),at,new Vector3f(.8f,1.9f,.8f),new Quaternionf().rotationTo(0,1,0,(float)n.getX(),(float)n.getY(),(float)n.getZ()),450);}
 // Meteor lifecycle is owned by the existing meteor engine, not by the cosmetic cache.
 Display meteor(Location at){if(enabled()){try{ItemDisplay d=spawn(at,METEOR);d.setTransformation(new Transformation(new Vector3f(),new Quaternionf().rotateZ(.6f),new Vector3f(2.4f),new Quaternionf()));return d;}catch(RuntimeException ignored){}}
  BlockDisplay d=at.getWorld().spawn(at,BlockDisplay.class);d.setBlock(Bukkit.createBlockData(Material.CRYING_OBSIDIAN));d.setPersistent(false);d.setInvulnerable(true);return d;}
}
