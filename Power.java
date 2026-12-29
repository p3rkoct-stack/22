package com.supercool.abilities;

import org.bukkit.Material;

/** One power inside an ability. form 1 is only used by Anubis' hidden set. */
public record Power(String name, String description, int kills, int cooldown,
                    boolean passive, Material icon, int form) {
}
