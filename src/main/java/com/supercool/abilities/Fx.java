package com.supercool.abilities;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** Themed particles and sounds. A "look" is a Particle, a Color (dust) or a Material (block pieces). */
public final class Fx {
    private static SuperAbilities plugin;

    private Fx() {}

    static void init(SuperAbilities owner) {
        plugin = owner;
    }

    private static void dot(Location at, Object look, int count, double spread, double speed) {
        if (look instanceof Color c) {
            at.getWorld().spawnParticle(Particle.DUST, at, count, spread, spread, spread,
                    new Particle.DustOptions(c, 1.6f));
        } else if (look instanceof Material m) {
            at.getWorld().spawnParticle(Particle.BLOCK, at, count, spread, spread, spread, m.createBlockData());
        } else {
            at.getWorld().spawnParticle((Particle) look, at, count, spread, spread, spread, speed);
        }
    }

    private static void later(int ticks, Runnable task) {
        Util.after(plugin, Math.max(1, ticks), task);
    }

    private static void play(Location at, int delay, Sound sound, float pitch) {
        later(delay, () -> at.getWorld().playSound(at, sound, 1.2f, pitch));
    }

    /** A shockwave that grows outward along the ground. */
    private static void wave(Location at, Object look, double radius) {
        for (int step = 1; step <= 6; step++) {
            double r = radius * step / 6;
            later(step * 2, () -> {
                for (int i = 0; i < 28; i++) {
                    double a = Math.PI * 2 * i / 28;
                    dot(at.clone().add(Math.cos(a) * r, 0.2, Math.sin(a) * r), look, 2, 0.1, 0);
                }
            });
        }
    }

    /** Two strands twisting upward. */
    private static void spiral(Location at, Object look, double radius, double height) {
        for (int i = 0; i < 30; i++) {
            double a = i * 0.5, y = height * i / 30;
            later(1 + i / 3, () -> {
                for (int side : new int[]{1, -1}) {
                    dot(at.clone().add(Math.cos(a) * radius * side, y, Math.sin(a) * radius * side), look, 2, 0.05, 0);
                }
            });
        }
    }

    /** A straight streak in the direction the player is looking. */
    private static void beam(Player p, Object look, double length) {
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection();
        for (double d = 1.5; d <= length; d += 0.5) {
            Location point = eye.clone().add(dir.clone().multiply(d));
            if (!point.getBlock().isPassable()) break;
            dot(point, look, 2, 0.08, 0);
        }
    }

    private static void burst(Location at, Object look, int count, double spread) {
        dot(at.clone().add(0, 1, 0), look, count, spread, 0.08);
    }

