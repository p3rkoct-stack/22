package com.supercool.abilities;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The chest GUI: a list on the left, details on the right. With the resource pack, the whole picture and
 * its text are drawn in the inventory title. Without it, it is a plain chest with item tooltips.
 */
@SuppressWarnings("deprecation") // text titles, so each animation frame can change them
public class Menu implements InventoryHolder {
    private static final int FRAMES = 8;
    /** Text tops inside the picture. Must match LINES in tools/make_pack.py. */
    private static final int[] LINES = {10, 27, 38, 45, 63, 70, 81, 82, 94, 99, 106, 117, 118};
    private static final int[] ROWS = {27, 45, 63, 81, 99, 117};
    private static final int[] DETAILS = {70, 82, 94, 106, 118};
    private static final List<String> EMBLEMS = List.of("hercules", "phoenix", "cyclops", "minotaur", "ares",
            "kraken", "artemis", "medusa", "werewolf", "atlas", "pegasus", "anubis");

    private static final String TITLE = hex("e8c484"), BRIGHT = hex("eece8c"), PLAIN = hex("e4d6bc"),
            MUTED = hex("a08a6e"), GOOD = hex("96b26e"), BAD = hex("c45c42"), GOLD = hex("e2b85c");

    private final SuperAbilities plugin;
    private final Player p;
    private final boolean admin;
    private final boolean pack;
    private final Map<Integer, Runnable> clicks = new HashMap<>();
    private final StringBuilder text = new StringBuilder();
    private Inventory inventory;
    private Kit editing; // set while an admin is tuning one ability
    private boolean shift;
    private int focus = 0; // 0 = the ability itself, 1-3 = a power row
    private String finished = "";
    private boolean sliding = false;

