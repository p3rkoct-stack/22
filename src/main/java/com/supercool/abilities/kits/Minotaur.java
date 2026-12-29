package com.supercool.abilities.kits;

import com.supercool.abilities.Kit;
import com.supercool.abilities.SuperAbilities;
import com.supercool.abilities.Util;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class Minotaur extends Kit {
    private final Map<UUID, Long> rage = new HashMap<>();
    private final Map<UUID, Long> wrath = new HashMap<>();

    public Minotaur(SuperAbilities plugin) {
        super(plugin, "minotaur", "Minotaur", Material.GOAT_HORN);
        power("Bull Rush", 2, 120, Material.LEATHER_BOOTS, "Charge and knock back what you hit.");
        power("Rage Boost", 5, 90, Material.REDSTONE, "10s of harder hits that cause bleeding.");
        power("Maze King's Wrath", 20, 480, Material.NETHERITE_AXE, "6s: free Rush and Rage, slowing cracked trails.");
    }

    /** While Wrath is active, the other two powers have no cooldown. */
    public boolean isFree(Player p, int index) {
        return index < 2 && wrath.getOrDefault(p.getUniqueId(), 0L) > System.currentTimeMillis();
    }

    @Override
    public boolean use(Player p, int index) {
        if (index == 0) {
            rush(p);
            return true;
        }
        if (index == 1) {
            rage.put(p.getUniqueId(), System.currentTimeMillis() + 10_000);
            Util.sound(p.getLocation(), Sound.ENTITY_RAVAGER_ROAR, 1.2f);
            p.getWorld().spawnParticle(Particle.ANGRY_VILLAGER, p.getLocation().add(0, 1.5, 0), 12, 0.5, 0.5, 0.5);
            return true;
        }
        if (index == 2) {
            wrath.put(p.getUniqueId(), System.currentTimeMillis() + 6_000);
            plugin.resetCooldown(p, this, 0);
            plugin.resetCooldown(p, this, 1);
            Util.sound(p.getLocation(), Sound.ENTITY_WITHER_SPAWN, 1.4f);
            Util.repeat(plugin, p, 3, 40, i -> {
                Location at = p.getLocation();
                // Each patch of cracked earth lasts 3 seconds.
                Util.repeat(plugin, p, 10, 6, j -> {
                    at.getWorld().spawnParticle(Particle.BLOCK, at, 8, 0.5, 0.05, 0.5,
                            Material.CRACKED_DEEPSLATE_BRICKS.createBlockData());
                    for (LivingEntity e : Util.enemies(p, at, 1.5)) {
                        Util.effect(e, PotionEffectType.SLOWNESS, 2, 1);
                    }
                }, null);
            }, null);
            return true;
        }
        return false;
    }

    private void rush(Player p) {
        Vector dir = p.getLocation().getDirection().setY(0);
        if (dir.lengthSquared() < 0.01) return;
        dir.normalize();
        Util.sound(p.getLocation(), Sound.ENTITY_RAVAGER_ATTACK, 0.8f);
        boolean[] stopped = {false};
        Util.repeat(plugin, p, 1, 20, i -> {
            if (stopped[0]) return;
            Location ahead = p.getLocation().add(dir);
            List<LivingEntity> hit = Util.enemies(p, ahead, 1.6);
            boolean wall = !ahead.clone().add(0, 1, 0).getBlock().isPassable();
            if (wall || !hit.isEmpty()) {
                stopped[0] = true;
                p.setVelocity(new Vector());
                for (LivingEntity e : hit) {
                    Util.hurt(p, e, dmg(0, 8));
                    com.supercool.abilities.Fx.impact(e.getLocation(), id);
                    Util.knock(e, p.getLocation(), 1.6, 0.5);
                    Util.after(plugin, 10, () -> plugin.stun(e, 20));
                }
                return;
            }
            p.setVelocity(dir.clone().multiply(1.1).setY(-0.1));
            p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation(), 4, 0.2, 0.1, 0.2, 0);
        }, null);
    }

    @Override
    public void onMelee(Player p, LivingEntity victim, EntityDamageByEntityEvent e) {
        if (rage.getOrDefault(p.getUniqueId(), 0L) < System.currentTimeMillis()) return;
        e.setDamage(e.getDamage() * 1.35);
        Util.repeat(plugin, p, 20, 4, i -> {
            if (i > 0 && !victim.isDead()) Util.hurt(p, victim, dmg(1, 1));
        }, null);
    }
}