    /** Played when a power starts. */
    public static void cast(Player p, String kit, int index) {
        Location at = p.getLocation();
        switch (kit + ":" + index) {
            case "hercules:0" -> { wave(at, Particle.DUST_PLUME, 3); burst(at, Particle.GUST, 6, 0.8);
                play(at, 1, Sound.ENTITY_ENDER_DRAGON_FLAP, 0.6f); play(at, 4, Sound.ITEM_TRIDENT_THUNDER, 1.4f); }
            case "hercules:1" -> { wave(at, Material.DIRT, 4); burst(at, Material.STONE, 40, 1);
                play(at, 1, Sound.BLOCK_DEEPSLATE_BREAK, 0.5f); play(at, 5, Sound.ENTITY_WARDEN_HEARTBEAT, 0.7f); }
            case "hercules:2" -> { spiral(at, Color.fromRGB(214, 172, 104), 1.2, 2.5); burst(at, Particle.CRIT, 30, 0.6);
                play(at, 1, Sound.BLOCK_CHAIN_PLACE, 0.6f); play(at, 4, Sound.ENTITY_RAVAGER_ROAR, 0.6f); }
            case "phoenix:0" -> { beam(p, Particle.SMALL_FLAME, 7); burst(at, Particle.LAVA, 14, 0.5);
                play(at, 1, Sound.ITEM_FIRECHARGE_USE, 0.7f); play(at, 3, Sound.ENTITY_BLAZE_SHOOT, 1.3f); }
            case "phoenix:1" -> { spiral(at, Particle.FLAME, 1.4, 4); wave(at, Particle.LAVA, 3);
                play(at, 1, Sound.ENTITY_PHANTOM_SWOOP, 0.8f); play(at, 6, Sound.ENTITY_ENDER_DRAGON_FLAP, 1.2f); }
            case "phoenix:2" -> { spiral(at, Particle.TOTEM_OF_UNDYING, 1.2, 4); wave(at, Particle.SOUL_FIRE_FLAME, 6);
                play(at, 1, Sound.ITEM_TOTEM_USE, 1f); play(at, 12, Sound.ENTITY_BLAZE_AMBIENT, 0.6f); }
            case "cyclops:0" -> { burst(at, Material.COBBLESTONE, 16, 0.6); play(at, 1, Sound.ITEM_SHIELD_BLOCK, 0.6f); }
            case "cyclops:1" -> { burst(at, Material.COBBLESTONE, 40, 0.8); wave(at, Particle.DUST_PLUME, 2);
                play(at, 1, Sound.BLOCK_STONE_BREAK, 0.5f); play(at, 3, Sound.ENTITY_IRON_GOLEM_ATTACK, 0.5f); }
            case "cyclops:2" -> { spiral(at, Particle.ELECTRIC_SPARK, 0.8, 2.2);
                play(at, 1, Sound.BLOCK_BEACON_ACTIVATE, 1.4f); play(at, 25, Sound.ENTITY_GUARDIAN_ATTACK, 1.6f);
                later(40, () -> { if (p.isOnline() && !p.isDead()) beam(p, Color.RED, 30); }); }
            case "minotaur:0" -> { burst(at, Particle.LARGE_SMOKE, 20, 0.4); wave(at, Material.DIRT, 2);
                play(at, 1, Sound.ENTITY_HORSE_ANGRY, 0.5f); play(at, 4, Sound.ENTITY_RAVAGER_STEP, 0.7f); }
            case "minotaur:1" -> { spiral(at, Color.fromRGB(190, 20, 20), 0.9, 2.4); burst(at, Particle.ANGRY_VILLAGER, 10, 0.5);
                play(at, 1, Sound.ENTITY_WARDEN_HEARTBEAT, 1.2f); play(at, 8, Sound.ENTITY_WARDEN_HEARTBEAT, 1.4f); }
            case "minotaur:2" -> { wave(at, Material.CRACKED_DEEPSLATE_BRICKS, 5); spiral(at, Color.fromRGB(120, 0, 0), 1.5, 3);
                play(at, 1, Sound.ENTITY_WITHER_SPAWN, 1.5f); play(at, 6, Sound.ENTITY_RAVAGER_ROAR, 0.5f); }
            case "ares:0" -> { spiral(at, Particle.FLAME, 0.8, 2.2); play(at, 1, Sound.ITEM_TRIDENT_RETURN, 0.7f); }
            case "ares:1" -> { wave(at, Color.fromRGB(200, 30, 20), 6); wave(at, Particle.SWEEP_ATTACK, 4);
                play(at, 1, Sound.ITEM_GOAT_HORN_SOUND_0, 0.9f); play(at, 6, Sound.ITEM_SHIELD_BLOCK, 0.5f); }
            case "ares:2" -> { spiral(at, Color.fromRGB(255, 70, 20), 1.2, 3); burst(at, Particle.LAVA, 20, 0.6);
                play(at, 1, Sound.BLOCK_ANVIL_LAND, 0.6f); play(at, 5, Sound.ENTITY_ENDER_DRAGON_GROWL, 1.5f); }
            case "kraken:0" -> { wave(at, Particle.SQUID_INK, 6); wave(at, Particle.SPLASH, 5); burst(at, Particle.GLOW_SQUID_INK, 30, 2);
                play(at, 1, Sound.ENTITY_DOLPHIN_SPLASH, 0.5f); play(at, 5, Sound.ENTITY_GENERIC_EXPLODE, 0.6f); }
            case "kraken:1" -> { burst(at, Particle.BUBBLE_POP, 60, 1.5); wave(at, Particle.FALLING_WATER, 3);
                play(at, 1, Sound.AMBIENT_UNDERWATER_ENTER, 0.6f); play(at, 8, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 0.5f); }
            case "kraken:2" -> { beam(p, Particle.NAUTILUS, 20); spiral(at, Color.fromRGB(20, 120, 90), 1.3, 2.5);
                play(at, 1, Sound.ENTITY_ELDER_GUARDIAN_CURSE, 1.4f); play(at, 6, Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_INSIDE, 0.6f); }
            case "artemis:0" -> { wave(at, Particle.END_ROD, 2); beam(p, Color.fromRGB(190, 210, 255), 30);
                play(at, 1, Sound.ITEM_CROSSBOW_SHOOT, 1.4f); play(at, 2, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.6f); }
            case "artemis:1" -> { spiral(at, Particle.GLOW, 1, 2.5); burst(at, Particle.HAPPY_VILLAGER, 24, 0.8);
                play(at, 1, Sound.ENTITY_WOLF_HOWL, 1.4f); play(at, 10, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f); }
            case "medusa:0" -> { burst(at, Material.STONE, 10, 0.4); play(at, 1, Sound.BLOCK_STONE_BREAK, 0.6f); }
            case "medusa:1" -> { spiral(at, Color.fromRGB(80, 170, 50), 0.9, 2.6); burst(at, Particle.ITEM_SLIME, 30, 0.7);
                play(at, 1, Sound.ENTITY_SPIDER_AMBIENT, 1.6f); play(at, 7, Sound.ENTITY_CREEPER_PRIMED, 1.8f); }
            case "medusa:2" -> { wave(at, Material.STONE, 6); wave(at, Color.fromRGB(80, 170, 50), 6); burst(at, Particle.WITCH, 40, 1);
                play(at, 1, Sound.ENTITY_ELDER_GUARDIAN_CURSE, 1.6f); play(at, 8, Sound.BLOCK_DEEPSLATE_BREAK, 0.5f); }
            case "werewolf:0" -> { burst(at, Particle.SWEEP_ATTACK, 5, 0.8); burst(at, Particle.DAMAGE_INDICATOR, 8, 0.6);
                play(at, 1, Sound.ENTITY_WOLF_GROWL, 0.7f); }
            case "werewolf:1" -> { wave(at, Particle.SOUL, 8); wave(at, Particle.SCULK_SOUL, 6); spiral(at, Particle.ASH, 1, 3);
                play(at, 1, Sound.ENTITY_WOLF_HOWL, 0.5f); play(at, 9, Sound.ENTITY_WOLF_HOWL, 0.8f); }
            case "atlas:0" -> { wave(at, Material.STONE, 8); wave(at, Particle.DUST_PLUME, 6); burst(at, Particle.EXPLOSION, 4, 1.5);
                play(at, 1, Sound.BLOCK_ANVIL_LAND, 0.5f); play(at, 4, Sound.ENTITY_WARDEN_SONIC_BOOM, 0.5f); }
            case "atlas:1" -> { spiral(at, Material.DEEPSLATE, 0.9, 2.2); burst(at, Particle.WAX_ON, 30, 0.6);
                play(at, 1, Sound.ENTITY_IRON_GOLEM_REPAIR, 0.6f); play(at, 6, Sound.BLOCK_DEEPSLATE_BREAK, 0.6f); }
            case "atlas:2" -> { beam(p, Color.ORANGE, 30); spiral(at, Particle.LAVA, 1.2, 3);
                play(at, 1, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.5f); play(at, 8, Sound.ITEM_FIRECHARGE_USE, 0.5f); }
            case "pegasus:0" -> { spiral(at, Particle.END_ROD, 1.4, 3); wave(at, Particle.CLOUD, 3);
                play(at, 1, Sound.ENTITY_HORSE_GALLOP, 1.2f); play(at, 5, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.2f); }
            case "pegasus:1" -> { spiral(at, Particle.SMALL_GUST, 2.5, 5); wave(at, Particle.CLOUD, 7);
                play(at, 1, Sound.ENTITY_BREEZE_WIND_BURST, 0.5f); play(at, 12, Sound.ITEM_ELYTRA_FLYING, 1.3f); }
            case "pegasus:2" -> { wave(at, Material.DIRT, 8); burst(at, Particle.DUST_PLUME, 40, 2);
                play(at, 1, Sound.ENTITY_HORSE_ANGRY, 0.7f); play(at, 5, Sound.ENTITY_GENERIC_EXPLODE, 0.5f); }
            case "anubis:0" -> { wave(at, Material.SAND, 7); spiral(at, Material.SANDSTONE, 3, 4);
                play(at, 1, Sound.ENTITY_HUSK_AMBIENT, 0.5f); play(at, 6, Sound.BLOCK_SAND_BREAK, 0.5f); }
            case "anubis:1" -> { spiral(at, Material.SAND, 1.2, 2.5); spiral(at, Color.fromRGB(230, 190, 90), 1.6, 2.5);
                play(at, 1, Sound.BLOCK_BEACON_ACTIVATE, 0.6f); play(at, 8, Sound.BLOCK_SAND_BREAK, 0.7f); }
            case "anubis:2" -> { beam(p, Color.fromRGB(60, 0, 80), 15); burst(at, Particle.WITCH, 25, 0.5);
                play(at, 1, Sound.BLOCK_CHAIN_PLACE, 0.5f); play(at, 4, Sound.ENTITY_WITHER_SHOOT, 0.6f); }
            case "anubis:3" -> { wave(at, Material.SOUL_SAND, 3); burst(at, Particle.SOUL, 30, 1.5);
                play(at, 1, Sound.BLOCK_SOUL_SAND_BREAK, 0.5f); play(at, 5, Sound.ENTITY_HUSK_AMBIENT, 0.6f); }
            case "anubis:4" -> { wave(at, Color.BLACK, 8); spiral(at, Particle.SOUL_FIRE_FLAME, 2.5, 5);
                play(at, 1, Sound.ENTITY_WITHER_SPAWN, 0.5f); play(at, 10, Sound.ENTITY_ENDER_DRAGON_GROWL, 0.5f); }
            default -> { }
        }
    }

