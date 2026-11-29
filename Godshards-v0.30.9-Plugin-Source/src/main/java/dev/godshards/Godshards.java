package dev.godshards;

import org.bukkit.*;
import org.bukkit.block.Container;
import org.bukkit.command.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.*;
import java.util.*;

public final class Godshards extends JavaPlugin implements Listener {
    private static final Set<String> PLAYER_COMMANDS=Set.of("info","abilities","quests","offer","ally","select","ascension","cast","ability","ultimate","hybrid","controls","primary","secondary");
    private static final Set<String> CAST_COMMANDS=Set.of("cast","ability","ultimate","hybrid","primary","secondary");
    private boolean playerCommandAllowed(Player p,String name){
        if(!PLAYER_COMMANDS.contains(name))return false;
        if(CAST_COMMANDS.contains(name)&&!commandControls(p))return false;
        return switch(name){case "ability" -> p.hasPermission("godshards.cast")||p.hasPermission("godshards.ultimate")||p.hasPermission("godshards.hybrid");case "primary","secondary" -> p.hasPermission("godshards.cast");default -> p.hasPermission("godshards."+name);};
    }
    private String[] prefixed(String name,String[] args){String[] result=new String[args.length+1];result[0]=name;System.arraycopy(args,0,result,1,args.length);return result;}
    private void describe(Player p,String[] args){
        if(args.length>1){p.sendMessage("Usage: /abilities [god]");return;}
        List<God> gods=args.length==1?Optional.ofNullable(parseGod(args[0])).stream().toList():Arrays.stream(God.values()).filter(g->holds(p,g)).toList();
        if(gods.isEmpty()){p.sendMessage("Hold a Godshard or use /abilities <god> to read its powers.");return;}
        for(God g:gods){p.sendMessage(ChatColor.GOLD+AbilityEngine.display(g.name())+" — PASSIVES");for(String line:ShardLore.passiveLines(g))p.sendMessage(ChatColor.GRAY+"• "+line);p.sendMessage(ChatColor.AQUA+"Primary: "+ShardLore.abilityLines(g).get(0)+" | Secondary: "+ShardLore.abilityLines(g).get(1));p.sendMessage(ChatColor.LIGHT_PURPLE+"Ultimate: "+ShardLore.ultimate(g));if(holds(p,g))p.sendMessage(g==God.CHAOS?"PRIMORDIAL — No Favor required":"Your Favor: "+favor(p,g)+" / "+cap(g));}
    }
    private boolean shortCommand(CommandSender sender,Command cmd,String label,String[] args){
        if(!(sender instanceof Player p)){sender.sendMessage("Players only.");return true;}
        String name=cmd.getName().toLowerCase(Locale.ROOT);
        if(!playerCommandAllowed(p,name)){p.sendMessage(CAST_COMMANDS.contains(name)&&!commandControls(p)?"Command activation is disabled. Use /controls both to enable it if allowed.":"No permission.");return true;}
        switch(name){
            case "info","abilities" -> describe(p,args);
            case "controls" -> {if(args.length==1&&Set.of("MOUSE","COMMANDS","BOTH").contains(args[0].toUpperCase(Locale.ROOT)))setControls(p,args[0].toUpperCase(Locale.ROOT));p.sendMessage("Controls: "+controlMode(p)+". Usage: /controls mouse|commands|both (server settings apply).");}
            case "quests" -> {if(args.length==0){for(God g:God.values())if(g!=God.CHAOS&&holds(p,g))progression.command(p,new String[]{"quests",g.name()});p.sendMessage("Select: /quests <god> <1|2|3>");}else progression.command(p,prefixed(name,args));}
            case "primary","secondary" -> {if(args.length>1)p.sendMessage("Usage: /"+name+" [god]");else abilityCommand(p,args.length==0?new String[]{"ability",name}:new String[]{"ability",args[0],name});}
            case "ultimate" -> {if(args.length==0)abilityCommand(p,new String[]{"ability","ultimate"});else if(args.length==1)abilities.ultimate(p,args[0]);else p.sendMessage("Usage: /ultimate [god]");}
            case "cast" -> {if(args.length==1)abilities.cast(p,args[0]);else p.sendMessage("Usage: /cast <ability>");}
            case "hybrid" -> {if(args.length==0)abilities.hybrid(p);else p.sendMessage("Usage: /hybrid");}
            case "ability" -> {if(args.length<1||args.length>2)p.sendMessage("Usage: /ability [god] primary|secondary|ultimate|hybrid");else abilityCommand(p,prefixed(name,args));}
            case "offer","ally" -> dispatchSubcommand(sender,prefixed(name,args));
            case "select" -> selectLoadout(p,args);
            case "ascension" -> {if(args.length==0)dispatchSubcommand(sender,prefixed(name,args));else p.sendMessage("Usage: /ascension");}
            default -> {}
        }return true;
    }
    @EventHandler public void commandList(PlayerCommandSendEvent e){Player p=e.getPlayer();if(p.isOp())return;e.getCommands().removeIf(name->{String lower=name.toLowerCase(Locale.ROOT);if(lower.equals("godshards:godshard"))return !OmniBlade.grantAccountAllowed(p);if(lower.startsWith("godshards:"))return true;if(lower.equals("godshard"))return Bukkit.getPluginCommand(lower)!=null&&Bukkit.getPluginCommand(lower).getPlugin()==this&&!OmniBlade.grantAccountAllowed(p);if(!PLAYER_COMMANDS.contains(lower))return false;return Bukkit.getPluginCommand(lower)!=null&&Bukkit.getPluginCommand(lower).getPlugin()==this&&!playerCommandAllowed(p,lower);});}

    enum God { ZEUS, POSEIDON, HADES, HERMES, ARES, DEMETER, APOLLO, ARTEMIS, CRONUS, CHAOS; boolean primordial(){return this==CRONUS||this==CHAOS;} }
    private NamespacedKey key, identityKey;
    private AbilityEngine abilities;
    private TrainingDummy trainingDummy;
    OmniBlade omni;
    boolean omniOwned(Player p){return omni!=null&&omni.possesses(p);}
    boolean omniActive(Player p){return omni!=null&&omni.active(p);}
    ChaosAwakening awakening;
    boolean suppressed(Player p,boolean passive){return abilities!=null&&abilities.suppressed(p,passive);}
    boolean timeFrozen(Player p){return abilities!=null&&abilities.timeFrozen(p);}
    void abilityForce(LivingEntity e,org.bukkit.util.Vector velocity){if(abilities!=null)abilities.force(e,velocity);}
    boolean chaosUltimate(Player p){return abilities!=null&&abilities.active(p,"ultimate_CHAOS");}
    void resetEffects(boolean all){if(omni!=null)omni.reset();if(abilities!=null)abilities.seasonReset(all);if(passives!=null)passives.cleanup();}
    double reducedDivineHealing(Player p,double hp){return abilities==null?hp:abilities.reducedHealing(p,hp);}
    void clearDivineAttributes(Player p){if(passives!=null)passives.clear(p);}
    boolean unstable(Player p){return abilities!=null&&abilities.unstable(p);}
    boolean awakening(Player p){return awakening!=null&&awakening.locked(p);}
    boolean canSeasonReset(CommandSender s){return s.hasPermission("godshards.admin.reset")&&getConfig().getBoolean("admin-reset.enabled",true); }
    final CombatBudget combatBudget=new CombatBudget();
    private RegionPolicy regions;
    RegionPolicy regions(){return regions;}
    private ShardMenu menus;
    boolean allied(Player a,Player b){return a.equals(b)||data.getBoolean("allies."+a.getUniqueId()+"."+b.getUniqueId())&&data.getBoolean("allies."+b.getUniqueId()+"."+a.getUniqueId());}
    String shardState(God g){return state(g);}
    private void checkAscension(Player p){
        if(!healthy||data.contains("ascension.winner"))return;
        var gods=Arrays.stream(God.values()).filter(g->!g.primordial()&&holds(p,g)&&favor(p,g)>=cap(g)).toList();
        if(gods.size()<2)return;
        data.set("ascension.winner",p.getUniqueId().toString());
        data.set("ascension.first",gods.get(0).name());data.set("ascension.second",gods.get(1).name());
        if(save())Bukkit.broadcastMessage(p.getName()+" has achieved Ascension: "+gods.get(0)+" + "+gods.get(1));
    }
    God[] ascendedPair(Player p){if(!healthy||!p.getUniqueId().toString().equals(data.getString("ascension.winner")))return null;try{God a=God.valueOf(data.getString("ascension.first","")),b=God.valueOf(data.getString("ascension.second",""));return a.primordial()||b.primordial()?null:new God[]{a,b};}catch(IllegalArgumentException ex){return null;}}
    boolean recordHybrid(Player p,God[] pair,String id,long end){data.set("cooldowns."+p.getUniqueId()+"."+id,end);for(God g:pair)data.set("cooldowns.shard."+g+"."+id,end);data.set("cooldowns.lock."+p.getUniqueId(),System.currentTimeMillis()+2000);return save();}

