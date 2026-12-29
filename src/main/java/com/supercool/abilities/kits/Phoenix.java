package com.supercool.abilities.kits;

import com.supercool.abilities.Kit;
import com.supercool.abilities.SuperAbilities;
import com.supercool.abilities.Util;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

public class Phoenix extends Kit {
    public Phoenix(SuperAbilities plugin) {
        super(plugin, "phoenix", "Phoenix", Material.BLAZE_POWDER);
        power("Blast", 2, 30, Material.FIRE_CHARGE, "Permanent fire resistance and a cone of fire.");
        power("EmberStorm Flight", 8, 180, Material.FEATHER, "Fly as a flaming bird, then explode on landing.");
        passive("Ashen Rebirth", 15, 600, Material.TOTEM_OF_UNDYING, "Survive death and return stronger.");
    }

    @Override
    public void tick(Player p) {
        if (has(p, 0)) Util.effect(p, PotionEffectType.FIRE_RESISTANCE, 3, 0);
    }

    @Override
    public boolean use(Player p, int index) {
        if (index == 0) {
            Location eye = p.getEyeLocation();
            Vector dir = eye.getDirection();
            for (double d = 1; d <= 7; d += 0.5) {
                p.getWorld().spawnParticle(Particle.FLAME, eye.clone().add(dir.clone().multiply(d)),
                        12, d * 0.12, d * 0.08, d * 0.12, 0.02);
            }
            Util.sound(eye, Sound.ENTITY_BLAZE_SHOOT, 0.8f);
            for (LivingEntity e : Util.enemies(p, p.getLocation(), 8)) {
                Vector to = e.getLocation().toVector().subtract(p.getLocation().toVector());
                if (to.lengthSquared() > 0 && to.normalize().dot(dir) > 0.6) {
                    Util.hurt(p, e, dmg(0, 6));
                    e.setFireTicks(100);
                }
            }
            return true;
        }
        if (index == 1) {
            boolean couldFly = p.getAllowFlight();
            p.setAllowFlight(true);
            p.setFlying(true);
            p.setVelocity(new Vector(0, 0.8, 0));
            Util.effect(p, PotionEffectType.INVISIBILITY, 8, 0);
            plugin.addCleanup(p, "flight", () -> {
                if (p.getGameMode() != GameMode.CREATIVE && p.getGameMode() != GameMode.SPECTATOR) {
                    p.setFlying(false);
                    p.setAllowFlight(couldFly);
                }
                p.removePotionEffect(PotionEffectType.INVISIBILITY);
                plugin.noFall(p, 10);
            });
            Util.repeat(plugin, p, 2, 80, i -> bird(p, i), () -> {
                plugin.runCleanup(p, "flight");
                if (!p.isOnline() || p.isDead()) return;
                explode(p, 8, dmg(1, 10));
            });
            return true;
        }
        return false;
    }

    private void bird(Player p, int frame) {
        Location base = p.getLocation().add(0, 1, 0);
        Vector forward = base.getDirection().setY(0);
        if (forward.lengthSquared() < 0.01) forward = new Vector(1, 0, 0);
        forward.normalize();
        Vector side = new Vector(-forward.getZ(), 0, forward.getX());
        double flap = Math.sin(frame * 0.6) * 0.8;
        for (double w = 0.3; w <= 2.6; w += 0.35) {
            for (int s : new int[]{-1, 1}) {
                Location point = base.clone().add(side.clone().multiply(w * s)).add(0, flap * w / 2.6, 0);
                p.getWorld().spawnParticle(Particle.FLAME, point, 2, 0.05, 0.05, 0.05, 0.005);
            }
        }
        p.getWorld().spawnParticle(Particle.FLAME,
                base.clone().subtract(forward.clone().multiply(1.2)), 6, 0.2, 0.2, 0.2, 0.02);
    }

    private void explode(Player p, double radius, double damage) {
        Location at = p.getLocation();
        com.supercool.abilities.Fx.impact(at, id);
        p.getWorld().spawnParticle(Particle.EXPLOSION_EMITTER, at, 3, 2, 1, 2, 0);
        p.getWorld().spawnParticle(Particle.FLAME, at, 300, 3, 1, 3, 0.15);
        Util.sound(at, Sound.ENTITY_GENERIC_EXPLODE, 0.6f);
        for (LivingEntity e : Util.enemies(p, at, radius)) {
            Util.hurt(p, e, damage);
            e.setFireTicks(120);
            Util.knock(e, at, 1.4, 0.6);
        }
    }

    @Override
    public void onHurt(Player p, EntityDamageEvent e) {
        if (!has(p, 2) || e.getFinalDamage() < p.getHealth()) return;
        if (e.getCause() == EntityDamageEvent.DamageCause.VOID
                || e.getCause() == EntityDamageEvent.DamageCause.KILL) return;
        if (!plugin.ready(p, this, 2)) return;
        e.setCancelled(true);
        plugin.startCooldown(p, this, 2);
        p.setHealth(p.getAttribute(Attribute.MAX_HEALTH).getValue());
        explode(p, 7, dmg(2, 8));
        com.supercool.abilities.Fx.cast(p, id, 2);
        Util.effect(p, PotionEffectType.STRENGTH, 20, 0);
        Util.effect(p, PotionEffectType.RESISTANCE, 5, 1);
        // Pick up a trait of the killer.
        if (e instanceof EntityDamageByEntityEvent by && by.getDamager() instanceof Player killer) {
            Kit kit = plugin.kit(killer);
            PotionEffectType trait = switch (kit == null ? "" : kit.id) {
                case "hercules", "atlas" -> PotionEffectType.ABSORPTION;
                case "kraken" -> PotionEffectType.DOLPHINS_GRACE;
                case "artemis" -> PotionEffectType.NIGHT_VISION;
                case "pegasus" -> PotionEffectType.JUMP_BOOST;
                default -> PotionEffectType.SPEED;
            };
            Util.effect(p, trait, 30, 1);
        }
        p.sendMessage("§6You rise from the ashes!");
    }
}
