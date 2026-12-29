package com.supercool.abilities.kits;

import com.supercool.abilities.Kit;
import com.supercool.abilities.SuperAbilities;
import com.supercool.abilities.Util;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

public class Werewolf extends Kit {
    public Werewolf(SuperAbilities plugin) {
        super(plugin, "werewolf", "Werewolf", Material.BONE);
        power("Claw Frenzy", 2, 90, Material.FLINT, "A burst of 5 quick slashes.");
        power("Howl of Terror", 8, 60, Material.GOAT_HORN, "Slow, weaken and disorient nearby enemies.");
        passive("Blood Hunt", 15, 0, Material.REDSTONE, "Sense weak players and run faster toward them.");
    }

    @Override
    public void tick(Player p) {
        if (!has(p, 2)) return;
        for (LivingEntity e : Util.enemies(p, p.getLocation(), 30)) {
            if (!(e instanceof Player prey)) continue;
            if (prey.getHealth() > prey.getAttribute(Attribute.MAX_HEALTH).getValue() * 0.4) continue;
            p.spawnParticle(Particle.DAMAGE_INDICATOR, prey.getLocation().add(0, 2.3, 0), 3, 0.1, 0.1, 0.1, 0);
            Util.effect(p, PotionEffectType.SPEED, 1.5, 0);
        }
    }

    @Override
    public boolean use(Player p, int index) {
        if (index == 0) {
            if (Util.target(p, 4) == null) return false;
            Util.repeat(plugin, p, 4, 5, i -> {
                LivingEntity t = Util.target(p, 4);
                if (t == null) return;
                p.swingMainHand();
                p.getWorld().spawnParticle(Particle.SWEEP_ATTACK, t.getLocation().add(0, 1, 0), 1);
                Util.sound(t.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.4f);
                Util.hurt(p, t, dmg(0, 3));
            }, null);
            return true;
        }
        if (index == 1) {
            Util.sound(p.getLocation(), Sound.ENTITY_WOLF_HOWL, 0.7f);
            Util.ring(p.getLocation(), 8, Particle.SOUL);
            for (LivingEntity e : Util.enemies(p, p.getLocation(), 8)) {
                Util.effect(e, PotionEffectType.SLOWNESS, 4, 0);
                Util.effect(e, PotionEffectType.WEAKNESS, 4, 0);
                Util.effect(e, PotionEffectType.NAUSEA, 5, 0);
            }
            return true;
        }
        return false;
    }
}
