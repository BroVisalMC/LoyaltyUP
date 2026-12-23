package me.loyaltymc.loyaltyup;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LoyaltyUP extends JavaPlugin implements Listener {

    private YamlConfiguration levels;
    private YamlConfiguration data;
    private File dataFile;
    private boolean dirty = false;

    @Override
    public void onEnable() {
        if (!new File(getDataFolder(), "levels.yml").exists()) {
            saveResource("levels.yml", false);
        }
        dataFile = new File(getDataFolder(), "data.yml");
        data = new YamlConfiguration();
        try {
            if (dataFile.exists()) data.load(dataFile);
            levels = readLevels();
        } catch (Exception e) {
            getLogger().severe("Could not load files: " + e.getMessage());
            data = null; // do not overwrite the player data
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        getServer().getPluginManager().registerEvents(this, this);
        Bukkit.getScheduler().runTaskTimer(this, this::saveData, 1200L, 1200L);
    }

    @Override
    public void onDisable() {
        saveData();
    }

    private void saveData() {
        if (data == null || !dirty) return;
        try {
            data.save(dataFile);
            dirty = false;
        } catch (IOException e) {
            getLogger().severe("Could not save data.yml: " + e.getMessage());
        }
    }

    // Reads levels.yml and checks it for mistakes
    private YamlConfiguration readLevels() throws Exception {
        YamlConfiguration yml = new YamlConfiguration();
        yml.load(new File(getDataFolder(), "levels.yml"));
        ConfigurationSection all = yml.getConfigurationSection("levels");
        if (all == null) throw new Exception("'levels' is missing");
        for (String level : all.getKeys(false)) {
            ConfigurationSection missions = all.getConfigurationSection(level + ".missions");
            if (missions == null) throw new Exception("Level " + level + " has no missions");
            for (String id : missions.getKeys(false)) {
                String where = "Level " + level + ", mission " + id + ": ";
                String type = missions.getString(id + ".type", "");
                if (missions.getInt(id + ".amount") <= 0) throw new Exception(where + "amount must be above 0");
                if (type.equals("XP_LEVEL")) continue;
                if (!type.equals("BREAK") && !type.equals("KILL") && !type.equals("FISH")) {
                    throw new Exception(where + "unknown type '" + type + "'");
                }
                List<String> targets = missions.getStringList(id + ".targets");
                if (targets.isEmpty()) throw new Exception(where + "targets is empty");
                for (String target : targets) {
                    if (!exists(type, target)) throw new Exception(where + "unknown target '" + target + "'");
                }
            }
        }
        return yml;
    }

    private boolean exists(String type, String target) {
        if (type.equals("KILL")) {
            for (EntityType e : EntityType.values()) {
                if (matches(target, e.name())) return true;
            }
        } else {
            for (Material m : Material.values()) {
                if (matches(target, m.name())) return true;
            }
        }
        return false;
    }

    // "*_LOG" matches every name that ends with _LOG
    private boolean matches(String target, String name) {
        if (target.startsWith("*")) return name.endsWith(target.substring(1));
        return target.equals(name);
    }

    private int getLevel(Player p) {
        return data.getInt(p.getUniqueId() + ".level", 1);
    }

    private ConfigurationSection getMissions(Player p) {
        return levels.getConfigurationSection("levels." + getLevel(p) + ".missions");
    }

    private String progressPath(Player p, String id) {
        return p.getUniqueId() + ".progress." + id;
    }

    private void addProgress(Player p, String type, String name) {
        if (p.getGameMode() == GameMode.CREATIVE) return;
        ConfigurationSection missions = getMissions(p);
        if (missions == null) return;
        for (String id : missions.getKeys(false)) {
            if (!type.equals(missions.getString(id + ".type"))) continue;
            boolean match = missions.getStringList(id + ".targets").stream().anyMatch(t -> matches(t, name));
            if (!match) continue;
            int amount = missions.getInt(id + ".amount");
            int now = data.getInt(progressPath(p, id));
            if (now >= amount) continue;
            data.set(progressPath(p, id), now + 1);
            dirty = true;
            if (now + 1 == amount) {
                send(p, "mission-done", "%mission%", missions.getString(id + ".label", id));
            }
        }
    }

    // Blocks placed by players are marked, so they cannot be farmed
    private NamespacedKey blockKey(Block b) {
        return new NamespacedKey(this, "p_" + (b.getX() & 15) + "_" + b.getY() + "_" + (b.getZ() & 15));
    }

    private boolean isBreakTarget(String name) {
        ConfigurationSection all = levels.getConfigurationSection("levels");
        for (String level : all.getKeys(false)) {
            ConfigurationSection missions = all.getConfigurationSection(level + ".missions");
            for (String id : missions.getKeys(false)) {
                if (!"BREAK".equals(missions.getString(id + ".type"))) continue;
                for (String t : missions.getStringList(id + ".targets")) {
                    if (matches(t, name)) return true;
                }
            }
        }
        return false;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        Block b = e.getBlockPlaced();
        if (isBreakTarget(b.getType().name())) {
            b.getChunk().getPersistentDataContainer().set(blockKey(b), PersistentDataType.BYTE, (byte) 1);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Block b = e.getBlock();
        NamespacedKey key = blockKey(b);
        if (b.getChunk().getPersistentDataContainer().has(key, PersistentDataType.BYTE)) {
            b.getChunk().getPersistentDataContainer().remove(key);
            return;
        }
        addProgress(e.getPlayer(), "BREAK", b.getType().name());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent e) {
        Player killer = e.getEntity().getKiller();
        if (killer != null) addProgress(killer, "KILL", e.getEntityType().name());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent e) {
        if (e.getState() == PlayerFishEvent.State.CAUGHT_FISH && e.getCaught() instanceof Item item) {
            addProgress(e.getPlayer(), "FISH", item.getItemStack().getType().name());
        }
    }

    // Lets players type /LoyaltyUP with capital letters
    @EventHandler
    public void onCommandTyped(PlayerCommandPreprocessEvent e) {
        String[] parts = e.getMessage().split(" ", 2);
        if (parts[0].equalsIgnoreCase("/loyaltyup")) {
            e.setMessage(parts[0].toLowerCase(Locale.ROOT) + (parts.length > 1 ? " " + parts[1] : ""));
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("loyaltyup.admin")) {
                send(sender, "no-permission");
                return true;
            }
            try {
                levels = readLevels();
                sender.sendMessage(ChatColor.GREEN + "levels.yml reloaded!");
            } catch (Exception ex) {
                sender.sendMessage(ChatColor.RED + "Error, old settings kept: " + ex.getMessage());
            }
            return true;
        }
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Use: loyaltyup reload");
            return true;
        }

        int level = getLevel(p);
        ConfigurationSection missions = getMissions(p);
        if (missions == null) {
            send(p, "max-level");
            return true;
        }

        boolean complete = true;
        List<String> lines = new ArrayList<>();
        for (String id : missions.getKeys(false)) {
            int amount = missions.getInt(id + ".amount");
            int now = "XP_LEVEL".equals(missions.getString(id + ".type"))
                    ? p.getLevel()
                    : data.getInt(progressPath(p, id));
            if (now < amount) complete = false;
            String mark = now >= amount ? "&a[OK] " : "&c[..] ";
            lines.add(mark + "&f" + missions.getString(id + ".label", id)
                    + " &7" + Math.min(now, amount) + "/" + amount);
        }

        if (!complete) {
            send(p, "header", "%level%", levels.getString("levels." + level + ".name", "Level " + level));
            lines.forEach(line -> p.sendMessage(color(line)));
            return true;
        }

        String name = levels.getString("levels." + level + ".name", "Level " + level);
        // Reset XP to 0 if this level had an XP mission
        boolean hasXpMission = missions.getKeys(false).stream()
                .anyMatch(id -> "XP_LEVEL".equals(missions.getString(id + ".type")));
        if (hasXpMission) {
            p.setLevel(0);
            p.setExp(0f);
        }
        data.set(p.getUniqueId() + ".level", level + 1);
        data.set(p.getUniqueId() + ".progress", null);
        dirty = true;
        saveData();
        send(p, "level-up", "%level%", name);
        for (String reward : levels.getStringList("levels." + level + ".rewards")) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), reward.replace("%player%", p.getName()));
        }
        return true;
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    private void send(CommandSender to, String key, String... replace) {
        String text = levels.getString("messages." + key, key);
        for (int i = 0; i + 1 < replace.length; i += 2) {
            text = text.replace(replace[i], replace[i + 1]);
        }
        to.sendMessage(color(text));
    }
}
