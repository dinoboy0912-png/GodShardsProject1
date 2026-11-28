package dev.godshards;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.*;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Temporary, non-flowing water; never replaces non-air blocks. Journal before mutation. */
final class FloodField implements Listener {
    private record Pos(UUID world,int x,int y,int z) {
        Block loaded(){World w=Bukkit.getWorld(world);return w!=null&&w.isChunkLoaded(x>>4,z>>4)&&y>=w.getMinHeight()&&y<w.getMaxHeight()?w.getBlockAt(x,y,z):null;}
        String key(){return world+","+x+","+y+","+z;}
    }
    private record Cell(Material original,UUID field) {}
    private record Field(UUID id,Player owner,Location center,int radius,int depth,long until,BooleanSupplier valid,Iterator<Pos> positions) {}
    private final Godshards plugin;
    private final File file;
    private final Map<Pos,Cell> cells=new LinkedHashMap<>();
    private final Map<UUID,Field> fields=new LinkedHashMap<>();
    private boolean healthy=true;
    FloodField(Godshards p){plugin=p;file=new File(p.getDataFolder(),"temporary-water.yml");
        if(file.isFile())try{var y=new YamlConfiguration();y.load(file);for(String s:y.getStringList("cells")){String[] a=s.split(",");cells.put(new Pos(UUID.fromString(a[0]),Integer.parseInt(a[1]),Integer.parseInt(a[2]),Integer.parseInt(a[3])),new Cell(Material.valueOf(a[4]),UUID.fromString(a[5])));}}catch(Exception e){healthy=false;p.getLogger().severe("Flood journal unreadable; flood disabled: "+e);}
        if(healthy)restoreExpired();Bukkit.getPluginManager().registerEvents(this,p);Bukkit.getScheduler().runTaskTimer(p,this::tick,1,1);
    }
    private boolean persist(){if(!healthy)return false;try{var y=new YamlConfiguration();y.set("cells",cells.entrySet().stream().map(e->e.getKey().key()+","+e.getValue().original().name()+","+e.getValue().field()).toList());File tmp=new File(file.getParentFile(),"temporary-water.tmp");y.save(tmp);try(var f=new java.io.FileOutputStream(tmp,true)){f.getFD().sync();}Files.move(tmp.toPath(),file.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);return true;}catch(Exception e){healthy=false;plugin.getLogger().severe("Flood journal write failed; no more water will be placed: "+e);return false;}}
    boolean canStart(Player p){return healthy&&p.getWorld().getEnvironment()!=World.Environment.NETHER&&plugin.regions().build(p,p.getLocation())&&fields.values().stream().noneMatch(f->f.center().getWorld()==p.getWorld()&&f.center().distanceSquared(p.getLocation())<64*64);}
    void begin(Player p,Location center,int radius,int depth,long until,BooleanSupplier valid){if(!canStart(p))return;radius=Math.max(1,Math.min(32,radius));depth=Math.max(1,Math.min(8,depth));UUID id=UUID.randomUUID();var positions=new ArrayList<Pos>();int x0=center.getBlockX(),y0=center.getBlockY(),z0=center.getBlockZ();for(int y=0;y<depth;y++)for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++)if(x*x+z*z<=radius*radius)positions.add(new Pos(center.getWorld().getUID(),x0+x,y0+y,z0+z));fields.put(id,new Field(id,p,center,radius,depth,until,valid,positions.iterator()));}
    private void tick(){long now=System.currentTimeMillis();fields.values().removeIf(f->f.until()<=now||!f.valid().getAsBoolean());if(!healthy){restoreExpired();return;}if(now/1000!=lastRestore){lastRestore=now/1000;restoreExpired();}int budget=Math.max(1,Math.min(1024,plugin.getConfig().getInt("flood.blocks-per-tick",512)));for(Field f:fields.values()){if(budget<=0)break;var batch=new LinkedHashMap<Pos,Cell>();while(budget>0&&f.positions().hasNext()){budget--;Pos pos=f.positions().next();Block b=pos.loaded();if(b==null||cells.containsKey(pos)||!b.getType().isAir()||!plugin.regions().build(f.owner(),b.getLocation()))continue;batch.put(pos,new Cell(b.getType(),f.id()));}if(batch.isEmpty())continue;cells.putAll(batch);if(!persist()){batch.keySet().forEach(cells::remove);return;}for(Pos pos:batch.keySet()){Block b=pos.loaded();if(b!=null&&b.getType().isAir())b.setType(Material.WATER,false);}}}
    private long lastRestore;
    private void restoreExpired(){boolean changed=false;for(var it=cells.entrySet().iterator();it.hasNext();){var e=it.next();if(fields.containsKey(e.getValue().field()))continue;Block b=e.getKey().loaded();if(b==null)continue;if(b.getType()==Material.WATER)b.setType(e.getValue().original(),false);it.remove();changed=true;}if(changed&&healthy)persist();}
    void cleanup(){fields.clear();restoreExpired();}
    private boolean tracked(Block b){return cells.containsKey(new Pos(b.getWorld().getUID(),b.getX(),b.getY(),b.getZ()));}
    @EventHandler(ignoreCancelled=true) public void flow(BlockFromToEvent e){if(tracked(e.getBlock())||tracked(e.getToBlock()))e.setCancelled(true);}
    @EventHandler(ignoreCancelled=true) public void physics(BlockPhysicsEvent e){if(tracked(e.getBlock())||tracked(e.getSourceBlock()))e.setCancelled(true);}
    @EventHandler(ignoreCancelled=true) public void place(BlockPlaceEvent e){if(tracked(e.getBlockPlaced()))e.setCancelled(true);}
    @EventHandler(ignoreCancelled=true) public void breakBlock(BlockBreakEvent e){if(tracked(e.getBlock()))e.setCancelled(true);}
    @EventHandler(ignoreCancelled=true) public void fill(PlayerBucketFillEvent e){if(tracked(e.getBlock())||tracked(e.getBlockClicked()))e.setCancelled(true);}
    @EventHandler(ignoreCancelled=true) public void empty(PlayerBucketEmptyEvent e){if(tracked(e.getBlock())||tracked(e.getBlockClicked()))e.setCancelled(true);}
    @EventHandler(ignoreCancelled=true) public void form(BlockFormEvent e){if(tracked(e.getBlock()))e.setCancelled(true);}
    @EventHandler(ignoreCancelled=true) public void sponge(SpongeAbsorbEvent e){if(e.getBlocks().stream().anyMatch(s->tracked(s.getBlock())))e.setCancelled(true);}
    @EventHandler(ignoreCancelled=true) public void piston(BlockPistonExtendEvent e){if(e.getBlocks().stream().anyMatch(b->tracked(b)||tracked(b.getRelative(e.getDirection()))))e.setCancelled(true);}
    @EventHandler(ignoreCancelled=true) public void pistonBack(BlockPistonRetractEvent e){if(e.getBlocks().stream().anyMatch(b->tracked(b)||tracked(b.getRelative(e.getDirection()))))e.setCancelled(true);}
    @EventHandler(ignoreCancelled=true) public void explosion(EntityExplodeEvent e){e.blockList().removeIf(this::tracked);}
    @EventHandler(ignoreCancelled=true) public void explosion(BlockExplodeEvent e){e.blockList().removeIf(this::tracked);}
    @EventHandler public void load(ChunkLoadEvent e){if(!cells.isEmpty())Bukkit.getScheduler().runTask(plugin,this::restoreExpired);}
}