    int favor(Player p, God g){return g==God.CHAOS?cap(g):data.getInt(favorPath(p,g));}
    long ready(String path){return data.getLong("cooldowns."+path);}
    boolean recordCooldown(Player p, God g, String id, long end){data.set("cooldowns."+p.getUniqueId()+"."+id,end);data.set("cooldowns.shard."+g+"."+id,end);data.set("cooldowns.lock."+p.getUniqueId(),System.currentTimeMillis()+2000);return save();}

    YamlConfiguration data;
    private Progression progression;
    Progression progression(){return progression;}
    private DivineEvents events;
    private PassiveEngine passives;
    private WeaponMastery mastery;
    void addAbilityHitBonus(EntityDamageByEntityEvent e,Player p,LivingEntity target,double amount){if(abilities!=null)abilities.addHitBonus(e,p,target,amount);}
    boolean isAbilityDamage(Player p){return abilities!=null&&abilities.isAbilityDamage(p);}
    boolean pantheon(){return events!=null && events.active();}
    @Override public void onDisable(){for(Player p:Bukkit.getOnlinePlayers())restoreTabName(p);if(mastery!=null)mastery.cleanup();if(trainingDummy!=null)trainingDummy.cleanup();Effects.omni=null;if(awakening!=null)awakening.cleanup();if(progression!=null)progression.cleanup();if(events!=null)events.cleanup();if(abilities!=null)abilities.cleanup();if(passives!=null)passives.cleanup();}
    boolean healthy(){return healthy;}
    private File file;
    private boolean healthy = true;
    private final Map<UUID,God> selected = new HashMap<>();
    private final Map<UUID,String> originalTabNames=new HashMap<>(), shardTabNames=new HashMap<>();
    private void restoreTabName(Player p){UUID id=p.getUniqueId();String ours=shardTabNames.remove(id),before=originalTabNames.remove(id);if(ours!=null&&Objects.equals(p.getPlayerListName(),ours))p.setPlayerListName(before);}
    private void updateTabName(Player p){
        God g=activeShards(p).stream().findFirst().orElseGet(()->Arrays.stream(God.values()).filter(x->holds(p,x)).findFirst().orElse(null));
        if(g==null){restoreTabName(p);return;}
        UUID id=p.getUniqueId();String current=p.getPlayerListName(),old=shardTabNames.get(id);
        if(old==null||!Objects.equals(current,old))originalTabNames.put(id,current);
        String name=ShardLore.color(g)+p.getName()+ChatColor.RESET;
        if(!Objects.equals(current,name))p.setPlayerListName(name);shardTabNames.put(id,name);
    }
    @EventHandler public void tabJoin(PlayerJoinEvent e){Bukkit.getScheduler().runTask(this,()->{Player p=e.getPlayer();if(p.isOnline()){updateTabName(p);}});}
    @EventHandler public void tabQuit(PlayerQuitEvent e){restoreTabName(e.getPlayer());}
    // Destroy the old identity first; the usual discovery loop creates the replacement.
    private void resetDiscovery(God g){
        data.set("identities."+g,UUID.randomUUID().toString());
        data.set("shards."+g,"PENDING");
        for(String k:List.of("owners","former-owner","drop-entity","pickup-after","placed-at","wrath","return-pending"))data.set(k+"."+g,null);
    }
    private boolean shatterShard(PlayerDeathEvent e,God g){
        if(g.primordial())throw new IllegalArgumentException("Primordial shards cannot be shattered");
        Player victim=e.getEntity(); resetDiscovery(g);
        if(!save())return false;
        e.getDrops().removeIf(i->tagged(i)==g);
        for(int n=0;n<victim.getInventory().getSize();n++)if(tagged(victim.getInventory().getItem(n))==g)victim.getInventory().setItem(n,null);
        Bukkit.broadcastMessage(ChatColor.RED+AbilityEngine.display(g.name())+" was shattered by OmniBlade. Its discovery has begun again.");
        return true;
    }
    int cap(God g){return Math.max(1,getConfig().getInt("favor-caps."+g.name().toLowerCase(Locale.ROOT),getConfig().getInt("favor-cap",1000)));}
    List<God> activeShards(Player p){
        List<God> result=new ArrayList<>(2);String path="loadout."+p.getUniqueId();
        if(data.contains(path)){for(String name:data.getStringList(path)){God g=parseGod(name);if(g!=null&&holds(p,g)&&!result.contains(g)&&result.size()<2)result.add(g);}return result;}
        for(God g:God.values())if(holds(p,g)&&result.size()<2)result.add(g);return result;
    }
    boolean powered(Player p,God g){return activeShards(p).contains(g);}
    private void selectLoadout(Player p,String[] args){
        if(args.length==0){p.sendMessage("Active shards: "+activeShards(p)+". /select <god> [god]");return;}
        if(args.length>2||timeFrozen(p)||awakening(p)){p.sendMessage("Cannot change loadout now. /select <god> [god]");return;}
        if(abilities.hasActiveCast(p)){p.sendMessage("Wait until your active abilities end before changing loadout.");return;}
        String path="loadout."+p.getUniqueId();if(data.getLong(path+"-ready")>System.currentTimeMillis()){p.sendMessage("Loadout switch cooldown: 30 seconds.");return;}
        List<God> next=new ArrayList<>();for(String a:args){God g=parseGod(a);if(g==null||!holds(p,g)||next.contains(g)){p.sendMessage("Choose distinct Godshards you possess.");return;}next.add(g);}
        if(next.size()==1)for(God g:activeShards(p))if(!next.contains(g)&&next.size()<2)next.add(g);
        if(next.equals(activeShards(p))&&data.contains(path)){p.sendMessage("Already selected: "+next);return;}
        data.set(path,next.stream().map(Enum::name).toList());data.set(path+"-ready",System.currentTimeMillis()+30000);selected.put(p.getUniqueId(),next.get(0));data.set("selected."+p.getUniqueId(),next.get(0).name());
        if(save()){Effects.suppressPassiveBenefits(p);clearDivineAttributes(p);p.sendMessage("Active shards: "+next);}
    }
    boolean holds(Player p,God g){if(!healthy||!state(g).equals("HELD")||!p.getUniqueId().toString().equals(data.getString("owners."+g)))return false;for(ItemStack i:p.getInventory().getContents())if(god(i)==g)return true;return false;}
    private String favorPath(Player p,God g){return "favor."+p.getUniqueId()+"."+g;}
    void reward(Player p,God g,int n){if(!healthy||g==God.CHAOS||!holds(p,g))return;String path=favorPath(p,g);int old=data.getInt(path);int next=Math.min(cap(g),old+n);data.set(path,next);data.set("activity."+p.getUniqueId()+"."+g,System.currentTimeMillis());if(save()){p.sendMessage(g+" Favor: "+next+" / "+cap(g));if(old<cap(g)&&next==cap(g))p.sendTitle("Ultimate unlocked",g.name(),10,60,10);checkAscension(p);}}
    @EventHandler(ignoreCancelled=true) public void dragon(EntityDeathEvent e){
        if(!(e.getEntity() instanceof EnderDragon)||!healthy||!state(God.CRONUS).equals("PENDING"))return;
        World w=e.getEntity().getWorld();
        if(w.getEnvironment()!=World.Environment.THE_END||w.getEnderDragonBattle()==null||w.getEnderDragonBattle().hasBeenPreviouslyKilled())return;
        data.set("shards.CRONUS","WAITING_FOR_EGG");data.set("dragon-world",w.getName());
        if(save())Bukkit.broadcastMessage("Cronus has awakened! Collect the original dragon egg.");
    }
    // Track the vanilla egg block, including vanilla teleportation. Do not authenticate arbitrary item entities.
    private boolean eggBlock(org.bukkit.block.Block b){
        return healthy&&state(God.CRONUS).equals("WAITING_FOR_EGG")&&b.getType()==Material.DRAGON_EGG&&b.getWorld().getName().equals(data.getString("dragon-world"))&&b.getX()==data.getInt("egg.x")&&b.getY()==data.getInt("egg.y")&&b.getZ()==data.getInt("egg.z")&&data.getBoolean("egg.tracked");
    }
    private void trackEgg(){
        if(!healthy||!state(God.CRONUS).equals("WAITING_FOR_EGG")||data.getBoolean("egg.tracked"))return;
        World w=Bukkit.getWorld(data.getString("dragon-world",""));if(w==null||w.getEnderDragonBattle()==null)return;
        Location portal=w.getEnderDragonBattle().getEndPortalLocation();if(portal==null)return;
        for(int dy=0;dy<=6;dy++){int y=portal.getBlockY()+dy;if(!w.isChunkLoaded(portal.getBlockX()>>4,portal.getBlockZ()>>4))return;
            var b=w.getBlockAt(portal.getBlockX(),y,portal.getBlockZ());if(b.getType()==Material.DRAGON_EGG){data.set("egg.x",b.getX());data.set("egg.y",b.getY());data.set("egg.z",b.getZ());data.set("egg.tracked",true);save();return;}}
    }
    // Explicit collection interaction avoids ambiguous vanilla falling-block/item provenance.
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void collectEgg(PlayerInteractEvent e){
        if(timeFrozen(e.getPlayer())||e.getClickedBlock()==null||!eggBlock(e.getClickedBlock()))return;
        e.setCancelled(true);Player p=e.getPlayer();if(e.getHand()!=EquipmentSlot.HAND||p.getInventory().firstEmpty()<0||omniOwned(p))return;
        data.set("shards.CRONUS","RECOVERY_REQUIRED");if(!save())return;
        e.getClickedBlock().setType(Material.AIR,false);p.getInventory().addItem(item(God.CRONUS));data.set("shards.CRONUS","HELD");data.set("owners.CRONUS",p.getUniqueId().toString());if(save()){refreshLore(p);announceCronus(p);}
    }
    @EventHandler(ignoreCancelled=true) public void protectEggPhysics(org.bukkit.event.block.BlockPhysicsEvent e){if(eggBlock(e.getBlock()))e.setCancelled(true);}
    @EventHandler(ignoreCancelled=true) public void protectEggBreak(org.bukkit.event.block.BlockBreakEvent e){if(eggBlock(e.getBlock()))e.setCancelled(true);}
    private boolean protectedBlock(org.bukkit.block.Block b){if(eggBlock(b))return true;if(b.getState() instanceof Container c)for(ItemStack i:c.getInventory().getContents())if(god(i)!=null)return true;return false;}
    @EventHandler(ignoreCancelled=true) public void explosion(EntityExplodeEvent e){e.blockList().removeIf(this::protectedBlock);}
    @EventHandler(ignoreCancelled=true) public void blockExplosion(org.bukkit.event.block.BlockExplodeEvent e){e.blockList().removeIf(this::protectedBlock);}
    @EventHandler(ignoreCancelled=true) public void piston(org.bukkit.event.block.BlockPistonExtendEvent e){if(e.getBlocks().stream().anyMatch(this::protectedBlock))e.setCancelled(true);}
    @EventHandler(ignoreCancelled=true) public void pistonRetract(org.bukkit.event.block.BlockPistonRetractEvent e){if(e.getBlocks().stream().anyMatch(this::protectedBlock))e.setCancelled(true);}
    @EventHandler(ignoreCancelled=true) public void inventory(InventoryClickEvent e){
        if(!(e.getWhoClicked() instanceof Player p))return;
        God g=god(e.getCurrentItem()),cursor=god(e.getCursor());God hot=e.getClick()==ClickType.SWAP_OFFHAND?god(p.getInventory().getItemInOffHand()):e.getHotbarButton()>=0?god(p.getInventory().getItem(e.getHotbarButton())):null;
        if(e instanceof InventoryCreativeEvent){
            if(tagged(e.getCurrentItem())==null&&tagged(e.getCursor())==null&&hot==null)return;
            // Creative sends replacement-slot packets, not ordinary cursor transactions. Never rewrite here.
            ItemStack incoming=e.getCursor();God tag=tagged(incoming);
            if(!p.getInventory().equals(e.getClickedInventory())||tag!=null&&(cursor==null||!healthy||!state(cursor).equals("HELD")||!exactOwner(p,cursor)||incoming.getAmount()!=1)){e.setCancelled(true);return;}
            Bukkit.getScheduler().runTask(this,()->{if(p.isOnline())cleanRevoked(p);});return;
        }
        if(g==null&&cursor==null&&hot==null)return;
        if(e.getClick()==ClickType.MIDDLE||e.getAction()==InventoryAction.CLONE_STACK){e.setCancelled(true);return;}
        if((g!=null&&isBundle(e.getCursor()))||(cursor!=null&&isBundle(e.getCurrentItem()))){e.setCancelled(true);return;}
        boolean personal=p.getInventory().equals(e.getClickedInventory());boolean crafting=e.getView().getTopInventory().getType()==InventoryType.CRAFTING;
        if(personal&&(!e.isShiftClick()||crafting)){if(e.getAction()==InventoryAction.DROP_ALL_SLOT||e.getAction()==InventoryAction.DROP_ONE_SLOT)e.setCancelled(true);return;}
        if(crafting||cursor!=null||hot!=null||personal||g==null){e.setCancelled(true);return;}
        if(!healthy||!state(g).equals("PLACED")||!initialContainer(g,e.getClickedInventory())||p.getInventory().firstEmpty()<0||omniOwned(p)){e.setCancelled(true);return;}
        e.setCancelled(true);data.set("shards."+g,"RECOVERY_REQUIRED");if(!save())return;e.setCurrentItem(null);p.getInventory().addItem(item(g));data.set("shards."+g,"HELD");data.set("owners."+g,p.getUniqueId().toString());save();
    }
    private boolean isBundle(ItemStack i){return i!=null&&i.getType().name().endsWith("BUNDLE");}
    @EventHandler(ignoreCancelled=true) public void drag(InventoryDragEvent e){if(god(e.getOldCursor())!=null&&e.getRawSlots().stream().anyMatch(n->!e.getWhoClicked().getInventory().equals(e.getView().getInventory(n))))e.setCancelled(true);}
    @EventHandler(ignoreCancelled=true) public void claim(EntityPickupItemEvent e){God g=god(e.getItem().getItemStack());if(g==null)return;if(!(e.getEntity() instanceof Player p)||!healthy){e.setCancelled(true);return;}if(e.getItem().getPickupDelay()>0||System.currentTimeMillis()<data.getLong("pickup-after."+g)){e.setCancelled(true);return;}if(!state(g).equals("DROPPED")||p.getInventory().firstEmpty()<0){e.setCancelled(true);return;}String drop=data.getString("drop-entity."+g);if(drop!=null&&!drop.equals(e.getItem().getUniqueId().toString())){e.setCancelled(true);return;}e.setCancelled(true);data.set("shards."+g,"RECOVERY_REQUIRED");if(!save())return;e.getItem().remove();data.set("identities."+g,UUID.randomUUID().toString());p.getInventory().addItem(item(g));data.set("shards."+g,"HELD");data.set("owners."+g,p.getUniqueId().toString());data.set("drop-entity."+g,null);data.set("former-owner."+g,null);data.set("pickup-after."+g,null);if(save()){refreshLore(p);if(g==God.CRONUS)announceCronus(p);}}