    /** Extra debris and boom where something big lands. */
    public static void impact(Location at, String kit) {
        Object look = switch (kit) {
            case "phoenix" -> Particle.LAVA;
            case "cyclops" -> Material.COBBLESTONE;
            case "atlas" -> Material.MAGMA_BLOCK;
            case "minotaur" -> Particle.LARGE_SMOKE;
            default -> Material.DIRT;
        };
        burst(at, look, 50, 1.2);
        burst(at, Particle.CAMPFIRE_COSY_SMOKE, 8, 0.8);
        wave(at, Particle.DUST_PLUME, 4);
        play(at, 2, Sound.BLOCK_DEEPSLATE_BREAK, 0.5f);
    }

    /** Shown on each enemy a power damages. */
    static void hit(Player source, LivingEntity target) {
        Kit kit = plugin.kit(source);
        if (kit == null) return;
        Object look = switch (kit.id) {
            case "phoenix" -> Particle.FLAME;
            case "kraken" -> Particle.SPLASH;
            case "medusa" -> Color.fromRGB(80, 170, 50);
            case "artemis" -> Particle.END_ROD;
            case "pegasus" -> Particle.SMALL_GUST;
            case "anubis" -> Color.fromRGB(60, 0, 80);
            case "minotaur", "werewolf", "ares" -> Particle.DAMAGE_INDICATOR;
            case "cyclops" -> Particle.ELECTRIC_SPARK;
            default -> Particle.ENCHANTED_HIT;
        };
        burst(target.getLocation(), look, 12, 0.3);
        target.getWorld().playSound(target.getLocation(), Sound.ENTITY_PLAYER_ATTACK_STRONG, 0.8f, 0.8f);
    }
}
