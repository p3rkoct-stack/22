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
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class Artemis extends Kit {
    private final Map<UUID, Long> marked = new HashMap<>();
    private final Map<UUID, Long> hunting = new HashMap<>();

    public Artemis(SuperAbilities plugin) {
        super(plugin, "artemis", "Artemis", Material.BOW);
        power("Piercing Moonlight", 3, 90, Material.SPECTRAL_ARROW, "A lunar arrow that pierces and marks enemies.");
        power("Aspect of the Hunt", 8, 300, Material.BONE, "8s of speed, night vision, tracking and faster arrows.");
    }

    /** Marked enemies take 15% more arrow damage. */
    public boolean isMarked(LivingEntity e) {
        return marked.getOrDefault(e.getUniqueId(), 0L) > System.currentTimeMillis();
    }

    @Override
    public boolean use(Player p, int index) {
        if (index == 0) {
            Location point = p.getEyeLocation();
            Vector step = point.getDirection().multiply(0.5);
            Set<LivingEntity> hit = new HashSet<>();
            for (int i = 0; i < 80; i++) {
                point.add(step);
                if (!point.getBlock().isPassable()) break;
                p.getWorld().spawnParticle(Particle.END_ROD, point, 1, 0.05, 0.05, 0.05, 0.005);
                hit.addAll(Util.enemies(p, point.clone().subtract(0, 1, 0), 1.2));
            }
            Util.sound(p.getLocation(), Sound.ENTITY_ARROW_SHOOT, 1.6f);
            for (LivingEntity e : hit) {
                Util.hurt(p, e, dmg(0, 8));
                marked.put(e.getUniqueId(), System.currentTimeMillis() + 5_000);
                Util.effect(e, PotionEffectType.GLOWING, 5, 0);
            }
            if (hit.size() >= 3) Util.effect(p, PotionEffectType.SPEED, 5, 1);
            return true;
        }
        if (index == 1) {
            hunting.put(p.getUniqueId(), System.currentTimeMillis() + 8_000);
            Util.effect(p, PotionEffectType.SPEED, 8, 1);
            Util.effect(p, PotionEffectType.NIGHT_VISION, 8, 0);
            Util.sound(p.getLocation(), Sound.ENTITY_WOLF_GROWL, 1f);
            // Footstep trails that only Artemis can see.
            Util.repeat(plugin, p, 4, 40, i -> {
                for (LivingEntity e : Util.enemies(p, p.getLocation(), 30)) {
                    p.spawnParticle(Particle.HAPPY_VILLAGER, e.getLocation().add(0, 0.1, 0), 3, 0.2, 0, 0.2);
                }
            }, null);
            return true;
        }
        return false;
    }

    @Override
    public void onShoot(Player p, EntityShootBowEvent e) {
        if (hunting.getOrDefault(p.getUniqueId(), 0L) > System.currentTimeMillis()) {
            e.getProjectile().setVelocity(e.getProjectile().getVelocity().multiply(1.3));
        }
    }
}
