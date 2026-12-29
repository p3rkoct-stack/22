package com.supercool.abilities;

import com.supercool.abilities.kits.Anubis;
import com.supercool.abilities.kits.Artemis;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.*;

import java.util.List;

public class Listeners implements Listener {
    private final SuperAbilities plugin;

    public Listeners(SuperAbilities plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onLogin(AsyncPlayerPreLoginEvent e) {
        PlayerData data = plugin.data(e.getUniqueId());
        if (data != null && data.banned) {
            e.disallow(AsyncPlayerPreLoginEvent.Result.KICK_BANNED,
                    Component.text("You ran out of lives. Someone must revive you."));
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        plugin.welcome(e.getPlayer());
        plugin.sendPack(e.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        plugin.runCleanups(e.getPlayer().getUniqueId());
        plugin.setPackLoaded(e.getPlayer(), false);
        plugin.save();
    }

    @EventHandler
    public void onPackStatus(PlayerResourcePackStatusEvent e) {
        if (!SuperAbilities.PACK_ID.equals(e.getID())) return;
        switch (e.getStatus()) {
            case SUCCESSFULLY_LOADED -> plugin.setPackLoaded(e.getPlayer(), true);
            case DECLINED, FAILED_DOWNLOAD, FAILED_RELOAD, INVALID_URL, DISCARDED ->
                    plugin.setPackLoaded(e.getPlayer(), false);
            default -> { }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent e) {
        if (!plugin.getConfig().getBoolean("swap-key-casts", true)) return;
        Player p = e.getPlayer();
        Kit kit = plugin.kit(p);
        if (kit == null) return;
        PlayerData data = plugin.data(p);
        List<Integer> usable = plugin.formPowers(p, kit).stream()
                .filter(i -> !kit.powers.get(i).passive() && plugin.unlocked(p, kit, i)).toList();
        // With nothing unlocked, F swaps hands like normal.
        if (usable.isEmpty()) return;
        e.setCancelled(true);
        if (!usable.contains(data.selected)) data.selected = usable.get(0);
        if (p.isSneaking()) {
            data.selected = usable.get((usable.indexOf(data.selected) + 1) % usable.size());
            p.sendActionBar(Component.text("§bSelected: " + kit.powers.get(data.selected).name()));
        } else {
            plugin.cast(p, data.selected);
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Menu menu)) return;
        e.setCancelled(true);
        if (e.getRawSlot() >= 0 && e.getRawSlot() < e.getView().getTopInventory().getSize()) {
            int slot = e.getRawSlot();
            Util.after(plugin, 1, () -> menu.click(slot));
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Menu) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent e) {
        if (e.getDamager() instanceof AbstractArrow arrow && arrow.getShooter() instanceof Player
                && e.getEntity() instanceof LivingEntity victim
                && ((Artemis) plugin.kitById("artemis")).isMarked(victim)) {
            e.setDamage(e.getDamage() * 1.15);
        }
        if (!(e.getDamager() instanceof Player p) || Util.dealing) return;
        if (plugin.isStunned(p)) {
            e.setCancelled(true);
            return;
        }
        Kit kit = plugin.kit(p);
        if (kit != null && e.getEntity() instanceof LivingEntity victim
                && e.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK) {
            kit.onMelee(p, victim, e);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamaged(EntityDamageEvent e) {
        Entity entity = e.getEntity();
        if (!(entity instanceof Player p)) return;
        if (e.getCause() == EntityDamageEvent.DamageCause.FALL && plugin.hasNoFall(p)) {
            e.setCancelled(true);
            return;
        }
        Kit kit = plugin.kit(p);
        if (kit != null) kit.onHurt(p, e);
    }

    @EventHandler(ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (plugin.isStunned(p)) {
            e.setCancelled(true);
            return;
        }
        Kit kit = plugin.kit(p);
        if (kit != null) kit.onShoot(p, e);
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        if (!plugin.isStunned(e.getPlayer()) || !e.hasChangedPosition()) return;
        Location stay = e.getFrom().clone();
        stay.setY(Math.min(e.getFrom().getY(), e.getTo().getY())); // still allow falling
        stay.setYaw(e.getTo().getYaw());
        stay.setPitch(e.getTo().getPitch());
        e.setTo(stay);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (plugin.isStunned(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (((Anubis) plugin.kitById("anubis")).isTempSand(e.getBlock())) e.setCancelled(true);
    }

    /** Other players can't ride someone's Pegasus. */
    @EventHandler(ignoreCancelled = true)
    public void onRide(PlayerInteractEntityEvent e) {
        Entity clicked = e.getRightClicked();
        if (clicked.getScoreboardTags().contains("sa_steed")
                && !clicked.getScoreboardTags().contains("sa_owner_" + e.getPlayer().getUniqueId())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        Player victim = e.getEntity();
        Player killer = victim.getKiller();
        boolean pvp = killer != null && !killer.equals(victim);
        plugin.runCleanups(victim.getUniqueId());

        if (pvp) {
            Kit kit = plugin.kit(killer);
            if (kit != null) {
                PlayerData data = plugin.data(killer);
                if (data.score < plugin.maxScore(kit)) data.score++;
                kit.onKill(killer, victim);
                for (int i = 0; i < kit.powers.size(); i++) {
                    if (kit.powers.get(i).form() == 0 && plugin.killsFor(kit, i) == data.score) {
                        killer.sendMessage("§a§lUnlocked: " + kit.powers.get(i).name());
                    }
                }
            }
        }

        if (pvp || plugin.getConfig().getBoolean("lose-score-on-any-death", false)) {
            PlayerData data = plugin.data(victim);
            data.score--;
            if (data.score <= plugin.getConfig().getInt("ban-at-score", -3)) {
                data.banned = true;
                Util.after(plugin, 1, () -> victim.kick(
                        Component.text("You ran out of lives. Someone must revive you.")));
            }
        }
        plugin.save();
    }
}