    @Override public void onEnable() {
        saveDefaultConfig(); mergeTerrainDefaults(); key = new NamespacedKey(this,"shard"); identityKey = new NamespacedKey(this,"identity");
        file = new File(getDataFolder(),"state.yml"); data = new YamlConfiguration();
        try { if(file.exists()) data.load(file); } catch(Exception e) { getLogger().severe("Cannot load state: "+e); getServer().getPluginManager().disablePlugin(this); return; }
        File marker=new File(getDataFolder(),"initialized.marker");
        if(marker.exists() && (!file.exists() || !data.contains("schema"))){getLogger().severe("Existing state missing or invalid; restore backup before enabling.");getServer().getPluginManager().disablePlugin(this);return;}
        if(!data.contains("schema")){
            if(file.exists()){getLogger().severe("Legacy state requires explicit migration; refusing automatic regeneration.");getServer().getPluginManager().disablePlugin(this);return;}
            data.set("schema",2);
            for(God g:God.values()){data.set("shards."+g,"PENDING");data.set("identities."+g,UUID.randomUUID().toString());}
            try{marker.createNewFile();}catch(IOException ex){getLogger().severe("Cannot create initialization marker: "+ex);getServer().getPluginManager().disablePlugin(this);return;}
            if(!save()){getServer().getPluginManager().disablePlugin(this);return;}
        }
        if(data.getInt("schema")==1&&!data.contains("shards.CHAOS")&&!data.contains("identities.CHAOS")){backupState();data.set("shards.CHAOS","PENDING");data.set("identities.CHAOS",UUID.randomUUID().toString());data.set("schema",2);if(!save()){getServer().getPluginManager().disablePlugin(this);return;}}
        for(God g:God.values())if(!Set.of("PENDING","WAITING_FOR_EGG","PLACED","HELD","DROPPED","RECOVERY_REQUIRED","CONSUMED").contains(state(g))||!data.contains("shards."+g)||!data.contains("identities."+g)){getLogger().severe("Incomplete shard registry: "+g);getServer().getPluginManager().disablePlugin(this);return;}
        Set<UUID> identities=new HashSet<>();
        try{for(God g:God.values())if(!identities.add(UUID.fromString(data.getString("identities."+g,""))))throw new IllegalArgumentException("Duplicate identity: "+g);}
        catch(IllegalArgumentException ex){getLogger().severe("Invalid shard identity registry: "+ex);getServer().getPluginManager().disablePlugin(this);return;}
        backupState();
        if(!data.contains("next-announcement")){data.set("next-announcement",System.currentTimeMillis()+Math.max(1,getConfig().getLong("announcements.interval-seconds",3600))*1000L);save();}
        if(data.contains("pantheon")){data.set("pantheon",null);save();}
        if("CRONUS".equals(data.getString("ascension.first"))||"CRONUS".equals(data.getString("ascension.second"))){getLogger().warning("Legacy Cronus Ascension disabled; ownership record retained for manual migration.");}
        regions=new RegionPolicy(this);
        getServer().getPluginManager().registerEvents(this,this);
        omni=new OmniBlade(this); Effects.omni=omni;
        abilities=new AbilityEngine(this);
        mastery=new WeaponMastery(this,abilities);
        getServer().getPluginManager().registerEvents(mastery,this);
        getServer().getScheduler().runTaskTimer(this,mastery::tick,1,2);
        trainingDummy=new TrainingDummy(this,abilities);
        getServer().getPluginManager().registerEvents(trainingDummy,this);
        getServer().getScheduler().runTaskTimer(this,trainingDummy::tick,5,5);
        getServer().getPluginManager().registerEvents(omni,this);
        getServer().getScheduler().runTaskTimer(this,omni::tick,10,10);
        awakening=new ChaosAwakening(this);getServer().getPluginManager().registerEvents(awakening,this);getServer().getScheduler().runTaskTimer(this,awakening::tick,1,1);
        menus=new ShardMenu(this,abilities);
        getServer().getPluginManager().registerEvents(menus,this);
        progression=new Progression(this);
        events=new DivineEvents(this);
        getServer().getPluginManager().registerEvents(events,this);
        getServer().getScheduler().runTaskTimer(this,events::tick,20,20);
        getServer().getPluginManager().registerEvents(progression,this);
        passives=new PassiveEngine(this);
        getServer().getPluginManager().registerEvents(passives,this);
        getServer().getPluginManager().registerEvents(abilities,this);
        getServer().getPluginManager().registerEvents(new ShardControls(this,abilities),this);
        getServer().getScheduler().runTaskTimer(this,this::placePending,20,100);
        getServer().getScheduler().runTaskTimer(this,this::trackEgg,1,1);
        getServer().getScheduler().runTaskTimer(this,()->{long now=System.currentTimeMillis();if(getConfig().getBoolean("announcements.enabled",true)&&now>=data.getLong("next-announcement",now)){data.set("next-announcement",now+Math.max(1,getConfig().getLong("announcements.interval-seconds",3600))*1000L);if(save())announce();}},20,20);
        getServer().getScheduler().runTaskTimer(this,this::decay,200,1200);
        getServer().getScheduler().runTaskTimer(this,new CooldownHud(this,abilities)::tick,1,5);
        getServer().getScheduler().runTaskTimer(this,this::backupState,6000,6000);
        getServer().getScheduler().runTaskTimer(this,()->Bukkit.getOnlinePlayers().forEach(p->{cleanRevoked(p);checkAscension(p);refreshLore(p);updateTabName(p);menus.closeIfDenied(p);}),20,20);
    }
    void announceCronus(Player p){if(getConfig().getBoolean("announcements.cronus-acquired",true))Bukkit.broadcastMessage(ChatColor.GOLD+"CRONUS HAS BEEN CLAIMED! "+ChatColor.WHITE+p.getName()+" obtained the Dragon Egg.");}
    private void announce(){if(!healthy)return;int grid=Math.max(1,getConfig().getInt("announcements.coordinate-rounding-blocks",500));for(Player p:Bukkit.getOnlinePlayers())for(God g:God.values())if(g!=God.CHAOS&&holds(p,g)){Location l=p.getLocation();Bukkit.broadcastMessage(AbilityEngine.display(g.name())+" held by "+p.getName()+" in "+(switch(l.getWorld().getEnvironment()){case NORMAL->"Overworld";case NETHER->"Nether";case THE_END->"The End";default->"Custom dimension";})+" near "+Math.round(l.getX()/grid)*grid+", "+Math.round(l.getY()/grid)*grid+", "+Math.round(l.getZ()/grid)*grid);}}
    private void decay(){if(!healthy)return;var section=data.getConfigurationSection("favor");if(section==null)return;long now=System.currentTimeMillis();boolean changed=false;for(String id:section.getKeys(false))for(God g:God.values()){String f="favor."+id+"."+g,a="activity."+id+"."+g;long last=data.getLong(a,now);long interval=Math.max(1,getConfig().getLong("favor.decay.interval-seconds",86400))*1000L;long grace=Math.max(0,getConfig().getLong("favor.decay.grace-seconds",259200))*1000L;long days=(now-last-grace)/interval;if(days>0&&data.getInt(f)>0){data.set(f,(int)Math.max(0,data.getInt(f)-getConfig().getInt("favor.decay.amount",50)*1L*days));data.set(a,last+days*interval);changed=true;}}if(changed)save();}
    void backupState(){
        if(!healthy||file==null||!file.isFile())return;
        try{
            var dir=new File(getDataFolder(),"backups").toPath();java.nio.file.Files.createDirectories(dir);
            var out=dir.resolve("state-"+System.currentTimeMillis()+".yml");
            java.nio.file.Files.copy(file.toPath(),out);
            try(var files=java.nio.file.Files.list(dir)){
                var snapshots=files.filter(x->x.getFileName().toString().matches("state-[0-9]+\\.yml")).sorted(Comparator.comparing(java.nio.file.Path::toString).reversed()).toList();
                for(int i=12;i<snapshots.size();i++)java.nio.file.Files.deleteIfExists(snapshots.get(i));
            }
        }catch(IOException ex){getLogger().warning("State backup failed: "+ex);}
    }
    boolean combatEnabled(World w){return !getConfig().getStringList("disabled-worlds").contains(w.getName());}
    boolean managedArrow(Entity e){return abilities!=null&&abilities.managedArrow(e);}
    boolean hostile(Player p,LivingEntity e){return combatEnabled(p.getWorld())&&p.getWorld()==e.getWorld()&&p!=e&&regions.combat(p,p.getLocation())&&regions.combat(p,e.getLocation())&&(!(e instanceof Player other)||p.getWorld().getPVP()&&!allied(p,other));}
    private void audit(CommandSender sender){
        if(!sender.hasPermission("godshards.admin.inspect")){sender.sendMessage("No permission.");return;}
        sender.sendMessage("Godshards state: "+(healthy?"healthy":"READ ONLY / FAILED")+" | "+getDescription().getVersion());
        for(God g:God.values()){
            int copies=0;for(Player p:Bukkit.getOnlinePlayers())for(ItemStack i:p.getInventory().getContents())if(god(i)==g)copies+=i.getAmount();
            String owner=data.getString("owners."+g,"-");String drop=data.getString("drop-entity."+g,"-");
            sender.sendMessage(g+" | "+state(g)+" | owner: "+owner+" | online copies: "+copies+" | tracked drop: "+drop+(copies>1?" | WARNING: duplicate online copies":""));
        }
        sender.sendMessage("Online inventory scan only; offline inventories and unloaded chunks not inspected.");
    }
    boolean resetBackup(){if(!healthy||file==null||!file.isFile())return false;try{var dir=new File(getDataFolder(),"backups").toPath();java.nio.file.Files.createDirectories(dir);java.nio.file.Files.copy(file.toPath(),dir.resolve("before-season-reset-"+UUID.randomUUID()+".yml"));return true;}catch(IOException ex){getLogger().severe("Reset backup failed: "+ex);return false;}}
    boolean save() { if(!healthy)return false; try { File tmp=new File(getDataFolder(),"state.tmp"); data.save(tmp); try(var stream=new java.io.FileOutputStream(tmp,true)){stream.getFD().sync();} java.nio.file.Files.move(tmp.toPath(),file.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING,java.nio.file.StandardCopyOption.ATOMIC_MOVE); return true; } catch(Exception e) { healthy=false; getLogger().severe("State save failed: "+e); return false; } }
    private String state(God g){return data.getString("shards."+g,"PENDING");}
    ItemStack item(God g){ ItemStack i=new ItemStack(g==God.CRONUS?Material.DRAGON_EGG:Material.AMETHYST_SHARD); ItemMeta m=i.getItemMeta(); ShardLore.apply(m,g,null,0,cap(g)); m.getPersistentDataContainer().set(key,PersistentDataType.STRING,g.name()); m.getPersistentDataContainer().set(identityKey,PersistentDataType.STRING,data.getString("identities."+g)); i.setItemMeta(m); return i; }
    God god(ItemStack i){ if(i==null||!i.hasItemMeta())return null; String s=i.getItemMeta().getPersistentDataContainer().get(key,PersistentDataType.STRING); try{God g=God.valueOf(s);if(i.getType()!=(g==God.CRONUS?Material.DRAGON_EGG:Material.AMETHYST_SHARD))return null;return Objects.equals(data.getString("identities."+g),i.getItemMeta().getPersistentDataContainer().get(identityKey,PersistentDataType.STRING))&&data.contains("identities."+g)?g:null;}catch(Exception e){return null;} }
    void refreshLore(Player p){
        if(!healthy)return;
        for(int slot=0;slot<p.getInventory().getSize();slot++){
            ItemStack i=p.getInventory().getItem(slot);God g=god(i);if(g==null)continue;
            ItemMeta m=i.getItemMeta();var old=m.clone();
            ShardLore.apply(m,g,holds(p,g)?p:null,favor(p,g),cap(g));
            if(!m.equals(old)){i.setItemMeta(m);p.getInventory().setItem(slot,i);}
        }
    }
    God tagged(ItemStack i){if(i==null||!i.hasItemMeta())return null;try{return God.valueOf(i.getItemMeta().getPersistentDataContainer().get(key,PersistentDataType.STRING));}catch(Exception e){return null;}}
    void cleanRevoked(Player p){if(!healthy)return;Set<God> seen=EnumSet.noneOf(God.class);for(int i=0;i<p.getInventory().getSize();i++){ItemStack stack=p.getInventory().getItem(i);if(tagged(stack)==null)continue;God g=god(stack);if(g==null||!state(g).equals("HELD")||!exactOwner(p,g)||!seen.add(g))p.getInventory().setItem(i,null);else if(stack.getAmount()!=1){stack.setAmount(1);p.getInventory().setItem(i,stack);}}ItemStack stack=p.getItemOnCursor();if(tagged(stack)!=null){God g=god(stack);if(g==null||!state(g).equals("HELD")||!exactOwner(p,g)||seen.contains(g))p.setItemOnCursor(null);else if(stack.getAmount()!=1){stack.setAmount(1);p.setItemOnCursor(stack);}}}
    God ownedCursorShard(Player p){God g=god(p.getItemOnCursor());return healthy&&g!=null&&state(g).equals("HELD")&&exactOwner(p,g)?g:null;}
    private boolean exactOwner(Player p,God g){return p.getUniqueId().toString().equals(data.getString("owners."+g));}
    // Recovery requires an existing authenticated physical item. No item minting from an empty inventory.
    private void recover(CommandSender sender,String[] args){
        if(data.contains("chaos.pending")){sender.sendMessage("Recovery is paused during Chaos awakening.");return;}
        if(!sender.hasPermission("godshards.admin.recover")){sender.sendMessage("No permission.");return;}
        if(!commandLength(args,3)){sender.sendMessage("/godshard recover <online player> <god>");return;}
        Player p=Bukkit.getPlayerExact(args[1]);God g=parseGod(args[2]);
        if(p!=null&&omniOwned(p)){sender.sendMessage("Forsaken prevents shard recovery.");return;}
        if(!healthy||p==null||g==null){sender.sendMessage("Recovery unavailable: check state, player and god.");return;}
        if(!Set.of("DROPPED","RECOVERY_REQUIRED").contains(state(g))||data.contains("drop-entity."+g)){sender.sendMessage("Recovery refused: shard is not a legacy/recovery item, or a registered drop exists.");return;}
        int slot=-1;for(int n=0;n<p.getInventory().getSize();n++)if(god(p.getInventory().getItem(n))==g){if(slot!=-1){sender.sendMessage("Multiple matching items; investigate before recovery.");return;}slot=n;}
        if(slot<0||p.getInventory().getItem(slot).getAmount()!=1){sender.sendMessage("Recovery requires exactly one authentic shard already in that player's inventory.");return;}
        String prior=data.getString("former-owner."+g);if(prior!=null&&!prior.equals(p.getUniqueId().toString())){sender.sendMessage("Recovery refused: player does not match recorded former owner.");return;}
        data.set("identities."+g,UUID.randomUUID().toString());data.set("shards."+g,"HELD");data.set("owners."+g,p.getUniqueId().toString());data.set("pickup-after."+g,null);data.set("former-owner."+g,null);data.set("wrath."+g,null);
        if(save()){p.getInventory().setItem(slot,item(g));refreshLore(p);getLogger().warning("Recovered existing "+g+" for "+p.getUniqueId()+" by "+sender.getName());sender.sendMessage(g+" recovered; old identity invalidated.");}
    }
    // Explicit emergency replacement, never a general grant. Old IDs cease authenticating.
    private void replaceMissing(CommandSender sender,String[] args){
        if(data.contains("chaos.pending")){sender.sendMessage("Replacement is paused during Chaos awakening.");return;}
        if(!sender.hasPermission("godshards.admin.replace")){sender.sendMessage("No permission.");return;}
        if(!commandLength(args,3)){sender.sendMessage("/godshard replace <online player> <god>");return;}
        Player p=Bukkit.getPlayerExact(args[1]);God g=parseGod(args[2]);
        if(p!=null&&omniOwned(p)){sender.sendMessage("Forsaken prevents shard replacement.");return;}
        if(!healthy||p==null||g==null||p.isDead()){sender.sendMessage("Invalid player, god, or state unavailable.");return;}
        if(!Set.of("DROPPED","RECOVERY_REQUIRED").contains(state(g))||data.contains("drop-entity."+g)){sender.sendMessage("Only untracked missing shards can be replaced. Investigate registered drops first.");return;}
        String prior=data.getString("former-owner."+g);if(prior!=null&&!prior.equals(p.getUniqueId().toString())){sender.sendMessage("Replacement refused: recorded former owner differs.");return;}
        for(Player online:Bukkit.getOnlinePlayers())for(ItemStack i:online.getInventory().getContents())if(god(i)==g){sender.sendMessage("An authentic item exists in an online inventory. Use recover instead.");return;}
        for(World w:Bukkit.getWorlds())for(Item i:w.getEntitiesByClass(Item.class))if(god(i.getItemStack())==g){sender.sendMessage("An authentic dropped item exists in a loaded chunk. Investigate first.");return;}
        int slot=p.getInventory().firstEmpty();if(slot<0){sender.sendMessage("Free one inventory slot first.");return;}
        backupState();String old=data.getString("identities."+g);String replacement=UUID.randomUUID().toString();
        data.set("shards."+g,"RECOVERY_REQUIRED");data.set("identities."+g,replacement);data.set("owners."+g,null);data.set("former-owner."+g,p.getUniqueId().toString());data.set("pickup-after."+g,null);data.set("wrath."+g,null);
        String audit="replacements."+replacement;data.set(audit+".god",g.name());data.set(audit+".old-id",old);data.set(audit+".player",p.getUniqueId().toString());data.set(audit+".admin",sender.getName());data.set(audit+".time",System.currentTimeMillis());
        if(!save()){sender.sendMessage("Replacement stopped: state save failed.");return;}
        p.getInventory().setItem(slot,item(g));data.set("shards."+g,"HELD");data.set("owners."+g,p.getUniqueId().toString());data.set("former-owner."+g,null);
        if(save()){refreshLore(p);getLogger().warning("Emergency replacement: "+g+" for "+p.getUniqueId()+" by "+sender.getName()+"; old identity revoked: "+old);sender.sendMessage(g+" replaced; old identity invalidated. Favor and Ascension unchanged.");}
    }
    // Admin-only self-grant. Re-keying revokes every previous copy, including unloaded items.
    boolean selfGiveAllowed(CommandSender sender){return sender instanceof Player && sender.hasPermission("godshards.admin.give") && getConfig().getBoolean("admin-give.enabled",true);}
    // The old trailing confirm is tolerated for existing scripts, but no longer required.
    static boolean commandLength(String[] args,int expected){return args.length==expected||(args.length==expected+1&&args[expected].equalsIgnoreCase("confirm"));}
    private void selfGive(CommandSender sender,String[] args){
        if(!selfGiveAllowed(sender)){sender.sendMessage("No permission, or admin self-give is disabled.");return;}
        Player p=(Player)sender;
        if(!commandLength(args,2)){p.sendMessage(OmniBlade.grantAccountAllowed(p)?"/godshard give <god|all|omniblade>":"/godshard give <god|all>");return;}
        if(args[1].equalsIgnoreCase("omniblade")){omni.grant(p);return;}
        if(omniOwned(p)){p.sendMessage("Forsaken: OmniBlade holders cannot acquire Godshards.");return;}
        if(args[1].equalsIgnoreCase("all")){giveAll(p);return;}
        God g=parseGod(args[1]);if(g==null){p.sendMessage("Unknown god.");return;}
        if(!healthy||p.isDead()){p.sendMessage("Cannot grant a shard while state is unavailable or you are dead.");return;}
        if(holds(p,g)){p.sendMessage("You already hold "+g+"; no duplicate created.");return;}
        String previous=state(g);
        if(previous.equals("CONSUMED")||data.contains("chaos.pending")){p.sendMessage("Unavailable during or after awakening. Reset Chaos first.");return;}
        if(g==God.CHAOS&&previous.equals("PENDING")){p.sendMessage("Chaos must awaken from the eight shards.");return;}
        if(!previous.equals("PENDING")&&!getConfig().getBoolean("admin-give.allow-reassign-existing",true)){p.sendMessage("Existing shard reassignment is disabled in config.");return;}

        int slot=p.getInventory().firstEmpty();if(slot<0){p.sendMessage("Free one inventory slot first.");return;}
        String old=data.getString("identities."+g), oldOwner=data.getString("owners."+g);
        // Record loaded copies before changing the identity. Do not load chunks or edit offline inventories.
        Map<Player,List<Integer>> oldSlots=new HashMap<>();List<Item> oldDrops=new ArrayList<>();
        for(Player online:Bukkit.getOnlinePlayers())for(int n=0;n<online.getInventory().getSize();n++)if(god(online.getInventory().getItem(n))==g)oldSlots.computeIfAbsent(online,k->new ArrayList<>()).add(n);
        for(World w:Bukkit.getWorlds())for(Item i:w.getEntitiesByClass(Item.class))if(god(i.getItemStack())==g)oldDrops.add(i);
        Container oldContainer=null;List<Integer> oldContainerSlots=new ArrayList<>();
        if(previous.equals("PLACED")){
            String at="placed-at."+g;World w=Bukkit.getWorld(data.getString(at+".world",""));int x=data.getInt(at+".x"),y=data.getInt(at+".y"),z=data.getInt(at+".z");
            if(w!=null&&y>=w.getMinHeight()&&y<w.getMaxHeight()&&w.isChunkLoaded(x>>4,z>>4)&&w.getBlockAt(x,y,z).getState() instanceof Container c){oldContainer=c;for(int n=0;n<c.getInventory().getSize();n++)if(god(c.getInventory().getItem(n))==g)oldContainerSlots.add(n);}
        }
        backupState();String replacement=UUID.randomUUID().toString();
        data.set("identities."+g,replacement);data.set("shards."+g,"RECOVERY_REQUIRED");data.set("owners."+g,null);data.set("former-owner."+g,p.getUniqueId().toString());data.set("drop-entity."+g,null);data.set("pickup-after."+g,null);data.set("placed-at."+g,null);data.set("wrath."+g,null);
        if(g==God.CRONUS){data.set("egg",null);data.set("dragon-world",null);}
        String audit="admin-grants."+replacement;data.set(audit+".god",g.name());data.set(audit+".previous-state",previous);data.set(audit+".old-id",old);data.set(audit+".old-owner",oldOwner);data.set(audit+".admin",p.getUniqueId().toString());data.set(audit+".time",System.currentTimeMillis());
        if(!save()){p.sendMessage("Grant stopped: state save failed.");return;}
        for(var entry:oldSlots.entrySet()){Player online=entry.getKey();for(int n:entry.getValue())online.getInventory().setItem(n,null);if(!online.equals(p))online.sendMessage(ChatColor.YELLOW+g.name()+" was reassigned by a server administrator.");}
        for(Item i:oldDrops)i.remove();if(oldContainer!=null)for(int n:oldContainerSlots)oldContainer.getInventory().setItem(n,null);
        p.getInventory().setItem(slot,item(g));data.set("shards."+g,"HELD");data.set("owners."+g,p.getUniqueId().toString());data.set("former-owner."+g,null);
        if(save()){refreshLore(p);if(g==God.CRONUS)announceCronus(p);getLogger().warning("Admin self-grant: "+g+" to "+p.getName()+"; previous state "+previous+"; old identity revoked "+old);p.sendMessage(ChatColor.GREEN+"Granted "+g+". Previous identity revoked; Favor and cooldowns unchanged.");}
        else p.sendMessage("Grant incomplete: state save failed. Stop and recover the shard registry before continuing.");
    }
    private void giveAll(Player p){
        if(omniOwned(p)){p.sendMessage("Forsaken prevents shard grants.");return;}
        if(!healthy||p.isDead()||data.contains("chaos.pending")){p.sendMessage("Bulk grant unavailable during awakening or while state is unavailable.");return;}
        // Before fusion: eight originals and Cronus. Afterwards: only surviving gods.
        List<God> targets=new ArrayList<>();
        for(God g:God.values()){
            String previous=state(g);
            if(previous.equals("CONSUMED")||(g==God.CHAOS&&previous.equals("PENDING"))||holds(p,g))continue;
            if(!previous.equals("PENDING")&&!getConfig().getBoolean("admin-give.allow-reassign-existing",true)){p.sendMessage("Bulk grant refused: reassignment is disabled for "+g+".");return;}
            targets.add(g);
        }
        if(targets.isEmpty()){p.sendMessage("You already hold all available shards.");return;}
        long free=Arrays.stream(p.getInventory().getStorageContents()).filter(i->i==null||i.getType().isAir()).count();
        if(free<targets.size()){p.sendMessage("Free "+targets.size()+" inventory slots before granting all shards.");return;}
        if(!resetBackup()){p.sendMessage("Bulk grant aborted: backup failed.");return;}
        // Main-thread command: no awakening scan can interleave these grants.
        int granted=0;
        for(God g:targets){selfGive(p,new String[]{"give",g.name()});if(!healthy||!holds(p,g)){p.sendMessage("Bulk grant stopped after "+granted+" grants. Check the server log; no automatic rollback.");return;}granted++;}
        p.saveData();p.sendMessage(ChatColor.GREEN+"Granted "+granted+" available shards. Holding all eight originals will trigger Chaos automatically.");
    }
    private God parseGod(String text){try{return God.valueOf(text.toUpperCase(Locale.ROOT));}catch(IllegalArgumentException e){return null;}}
    private void adminFavor(CommandSender sender,String[] args,boolean add){
        if(!sender.hasPermission("godshards.admin.favor")){sender.sendMessage("No permission.");return;}
        if(args.length!=4){sender.sendMessage("/godshard "+(add?"addfavor":"setfavor")+" <online player> <god> <amount>");return;}
        Player p=Bukkit.getPlayerExact(args[1]);God g=parseGod(args[2]);if(!healthy||p==null||g==null){sender.sendMessage("Invalid player, god, or state unavailable.");return;}
        if(g==God.CHAOS){sender.sendMessage("Chaos has no Favor.");return;}try{int n=Integer.parseInt(args[3]);long value=add?(long)favor(p,g)+n:n;int result=(int)Math.max(0,Math.min(cap(g),value));data.set(favorPath(p,g),result);data.set("activity."+p.getUniqueId()+"."+g,System.currentTimeMillis());if(save()){sender.sendMessage(g+" Favor set to "+result+" / "+cap(g));cleanRevoked(p);checkAscension(p);refreshLore(p);}}catch(NumberFormatException ex){sender.sendMessage("Amount must be a whole number.");}
    }
    private boolean initialContainer(God g,Inventory inv){Location l=inv.getLocation();if(l==null||l.getWorld()==null)return false;String path="placed-at."+g;return l.getWorld().getName().equals(data.getString(path+".world"))&&l.getBlockX()==data.getInt(path+".x")&&l.getBlockY()==data.getInt(path+".y")&&l.getBlockZ()==data.getInt(path+".z");}
    @EventHandler(ignoreCancelled=true) public void protectContainer(org.bukkit.event.block.BlockBreakEvent e){if(e.getBlock().getState() instanceof Container c)for(ItemStack i:c.getInventory().getContents())if(god(i)!=null){e.setCancelled(true);return;}}
    void placePending(){ if(!healthy)return; for(God g:God.values()){ if(g.primordial()||!state(g).equals("PENDING"))continue; String p="placement."+g.name().toLowerCase(Locale.ROOT); if(!getConfig().contains(p+".world"))continue; World w=Bukkit.getWorld(getConfig().getString(p+".world","")); int x=getConfig().getInt(p+".x"),y=getConfig().getInt(p+".y"),z=getConfig().getInt(p+".z"); if(w==null||y<w.getMinHeight()||y>=w.getMaxHeight()||!w.isChunkLoaded(x>>4,z>>4)||!(w.getBlockAt(x,y,z).getState() instanceof Container c))continue; for(int n=0;n<c.getInventory().getSize();n++){ItemStack old=c.getInventory().getItem(n);if(tagged(old)==g&&god(old)==null)c.getInventory().setItem(n,null);}if(c.getInventory().firstEmpty()<0)continue; data.set("shards."+g,"RECOVERY_REQUIRED"); if(!save())return; c.getInventory().addItem(item(g)); data.set("placed-at."+g+".world",w.getName());data.set("placed-at."+g+".x",x);data.set("placed-at."+g+".y",y);data.set("placed-at."+g+".z",z); data.set("shards."+g,"PLACED"); if(!save())return; } }
    @EventHandler public void drop(PlayerDropItemEvent e){if(god(e.getItemDrop().getItemStack())!=null)e.setCancelled(true);}
    @EventHandler public void block(BlockPlaceEvent e){if(god(e.getItemInHand())!=null)e.setCancelled(true);}
    @EventHandler public void hopper(InventoryMoveItemEvent e){if(god(e.getItem())!=null)e.setCancelled(true);}
    @EventHandler public void hopperPickup(InventoryPickupItemEvent e){if(god(e.getItem().getItemStack())!=null)e.setCancelled(true);}
    @EventHandler public void merge(ItemMergeEvent e){if(god(e.getEntity().getItemStack())!=null||god(e.getTarget().getItemStack())!=null)e.setCancelled(true);}
    @EventHandler public void despawn(ItemDespawnEvent e){if(god(e.getEntity().getItemStack())!=null)e.setCancelled(true);}
    @EventHandler public void damage(EntityDamageEvent e){if(e.getEntity() instanceof Item i&&god(i.getItemStack())!=null)e.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST) public void death(PlayerDeathEvent e){
        Player victim=e.getEntity();if(!healthy)return;boolean omniKill=omni!=null&&omni.wasOmniKill(e);
        for(God g:God.values()){
            if(!state(g).equals("HELD")||!exactOwner(victim,g))continue;
            boolean present=false;for(ItemStack i:victim.getInventory().getContents())if(god(i)==g){present=true;break;}
            if(!present)for(ItemStack i:e.getDrops())if(god(i)==g){present=true;break;}
            if(!present)continue;
            if(omniKill&&!g.primordial()){if(!shatterShard(e,g))return;continue;}
            // Persist the transitional state before changing items. Never create a second normal death drop.
            data.set("shards."+g,"RECOVERY_REQUIRED");data.set("former-owner."+g,victim.getUniqueId().toString());
            data.set("pickup-after."+g,System.currentTimeMillis()+30000);data.set("drop-entity."+g,null);data.set("owners."+g,null);data.set("wrath."+g,null);
            if(!save())return;
            try{
                Item dropped=victim.getWorld().dropItem(victim.getLocation(),item(g));dropped.setPickupDelay(600);dropped.setInvulnerable(true);
                if(!dropped.isValid()){getLogger().severe("Shard drop blocked: "+g+"; recovery required.");continue;}
                e.getDrops().removeIf(i->god(i)==g);
                for(int j=0;j<victim.getInventory().getSize();j++)if(god(victim.getInventory().getItem(j))==g)victim.getInventory().setItem(j,null);
                data.set("drop-entity."+g,dropped.getUniqueId().toString());data.set("shards."+g,"DROPPED");if(!save())return;
            }catch(RuntimeException ex){getLogger().severe("Shard drop failed: "+g+"; recovery required: "+ex);}
        }
        updateTabName(victim);
        Player killer=victim.getKiller();if(killer==null||killer.equals(victim)||allied(killer,victim))return;God g=selected.get(killer.getUniqueId());if(g==null){try{g=God.valueOf(data.getString("selected."+killer.getUniqueId(),""));}catch(IllegalArgumentException ignored){}}if(g==God.CHAOS||g==null||!holds(killer,g)){g=null;for(God candidate:God.values())if(candidate!=God.CHAOS&&holds(killer,candidate)){g=candidate;break;}}if(g==null)return;String pair="kills."+killer.getUniqueId()+"."+victim.getUniqueId();long now=System.currentTimeMillis();if(now-data.getLong(pair)<600000)return;data.set(pair,now);reward(killer,g,50);}
    @EventHandler public void respawn(PlayerRespawnEvent e){Bukkit.getScheduler().runTask(this,()->{
        Player p=e.getPlayer();if(!healthy||!p.isOnline())return;
        for(int j=0;j<p.getInventory().getSize();j++){God g=god(p.getInventory().getItem(j));if(g!=null&&state(g).equals("DROPPED")&&data.contains("drop-entity."+g))p.getInventory().setItem(j,null);}
        refreshLore(p);updateTabName(p);
    });}
    @EventHandler public void spawn(ItemSpawnEvent e){if(god(e.getEntity().getItemStack())!=null)e.getEntity().setPickupDelay(600);}
    boolean canResetCooldowns(CommandSender sender){return sender.hasPermission("godshards.admin.cooldowns")&&getConfig().getBoolean("admin-testing.reset-cooldowns",true);}
    private void resetCooldowns(CommandSender sender,String[] args){
        if(!canResetCooldowns(sender)||!healthy){sender.sendMessage("Cooldown reset unavailable.");return;}
        if(!commandLength(args,2)){sender.sendMessage("Usage: /godshard resetcooldowns <online player>");return;}
        Player target=Bukkit.getPlayerExact(args[1]);if(target==null){sender.sendMessage("Choose an online player.");return;}
        String id=target.getUniqueId().toString();data.set("cooldowns."+id,null);data.set("cooldowns.lock."+id,null);
        for(God g:God.values())if(holds(target,g))data.set("cooldowns.shard."+g,null);
        if(save()){sender.sendMessage(ChatColor.GREEN+"Cooldowns reset for "+target.getName()+" and currently held shards.");getLogger().info("Cooldown reset by "+sender.getName()+" for "+target.getName());}
    }
    // Explicitly materialize only missing terrain defaults for existing servers.
    private void mergeTerrainDefaults(){
        var defaults=getConfig().getDefaults();if(defaults==null)return;
        var section=defaults.getConfigurationSection("terrain-destruction");if(section==null)return;
        boolean changed=false;for(String path:section.getKeys(true)){
            String full="terrain-destruction."+path;if(section.isConfigurationSection(path))continue;
            if(!getConfig().contains(full,true)){getConfig().set(full,section.get(path));changed=true;}
        }
        if(changed){saveConfig();getLogger().info("Added missing terrain-destruction settings; existing settings preserved.");}
    }
    private void terrainCommand(CommandSender sender,String[] args){
        if(!sender.hasPermission("godshards.admin.inspect")){sender.sendMessage("No permission.");return;}
        if(args.length==2&&args[1].equalsIgnoreCase("test")){
            if(sender instanceof Player p)sender.sendMessage("Terrain test: "+abilities.testTerrain(p));else sender.sendMessage("Run the terrain test in game while aiming at an unprotected stone or dirt block.");return;
        }
        if(args.length>2||(args.length==2&&!args[1].equalsIgnoreCase("status"))){sender.sendMessage("/godshard terrain status|test");return;}
        var section=getConfig().getConfigurationSection("terrain-destruction");
        sender.sendMessage("Terrain destruction: "+getConfig().getBoolean("terrain-destruction.enabled",false)+"; debug: "+getConfig().getBoolean("terrain-destruction.debug",false));
        if(section!=null)for(String key:section.getKeys(false))if(section.isConfigurationSection(key))sender.sendMessage(key+": "+section.getBoolean(key+".enabled",false));
        sender.sendMessage("/godshard terrain test breaks eligible blocks at your aim point (black-hole settings, max 12-block aim range). Use a test world.");
    }
    @Override public boolean onCommand(CommandSender sender,Command cmd,String label,String[] args){if(!cmd.getName().equalsIgnoreCase("godshard"))return shortCommand(sender,cmd,label,args);// Exact OmniBlade self-grant is the only exception to the root admin gate.
        if(OmniBladeGrantPolicy.isRemoveCommand(args)){
            if(OmniBlade.grantAccountAllowed(sender)&&sender instanceof Player p)omni.removeOwn(p);
            else sender.sendMessage("OmniBlade removal is restricted to Cho7es on an online-mode server.");
            return true;
        }
        if(OmniBladeGrantPolicy.isGrantCommand(args)){
            if(OmniBlade.grantAccountAllowed(sender)&&sender instanceof Player p)omni.grant(p);
            else sender.sendMessage("OmniBlade grants are restricted to Cho7es on an online-mode server.");
            return true;
        }
        if((sender instanceof Player p&&!p.isOp())||!sender.hasPermission("godshards.menu")){sender.sendMessage("The Godshards menu and admin command are operator-only. Use /abilities for your powers.");return true;}return dispatchSubcommand(sender,args);}
    private boolean dispatchSubcommand(CommandSender sender,String[] args){String sub=args.length==0?"menu":args[0].toLowerCase(Locale.ROOT);if(Set.of("favor","cooldowns").contains(sub)&&!sender.hasPermission("godshards.admin.inspect")){sender.sendMessage("This command is staff-only. Your own held-shard progress remains private.");return true;}if(args.length==0&&sender instanceof Player p){if(p.hasPermission("godshards.menu"))menus.open(p,null);return true;}if(Set.of("cast","ultimate","hybrid","ability").contains(sub)&&sender instanceof Player p&&!commandControls(p)){sender.sendMessage("Command activation is disabled in your control mode.");return true;}if(sub.equals("dummy")){if(sender instanceof Player p&&p.isOp())trainingDummy.command(p,args);else sender.sendMessage("Run this command as an in-game operator.");return true;}if(sub.equals("terrain")){terrainCommand(sender,args);return true;}if(sub.equals("reset")){awakening.reset(sender,args);return true;}if(sub.equals("resetcooldowns")){resetCooldowns(sender,args);return true;}if(sub.equals("announce")){if(sender.hasPermission("godshards.admin.announce"))announce();return true;}if(sub.equals("reload")){if(sender.hasPermission("godshards.admin.reload")){reloadConfig();mergeTerrainDefaults();sender.sendMessage("Config reloaded. Existing cooldowns preserved.");}return true;}if(sub.equals("ability")&&sender instanceof Player p){abilityCommand(p,args);return true;}if(Set.of("info","favor","cast","ultimate","hybrid","ascension","select","abilities","cooldowns").contains(sub)&&!sender.hasPermission("godshards."+sub)){sender.sendMessage("No permission.");return true;}if(sub.equals("inspect")){audit(sender);return true;}if(sub.equals("event")){events.command(sender,args);return true;}if(sub.equals("give")){selfGive(sender,args);return true;}if(sub.equals("recover")){recover(sender,args);return true;}if(sub.equals("replace")){replaceMissing(sender,args);return true;}if(sub.equals("setfavor")||sub.equals("addfavor")){adminFavor(sender,args,sub.equals("addfavor"));return true;}if(sub.equals("placement")){if(!sender.hasPermission("godshards.admin.placement")){sender.sendMessage("No permission.");return true;}if(args.length==2&&args[1].equalsIgnoreCase("status")){for(God g:God.values())sender.sendMessage(g+": "+state(g));}else if(args.length==2&&args[1].equalsIgnoreCase("retry")){placePending();sender.sendMessage("Pending placement pass requested.");}else sender.sendMessage("/godshard placement status|retry");return true;}if(sub.equals("cooldowns")&&sender instanceof Player p){long now=System.currentTimeMillis();for(God g:God.values())if(holds(p,g)){var ids=new ArrayList<>(abilities.ids(g));ids.add("ultimate_"+g.name());for(String id:ids){long end=Math.max(ready(p.getUniqueId()+"."+id),ready("shard."+g+"."+id));sender.sendMessage(id+": "+Math.max(0,(end-now+999)/1000)+"s");}}return true;}if(menus.command(sender,args))return true;if(progression.command(sender,args))return true;if(sender instanceof Player p && args.length==1 && args[0].equalsIgnoreCase("hybrid")){abilities.hybrid(p);return true;}if(args.length==1&&args[0].equalsIgnoreCase("ascension")){sender.sendMessage("Ascension winner: "+data.getString("ascension.winner","None")+" "+data.getString("ascension.first","")+" "+data.getString("ascension.second",""));return true;}if(sender instanceof Player player && args.length==2 && args[0].equalsIgnoreCase("ultimate")){abilities.ultimate(player,args[1]);return true;}if(sender instanceof Player player && args.length==2 && args[0].equalsIgnoreCase("cast")){abilities.cast(player,args[1]);return true;}if(sub.equals("select")&&sender instanceof Player p){selectLoadout(p,Arrays.copyOfRange(args,1,args.length));return true;}if(args.length>0&&args[0].equalsIgnoreCase("favor")&&sender instanceof Player p){for(God g:God.values())p.sendMessage(g==God.CHAOS?"Chaos: PRIMORDIAL":g+": "+data.getInt(favorPath(p,g))+" / "+cap(g));return true;}for(God g:God.values())sender.sendMessage(g+": "+state(g));return true;}

