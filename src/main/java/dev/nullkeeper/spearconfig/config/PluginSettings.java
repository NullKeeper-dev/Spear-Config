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
    private final EnumMap<AttackType, Integer> cooldowns = new EnumMap<>(AttackType.class);
    private final Map<NamespacedKey, Enchantment> compatibleEnchantments = new LinkedHashMap<>();
    private final Map<NamespacedKey, EnchantmentRule> enchantmentRules = new LinkedHashMap<>();

    private boolean blockMobDrop;
    private boolean enchantable;
    private boolean glow;
    private boolean tab;
    private DisplayColor color;
    private boolean revealEnabled;
    private int revealInterval;
    private boolean announcements;

    public PluginSettings(SpearConfigPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        FileConfiguration config = plugin.getConfig();
        boolean changed = false;

        for (SpearTier tier : SpearTier.values()) {
            int value = Math.max(0, config.getInt("limits." + tier.key(), 0));
            limits.put(tier, value);
            changed |= normalize(config, "limits." + tier.key(), value);
        }

        blockMobDrop = config.getBoolean("blockMobDrop", true);
        enchantable = config.getBoolean("enchantable", true);
        glow = config.getBoolean("glow", false);
        tab = config.getBoolean("tab", false);
        revealEnabled = config.getBoolean("reveal.enabled", false);
        announcements = config.getBoolean("announcements", true);

        for (AttackType type : AttackType.values()) {
            int value = Math.max(0, config.getInt("cooldown." + type.key(), 0));
            cooldowns.put(type, value);
            changed |= normalize(config, "cooldown." + type.key(), value);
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

    public int cooldown(AttackType type) {
        return cooldowns.getOrDefault(type, 0);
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

    public boolean announcements() {
        return announcements;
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
