package com.supercool.abilities.kits;

import com.supercool.abilities.Kit;
import com.supercool.abilities.SuperAbilities;
import com.supercool.abilities.Util;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Set;

public class Cyclops extends Kit {
    public Cyclops(SuperAbilities plugin) {
        super(plugin, "cyclops", "Cyclops", Material.ENDER_EYE);
        passive("Thick Hide", 3, 0, Material.SHIELD, "Take 30% less damage from arrows and tridents.");
        power("Boulder Toss", 10, 120, Material.COBBLESTONE, "Throw an exploding boulder.");
        power("Monocle Blast", 20, 180, Material.SPYGLASS, "Charge 2s, then fire a piercing laser.");
    }

    @Override
    public void onHurt(Player p, EntityDamageEvent e) {
        if (has(p, 0) && e instanceof EntityDamageByEntityEvent by && by.getDamager() instanceof Projectile) {
            e.setDamage(e.getDamage() * 0.7);
        }
    }

    @Override
    public boolean use(Player p, int index) {
        if (index == 1) {
            boulder(p);
            return true;
        }
        if (index == 2) {
            Util.sound(p.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 0.6f);
            Util.repeat(plugin, p, 4, 10, i -> p.getWorld().spawnParticle(Particle.END_ROD,
                    p.getEyeLocation().add(p.getEyeLocation().getDirection()), 5, 0.2, 0.2, 0.2, 0.02), () -> {
                if (p.isOnline() && !p.isDead()) laser(p);
            });
            return true;
        }
        return false;
    }

    private void boulder(Player p) {
        Location at = p.getEyeLocation().add(p.getEyeLocation().getDirection());
        Vector velocity = p.getEyeLocation().getDirection().multiply(1.2);
        BlockDisplay rock = at.getWorld().spawn(at, BlockDisplay.class, d -> {
            d.setBlock(Material.COBBLESTONE.createBlockData());
            d.setPersistent(false);
        });
        Util.sound(at, Sound.ENTITY_IRON_GOLEM_ATTACK, 0.5f);
        boolean[] done = {false};
        Util.repeat(plugin, p, 1, 80, i -> {
            if (done[0]) return;
            Location next = rock.getLocation().add(velocity);
            velocity.setY(velocity.getY() - 0.04);
            if (!next.getBlock().isPassable() || !Util.enemies(p, next, 1.5).isEmpty()) {
                done[0] = true;
                rock.remove();
                com.supercool.abilities.Fx.impact(next, id);
                next.getWorld().spawnParticle(Particle.EXPLOSION_EMITTER, next, 1);
                Util.sound(next, Sound.ENTITY_GENERIC_EXPLODE, 0.8f);
                for (LivingEntity e : Util.enemies(p, next, 4)) {
                    Util.hurt(p, e, dmg(1, 10));
                    Util.knock(e, next, 1.0, 0.5);
                }
                return;
            }
            rock.teleport(next);
        }, rock::remove);
    }

    private void laser(Player p) {
        Location eye = p.getEyeLocation();
        Vector step = eye.getDirection().multiply(0.5);
        Location point = eye.clone();
        Set<LivingEntity> hit = new HashSet<>();
        for (int i = 0; i < 60; i++) {
            point.add(step);
            if (!point.getBlock().isPassable()) break;
            p.getWorld().spawnParticle(Particle.END_ROD, point, 1, 0, 0, 0, 0);
            hit.addAll(Util.enemies(p, point.clone().subtract(0, 1, 0), 1.2));
        }
        Util.sound(eye, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.4f);
        for (LivingEntity e : hit) {
            Util.pierce(p, e, dmg(2, 10));
            e.setFireTicks(60);
        }
    }
}
