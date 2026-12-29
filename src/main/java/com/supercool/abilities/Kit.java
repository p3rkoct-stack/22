package com.supercool.abilities;

import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityShootBowEvent;

import java.util.ArrayList;
import java.util.List;

/** Base class for the 12 abilities. */
public abstract class Kit {
    protected final SuperAbilities plugin;
    public final String id;
    public final String name;
    public final Material icon;
    public final List<Power> powers = new ArrayList<>();

    protected Kit(SuperAbilities plugin, String id, String name, Material icon) {
        this.plugin = plugin;
        this.id = id;
        this.name = name;
        this.icon = icon;
    }

    protected void power(String name, int kills, int cooldown, Material icon, String description) {
        powers.add(new Power(name, description, kills, cooldown, false, icon, 0));
    }

    protected void passive(String name, int kills, int cooldown, Material icon, String description) {
        powers.add(new Power(name, description, kills, cooldown, true, icon, 0));
    }

    /** Scales one hit by the damage an admin set for this power. */
    protected double dmg(int index, double amount) {
        double base = baseDamage(index);
        return base <= 0 ? amount : amount * plugin.damageFor(this, index) / base;
    }

    /** The built-in damage of one hit, or 0 for powers that don't deal damage. */
    public double baseDamage(int index) {
        double[] values = switch (id) {
            case "hercules" -> new double[]{10, 3, 2};
            case "phoenix" -> new double[]{6, 10, 8};
            case "cyclops" -> new double[]{0, 10, 10};
            case "minotaur" -> new double[]{8, 1, 0};
            case "artemis" -> new double[]{8, 0};
            case "kraken" -> new double[]{10, 14, 3};
            case "medusa" -> new double[]{0, 2, 0};
            case "werewolf" -> new double[]{3, 0, 0};
            case "atlas" -> new double[]{9, 0, 7};
            case "pegasus" -> new double[]{0, 2, 3};
            case "anubis" -> new double[]{0, 0, 7, 2, 3};
            default -> new double[0];
        };
        return index < values.length ? values[index] : 0;
    }

    protected boolean has(Player p, int index) {
        return plugin.unlocked(p, this, index);
    }

    /** Use an active power. Return false if nothing happened, so no cooldown is charged. */
    public abstract boolean use(Player p, int index);

    /** Runs twice a second for everyone who has this ability. */
    public void tick(Player p) {}

    public void onMelee(Player p, LivingEntity victim, EntityDamageByEntityEvent e) {}

    public void onHurt(Player p, EntityDamageEvent e) {}

    public void onKill(Player killer, Player victim) {}

    public void onShoot(Player p, EntityShootBowEvent e) {}
}
