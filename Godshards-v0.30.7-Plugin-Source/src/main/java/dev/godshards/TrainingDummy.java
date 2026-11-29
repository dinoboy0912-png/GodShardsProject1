package dev.godshards;

import java.util.*;
import org.bukkit.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.event.inventory.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;

/** Temporary living-entity combat targets with native Paper shield pose and fallback blocking. */
final class TrainingDummy implements Listener {
    static final String TAG="godshard_training_dummy";
    private final Godshards plugin;
    private final AbilityEngine engine;
    private final Map<UUID,Session> sessions=new HashMap<>();
    // Paper exposes these active-item methods; reflection preserves the existing Spigot build.
    private java.lang.reflect.Method startUse, stopUse, activeUse;
    private boolean shieldPoseAvailable;
    private static final class Session {
        final UUID owner; final Location origin; final int hearts;
        LivingEntity body; TextDisplay label;
        double total, last, raw, highest; int hits, blocked, defeats;
        long lastHit, shieldDisabledUntil; String cause="None"; boolean respawning, shield, armored=true, healing=true;
        Session(UUID owner,Location origin,int hearts){this.owner=owner;this.origin=origin.clone();this.hearts=hearts;}
    }
    TrainingDummy(Godshards plugin,AbilityEngine engine){
        this.plugin=plugin;this.engine=engine;
        try {
            startUse=LivingEntity.class.getMethod("startUsingItem",EquipmentSlot.class);
            stopUse=LivingEntity.class.getMethod("clearActiveItem");
            activeUse=LivingEntity.class.getMethod("hasActiveItem");
            shieldPoseAvailable=true;
        } catch (ReflectiveOperationException ex) {
            plugin.getLogger().warning("Native dummy shield pose requires Paper; simulated blocking remains available.");
        }
    }
    private boolean shieldReady(Session s){return s.shield&&System.currentTimeMillis()>=s.shieldDisabledUntil;}
    private void shieldPose(Session s,boolean raised){
        if(!shieldPoseAvailable||s.body==null||s.body.isDead())return;
        try {
            boolean active=Boolean.TRUE.equals(activeUse.invoke(s.body));
            if(raised&&!active)startUse.invoke(s.body,EquipmentSlot.OFF_HAND);
            else if(!raised&&active)stopUse.invoke(s.body);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            shieldPoseAvailable=false;
            plugin.getLogger().warning("Native dummy shield pose unavailable; simulated blocking remains enabled: "+ex.getClass().getSimpleName());
        }
    }
    private void refreshShield(Session s){shieldPose(s,shieldReady(s));}
    private static String fmt(double value){return String.format(Locale.ROOT,"%.2f",value);}
    private static ItemStack armor(Material type){
        ItemStack item=new ItemStack(type);var meta=item.getItemMeta();
        meta.addEnchant(Enchantment.PROTECTION,4,true);meta.setUnbreakable(true);item.setItemMeta(meta);return item;
    }
    private void spawn(Session s){
        World w=s.origin.getWorld();
        if(w==null||!w.isChunkLoaded(s.origin.getBlockX()>>4,s.origin.getBlockZ()>>4))throw new IllegalStateException("Spawn chunk is not loaded");
        Entity e=w.spawnEntity(s.origin,EntityType.valueOf("MANNEQUIN"));
        if(!(e instanceof LivingEntity l)){e.remove();throw new IllegalStateException("Mannequin is not a living entity");}
        s.body=l;
        try{
            l.addScoreboardTag(TAG);l.setPersistent(false);l.setInvulnerable(false);l.setSilent(true);
            l.setCustomName("Training Dummy");l.setCustomNameVisible(false);
            // Use the same legacy health API already used in Godshards.
            l.setMaxHealth(s.hearts*2.0);l.setHealth(l.getMaxHealth());
            var eq=l.getEquipment();if(eq==null)throw new IllegalStateException("Mannequin equipment unavailable");
            equip(s);
            s.label=w.spawn(l.getLocation().add(0,l.getHeight()+.65,0),TextDisplay.class,t->{
                t.addScoreboardTag(TAG);t.setPersistent(false);t.setBillboard(Display.Billboard.CENTER);t.setSeeThrough(false);t.setShadowed(true);
            });
            s.respawning=false;update(s);
        }catch(RuntimeException ex){removeEntities(s);throw ex;}
    }
    private Session target(Entity e){for(Session s:sessions.values())if(s.body!=null&&s.body.getUniqueId().equals(e.getUniqueId()))return s;return null;}
    private String effects(Session s){
        if(s.body==null)return "None";
        List<String> list=new ArrayList<>();
        for(PotionEffect p:s.body.getActivePotionEffects())list.add(AbilityEngine.display(p.getType().getKey().getKey())+" "+(p.getAmplifier()+1)+" ("+(p.getDuration()<0?"infinite":(p.getDuration()+19)/20+"s")+")");
        if(s.body.getFireTicks()>0)list.add("Burning ("+(s.body.getFireTicks()+19)/20+"s)");
        list.addAll(engine.dummyEffects(s.body));Collections.sort(list);
        return list.isEmpty()?"None":String.join(", ",list);
    }
    private void update(Session s){
        if(s.body==null||s.label==null||!s.label.isValid())return;
        s.label.teleport(s.body.getLocation().add(0,s.body.getHeight()+.65,0));
        s.label.setText(ChatColor.AQUA+"TRAINING DUMMY — "+(s.armored?"Diamond Protection IV":"Unarmored")+(s.shield?(shieldReady(s)?" | Shield raised":" | Shield disabled"):"")+"\n"+ChatColor.GREEN+"Health: "+fmt(s.body.getHealth()/2)+" / "+s.hearts+" hearts\n"+ChatColor.RED+"Last: "+fmt(s.last/2)+" hearts | Total: "+fmt(s.total/2)+" hearts\n"+ChatColor.YELLOW+"Hits: "+s.hits+" | Blocked: "+s.blocked+" | Defeats: "+s.defeats+"\n"+ChatColor.LIGHT_PURPLE+"Effects: "+effects(s));
    }
    void tick(){
        for(Session s:new ArrayList<>(sessions.values())){
            Player owner=Bukkit.getPlayer(s.owner);
            if(owner==null||!owner.isOnline()||!owner.isOp()||(!s.respawning&&(s.body==null||!s.body.isValid()||s.label==null||!s.label.isValid()))){remove(s);continue;}
            if(s.respawning)continue;
            if(engine.immobilized(s.body))engine.stopMotion(s.body);
            refreshShield(s);
            if(s.healing&&!s.body.isDead()&&System.currentTimeMillis()-s.lastHit>=8000&&s.body.getHealth()<s.body.getMaxHealth())s.body.setHealth(s.body.getMaxHealth());
            update(s);
        }
    }
    private void removeEntities(Session s){if(s.body!=null){engine.clearDummyEffects(s.body);s.body.remove();}if(s.label!=null)s.label.remove();s.body=null;s.label=null;}
    private void remove(Session s){sessions.remove(s.owner,s);removeEntities(s);}
    void cleanup(){for(Session s:new ArrayList<>(sessions.values()))remove(s);}
    @EventHandler(priority=EventPriority.MONITOR) public void damage(EntityDamageEvent e){
        Session s=target(e.getEntity());if(s==null)return;
        s.lastHit=System.currentTimeMillis();s.raw=Math.max(0,e.getDamage());
        s.cause=AbilityEngine.display(e.getCause().name());
        if(e instanceof EntityDamageByEntityEvent de&&de.getDamager() instanceof Player p&&plugin.isAbilityDamage(p))s.cause="Godshard ability";
        if(e.isCancelled()||e.getFinalDamage()<=0){s.blocked++;s.last=0;return;}
        s.last=Math.max(0,e.getFinalDamage());s.total+=s.last;s.highest=Math.max(s.highest,s.last);s.hits++;
    }
    @EventHandler(priority=EventPriority.HIGHEST) public void death(EntityDeathEvent e){
        Session s=target(e.getEntity());if(s==null)return;e.getDrops().clear();e.setDroppedExp(0);s.defeats++;s.respawning=true;
        if(s.label!=null)s.label.remove();s.label=null;s.body=null;
        Bukkit.getScheduler().runTask(plugin,()->{if(sessions.get(s.owner)!=s)return;try{spawn(s);}catch(RuntimeException ex){remove(s);Player p=Bukkit.getPlayer(s.owner);if(p!=null)p.sendMessage("Dummy could not respawn: "+ex.getMessage());}});
    }
    private void equip(Session s){if(s.body==null)return;var eq=s.body.getEquipment();if(eq==null)return;shieldPose(s,false);eq.setHelmet(s.armored?armor(Material.DIAMOND_HELMET):null);eq.setChestplate(s.armored?armor(Material.DIAMOND_CHESTPLATE):null);eq.setLeggings(s.armored?armor(Material.DIAMOND_LEGGINGS):null);eq.setBoots(s.armored?armor(Material.DIAMOND_BOOTS):null);eq.setItemInMainHand(new ItemStack(Material.AIR));ItemStack shield=new ItemStack(Material.SHIELD);var meta=shield.getItemMeta();meta.setUnbreakable(true);shield.setItemMeta(meta);eq.setItemInOffHand(s.shield?shield:new ItemStack(Material.AIR));refreshShield(s);}
    private final class DummyView implements InventoryHolder {final Session session;final Inventory inv;DummyView(Session s){session=s;inv=Bukkit.createInventory(this,27,"Training Dummy Controls");}public Inventory getInventory(){return inv;}}
    private void option(Inventory inv,int n,Material m,String name,String detail){ItemStack i=new ItemStack(m);var meta=i.getItemMeta();meta.setDisplayName(ChatColor.AQUA+name);meta.setLore(List.of(ChatColor.GRAY+detail));i.setItemMeta(meta);inv.setItem(n,i);}
    private void menu(Player p,Session s){if(s==null){p.sendMessage("No training dummy.");return;}DummyView v=new DummyView(s);option(v.inv,10,Material.SHIELD,"Shield: "+(s.shield?"ON":"OFF"),"Raise/lower shield; blocks frontal hits");option(v.inv,12,Material.DIAMOND_CHESTPLATE,"Armor: "+(s.armored?"ON":"OFF"),"Toggle Protection IV diamond armor");option(v.inv,14,Material.GOLDEN_APPLE,"Auto-heal: "+(s.healing?"ON":"OFF"),"Toggle healing after 8 seconds");option(v.inv,16,Material.PAPER,"Reset statistics","Restore health and clear effects");option(v.inv,22,Material.BARRIER,"Remove dummy","Click to despawn");p.openInventory(v.inv);}
    @EventHandler public void menuClick(InventoryClickEvent e){if(!(e.getView().getTopInventory().getHolder() instanceof DummyView v))return;e.setCancelled(true);if(!(e.getWhoClicked() instanceof Player p)||!p.isOp()||!p.getUniqueId().equals(v.session.owner)||sessions.get(v.session.owner)!=v.session)return;Session s=v.session;switch(e.getRawSlot()){case 10->{s.shield=!s.shield;}case 12->s.armored=!s.armored;case 14->s.healing=!s.healing;case 16->command(p,new String[]{"dummy","reset"});case 22->{remove(s);p.closeInventory();return;}default->{return;}}equip(s);update(s);Bukkit.getScheduler().runTask(plugin,()->{if(p.isOnline()&&sessions.get(s.owner)==s)menu(p,s);});}
    @EventHandler public void menuDrag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof DummyView)e.setCancelled(true);}
    @SuppressWarnings("deprecation")
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true) public void shield(EntityDamageByEntityEvent e){
        Session s=target(e.getEntity());if(s==null||!shieldReady(s))return;
        Entity source=e.getDamager();
        boolean nativeBlocked=e.isApplicable(EntityDamageEvent.DamageModifier.BLOCKING)&&e.getDamage(EntityDamageEvent.DamageModifier.BLOCKING)<0;
        if(source instanceof Player p&&plugin.isAbilityDamage(p)){
            // Preserve the old ability bypass even when the raised shield is recognized by vanilla.
            if(nativeBlocked)e.setDamage(EntityDamageEvent.DamageModifier.BLOCKING,0);
            return;
        }
        Vector facing=s.body.getLocation().getDirection().setY(0),towards=source.getLocation().toVector().subtract(s.body.getLocation().toVector()).setY(0);
        if(!nativeBlocked&&(towards.lengthSquared()<.001||facing.dot(towards.normalize())<=0))return;
        boolean disable=source instanceof Player p&&(p.getInventory().getItemInMainHand().getType().name().endsWith("_AXE")||plugin.omniActive(p));
        if(disable){
            s.shieldDisabledUntil=System.currentTimeMillis()+5000;
            shieldPose(s,false);
            s.body.getWorld().playSound(s.body.getLocation(),"minecraft:item.shield.break",1,1);
        }
        // Leave native blocks to vanilla. Keep deterministic simulated frontal blocking
        // for mannequins/servers that do not apply native shield damage modifiers.
        if(!nativeBlocked){
            e.setCancelled(true);
            if(!disable)s.body.getWorld().playSound(s.body.getLocation(),"minecraft:item.shield.block",1,1);
        }
    }
    @EventHandler(priority=EventPriority.HIGHEST) public void interact(PlayerInteractEntityEvent e){Session s=target(e.getRightClicked());if(s==null)return;e.setCancelled(true);if(e.getHand()==EquipmentSlot.HAND&&e.getPlayer().isOp()&&e.getPlayer().getUniqueId().equals(s.owner))menu(e.getPlayer(),s);}
    @EventHandler public void quit(PlayerQuitEvent e){Session s=sessions.get(e.getPlayer().getUniqueId());if(s!=null)remove(s);}
    void command(Player p,String[] args){
        if(!p.isOp()){p.sendMessage("Operator only.");return;}
        String sub=args.length>1?args[1].toLowerCase(Locale.ROOT):"spawn";
        Session s=sessions.get(p.getUniqueId());
        switch(sub){
            case "spawn" -> {
                int hearts=100;
                if(args.length>3){p.sendMessage("/godshard dummy spawn [10-500 hearts]");return;}
                if(args.length==3){try{hearts=Integer.parseInt(args[2]);}catch(NumberFormatException ex){p.sendMessage("Enter a number of hearts.");return;}}
                if(hearts<10||hearts>500){p.sendMessage("Health must be 10–500 hearts.");return;}
                if(s==null&&sessions.size()>=16){p.sendMessage("Training dummy limit reached.");return;}
                Vector v=p.getLocation().getDirection().setY(0);if(v.lengthSquared()<.001)v=new Vector(0,0,1);
                Location at=p.getLocation().add(v.normalize().multiply(3));at.setPitch(0);at.setYaw(p.getLocation().getYaw()+180);
                if(!at.getBlock().isPassable()||!at.clone().add(0,1,0).getBlock().isPassable()){p.sendMessage("Choose an open area with three blocks of space ahead.");return;}
                if(!plugin.regions().combat(p,at)||!plugin.regions().combat(p,p.getLocation())){p.sendMessage("Combat is protected in this area.");return;}
                if(s!=null)remove(s);Session next=new Session(p.getUniqueId(),at,hearts);sessions.put(next.owner,next);
                try{spawn(next);p.sendMessage(ChatColor.GREEN+"Training dummy spawned: "+hearts+" hearts, full diamond Protection IV. /godshard dummy stats");}catch(RuntimeException ex){remove(next);p.sendMessage("Could not spawn training dummy: "+ex.getMessage());}
            }
            case "menu" -> menu(p,s);
            case "stats","info" -> {if(s==null){p.sendMessage("No training dummy.");return;}p.sendMessage(ChatColor.AQUA+"Training Dummy: last "+fmt(s.last/2)+" hearts (base event "+fmt(s.raw/2)+"), total "+fmt(s.total/2)+", peak "+fmt(s.highest/2)+"; hits "+s.hits+", blocked "+s.blocked+", defeats "+s.defeats+". Last cause: "+s.cause);p.sendMessage(ChatColor.LIGHT_PURPLE+"Effects: "+effects(s));}
            case "reset" -> {if(s==null||s.body==null){p.sendMessage("No active training dummy.");return;}s.total=s.last=s.raw=s.highest=0;s.hits=s.blocked=s.defeats=0;s.cause="None";for(PotionEffect pe:s.body.getActivePotionEffects())s.body.removePotionEffect(pe.getType());engine.clearDummyEffects(s.body);s.body.setFireTicks(0);s.body.setNoDamageTicks(0);s.body.setAbsorptionAmount(0);s.body.setHealth(s.body.getMaxHealth());s.lastHit=0;s.shieldDisabledUntil=0;refreshShield(s);update(s);p.sendMessage("Training dummy statistics and effects reset.");}
            case "remove" -> {if(s!=null)remove(s);p.sendMessage("Training dummy removed.");}
            default -> p.sendMessage("/godshard dummy spawn [hearts] | menu | stats | reset | remove");
        }
    }
}
