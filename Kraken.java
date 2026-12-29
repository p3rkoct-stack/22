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
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public class Kraken extends Kit {
    public Kraken(SuperAbilities plugin) {
        super(plugin, "kraken", "Kraken", Material.HEART_OF_THE_SEA);
        power("Tentacle Smash", 6, 360, Material.INK_SAC, "Giant tentacles slam the ground around you.");
        power("Tidal Wave", 15, 480, Material.WATER_BUCKET, "A wave that rushes forward.");
        power("Tentacle Grasp", 20, 600, Material.KELP, "Root and drain enemies where you look.");
    }

    @Override
    public boolean use(Player p, int index) {
        if (index == 0) {
            Location at = p.getLocation();
            for (int i = 0; i < 6; i++) {
                double a = Math.PI * 2 * i / 6;
                tentacle(at.clone().add(Math.cos(a) * 4, 0, Math.sin(a) * 4));
            }
            Util.sound(at, Sound.ENTITY_ELDER_GUARDIAN_CURSE, 0.8f);
            for (LivingEntity e : Util.enemies(p, at, 6)) {
                Util.hurt(p, e, dmg(0, 10));
                Util.knock(e, at, 1.0, 0.4);
                Util.effect(e, PotionEffectType.SLOWNESS, 3, 1);
                if (ThreadLocalRandom.current().nextDouble() < 0.3) Util.after(plugin, 10, () -> plugin.stun(e, 20));
            }
            return true;
        }
        if (index == 1) {
            wave(p);
            return true;
        }
        if (index == 2) {
            RayTraceResult looking = p.rayTraceBlocks(20);
            if (looking == null) return false;
            Location center = looking.getHitPosition().toLocation(p.getWorld());
            List<LivingEntity> caught = Util.enemies(p, center, 5);
            if (caught.isEmpty()) return false;
            for (LivingEntity e : caught) {
                plugin.stun(e, 60);
                Util.effect(e, PotionEffectType.SLOWNESS, 5, 1);
            }
            Util.repeat(plugin, p, 20, 3, i -> {
                for (LivingEntity e : caught) {
                    if (e.isDead()) continue;
                    tentacle(e.getLocation());
                    Util.hurt(p, e, dmg(2, 3 + i));
                }
            }, null);
            return true;
        }
        return false;
    }

    private void tentacle(Location base) {
        for (double y = 0; y < 3; y += 0.25) {
            base.getWorld().spawnParticle(Particle.SQUID_INK,
                    base.clone().add(Math.sin(y * 2) * 0.4, y, Math.cos(y * 2) * 0.4), 3, 0.05, 0.05, 0.05, 0);
        }
    }

    private void wave(Player p) {
        Vector dir = p.getLocation().getDirection().setY(0);
        if (dir.lengthSquared() < 0.01) return;
        dir.normalize();
        Vector side = new Vector(-dir.getZ(), 0, dir.getX());
        Location start = p.getLocation();
        Set<LivingEntity> hit = new HashSet<>();
        Util.sound(start, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 0.5f);
        Util.repeat(plugin, p, 2, 18, i -> {
            Location front = start.clone().add(dir.clone().multiply(i + 2));
            for (double w = -3; w <= 3; w += 0.75) {
                Location point = front.clone().add(side.clone().multiply(w));
                point.getWorld().spawnParticle(Particle.SPLASH, point.clone().add(0, 1, 0), 15, 0.3, 0.8, 0.3);
                point.getWorld().spawnParticle(Particle.FALLING_WATER, point.clone().add(0, 2, 0), 4, 0.3, 0.3, 0.3);
            }
            for (LivingEntity e : Util.enemies(p, front, 3.5)) {
                if (!hit.add(e)) continue;
                Util.hurt(p, e, dmg(1, 14));
                e.setVelocity(dir.clone().multiply(1.8).setY(0.5));
                Util.effect(e, PotionEffectType.SLOWNESS, front.getBlock().isLiquid() ? 6 : 2, 1);
            }
        }, null);
    }
}