    private Menu(SuperAbilities plugin, Player p, boolean admin) {
        this.plugin = plugin;
        this.p = p;
        this.admin = admin;
        this.pack = plugin.hasPack(p);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void click(int slot, boolean shiftClick) {
        shift = shiftClick;
        Runnable action = clicks.get(slot);
        if (action != null && !sliding) action.run();
    }

    public static void open(SuperAbilities plugin, Player p) {
        if (plugin.kit(p) == null) {
            p.sendMessage("§cYou don't have an ability yet.");
            return;
        }
        new Menu(plugin, p, false).show();
    }

    /** Admin test menu: click any ability to take it. */
    public static void openAdmin(SuperAbilities plugin, Player p) {
        new Menu(plugin, p, true).show();
    }

    private void show() {
        String plain = editing != null ? "Edit: " + editing.name
                : admin ? "Admin: pick an ability" : "Your Ability: " + plugin.kit(p).name;
        inventory = Bukkit.createInventory(this, 54, pack ? picture(0) : plain);
        render();
        if (!pack) {
            p.openInventory(inventory);
            return;
        }
        // hold the items back until the menu has finished sliding
        ItemStack[] items = inventory.getContents();
        inventory.clear();
        sliding = true;
        p.openInventory(inventory);
        p.playSound(p.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1f, 0.8f);
        new BukkitRunnable() {
            int frame = 1;

            @Override
            public void run() {
                if (!p.isOnline() || p.getOpenInventory().getTopInventory().getHolder() != Menu.this) {
                    cancel();
                    return;
                }
                if (frame < FRAMES) {
                    p.getOpenInventory().setTitle(picture(frame++));
                    return;
                }
                cancel();
                inventory.setContents(items);
                sliding = false;
                p.getOpenInventory().setTitle(finished);
            }
        }.runTaskTimer(plugin, 1, 1);
    }

    /** Draws again after a click, without sliding. */
    private void refresh() {
        render();
        if (pack) p.getOpenInventory().setTitle(finished);
    }

    /** The background for one animation frame, starting and ending at the title's own position. */
    private String picture(int frame) {
        if (admin && editing == null) return "§f\uF801" + (char) (0xE020 + frame) + "\uF805";
        return "§f\uF801" + (char) (0xE000 + frame * 2) + "\uF803" + (char) (0xE001 + frame * 2) + "\uF804";
    }

    private void render() {
        inventory.clear();
        clicks.clear();
        text.setLength(0);
        if (editing != null) renderEditor();
        else if (admin) renderAdmin();
        else renderAbility();
        finished = picture(FRAMES - 1) + text;
    }

    private void renderAdmin() {
        write(8, 10, TITLE, "PICK AN ABILITY");
        int next = 0;
        for (Kit kit : plugin.kits()) {
            int row = next % 6, column = next < 6 ? 0 : 4;
            next++;
            List<String> lore = new ArrayList<>();
            for (Power power : kit.powers) lore.add("§7- " + power.name());
            inventory.setItem(row * 9 + column, icon(kit.id, item(kit.icon, "§6" + kit.name, lore)));
            write(8 + column * 18 + 20, ROWS[row], BRIGHT, kit.name);
            for (int c = column; c < column + 4; c++) {
                clicks.put(row * 9 + c, () -> {
                    Menu editor = new Menu(plugin, p, true);
                    editor.editing = kit;
                    editor.focus = 0;
                    editor.show();
                });
            }
        }
        close(8);
    }

    /** Admin: change one power's damage and cooldown. Shift-click for bigger steps. */
    private void renderEditor() {
        Kit kit = editing;
        focus = Math.min(focus, Math.min(kit.powers.size(), 5) - 1);
        if (pack) text.append(move(0, (char) (0xE030 + focus), 113));
        write(10, 10, TITLE, "EDIT " + kit.name.toUpperCase());
        for (int n = 0; n < kit.powers.size() && n < 5; n++) {
            int index = n;
            Power power = kit.powers.get(n);
            row(n, item(power.icon(), "§6" + power.name(), List.of("§7" + power.description())),
                    BRIGHT, power.name(), () -> focus = index);
        }
        inventory.setItem(45, item(Material.ARROW, "§eBack", List.of()));
        clicks.put(45, () -> openAdmin(plugin, p));
        write(28, ROWS[5], GOLD, "Back");

        int emblem = EMBLEMS.indexOf(kit.id);
        if (pack && emblem >= 0) text.append(move(126, (char) (0xE040 + emblem), 35));
        write(170, 38, TITLE, kit.powers.get(focus).name().toUpperCase());
        write(123, DETAILS[0], MUTED, "Shift-click for bigger steps");

        double damage = plugin.damageFor(kit, focus);
        if (kit.baseDamage(focus) > 0) {
            String shown = "Damage: " + number(damage);
            adjust(34, Material.RED_DYE, "§cLess damage", shown, () -> plugin.tune(kit, focus, "damage",
                    Math.max(0, damage - (shift ? 5 : 1))));
            adjust(35, Material.LIME_DYE, "§aMore damage", shown, () -> plugin.tune(kit, focus, "damage",
                    Math.min(100, damage + (shift ? 5 : 1))));
            write(174, ROWS[3], PLAIN, shown);
        } else {
            write(123, ROWS[3], MUTED, "This power deals no damage");
        }
        int cooldown = plugin.cooldownFor(kit, focus);
        String wait = "Cooldown: " + cooldown + "s";
        adjust(43, Material.RED_DYE, "§cShorter cooldown", wait, () -> plugin.tune(kit, focus, "cooldown-seconds",
                Math.max(0, cooldown - (shift ? 30 : 5))));
        adjust(44, Material.LIME_DYE, "§aLonger cooldown", wait, () -> plugin.tune(kit, focus, "cooldown-seconds",
                Math.min(3600, cooldown + (shift ? 30 : 5))));
        write(174, ROWS[4], PLAIN, wait);

        inventory.setItem(52, item(Material.NETHER_STAR, "§bUse this ability", List.of("§7For testing")));
        clicks.put(52, () -> {
            plugin.setKit(p, kit);
            open(plugin, p);
        });
        write(156, ROWS[5], GOOD, "Use this ability");
    }

    private void adjust(int slot, Material dye, String name, String now, Runnable change) {
        inventory.setItem(slot, item(dye, name, List.of("§7" + now)));
        clicks.put(slot, () -> {
            change.run();
            refresh();
        });
    }

    private static String number(double value) {
        return value == Math.rint(value) ? "" + (int) value : "" + value;
    }

    private void renderAbility() {
        Kit kit = plugin.kit(p);
        PlayerData data = plugin.data(p);
        List<Integer> shown = plugin.formPowers(p, kit);
        if (focus > shown.size()) focus = 0;
        if (pack) text.append(move(0, (char) (0xE030 + focus), 113)); // highlight goes under the text

        write(10, 10, TITLE, kit.name.toUpperCase());
        row(0, icon(kit.id, item(kit.icon, "§6§l" + kit.name, List.of("§7F = use power, Sneak + F = switch"))),
                BRIGHT, kit.name.toUpperCase(), () -> focus = 0);

        for (int n = 0; n < shown.size() && n < 3; n++) {
            int index = shown.get(n), place = n + 1;
            Power power = kit.powers.get(index);
            boolean unlocked = plugin.unlocked(p, kit, index);
            boolean secret = secret(unlocked);
            String name = secret ? "???" : power.name();
            ItemStack stack = item(unlocked ? power.icon() : Material.GRAY_DYE,
                    (unlocked ? "§a" : "§c") + name, List.of());
            if (!unlocked) stack = icon("locked", stack);
            row(place, stack, unlocked ? GOOD : BAD, name, () -> {
                focus = place;
                if (unlocked && !power.passive()) {
                    data.selected = index;
                    plugin.save();
                }
            });
        }

        if (data.cursedUnlocked && kit.id.equals("anubis")) {
            row(4, item(Material.WITHER_ROSE, "§5Change form", List.of("§7Switch between sand and shadow.")),
                    GOLD, "Change form", () -> {
                        plugin.switchForm(p);
                        focus = 0;
                    });
        } else {
            row(4, item(Material.DIAMOND_SWORD, "§eKills: " + data.score, List.of()),
                    GOLD, "Kills: " + data.score, null);
        }
        close(45);
        write(28, ROWS[5], BAD, "Close");
        details(kit, data, shown);
    }

    /** The right-hand side: the big emblem, then facts about whatever row is highlighted. */
    private void details(Kit kit, PlayerData data, List<Integer> shown) {
        int emblem = EMBLEMS.indexOf(kit.id);
        if (pack && emblem >= 0) text.append(move(126, (char) (0xE040 + emblem), 35));
        List<String[]> facts = new ArrayList<>();
        String heading = kit.name;
        String about = "";
        if (focus == 0) {
            int next = shown.stream().mapToInt(i -> plugin.killsFor(kit, i))
                    .filter(k -> k > data.score).min().orElse(0);
            facts.add(new String[]{"Kills: ", "" + data.score});
            facts.add(new String[]{"Next unlock: ", next > 0 ? "at " + next + " kills" : "all unlocked"});
            facts.add(new String[]{"Use: ", "F"});
            facts.add(new String[]{"Switch: ", "Sneak + F"});
        } else {
            int index = shown.get(focus - 1);
            Power power = kit.powers.get(index);
            boolean unlocked = plugin.unlocked(p, kit, index);
            heading = secret(unlocked) ? "???" : power.name();
            if (!unlocked) {
                facts.add(new String[]{"Locked: ", "needs " + plugin.killsFor(kit, index) + " kills"});
            } else if (power.passive()) {
                facts.add(new String[]{"Passive: ", "always on"});
            } else {
                long left = plugin.cooldownLeft(p, kit, index);
                facts.add(new String[]{"Status: ", left > 0 ? "ready in " + left + "s" : "ready"});
                if (data.selected == index) facts.add(new String[]{"Selected: ", "press F"});
            }
            if (!secret(unlocked)) about = power.description();
        }
        write(170, 38, TITLE, heading.toUpperCase());

        int line = 0;
        for (String[] fact : facts) {
            write(123, DETAILS[line], MUTED, fact[0]);
            write(123 + width(fact[0]), DETAILS[line++], PLAIN, fact[1]);
        }
        String sentence = "";
        for (String word : about.split(" ")) {
            String longer = sentence.isEmpty() ? word : sentence + " " + word;
            if (width(longer) > 188 && line < DETAILS.length) {
                write(123, DETAILS[line++], MUTED, sentence);
                sentence = word;
            } else {
                sentence = longer;
            }
        }
        if (!sentence.isEmpty() && line < DETAILS.length) write(123, DETAILS[line], MUTED, sentence);
    }

    private boolean secret(boolean unlocked) {
        return !unlocked && plugin.getConfig().getBoolean("hide-locked-powers", true);
    }

    /** One line of the left list: its item, its label, and clicks across the whole line. */
    private void row(int row, ItemStack stack, String color, String label, Runnable action) {
        inventory.setItem(row * 9, stack);
        String shown = label;
        while (width(shown) > 86) shown = shown.substring(0, shown.length() - 1); // stay left of the divider
        write(28, ROWS[row], color, shown);
        if (action == null) return;
        for (int column = 0; column < 6; column++) {
            clicks.put(row * 9 + column, () -> {
                action.run();
                refresh();
            });
        }
    }

    private void close(int slot) {
        inventory.setItem(slot, item(Material.BARRIER, "§cClose", List.of()));
        clicks.put(slot, p::closeInventory);
    }

    // ---------- drawing inside the title ----------

    /** Draws text with its left edge at x (measured from the picture's left edge). */
    private void write(int x, int y, String color, String words) {
        if (!pack) return;
        int line = 0;
        while (LINES[line] != y) line++;
        StringBuilder glyphs = new StringBuilder();
        for (char c : words.toCharArray()) {
            glyphs.append((char) (0xE200 + line * 0x80 + (c > 32 && c < 127 ? c - 32 : 0)));
        }
        // the title starts 8px in from the left edge
        text.append(space(x - 8)).append(color).append(glyphs).append(space(8 - x - width(words)));
    }

    /** Draws a picture glyph at x and comes back. */
    private String move(int x, char glyph, int advance) {
        return space(x - 8) + "§f" + glyph + space(8 - x - advance);
    }

    /** Moves the cursor using the space characters the pack defines (powers of two). */
    private static String space(int pixels) {
        StringBuilder out = new StringBuilder();
        int base = pixels < 0 ? 0xF820 : 0xF830;
        int left = Math.abs(pixels);
        for (int bit = 9; bit >= 0; bit--) {
            if ((left & (1 << bit)) != 0) out.append((char) (base + bit));
        }
        return out.toString();
    }

    /** Width of a word in Minecraft's default font. */
    private static int width(String words) {
        int total = 0;
        for (char c : words.toCharArray()) {
            total += switch (c) {
                case '!', '\'', ',', '.', ':', ';', 'i', '|' -> 2;
                case 'l', '`' -> 3;
                case ' ', 'I', '[', ']', 't', '"', '(', ')', '*', '{', '}' -> 4;
                case '<', '>', 'f', 'k' -> 5;
                case '@', '~' -> 7;
                default -> 6;
            };
        }
        return total;
    }

    private static String hex(String rgb) {
        StringBuilder out = new StringBuilder("§x");
        for (char c : rgb.toCharArray()) out.append('§').append(c);
        return out.toString();
    }

    private ItemStack icon(String name, ItemStack stack) {
        if (!pack) return stack;
        ItemMeta meta = stack.getItemMeta();
        meta.setItemModel(new NamespacedKey(plugin, name));
        stack.setItemMeta(meta);
        return stack;
    }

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
