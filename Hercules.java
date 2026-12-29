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
import org.bukkit.util.Vector;

public class Hercules extends Kit {
    public Hercules(SuperAbilities plugin) {
        super(plugin, "hercules", "Hercules", Material.ANVIL);
        power("Hulk Rage", 3, 90, Material.RABBIT_FOOT, "Super leap with a damaging crater landing.");
        power("Earthbreaker Stride", 6, 120, Material.IRON_BOOTS, "For 10s every step shakes the ground.");
        power("Titan's Grasp", 15, 180, Material.LEAD, "Grab an enemy and hold them.");
    }

    @Override
    public boolean use(Player p, int index) {
        if (index == 0) {
            Vector v = p.getLocation().getDirection().multiply(1.4);
            v.setY(1.2);
            p.setVelocity(v);
            plugin.noFall(p, 8);
            Util.sound(p.getLocation(), Sound.ENTITY_RAVAGER_ROAR, 0.8f);
            boolean[] landed = {false};
            Util.repeat(plugin, p, 2, 60, i -> {
                if (i > 5 && !landed[0] && p.isOnGround()) {
                    landed[0] = true;
                    slam(p, 6, dmg(0, 10));
                }
            }, null);
            return true;
        }
        if (index == 1) {
            Location[] last = {p.getLocation()};
            Util.repeat(plugin, p, 10, 20, i -> {
                Location now = p.getLocation();
                if (now.getWorld().equals(last[0].getWorld()) && now.distanceSquared(last[0]) > 1) {
                    slam(p, 4, dmg(1, 3));
                }
                last[0] = now;
            }, null);
            return true;
        }
        if (index == 2) {
            LivingEntity t = Util.target(p, 6);
            if (t == null) return false;
            plugin.stun(t, 80);
            Util.sound(p.getLocation(), Sound.ENTITY_IRON_GOLEM_ATTACK, 0.6f);
            Util.repeat(plugin, p, 2, 40, i -> {
                if (t.isDead() || !t.getWorld().equals(p.getWorld())) return;
                Location hold = p.getEyeLocation().add(p.getLocation().getDirection().multiply(2.2));
                hold.setY(p.getLocation().getY() + 0.8);
                if (!hold.getBlock().isPassable()) return;
                hold.setYaw(t.getLocation().getYaw());
                hold.setPitch(t.getLocation().getPitch());
                t.teleport(hold);
                t.setFallDistance(0);
                if (i % 10 == 0) Util.hurt(p, t, dmg(2, 2));
            }, null);
            return true;
        }
        return false;
    }

    private void slam(Player p, double radius, double damage) {
        Location at = p.getLocation();
        com.supercool.abilities.Fx.impact(at, id);
        p.getWorld().spawnParticle(Particle.BLOCK, at, 120, radius / 2, 0.2, radius / 2,
                Material.DIRT.createBlockData());
        Util.ring(at, radius, Particle.CLOUD);
        Util.sound(at, Sound.ENTITY_GENERIC_EXPLODE, 0.5f);
        for (LivingEntity e : Util.enemies(p, at, radius)) {
            Util.hurt(p, e, damage);
            Util.knock(e, at, 0.8, 0.5);
            Util.effect(e, PotionEffectType.SLOWNESS, 2, 0);
        }
    }
}
