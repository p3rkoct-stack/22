package com.supercool.abilities;

import com.supercool.abilities.kits.*;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class SuperAbilities extends JavaPlugin {
    private final Map<String, Kit> kits = new LinkedHashMap<>();
    private final Map<UUID, PlayerData> players = new HashMap<>();
    private final Map<UUID, Map<String, Long>> cooldowns = new HashMap<>();
    private final Map<UUID, Map<String, Runnable>> cleanups = new HashMap<>();
    private final Map<UUID, Long> stunned = new HashMap<>();
    private final Map<UUID, Long> silenced = new HashMap<>();
    private final Map<UUID, Long> noFall = new HashMap<>();
    private final Set<Mob> frozenMobs = new HashSet<>();
    private File dataFile;
    private final Set<UUID> packLoaded = new HashSet<>();
    public static final UUID PACK_ID = UUID.nameUUIDFromBytes("superabilities-pack".getBytes());
    private static final String PACK_URL =
            "https://raw.githubusercontent.com/p3rkoct-stack/22/main/SuperAbilities-ResourcePack.zip";
    private static final String PACK_SHA1 = "1d548a1c2e5d82b2e717a8bd3aec28c436b49a68";

    @Override
    public void onEnable() {
        for (Kit kit : List.of(new Hercules(this), new Phoenix(this), new Cyclops(this), new Minotaur(this),
                new Ares(this), new Kraken(this), new Artemis(this), new Medusa(this), new Werewolf(this),
                new Atlas(this), new Pegasus(this), new Anubis(this))) {
            kits.put(kit.id, kit);
        }
        Fx.init(this);
        setupConfig();
        dataFile = new File(getDataFolder(), "data.yml");
        load();

        Listeners listeners = new Listeners(this);
        getServer().getPluginManager().registerEvents(listeners, this);
        Commands commands = new Commands(this);
        getCommand("abilities").setExecutor(commands);
        getCommand("abilities").setTabCompleter(commands);
        getCommand("ability").setExecutor(commands);

        getServer().getScheduler().runTaskTimer(this, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                Kit kit = kit(p);
                if (kit != null && !p.isDead() && p.getGameMode() != org.bukkit.GameMode.SPECTATOR) kit.tick(p);
            }
            ((Anubis) kits.get("anubis")).restoreSand(false);
        }, 20, 10);

        Bukkit.getOnlinePlayers().forEach(p -> {
            welcome(p);
            sendPack(p);
        });
    }

    @Override
    public void onDisable() {
        Fx.cleanup();
        for (UUID id : new ArrayList<>(cleanups.keySet())) runCleanups(id);
        frozenMobs.forEach(m -> m.setAI(true));
        ((Anubis) kits.get("anubis")).restoreSand(true);
        save();
    }

    // ---------- config: every kill requirement and cooldown can be edited ----------

    private void setupConfig() {
        getConfig().addDefault("hide-locked-powers", true);
        getConfig().addDefault("swap-key-casts", true);
        getConfig().addDefault("lose-score-on-any-death", false);
        getConfig().addDefault("extra-kill-buffer", 3);
        getConfig().addDefault("resource-pack.enabled", true);
        // Leave these two empty to use the pack that matches this version of the plugin.
        getConfig().addDefault("resource-pack.custom-url", "");
        getConfig().addDefault("resource-pack.custom-sha1", "");
        getConfig().addDefault("resource-pack.required", false);
        getConfig().addDefault("resource-pack.assume-installed", false);
        for (Kit kit : kits.values()) {
            for (int i = 0; i < kit.powers.size(); i++) {
                Power power = kit.powers.get(i);
                String path = "powers." + kit.id + "." + slug(power);
                if (power.form() == 0) getConfig().addDefault(path + ".kills", power.kills());
                getConfig().addDefault(path + ".cooldown-seconds", power.cooldown());
                if (kit.baseDamage(i) > 0) getConfig().addDefault(path + ".damage", kit.baseDamage(i));
            }
        }
        getConfig().options().copyDefaults(true);
        saveConfig();
    }

    private static String slug(Power power) {
        return power.name().toLowerCase(Locale.ROOT).replace("'", "").replace(' ', '-');
    }

    public int killsFor(Kit kit, int index) {
        Power power = kit.powers.get(index);
        return getConfig().getInt("powers." + kit.id + "." + slug(power) + ".kills", power.kills());
    }

    public int cooldownFor(Kit kit, int index) {
        Power power = kit.powers.get(index);
        return getConfig().getInt("powers." + kit.id + "." + slug(power) + ".cooldown-seconds", power.cooldown());
    }

    public double damageFor(Kit kit, int index) {
        return getConfig().getDouble("powers." + kit.id + "." + slug(kit.powers.get(index)) + ".damage",
                kit.baseDamage(index));
    }

    /** Saves a value changed in the admin menu. key is "damage" or "cooldown-seconds". */
    public void tune(Kit kit, int index, String key, Number value) {
        getConfig().set("powers." + kit.id + "." + slug(kit.powers.get(index)) + "." + key, value);
        saveConfig();
    }

    // ---------- resource pack ----------

    public void sendPack(Player p) {
        if (!getConfig().getBoolean("resource-pack.enabled", true)) return;
        String url = getConfig().getString("resource-pack.custom-url", "");
        String sha1 = getConfig().getString("resource-pack.custom-sha1", "");
        if (url.isBlank()) {
            url = PACK_URL;
            sha1 = PACK_SHA1;
        }
        try {
            byte[] hash = sha1.length() == 40 ? HexFormat.of().parseHex(sha1) : null;
            p.addResourcePack(PACK_ID, url, hash, "Icons and menus for your abilities",
                    getConfig().getBoolean("resource-pack.required", false));
        } catch (IllegalArgumentException e) {
            getLogger().warning("Bad resource-pack url or sha1 in config.yml: " + e.getMessage());
        }
    }

    public void setPackLoaded(Player p, boolean loaded) {
        if (loaded) packLoaded.add(p.getUniqueId());
        else packLoaded.remove(p.getUniqueId());
    }

    /** Custom art is only shown to players who have the pack, so nobody sees missing textures. */
    public boolean hasPack(Player p) {
        return getConfig().getBoolean("resource-pack.assume-installed", false)
                || packLoaded.contains(p.getUniqueId());
    }

    public void resetAllCooldowns(Player p) {
        cooldowns.remove(p.getUniqueId());
    }

    // ---------- abilities and progress ----------

    public Collection<Kit> kits() {
        return kits.values();
    }

    public Kit kitById(String id) {
        return id == null ? null : kits.get(id.toLowerCase(Locale.ROOT));
    }

    public Kit kit(Player p) {
        return kitById(data(p).kit);
    }

    public PlayerData data(Player p) {
        PlayerData data = players.computeIfAbsent(p.getUniqueId(), id -> new PlayerData());
        data.name = p.getName();
        return data;
    }

    public UUID findByName(String name) {
        for (Map.Entry<UUID, PlayerData> e : players.entrySet()) {
            if (e.getValue().name.equalsIgnoreCase(name)) return e.getKey();
        }
        return null;
    }

    public PlayerData data(UUID id) {
        return players.get(id);
    }

    public boolean unlocked(Player p, Kit kit, int index) {
        PlayerData data = data(p);
        if (!kit.id.equals(data.kit)) return false;
        if (kit.powers.get(index).form() == 1) return data.cursedUnlocked && data.form == 1;
        return data.score >= killsFor(kit, index);
    }

    /** Highest score a player can bank: last unlock plus the buffer. */
    public int maxScore(Kit kit) {
        int top = 0;
        for (int i = 0; i < kit.powers.size(); i++) top = Math.max(top, killsFor(kit, i));
        return top + getConfig().getInt("extra-kill-buffer", 3);
    }

    public List<Integer> formPowers(Player p, Kit kit) {
        List<Integer> result = new ArrayList<>();
        for (int i = 0; i < kit.powers.size(); i++) {
            if (kit.powers.get(i).form() == data(p).form) result.add(i);
        }
        return result;
    }

    public void welcome(Player p) {
        if (data(p).kit != null) return;
        List<Kit> all = new ArrayList<>(kits.values());
        Kit kit = all.get(ThreadLocalRandom.current().nextInt(all.size()));
        setKit(p, kit);
        p.sendTitle("§6§l" + kit.name, "§7Your destiny has been chosen. /abilities", 10, 80, 20);
    }

    public void setKit(Player p, Kit kit) {
        runCleanups(p.getUniqueId());
        PlayerData data = data(p);
        data.kit = kit.id;
        data.score = 0;
        data.form = 0;
        data.selected = 0;
        data.sandKills = 0;
        data.cursedUnlocked = false;
        selectFirstActive(p, kit);
        save();
    }

    private void selectFirstActive(Player p, Kit kit) {
        for (int i : formPowers(p, kit)) {
            if (!kit.powers.get(i).passive()) {
                data(p).selected = i;
                return;
            }
        }
    }

    public void switchForm(Player p) {
        Kit kit = kit(p);
        PlayerData data = data(p);
        if (kit == null || !data.cursedUnlocked) return;
        long left = remaining(p, "form");
        if (left > 0) {
            p.sendMessage("§cYou can change form again in " + left + "s.");
            return;
        }
        cooldowns.computeIfAbsent(p.getUniqueId(), id -> new HashMap<>())
                .put("form", System.currentTimeMillis() + 300_000);
        data.form = 1 - data.form;
        selectFirstActive(p, kit);
        save();
    }

    // ---------- casting and cooldowns ----------

    private long remaining(Player p, String key) {
        long until = cooldowns.getOrDefault(p.getUniqueId(), Map.of()).getOrDefault(key, 0L);
        return Math.max(0, (until - System.currentTimeMillis() + 999) / 1000);
    }

    public long cooldownLeft(Player p, Kit kit, int index) {
        return remaining(p, kit.id + ":" + index);
    }

    public boolean ready(Player p, Kit kit, int index) {
        return cooldownLeft(p, kit, index) == 0;
    }

    public void startCooldown(Player p, Kit kit, int index) {
        cooldowns.computeIfAbsent(p.getUniqueId(), id -> new HashMap<>())
                .put(kit.id + ":" + index, System.currentTimeMillis() + cooldownFor(kit, index) * 1000L);
    }

    public void resetCooldown(Player p, Kit kit, int index) {
        Map<String, Long> mine = cooldowns.get(p.getUniqueId());
        if (mine != null) mine.remove(kit.id + ":" + index);
    }

    public void cast(Player p, int index) {
        Kit kit = kit(p);
        if (kit == null || index < 0 || index >= kit.powers.size()) return;
        Power power = kit.powers.get(index);
        if (power.passive() || p.getGameMode() == org.bukkit.GameMode.SPECTATOR) return;
        if (isStunned(p) || silenced.getOrDefault(p.getUniqueId(), 0L) > System.currentTimeMillis()) {
            p.sendActionBar(net.kyori.adventure.text.Component.text("§cYou can't use powers right now."));
            return;
        }
        if (!unlocked(p, kit, index)) {
            p.sendActionBar(net.kyori.adventure.text.Component.text("§cThat power is still locked."));
            return;
        }
        boolean free = kit instanceof Minotaur m && m.isFree(p, index);
        if (!free && !ready(p, kit, index)) {
            p.sendActionBar(net.kyori.adventure.text.Component.text(
                    "§e" + power.name() + " ready in " + cooldownLeft(p, kit, index) + "s"));
            return;
        }
        if (!kit.use(p, index)) {
            p.sendActionBar(net.kyori.adventure.text.Component.text("§7No target."));
            return;
        }
        if (!free) startCooldown(p, kit, index);
        Fx.cast(p, kit.id, index);
        p.sendActionBar(net.kyori.adventure.text.Component.text("§a" + power.name()));
    }

    // ---------- status effects ----------

    public void stun(LivingEntity e, int ticks) {
        stunned.put(e.getUniqueId(), System.currentTimeMillis() + ticks * 50L);
        if (e instanceof Mob mob && (mob.hasAI() || frozenMobs.contains(mob))) {
            mob.setAI(false);
            frozenMobs.add(mob);
            Util.after(this, ticks, () -> {
                if (!isStunned(mob) && frozenMobs.remove(mob)) mob.setAI(true);
            });
        }
    }

    public boolean isStunned(LivingEntity e) {
        // 40ms of slack so the unfreeze task above always runs after the timer ends.
        return stunned.getOrDefault(e.getUniqueId(), 0L) - 40 > System.currentTimeMillis();
    }

    public void silence(Player p, int seconds) {
        silenced.put(p.getUniqueId(), System.currentTimeMillis() + seconds * 1000L);
    }

    public void noFall(Player p, int seconds) {
        noFall.put(p.getUniqueId(), System.currentTimeMillis() + seconds * 1000L);
    }

    public boolean hasNoFall(Player p) {
        return noFall.getOrDefault(p.getUniqueId(), 0L) > System.currentTimeMillis();
    }

    public void weakenArmor(LivingEntity e, int ticks) {
        AttributeInstance armor = e.getAttribute(Attribute.ARMOR);
        if (armor == null) return;
        NamespacedKey key = new NamespacedKey(this, "cursed_sand");
        armor.removeModifier(key);
        armor.addTransientModifier(new AttributeModifier(key, -1,
                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ANY));
        Util.after(this, ticks, () -> armor.removeModifier(key));
    }

    // ---------- temporary things that must be undone ----------

    public void addCleanup(Player p, String key, Runnable task) {
        runCleanup(p, key);
        cleanups.computeIfAbsent(p.getUniqueId(), id -> new HashMap<>()).put(key, task);
    }

    public void runCleanup(Player p, String key) {
        Map<String, Runnable> mine = cleanups.get(p.getUniqueId());
        if (mine == null) return;
        Runnable task = mine.remove(key);
        if (task != null) task.run();
    }

    public void runCleanups(UUID id) {
        Map<String, Runnable> mine = cleanups.remove(id);
        if (mine != null) mine.values().forEach(Runnable::run);
    }

    // ---------- saving ----------

    private void load() {
        ConfigurationSection root = YamlConfiguration.loadConfiguration(dataFile).getConfigurationSection("players");
        if (root == null) return;
        for (String key : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(key);
            PlayerData d = new PlayerData();
            d.name = s.getString("name", "");
            d.kit = s.getString("kit");
            d.score = s.getInt("score");
            d.banned = s.getBoolean("banned");
            d.sandKills = s.getInt("sand-kills");
            d.cursedUnlocked = s.getBoolean("cursed-unlocked");
            d.form = s.getInt("form");
            d.selected = s.getInt("selected");
            players.put(UUID.fromString(key), d);
        }
    }

    public void save() {
        YamlConfiguration yml = new YamlConfiguration();
        players.forEach((id, d) -> {
            String path = "players." + id + ".";
            yml.set(path + "name", d.name);
            yml.set(path + "kit", d.kit);
            yml.set(path + "score", d.score);
            yml.set(path + "banned", d.banned);
            yml.set(path + "sand-kills", d.sandKills);
            yml.set(path + "cursed-unlocked", d.cursedUnlocked);
            yml.set(path + "form", d.form);
            yml.set(path + "selected", d.selected);
        });
        try {
            yml.save(dataFile);
        } catch (IOException e) {
            getLogger().severe("Could not save data.yml: " + e.getMessage());
        }
    }
}
