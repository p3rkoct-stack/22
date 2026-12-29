package com.supercool.abilities.kits;

import com.supercool.abilities.Kit;
import com.supercool.abilities.PlayerData;
import com.supercool.abilities.Power;
import com.supercool.abilities.SuperAbilities;
import com.supercool.abilities.Util;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class Anubis extends Kit {
    private static final int SECRET_KILLS = 20;

    private record Storm(Location center, double radius, long end) {
        boolean contains(Location l) {
            return System.currentTimeMillis() < end && l.getWorld().equals(center.getWorld())
                    && l.distanceSquared(center) <= radius * radius;
        }
    }

    private final Map<UUID, Storm> storms = new HashMap<>();     // sand prison and black storm
    private final Map<UUID, Storm> ghost = new HashMap<>();      // black storm only
    private final Map<UUID, Long> sandCloud = new HashMap<>();
    private final Map<Block, Long> tempSand = new HashMap<>();

    public Anubis(SuperAbilities plugin) {
        super(plugin, "anubis", "Anubis", Material.SAND);
        power("Anubis' Wrath", 3, 120, Material.SANDSTONE, "Trap enemies in a sandstorm. Kills inside heal you.");
        power("Sand Cloud", 6, 240, Material.SAND, "90s of power, speed and walking on water.");
        hidden("Shadow Chain", 120, Material.IRON_BARS, "Pull an enemy to you and silence them.");
        hidden("Cursed Sand", 120, Material.SOUL_SAND, "A 5x5 patch that hurts and slows.");
        hidden("Death Storm", 600, Material.WITHER_SKELETON_SKULL, "Black storm. You become nearly untouchable.");
    }

    private void hidden(String name, int cooldown, Material icon, String description) {
        powers.add(new Power(name, description, 0, cooldown, false, icon, 1));
    }

    @Override
    public void onKill(Player killer, Player victim) {
        Storm storm = storms.get(killer.getUniqueId());
        if (storm != null && storm.contains(victim.getLocation())) {
            double max = killer.getAttribute(Attribute.MAX_HEALTH).getValue();
            killer.setHealth(Math.min(max, killer.getHealth() + 8));
        }
        PlayerData data = plugin.data(killer);
        if (data.cursedUnlocked) return;
        Material below = killer.getLocation().getBlock().getRelative(BlockFace.DOWN).getType();
        boolean onSand = below.name().endsWith("SAND")
                || sandCloud.getOrDefault(killer.getUniqueId(), 0L) > System.currentTimeMillis();
        if (!onSand) return;
        data.sandKills++;
        if (data.sandKills == 1) killer.sendMessage("§e§oThe desert drinks the blood...");
        if (data.sandKills == 10) killer.sendMessage("§e§oSomething stirs beneath the dunes. Keep feeding it.");
        if (data.sandKills >= SECRET_KILLS) {
            data.cursedUnlocked = true;
            killer.sendMessage("§5§lThe god of death answers. Open /abilities to change form.");
        }
    }

    @Override
    public void onMelee(Player p, LivingEntity victim, EntityDamageByEntityEvent e) {
        if (p.getHealth() < victim.getHealth()) e.setDamage(e.getDamage() * 1.10);
    }

    /** During Death Storm only "bright" players (Phoenix) can hurt Anubis. */
    @Override
    public void onHurt(Player p, EntityDamageEvent e) {
        Storm storm = ghost.get(p.getUniqueId());
        if (storm == null || !storm.contains(p.getLocation())) return;
        if (!(e instanceof EntityDamageByEntityEvent by) || !(by.getDamager() instanceof Player attacker)) return;
        Kit kit = plugin.kit(attacker);
        if (kit == null || !kit.id.equals("phoenix")) e.setCancelled(true);
    }

    @Override
    public boolean use(Player p, int index) {
        return switch (index) {
            case 0 -> prison(p);
            case 1 -> cloud(p);
            case 2 -> chain(p);
            case 3 -> cursedSand(p);
            case 4 -> deathStorm(p);
            default -> false;
        };
    }

    private boolean prison(Player p) {
        Location center = p.getLocation();
        List<LivingEntity> trapped = Util.enemies(p, center, 7);
        if (trapped.isEmpty()) return false;
        storms.put(p.getUniqueId(), new Storm(center, 7, System.currentTimeMillis() + 10_000));
        Util.sound(center, Sound.ITEM_ELYTRA_FLYING, 0.5f);
        Util.repeat(plugin, p, 2, 100, i -> {
            for (int k = 0; k < 40; k++) {
                double a = Math.PI * 2 * k / 40 + i * 0.1;
                center.getWorld().spawnParticle(Particle.BLOCK,
                        center.clone().add(Math.cos(a) * 7, (k % 5) * 0.7, Math.sin(a) * 7), 2,
                        Material.SAND.createBlockData());
            }
            for (LivingEntity t : trapped) {
                if (t.isDead() || !t.getWorld().equals(center.getWorld())) continue;
                if (t.getLocation().distanceSquared(center) > 42) {
                    Vector back = center.toVector().subtract(t.getLocation().toVector()).normalize();
                    t.setVelocity(back.multiply(0.6).setY(0.2));
                }
            }
        }, null);
        return true;
    }

    private boolean cloud(Player p) {
        sandCloud.put(p.getUniqueId(), System.currentTimeMillis() + 90_000);
        Util.effect(p, PotionEffectType.STRENGTH, 90, 0);
        Util.effect(p, PotionEffectType.SPEED, 90, 1);
        Util.sound(p.getLocation(), Sound.BLOCK_SAND_BREAK, 0.5f);
        Util.repeat(plugin, p, 2, 900, i -> {
            p.getWorld().spawnParticle(Particle.BLOCK, p.getLocation().add(0, 0.5, 0), 6, 0.4, 0.4, 0.4,
                    Material.SAND.createBlockData());
            if (p.isSneaking()) return; // sneak to sink
            Block feet = p.getLocation().subtract(0, 0.6, 0).getBlock();
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    Block b = feet.getRelative(x, 0, z);
                    if (b.getType() == Material.WATER && b.getRelative(BlockFace.UP).getType().isAir()) {
                        b.setType(Material.SANDSTONE, false);
                        tempSand.put(b, System.currentTimeMillis() + 2_000);
                    } else if (tempSand.containsKey(b)) {
                        tempSand.put(b, System.currentTimeMillis() + 2_000);
                    }
                }
            }
        }, null);
        return true;
    }

    /** Puts the water back. Pass true to restore everything, for example on shutdown. */
    public void restoreSand(boolean all) {
        long now = System.currentTimeMillis();
        tempSand.entrySet().removeIf(entry -> {
            if (!all && entry.getValue() > now) return false;
            if (entry.getKey().getType() == Material.SANDSTONE) entry.getKey().setType(Material.WATER);
            return true;
        });
    }

    public boolean isTempSand(Block b) {
        return tempSand.containsKey(b);
    }

    private boolean chain(Player p) {
        LivingEntity t = Util.target(p, 15);
        if (t == null) return false;
        Location from = p.getEyeLocation();
        Vector line = t.getLocation().add(0, 1, 0).toVector().subtract(from.toVector());
        for (double d = 0; d < 1; d += 0.05) {
            p.getWorld().spawnParticle(Particle.SQUID_INK, from.clone().add(line.clone().multiply(d)), 1, 0, 0, 0, 0);
        }
        Util.hurt(p, t, dmg(2, 7));
        Vector pull = p.getLocation().toVector().subtract(t.getLocation().toVector()).normalize();
        t.setVelocity(pull.multiply(1.5).setY(0.4));
        if (t instanceof Player victim) plugin.silence(victim, 2);
        Util.sound(from, Sound.BLOCK_CHAIN_BREAK, 0.5f);
        return true;
    }

    private boolean cursedSand(Player p) {
        Location c = p.getLocation();
        Util.repeat(plugin, p, 10, 12, i -> {
            c.getWorld().spawnParticle(Particle.DUST, c.clone().add(0, 0.2, 0), 60, 1.2, 0.1, 1.2,
                    new Particle.DustOptions(Color.BLACK, 1.5f));
            for (LivingEntity e : Util.enemies(p, c, 4)) {
                if (Math.abs(e.getLocation().getX() - c.getX()) > 2.5
                        || Math.abs(e.getLocation().getZ() - c.getZ()) > 2.5) continue;
                Util.effect(e, PotionEffectType.SLOWNESS, 1, 1);
                Util.effect(e, PotionEffectType.GLOWING, 1, 0);
                plugin.weakenArmor(e, 20);
                if (i % 2 == 0) Util.hurt(p, e, dmg(3, 2));
            }
        }, null);
        return true;
    }

    private boolean deathStorm(Player p) {
        Location c = p.getLocation();
        Storm storm = new Storm(c, 8, System.currentTimeMillis() + 6_000);
        storms.put(p.getUniqueId(), storm);
        ghost.put(p.getUniqueId(), storm);
        Util.sound(c, Sound.ENTITY_WITHER_AMBIENT, 0.5f);
        Util.repeat(plugin, p, 10, 12, i -> {
            c.getWorld().spawnParticle(Particle.DUST, c.clone().add(0, 1.5, 0), 250, 4, 1.5, 4,
                    new Particle.DustOptions(Color.BLACK, 2f));
            for (LivingEntity e : Util.enemies(p, c, 8)) {
                Util.effect(e, PotionEffectType.SLOWNESS, 1.5, 1);
                Util.effect(e, PotionEffectType.BLINDNESS, 1.5, 0);
                if (i % 2 == 0) Util.hurt(p, e, dmg(4, 3));
            }
        }, null);
        return true;
    }
}
