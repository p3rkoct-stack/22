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

import java.util.concurrent.ThreadLocalRandom;

public class Atlas extends Kit {
    public Atlas(SuperAbilities plugin) {
        super(plugin, "atlas", "Atlas", Material.LODESTONE);
        power("Seismic Slam", 2, 180, Material.STONE, "A shockwave that damages and knocks back.");
        power("Earthen Skin", 8, 120, Material.IRON_CHESTPLATE, "7s of Resistance and bonus hearts.");
        power("Titan's Wrath", 15, 120, Material.MAGMA_BLOCK, "Meteors fall where you look.");
    }

    @Override
    public boolean use(Player p, int index) {
        if (index == 0) {
            Location at = p.getLocation();
            Util.sound(at, Sound.ENTITY_GENERIC_EXPLODE, 0.5f);
            Util.repeat(plugin, p, 2, 4, i -> Util.ring(at, 2 + i * 2, Particle.CLOUD), null);
            for (LivingEntity e : Util.enemies(p, at, 8)) {
                Util.hurt(p, e, dmg(0, 9));
                Util.knock(e, at, 1.3, 0.6);
            }
            return true;
        }
        if (index == 1) {
            Util.effect(p, PotionEffectType.RESISTANCE, 7, 1);
            Util.effect(p, PotionEffectType.ABSORPTION, 7, 1);
            Util.sound(p.getLocation(), Sound.BLOCK_ANVIL_PLACE, 0.5f);
            return true;
        }
        if (index == 2) {
            RayTraceResult looking = p.rayTraceBlocks(30);
            if (looking == null) return false;
            Location center = looking.getHitPosition().toLocation(p.getWorld());
            Util.repeat(plugin, p, 8, 8, i -> meteor(p, center.clone().add(
                    ThreadLocalRandom.current().nextDouble(-4, 4), 0,
                    ThreadLocalRandom.current().nextDouble(-4, 4))), null);
            return true;
        }
        return false;
    }

    private void meteor(Player p, Location ground) {
        Util.repeat(plugin, p, 1, 10, i -> ground.getWorld().spawnParticle(Particle.LAVA,
                ground.clone().add(0, 10 - i, 0), 6, 0.2, 0.2, 0.2), () -> {
            ground.getWorld().spawnParticle(Particle.EXPLOSION_EMITTER, ground, 1);
            com.supercool.abilities.Fx.impact(ground, id);
        Util.sound(ground, Sound.ENTITY_GENERIC_EXPLODE, 0.8f);
            for (LivingEntity e : Util.enemies(p, ground, 3.5)) {
                Util.hurt(p, e, dmg(2, 7));
                e.setFireTicks(60);
            }
        });
    }
}
