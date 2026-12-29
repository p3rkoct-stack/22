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

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class Ares extends Kit {
    private final Map<UUID, Integer> stacks = new HashMap<>();
    private final Map<UUID, Long> frenzyEnd = new HashMap<>();

    public Ares(SuperAbilities plugin) {
        super(plugin, "ares", "Ares", Material.IRON_SWORD);
        passive("Warrior's Frenzy", 1, 0, Material.BLAZE_POWDER, "Kills give speed for 15s, stacking 3 times.");
        power("Battle Roar", 5, 120, Material.GOAT_HORN, "Knock back and weaken nearby enemies.");
        passive("Berserker's Will", 12, 60, Material.NETHERITE_CHESTPLATE, "Below 25% health: Resistance and Strength II.");
    }

    @Override
    public void onKill(Player killer, Player victim) {
        if (!has(killer, 0)) return;
        UUID id = killer.getUniqueId();
        boolean active = frenzyEnd.getOrDefault(id, 0L) > System.currentTimeMillis();
        int level = Math.min(3, (active ? stacks.getOrDefault(id, 0) : 0) + 1);
        stacks.put(id, level);
        frenzyEnd.put(id, System.currentTimeMillis() + 15_000);
        com.supercool.abilities.Fx.cast(killer, this.id, 0);
        Util.effect(killer, PotionEffectType.SPEED, 15, level - 1);
        Util.effect(killer, PotionEffectType.HASTE, 15, level - 1);
    }

    @Override
    public void tick(Player p) {
        if (frenzyEnd.getOrDefault(p.getUniqueId(), 0L) > System.currentTimeMillis()) {
            p.getWorld().spawnParticle(Particle.FLAME, p.getLocation().add(0, 1, 0), 4, 0.3, 0.6, 0.3, 0.01);
        }
        double max = p.getAttribute(Attribute.MAX_HEALTH).getValue();
        if (has(p, 2) && p.getHealth() < max * 0.25 && plugin.ready(p, this, 2)) {
            plugin.startCooldown(p, this, 2);
        com.supercool.abilities.Fx.cast(p, id, 2);
            p.removePotionEffect(PotionEffectType.SLOWNESS);
            p.removePotionEffect(PotionEffectType.WEAKNESS);
            p.removePotionEffect(PotionEffectType.POISON);
            p.removePotionEffect(PotionEffectType.WITHER);
            p.removePotionEffect(PotionEffectType.BLINDNESS);
            Util.effect(p, PotionEffectType.RESISTANCE, 10, 0);
            Util.effect(p, PotionEffectType.STRENGTH, 10, 1);
            Util.sound(p.getLocation(), Sound.ENTITY_RAVAGER_ROAR, 1.5f);
            p.sendMessage("§cBerserker's Will awakens!");
        }
    }

    @Override
    public boolean use(Player p, int index) {
        if (index != 1) return false;
        Util.sound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1.3f);
        Util.ring(p.getLocation(), 6, Particle.CRIT);
        for (LivingEntity e : Util.enemies(p, p.getLocation(), 6)) {
            Util.knock(e, p.getLocation(), 1.2, 0.4);
            Util.effect(e, PotionEffectType.WEAKNESS, 3, 0);
            Util.effect(e, PotionEffectType.SLOWNESS, 3, 0);
        }
        return true;
    }
}
