/*
 * Spear Config
 * Copyright (C) 2026 NullKeeper-dev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 */
package dev.nullkeeper.spearconfig.config;

import dev.nullkeeper.spearconfig.SpearConfigPlugin;
import dev.nullkeeper.spearconfig.model.AttackType;
import dev.nullkeeper.spearconfig.model.DisplayColor;
import dev.nullkeeper.spearconfig.model.SpearTier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;

public final class PluginSettings {
    public static final int MINIMUM_REVEAL_INTERVAL = 5;

    private final SpearConfigPlugin plugin;
    private final EnumMap<SpearTier, Integer> limits = new EnumMap<>(SpearTier.class);
    private final EnumMap<SpearTier, Boolean> limitEnabled = new EnumMap<>(SpearTier.class);
    private final EnumMap<AttackType, Integer> cooldowns = new EnumMap<>(AttackType.class);
    private final EnumMap<AttackType, Boolean> cooldownEnabled = new EnumMap<>(AttackType.class);
    private final Map<NamespacedKey, Enchantment> compatibleEnchantments = new LinkedHashMap<>();
    private final Map<NamespacedKey, EnchantmentRule> enchantmentRules = new LinkedHashMap<>();

    private boolean blockMobDrop;
    private boolean enchantable;
    private boolean glow;
    private boolean tab;
    private DisplayColor color;
    private boolean revealEnabled;
    private int revealInterval;
    private boolean chatAnnouncements;
    private boolean titleAnnouncements;

    public PluginSettings(SpearConfigPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        FileConfiguration config = plugin.getConfig();
        boolean migrated = migrateLegacyConfig(config);
        boolean changed = migrated;
        if (migrated) {
            plugin.getLogger().info("Migrated legacy v0.1 configuration to the v1.0 schema.");
        }

        for (SpearTier tier : SpearTier.values()) {
            String path = "limits." + tier.key();
            boolean enabled = config.getBoolean(path + ".enabled", false);
            int value = Math.max(0, config.getInt(path + ".amount", 0));
            limitEnabled.put(tier, enabled);
            limits.put(tier, value);
            changed |= normalize(config, path + ".amount", value);
        }

        blockMobDrop = config.getBoolean("blockMobDrop", true);
        enchantable = config.getBoolean("enchantable", true);
        glow = config.getBoolean("glow", false);
        tab = config.getBoolean("tab", false);
        revealEnabled = config.getBoolean("reveal.enabled", false);
        chatAnnouncements = config.getBoolean("announcements.chat", true);
        titleAnnouncements = config.getBoolean("announcements.title", true);

        for (AttackType type : AttackType.values()) {
            String path = "cooldown." + type.key();
            boolean enabled = config.getBoolean(path + ".enabled", false);
            int value = Math.max(0, config.getInt(path + ".seconds", 0));
            cooldownEnabled.put(type, enabled);
            cooldowns.put(type, value);
            changed |= normalize(config, path + ".seconds", value);
        }

        revealInterval = Math.max(
            MINIMUM_REVEAL_INTERVAL,
            config.getInt("reveal.interval", 300)
        );
        changed |= normalize(config, "reveal.interval", revealInterval);

        String configuredColor = config.getString("color", DisplayColor.GOLD.name());
        color = DisplayColor.fromKey(configuredColor == null ? "" : configuredColor)
            .orElse(DisplayColor.GOLD);
        changed |= normalize(config, "color", color.name());

        changed |= discoverCompatibleEnchantments(config);
        if (changed) {
            plugin.saveConfig();
        }
    }

    static boolean migrateLegacyConfig(FileConfiguration config) {
        boolean changed = false;

        for (SpearTier tier : SpearTier.values()) {
            String path = "limits." + tier.key();
            Object legacy = config.get(path);
            if (legacy instanceof Number number) {
                int amount = Math.max(0, number.intValue());
                config.set(path, null);
                config.set(path + ".enabled", amount > 0);
                config.set(path + ".amount", amount);
                changed = true;
            }
        }

        for (AttackType type : AttackType.values()) {
            String path = "cooldown." + type.key();
            Object legacy = config.get(path);
            if (legacy instanceof Number number) {
                int seconds = Math.max(0, number.intValue());
                config.set(path, null);
                config.set(path + ".enabled", seconds > 0);
                config.set(path + ".seconds", seconds);
                changed = true;
            }
        }

        Object legacyAnnouncements = config.get("announcements");
        if (legacyAnnouncements instanceof Boolean enabled) {
            config.set("announcements", null);
            config.set("announcements.chat", enabled);
            config.set("announcements.title", enabled);
            changed = true;
        }

        return changed;
    }

