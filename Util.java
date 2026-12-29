package com.supercool.abilities;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.Team;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

public final class Util {
    /** True while a power is dealing damage, so melee bonuses don't trigger on it. */
    public static boolean dealing = false;

    private Util() {}

    public static boolean isEnemy(Player p, Entity e) {
        if (!(e instanceof LivingEntity) || e instanceof ArmorStand || e.equals(p) || e.isDead()) return false;
        if (e.getScoreboardTags().contains("sa_owner_" + p.getUniqueId())) return false;
        if (e instanceof Player other) {
            if (other.getGameMode() == GameMode.CREATIVE || other.getGameMode() == GameMode.SPECTATOR) return false;
            // Players on the same /team are never hurt by powers.
            Team team = p.getScoreboard().getEntryTeam(p.getName());
            if (team != null && team.hasEntry(other.getName())) return false;
        }
        return true;
    }

    public static List<LivingEntity> enemies(Player p, Location center, double radius) {
        List<LivingEntity> result = new ArrayList<>();
        for (Entity e : center.getWorld().getNearbyEntities(center, radius, radius, radius)) {
            if (isEnemy(p, e) && e.getLocation().distanceSquared(center) <= radius * radius) {
                result.add((LivingEntity) e);
            }
        }
        return result;
    }

    /** The enemy the player is looking at, or null. Walls block it. */
    public static LivingEntity target(Player p, double range) {
        RayTraceResult hit = p.getWorld().rayTraceEntities(p.getEyeLocation(),
                p.getEyeLocation().getDirection(), range, 0.6, e -> isEnemy(p, e));
        if (hit == null || !(hit.getHitEntity() instanceof LivingEntity le)) return null;
        return p.hasLineOfSight(le) ? le : null;
    }

    public static void hurt(Player source, LivingEntity target, double amount) {
        boolean before = dealing;
        dealing = true;
        try {
            target.setNoDamageTicks(0);
            Fx.hit(source, target);
            if (amount > 0) target.damage(amount, source);
        } finally {
            dealing = before;
        }
    }

    /** Damage that goes through shields and armor. */
    public static void pierce(Player source, LivingEntity target, double amount) {
        boolean before = dealing;
        dealing = true;
        try {
            target.setNoDamageTicks(0);
            Fx.hit(source, target);
            target.damage(amount, DamageSource.builder(DamageType.INDIRECT_MAGIC)
                    .withCausingEntity(source).withDirectEntity(source).build());
        } finally {
            dealing = before;
        }
    }

    public static void effect(LivingEntity e, PotionEffectType type, double seconds, int amplifier) {
        e.addPotionEffect(new PotionEffect(type, (int) (seconds * 20), amplifier, false, true, true));
    }

    public static void knock(Entity target, Location from, double strength, double up) {
        Vector v = target.getLocation().toVector().subtract(from.toVector()).setY(0);
        if (v.lengthSquared() < 0.01) v = new Vector(1, 0, 0);
        target.setVelocity(v.normalize().multiply(strength).setY(up));
    }

    public static void ring(Location center, double radius, Particle particle) {
        for (int i = 0; i < 32; i++) {
            double a = Math.PI * 2 * i / 32;
            center.getWorld().spawnParticle(particle,
                    center.clone().add(Math.cos(a) * radius, 0.2, Math.sin(a) * radius), 2, 0.1, 0.1, 0.1, 0);
        }
    }

    public static void sound(Location at, Sound sound, float pitch) {
        at.getWorld().playSound(at, sound, 1.5f, pitch);
    }

    public static void after(SuperAbilities plugin, long ticks, Runnable task) {
        plugin.getServer().getScheduler().runTaskLater(plugin, task, ticks);
    }

    /** Runs step(i) every `period` ticks, `times` times. Stops if the player leaves or dies. */
    public static void repeat(SuperAbilities plugin, Player p, int period, int times, IntConsumer step, Runnable done) {
        new BukkitRunnable() {
            int i = 0;

            @Override
            public void run() {
                if (i >= times || !p.isOnline() || p.isDead()) {
                    cancel();
                    if (done != null) done.run();
                    return;
                }
                step.accept(i++);
            }
        }.runTaskTimer(plugin, 0, period);
    }
}
