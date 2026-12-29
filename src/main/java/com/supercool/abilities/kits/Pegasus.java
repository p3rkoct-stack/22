package com.supercool.abilities.kits;

import com.supercool.abilities.Kit;
import com.supercool.abilities.SuperAbilities;
import com.supercool.abilities.Util;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Horse;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

public class Pegasus extends Kit {
    public Pegasus(SuperAbilities plugin) {
        super(plugin, "pegasus", "Pegasus", Material.FEATHER);
        power("Trusty Steed", 3, 90, Material.SADDLE, "A flying horse. Hold forward to fly where you look.");
        power("Whirlwind", 6, 180, Material.WIND_CHARGE, "A tornado that lifts and damages enemies.");
        power("Stampede Stomp", 12, 300, Material.IRON_BOOTS, "Repeated earthquake stomps.");
    }

    @Override
    public boolean use(Player p, int index) {
        if (index == 0) {
            summon(p);
            return true;
        }
        if (index == 1) {
            Util.sound(p.getLocation(), Sound.ENTITY_BREEZE_WIND_BURST, 0.6f);
            Util.repeat(plugin, p, 4, 25, i -> {
                Location c = p.getLocation();
                for (double y = 0; y < 5; y += 0.5) {
                    double r = 1 + y * 0.6;
                    double a = i * 0.9 + y * 2;
                    c.getWorld().spawnParticle(Particle.CLOUD,
                            c.clone().add(Math.cos(a) * r, y, Math.sin(a) * r), 2, 0.1, 0.1, 0.1, 0);
                }
                for (LivingEntity e : Util.enemies(p, c, 7)) {
                    Vector pull = c.toVector().subtract(e.getLocation().toVector()).setY(0);
                    if (pull.lengthSquared() < 0.01) pull = new Vector(1, 0, 0);
                    pull.normalize();
                    Vector spin = new Vector(-pull.getZ(), 0, pull.getX());
                    e.setVelocity(pull.multiply(0.25).add(spin.multiply(0.6)).setY(0.25));
                    if (i % 5 == 0) Util.hurt(p, e, dmg(1, 2));
                }
            }, null);
            return true;
        }
        if (index == 2) {
            Util.repeat(plugin, p, 10, 8, i -> {
                Location at = p.getLocation();
                at.getWorld().spawnParticle(Particle.BLOCK, at, 150, 4, 0.2, 4, Material.DIRT.createBlockData());
                Util.sound(at, Sound.ENTITY_RAVAGER_STEP, 0.5f);
                for (LivingEntity e : Util.enemies(p, at, 8)) {
                    Util.hurt(p, e, dmg(2, 3));
                    e.setVelocity(e.getVelocity().setY(0.35));
                    Util.effect(e, PotionEffectType.SLOWNESS, 1, 1);
                    Util.effect(e, PotionEffectType.NAUSEA, 4, 0);
                }
            }, null);
            return true;
        }
        return false;
    }

    private void summon(Player p) {
        plugin.runCleanup(p, "steed");
        Horse horse = p.getWorld().spawn(p.getLocation(), Horse.class, h -> {
            h.setTamed(true);
            h.setOwner(p);
            h.setAdult();
            h.setColor(Horse.Color.WHITE);
            h.setPersistent(false);
            h.setAware(false);
            h.addScoreboardTag("sa_steed");
            h.addScoreboardTag("sa_owner_" + p.getUniqueId());
            h.getAttribute(Attribute.MAX_HEALTH).setBaseValue(40);
            h.setHealth(40);
        });
        // No saddle on purpose: that lets the server steer it through the air.
        horse.addPassenger(p);
        plugin.addCleanup(p, "steed", () -> {
            horse.eject();
            horse.remove();
            plugin.noFall(p, 8);
        });
        int[] unridden = {0};
        Util.repeat(plugin, p, 1, 20 * 600, i -> {
            if (!horse.isValid()) return;
            if (!horse.getPassengers().contains(p)) {
                horse.setGravity(true);
                if (++unridden[0] == 600) plugin.runCleanup(p, "steed"); // 30 seconds
                return;
            }
            unridden[0] = 0;
            horse.setGravity(false);
            Vector move = new Vector();
            if (p.getCurrentInput().isForward()) move = p.getLocation().getDirection().multiply(0.65);
            if (p.getCurrentInput().isJump()) move.setY(0.45);
            horse.setRotation(p.getLocation().getYaw(), 0);
            horse.setVelocity(move);
            horse.setFallDistance(0);
            if (i % 4 == 0) {
                horse.getWorld().spawnParticle(Particle.CLOUD, horse.getLocation(), 4, 0.6, 0.1, 0.6, 0);
            }
        }, () -> {
            if (horse.isValid()) plugin.runCleanup(p, "steed");
        });
    }
}
