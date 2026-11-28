package dev.godshards;
import java.lang.reflect.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
final class RegionPolicy {
 private final Godshards plugin;
 private Object query, pvp, entry, exit, build, wgPlugin;
 private Method adapt, wrap, test;
 private Class<?> flagClass;
 private boolean present, ready, warned;
 RegionPolicy(Godshards plugin){this.plugin=plugin;
  var wg=Bukkit.getPluginManager().getPlugin("WorldGuard");if(wg==null)return;present=true;
  try{
   ClassLoader cl=wg.getClass().getClassLoader();
   Class<?> core=Class.forName("com.sk89q.worldguard.WorldGuard",true,cl);
   Object instance=core.getMethod("getInstance").invoke(null);
   Object platform=core.getMethod("getPlatform").invoke(instance);
   Class<?> platformClass=core.getMethod("getPlatform").getReturnType();
   Object container=platformClass.getMethod("getRegionContainer").invoke(platform);
   Class<?> containerClass=platformClass.getMethod("getRegionContainer").getReturnType();
   query=containerClass.getMethod("createQuery").invoke(container);
   Class<?> adapter=Class.forName("com.sk89q.worldedit.bukkit.BukkitAdapter",true,cl);
   adapt=adapter.getMethod("adapt",Location.class);
   Class<?> wp=Class.forName("com.sk89q.worldguard.bukkit.WorldGuardPlugin",true,cl);
   wgPlugin=wp.getMethod("inst").invoke(null);wrap=wp.getMethod("wrapPlayer",Player.class);
   flagClass=Class.forName("com.sk89q.worldguard.protection.flags.StateFlag",true,cl);
   Class<?> flags=Class.forName("com.sk89q.worldguard.protection.flags.Flags",true,cl);
   pvp=flags.getField("PVP").get(null);entry=flags.getField("ENTRY").get(null);exit=flags.getField("EXIT").get(null);build=flags.getField("BUILD").get(null);
   Class<?> loc=Class.forName("com.sk89q.worldedit.util.Location",true,cl);
   Class<?> assoc=Class.forName("com.sk89q.worldguard.protection.association.RegionAssociable",true,cl);
   Class<?> qc=Class.forName("com.sk89q.worldguard.protection.regions.RegionQuery",true,cl);
   test=qc.getMethod("testState",loc,assoc,Array.newInstance(flagClass,0).getClass());ready=true;
   plugin.getLogger().info("WorldGuard flag checks enabled.");
  }catch(ReflectiveOperationException|LinkageError|RuntimeException ex){warn(ex);}
 }
 private void warn(Throwable ex){if(!warned){warned=true;plugin.getLogger().warning("WorldGuard integration unavailable; protected actions denied: "+ex);}}
 private boolean allowed(Player player,Location at,Object flag){
  if(!present)return true;if(!ready||!Bukkit.getPluginManager().isPluginEnabled("WorldGuard"))return false;
  try{Object array=Array.newInstance(flagClass,1);Array.set(array,0,flag);return Boolean.TRUE.equals(test.invoke(query,adapt.invoke(null,at),wrap.invoke(wgPlugin,player),array));}
  catch(ReflectiveOperationException|RuntimeException|LinkageError ex){warn(ex);return false;}
 }
 boolean combat(Player player,Location at){return allowed(player,at,pvp);}
 boolean movement(Player player,Location from,Location to){return allowed(player,from,exit)&&allowed(player,to,entry);}
 boolean build(Player player,Location at){return allowed(player,at,build);}
}
