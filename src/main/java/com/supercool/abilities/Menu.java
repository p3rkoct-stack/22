package com.supercool.abilities;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The chest GUI. */
public class Menu implements InventoryHolder {
    private final SuperAbilities plugin;
    private final boolean admin;
    private final Map<Integer, Runnable> clicks = new HashMap<>();
    private Inventory inventory;

    private Menu(SuperAbilities plugin, boolean admin) {
        this.plugin = plugin;
        this.admin = admin;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void click(int slot) {
        Runnable action = clicks.get(slot);
        if (action != null) action.run();
    }

    public static void open(SuperAbilities plugin, Player p) {
        Kit kit = plugin.kit(p);
        if (kit == null) {
            p.sendMessage("§cYou don't have an ability yet.");
            return;
        }
        Menu menu = new Menu(plugin, false);
        menu.inventory = Bukkit.createInventory(menu, 27,
                title(plugin, p, "\ue000\uf803\ue001", "Your Ability: " + kit.name));
        PlayerData data = plugin.data(p);

        menu.inventory.setItem(4, icon(plugin, p, kit.id, item(kit.icon, "§6§l" + kit.name,
                List.of("§7Kill score: §f" + data.score,
                        "§7F = use power, Sneak + F = switch"))));

        List<Integer> shown = plugin.formPowers(p, kit);
        int[] slots = {11, 13, 15};
        for (int n = 0; n < shown.size() && n < slots.length; n++) {
            int index = shown.get(n);
            Power power = kit.powers.get(index);
            boolean open = plugin.unlocked(p, kit, index);
            boolean secret = !open && plugin.getConfig().getBoolean("hide-locked-powers", true);
            List<String> lore = new ArrayList<>();
            if (!secret) lore.add("§7" + power.description());
            if (!open) {
                lore.add("§cLocked: needs " + plugin.killsFor(kit, index) + " kills");
            } else {
                long left = plugin.cooldownLeft(p, kit, index);
                lore.add(left > 0 ? "§eReady in " + left + "s" : "§aReady");
                if (power.passive()) lore.add("§8Passive (always on)");
                else lore.add(data.selected == index ? "§b▶ Selected" : "§7Click to select");
            }
            Material icon = open ? power.icon() : Material.GRAY_DYE;
            String title = secret ? "§8???" : (open ? "§a" : "§c") + power.name();
            ItemStack button = item(icon, title, lore);
            menu.inventory.setItem(slots[n], open ? button : icon(plugin, p, "locked", button));
            if (open && !power.passive()) {
                menu.clicks.put(slots[n], () -> {
                    data.selected = index;
                    plugin.save();
                    open(plugin, p);
                });
            }
        }

        if (data.cursedUnlocked && kit.id.equals("anubis")) {
            menu.inventory.setItem(22, item(Material.WITHER_ROSE, "§5Change form",
                    List.of("§7Switch between sand and shadow.")));
            menu.clicks.put(22, () -> {
                plugin.switchForm(p);
                open(plugin, p);
            });
        }
        p.openInventory(menu.inventory);
    }

    /** Admin test menu: click any ability to take it. */
    public static void openAdmin(SuperAbilities plugin, Player p) {
        Menu menu = new Menu(plugin, true);
        menu.inventory = Bukkit.createInventory(menu, 27,
                title(plugin, p, "\ue002\uf803\ue003", "Admin: pick an ability"));
        int[] slots = {1, 2, 3, 5, 6, 7, 10, 11, 12, 14, 15, 16};
        int next = 0;
        for (Kit kit : plugin.kits()) {
            int slot = slots[next++];
            List<String> lore = new ArrayList<>();
            for (Power power : kit.powers) lore.add("§7- " + power.name());
            menu.inventory.setItem(slot, icon(plugin, p, kit.id, item(kit.icon, "§6" + kit.name, lore)));
            menu.clicks.put(slot, () -> {
                plugin.setKit(p, kit);
                open(plugin, p);
            });
        }
        p.openInventory(menu.inventory);
    }

    /** With the pack, the title draws the custom background behind the items. */
    private static Component title(SuperAbilities plugin, Player p, String background, String text) {
        if (!plugin.hasPack(p)) return Component.text(text);
        // shift left, draw the picture, shift back to where the title starts
        Component picture = Component.text("\uf801" + background + "\uf802")
                .font(Key.key("superabilities", "gui")).color(NamedTextColor.WHITE);
        return Component.empty().append(picture).append(Component.text(text, NamedTextColor.GOLD));
    }

    private static ItemStack icon(SuperAbilities plugin, Player p, String name, ItemStack stack) {
        if (!plugin.hasPack(p)) return stack;
        ItemMeta meta = stack.getItemMeta();
        meta.setItemModel(new NamespacedKey(plugin, name));
        stack.setItemMeta(meta);
        return stack;
    }

    @SuppressWarnings("deprecation")
    private static ItemStack item(Material material, String name, List<String> lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(lore);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        stack.setItemMeta(meta);
        return stack;
    }
}