    String controlMode(Player p){String server=getConfig().getString("ability-activation.mode","BOTH").toUpperCase(Locale.ROOT);if(!Set.of("MOUSE","COMMANDS","BOTH").contains(server))server="BOTH";if(!server.equals("BOTH")||!getConfig().getBoolean("ability-activation.player-preferences.enabled",true))return server;String mode=data.getString("controls."+p.getUniqueId(),getConfig().getString("ability-activation.player-preferences.default-mode","MOUSE")).toUpperCase(Locale.ROOT);return Set.of("MOUSE","COMMANDS","BOTH").contains(mode)?mode:"MOUSE";}
    boolean mouseControls(Player p){return !controlMode(p).equals("COMMANDS");}
    boolean commandControls(Player p){return !controlMode(p).equals("MOUSE");}
    void setControls(Player p,String mode){if(healthy&&getConfig().getBoolean("ability-activation.player-preferences.enabled",true)&&getConfig().getString("ability-activation.mode","BOTH").equalsIgnoreCase("BOTH")&&Set.of("MOUSE","COMMANDS","BOTH").contains(mode)){data.set("controls."+p.getUniqueId(),mode);if(save())p.updateCommands();}}
    boolean guiCast(){return getConfig().getBoolean("ability-activation.gui-activation.enabled",true);}
    private void abilityCommand(Player p,String[] a){if(a.length<2||a.length>3)return;String type=a[a.length-1].toLowerCase(Locale.ROOT);if(type.equals("hybrid")&&p.hasPermission("godshards.hybrid")){abilities.hybrid(p);return;}God g=a.length==3?parseGod(a[1]):god(p.getInventory().getItemInMainHand());if(g==null)g=parseGod(data.getString("selected."+p.getUniqueId(),""));if(g==null||!powered(p,g)){p.sendMessage("Select an active Godshard first.");return;}if(type.equals("ultimate")&&p.hasPermission("godshards.ultimate"))abilities.ultimate(p,g.name());else if(p.hasPermission("godshards.cast")&&Set.of("primary","secondary").contains(type))abilities.cast(p,abilities.ids(g).get(type.equals("primary")?0:1));}
    @Override public List<String> onTabComplete(CommandSender sender,Command command,String alias,String[] args){
        String name=command.getName().toLowerCase(Locale.ROOT);
        if(!name.equals("godshard")){
            if(!(sender instanceof Player p)||!playerCommandAllowed(p,name))return List.of();
            String prefix=args.length==0?"":args[args.length-1].toLowerCase(Locale.ROOT);
            if(name.equals("controls"))return args.length<=1?List.of("mouse","commands","both").stream().filter(x->x.startsWith(prefix)).toList():List.of();
            if(Set.of("info","abilities","primary","secondary").contains(name))return args.length<=1?Arrays.stream(God.values()).map(g->g.name().toLowerCase(Locale.ROOT)).filter(x->x.startsWith(prefix)).toList():List.of();
            return completeSubcommand(sender,prefixed(name,args.length==0?new String[]{""}:args));
        }
        if((sender instanceof Player p&&!p.isOp())||!sender.hasPermission("godshards.menu"))return OmniBlade.grantAccountAllowed(sender)?OmniBladeGrantPolicy.complete(args):List.of();
        return completeSubcommand(sender,args);
    }
    private List<String> completeSubcommand(CommandSender sender,String[] args){
        List<String> choices=new ArrayList<>();String sub=args.length==0?"":args[0].toLowerCase(Locale.ROOT);
        List<String> gods=Arrays.stream(God.values()).map(g->g.name().toLowerCase(Locale.ROOT)).toList();
        if(args.length<=1){if(OmniBlade.grantAccountAllowed(sender))choices.add("remove");if(sender instanceof Player p&&p.isOp())choices.add("dummy");if(sender.hasPermission("godshards.admin.inspect"))choices.add("terrain");if(canSeasonReset(sender))choices.add("reset");if(canResetCooldowns(sender))choices.add("resetcooldowns");if(selfGiveAllowed(sender)||OmniBlade.grantAccountAllowed(sender))choices.add("give");for(String x:List.of("info","menu","abilities","favor","quests","offer","cast","ultimate","hybrid","ascension","select","cooldowns","ally"))if(sender.hasPermission("godshards."+x))choices.add(x);for(String x:List.of("placement","altar","event","recover","replace","inspect","announce","reload"))if(sender.hasPermission("godshards.admin."+x))choices.add(x);if(sender.hasPermission("godshards.admin.favor"))choices.addAll(List.of("setfavor","addfavor"));}
        else if(args.length==2){switch(sub){case "remove" -> {if(OmniBlade.grantAccountAllowed(sender))choices.add("omniblade");}case "dummy" -> {if(sender instanceof Player p&&p.isOp())choices.addAll(List.of("spawn","menu","stats","reset","remove"));}case "terrain" -> {if(sender.hasPermission("godshards.admin.inspect"))choices.addAll(List.of("status","test"));}case "reset" -> {if(canSeasonReset(sender))choices.addAll(List.of("chaos","all"));}case "resetcooldowns" -> {if(canResetCooldowns(sender))for(Player p:Bukkit.getOnlinePlayers())choices.add(p.getName());}case "give" -> {if(selfGiveAllowed(sender)){choices.addAll(gods);choices.add("all");}if(OmniBlade.grantAccountAllowed(sender))choices.add("omniblade");}case "cast" -> {if(sender.hasPermission("godshards.cast"))for(God g:God.values())choices.addAll(abilities.ids(g));}case "select","ultimate","quests","offer" -> {if(sender.hasPermission("godshards."+sub))choices.addAll(gods);}case "placement" -> {if(sender.hasPermission("godshards.admin.placement"))choices.addAll(List.of("status","retry"));}case "altar" -> {if(sender.hasPermission("godshards.admin.altar"))choices.addAll(List.of("create","remove"));}case "event" -> {if(sender.hasPermission("godshards.admin.event"))choices.addAll(List.of("status","wrath"));}case "ally","recover","replace","setfavor","addfavor" -> {String perm=sub.equals("ally")?"godshards.ally":Set.of("recover","replace").contains(sub)?"godshards.admin."+sub:"godshards.admin.favor";if(sender.hasPermission(perm))for(Player p:Bukkit.getOnlinePlayers())choices.add(p.getName());}default -> {}}}
        else if(args.length==3){if(sub.equals("quests")&&sender.hasPermission("godshards.quests"))choices.addAll(List.of("1","2","3"));if(sub.equals("event")&&sender.hasPermission("godshards.admin.event")){if(args[1].equalsIgnoreCase("wrath"))for(Player p:Bukkit.getOnlinePlayers())choices.add(p.getName());}if((Set.of("recover","replace").contains(sub)&&sender.hasPermission("godshards.admin."+sub))||(Set.of("setfavor","addfavor").contains(sub)&&sender.hasPermission("godshards.admin.favor")))choices.addAll(gods);}
        if(!sender.hasPermission("godshards.admin.inspect"))choices.removeAll(List.of("favor","cooldowns"));if(sender instanceof Player p){if(!commandControls(p)){choices.removeAll(List.of("cast","ultimate","hybrid","ability"));if(Set.of("cast","ultimate","hybrid","ability").contains(sub))choices.clear();}else if(args.length<=1&&(p.hasPermission("godshards.cast")||p.hasPermission("godshards.ultimate")||p.hasPermission("godshards.hybrid")))choices.add("ability");else if(sub.equals("ability")&&args.length==2){if(p.hasPermission("godshards.cast"))choices.addAll(List.of("primary","secondary"));if(p.hasPermission("godshards.ultimate"))choices.add("ultimate");if(p.hasPermission("godshards.hybrid"))choices.add("hybrid");for(God g:God.values())if(holds(p,g))choices.add(g.name().toLowerCase(Locale.ROOT));}else if(sub.equals("ability")&&args.length==3){if(p.hasPermission("godshards.cast"))choices.addAll(List.of("primary","secondary"));if(p.hasPermission("godshards.ultimate"))choices.add("ultimate");}}String prefix=args.length==0?"":args[args.length-1].toLowerCase(Locale.ROOT);return choices.stream().filter(c->c.toLowerCase(Locale.ROOT).startsWith(prefix)).sorted().toList();
    }

}