    private boolean discoverCompatibleEnchantments(FileConfiguration config) {
        compatibleEnchantments.clear();
        enchantmentRules.clear();

        ItemStack referenceSpear = new ItemStack(SpearTier.WOOD.material());
        List<Enchantment> discovered = new ArrayList<>();
        for (Enchantment enchantment : RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT)) {
            if (enchantment.canEnchantItem(referenceSpear)) {
                discovered.add(enchantment);
            }
        }
        discovered.sort(Comparator.comparing(enchantment -> enchantment.getKey().asString()));

        boolean changed = false;
        for (Enchantment enchantment : discovered) {
            NamespacedKey key = enchantment.getKey();
            compatibleEnchantments.put(key, enchantment);
            String path = enchantmentPath(key);

            if (!config.contains(path + ".allowed")) {
                config.set(path + ".allowed", true);
                changed = true;
            }
            if (!config.contains(path + ".maxLevel")) {
                config.set(path + ".maxLevel", enchantment.getMaxLevel());
                changed = true;
            }

            boolean allowed = config.getBoolean(path + ".allowed", true);
            int maxLevel = Math.max(
                1,
                Math.min(enchantment.getMaxLevel(), config.getInt(path + ".maxLevel", enchantment.getMaxLevel()))
            );
            changed |= normalize(config, path + ".maxLevel", maxLevel);
            enchantmentRules.put(key, new EnchantmentRule(allowed, maxLevel));
        }

        String detected = compatibleEnchantments.keySet().stream()
            .map(NamespacedKey::asString)
            .collect(Collectors.joining(", "));
        plugin.getLogger().info(
            "Detected " + compatibleEnchantments.size()
                + " spear-compatible enchantments from Paper: " + detected
        );
        return changed;
    }

    private static boolean normalize(FileConfiguration config, String path, Object value) {
        Object current = config.get(path);
        if (value.equals(current)) {
            return false;
        }
        config.set(path, value);
        return true;
    }

    public int limit(SpearTier tier) {
        return limits.getOrDefault(tier, 0);
    }

    public boolean limitEnabled(SpearTier tier) {
        return limitEnabled.getOrDefault(tier, false);
    }

    public int cooldown(AttackType type) {
        return cooldowns.getOrDefault(type, 0);
    }

    public boolean cooldownEnabled(AttackType type) {
        return cooldownEnabled.getOrDefault(type, false);
    }

    public boolean blockMobDrop() {
        return blockMobDrop;
    }

    public boolean enchantable() {
        return enchantable;
    }

    public boolean glow() {
        return glow;
    }

    public boolean tab() {
        return tab;
    }

    public DisplayColor color() {
        return color;
    }

    public boolean revealEnabled() {
        return revealEnabled;
    }

    public int revealInterval() {
        return revealInterval;
    }

    public boolean chatAnnouncements() {
        return chatAnnouncements;
    }

    public boolean titleAnnouncements() {
        return titleAnnouncements;
    }

    public List<Enchantment> compatibleEnchantments() {
        return List.copyOf(compatibleEnchantments.values());
    }

    public Optional<Enchantment> findCompatibleEnchantment(String input) {
        String normalized = input.toLowerCase(Locale.ROOT);
        return compatibleEnchantments.values().stream()
            .filter(enchantment -> {
                NamespacedKey key = enchantment.getKey();
                return key.asString().equalsIgnoreCase(normalized)
                    || key.getKey().equalsIgnoreCase(normalized);
            })
            .findFirst();
    }

    public boolean isCompatible(Enchantment enchantment) {
        return compatibleEnchantments.containsKey(enchantment.getKey());
    }

    public EnchantmentRule enchantmentRule(Enchantment enchantment) {
        return enchantmentRules.getOrDefault(
            enchantment.getKey(),
            new EnchantmentRule(false, Math.max(1, enchantment.getMaxLevel()))
        );
    }

    public boolean isAllowed(Enchantment enchantment) {
        return isCompatible(enchantment) && enchantmentRule(enchantment).allowed();
    }

    public static String enchantmentPath(NamespacedKey key) {
        return "enchantments." + key.asString();
    }
}
