package dev.godshards;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;
import java.util.*;

/** Mouse controls for the authentic shard in the main hand only. */
final class ShardControls implements Listener {
    private final Godshards plugin;
    private final AbilityEngine engine;
    private final Map<UUID,Long> lastInput=new HashMap<>();
    ShardControls(Godshards plugin,AbilityEngine engine){this.plugin=plugin;this.engine=engine;}
    private Godshards.God equipped(Player p){if(!plugin.mouseControls(p)||p.isDead()||plugin.timeFrozen(p))return null;Godshards.God g=plugin.god(p.getInventory().getItemInMainHand());return g!=null&&plugin.powered(p,g)?g:null;}
    private boolean mapped(Player p,Godshards.God g,boolean right){return right||p.isSneaking()||engine.ids(g).size()>1;}
    private void trigger(Player p,Godshards.God g,boolean right){
        long now=System.nanoTime();Long last=lastInput.get(p.getUniqueId());if(last!=null&&now-last<150_000_000L)return;lastInput.put(p.getUniqueId(),now);
        boolean sneak=p.isSneaking();String permission=sneak?(right?"godshards.ultimate":"godshards.hybrid"):"godshards.cast";
        if(!p.hasPermission(permission)){p.sendMessage("No permission.");return;}
        // Schedule outside the interaction/damage event to avoid recursive activation.
        Bukkit.getScheduler().runTask(plugin,()->{
            if(!p.isOnline()||equipped(p)!=g||!p.hasPermission(permission))return;
            if(sneak){if(right)engine.ultimate(p,g.name());else{var pair=plugin.ascendedPair(p);if(pair==null||Arrays.stream(pair).noneMatch(x->x==g)){p.sendMessage("Hold one of your Ascension pair shards to activate its hybrid.");return;}engine.hybrid(p);}return;}
            var ids=engine.ids(g);int n=right?0:1;if(n<ids.size())engine.cast(p,ids.get(n));
        });
    }
    // Air interactions may be pre-cancelled by vanilla even though the click is valid.
    @EventHandler(priority=EventPriority.HIGHEST) public void interact(PlayerInteractEvent e){
        Player p=e.getPlayer();Godshards.God g=equipped(p);if(g==null)return;Action a=e.getAction();boolean right=a==Action.RIGHT_CLICK_AIR||a==Action.RIGHT_CLICK_BLOCK;
        if(!right&&a!=Action.LEFT_CLICK_AIR&&a!=Action.LEFT_CLICK_BLOCK)return;
        if(e.getClickedBlock()!=null&&e.getClickedBlock().getType()==org.bukkit.Material.DRAGON_EGG)return; // Cronus collection is separate.
        if(!mapped(p,g,right))return;
        if(e.getHand()==EquipmentSlot.OFF_HAND){e.setCancelled(true);return;}
        if(e.getHand()!=EquipmentSlot.HAND)return;
        boolean air=a==Action.RIGHT_CLICK_AIR||a==Action.LEFT_CLICK_AIR;
        if(!air&&e.isCancelled())return;
        e.setCancelled(true);trigger(p,g,right);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void entity(PlayerInteractEntityEvent e){
        Player p=e.getPlayer();Godshards.God g=equipped(p);if(g==null)return;e.setCancelled(true);if(e.getHand()==EquipmentSlot.HAND)trigger(p,g,true);
    }
    @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true) public void melee(EntityDamageByEntityEvent e){
        if(!(e.getDamager() instanceof Player p)||plugin.isAbilityDamage(p))return;
        Godshards.God g=equipped(p);if(g==null||!mapped(p,g,false))return;
        e.setCancelled(true);trigger(p,g,false);
    }
    @EventHandler public void quit(PlayerQuitEvent e){lastInput.remove(e.getPlayer().getUniqueId());}
}
