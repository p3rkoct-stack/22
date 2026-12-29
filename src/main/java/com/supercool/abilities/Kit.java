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
