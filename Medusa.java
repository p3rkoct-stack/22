package com.supercool.abilities.kits;

import com.supercool.abilities.Kit;
import com.supercool.abilities.SuperAbilities;
import com.supercool.abilities.Util;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class Medusa extends Kit {
    private final Map<UUID, UUID> gazeTarget = new HashMap<>();
    private final Map<UUID, Integer> gazeTicks = new HashMap<>();

    public Medusa(SuperAbilities plugin) {
        super(plugin, "medusa", "Medusa", Material.SPIDER_EYE);
        passive("Stonecold", 2, 180, Material.STONE, "Stare at an enemy for 2s to petrify them.");
        power("Serpent Hair", 8, 150, Material.FERMENTED_SPIDER_EYE, "10s of snakes biting anyone close.");
        power("Curse of the Gorgon", 15, 480, Material.CHISELED_STONE_BRICKS, "8s weakening aura. Eye contact turns to stone.");
    }

    @Override
    public void tick(Player p) {
        if (!has(p, 0) || !plugin.ready(p, this, 0)) return;
        UUID id = p.getUniqueId();
        LivingEntity t = Util.target(p, 8);
        if (t == null) {
            gazeTarget.remove(id);
            return;
        }
        if (!t.getUniqueId().equals(gazeTarget.get(id))) {
            gazeTarget.put(id, t.getUniqueId());
            gazeTicks.put(id, 0);
            return;
        }
        int held = gazeTicks.merge(id, 1, Integer::sum);
        dust(t);
        if (held >= 4) { // tick() runs twice a second
            plugin.startCooldown(p, this, 0);
            gazeTarget.remove(id);
            Util.effect(t, PotionEffectType.SLOWNESS, 4, 3);
            petrify(t, 40);
            com.supercool.abilities.Fx.cast(p, this.id, 0);
        }
    }

    private void dust(LivingEntity t) {
        t.getWorld().spawnParticle(Particle.BLOCK, t.getLocation().add(0, 1, 0), 15, 0.3, 0.6, 0.3,
                Material.STONE.createBlockData());
    }

    private void petrify(LivingEntity t, int ticks) {
        plugin.stun(t, ticks);
        dust(t);
        Util.sound(t.getLocation(), Sound.BLOCK_STONE_PLACE, 0.6f);
    }

    @Override
    public boolean use(Player p, int index) {
        if (index == 1) {
            Util.sound(p.getLocation(), Sound.ENTITY_SILVERFISH_AMBIENT, 0.6f);
            Util.repeat(plugin, p, 10, 20, i -> {
                p.getWorld().spawnParticle(Particle.ITEM_SLIME, p.getEyeLocation().add(0, 0.4, 0), 8, 0.4, 0.2, 0.4);
                for (LivingEntity e : Util.enemies(p, p.getLocation(), 3)) {
                    Util.hurt(p, e, dmg(1, 2));
                    Util.knock(e, p.getLocation(), 0.7, 0.3);
                    Util.effect(e, PotionEffectType.POISON, 3, 0);
                }
            }, null);
            return true;
        }
        if (index == 2) {
            Set<UUID> stoned = new HashSet<>();
            Util.sound(p.getLocation(), Sound.ENTITY_ELDER_GUARDIAN_CURSE, 1.2f);
            Util.repeat(plugin, p, 5, 32, i -> {
                Util.ring(p.getLocation(), 6, Particle.SMOKE);
                for (LivingEntity e : Util.enemies(p, p.getLocation(), 6)) {
                    Util.effect(e, PotionEffectType.SLOWNESS, 1.5, 1);
                    Util.effect(e, PotionEffectType.WEAKNESS, 1.5, 0);
                    if (!stoned.contains(e.getUniqueId()) && lookingAt(e, p) && lookingAt(p, e)) {
                        stoned.add(e.getUniqueId());
                        petrify(e, 80);
                    }
                }
            }, null);
            return true;
        }
        return false;
    }

    private boolean lookingAt(LivingEntity from, LivingEntity to) {
        Vector line = to.getEyeLocation().toVector().subtract(from.getEyeLocation().toVector());
        if (line.lengthSquared() < 0.01) return true;
        return from.getEyeLocation().getDirection().dot(line.normalize()) > 0.92 && from.hasLineOfSight(to);
    }
}
