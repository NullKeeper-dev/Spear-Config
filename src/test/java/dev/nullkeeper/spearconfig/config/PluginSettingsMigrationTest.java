/*
 * Spear Config
 * Copyright (C) 2026 NullKeeper-dev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 */
package dev.nullkeeper.spearconfig.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class PluginSettingsMigrationTest {
    @Test
    void migratesLegacyScalarValuesAndAnnouncements() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("limits.wood", 0);
        config.set("limits.diamond", 4);
        config.set("cooldown.jab", 0);
        config.set("cooldown.lunge", 7);
        config.set("announcements", true);

        assertTrue(PluginSettings.migrateLegacyConfig(config));

        assertFalse(config.getBoolean("limits.wood.enabled"));
        assertEquals(0, config.getInt("limits.wood.amount"));
        assertTrue(config.getBoolean("limits.diamond.enabled"));
        assertEquals(4, config.getInt("limits.diamond.amount"));
        assertFalse(config.getBoolean("cooldown.jab.enabled"));
        assertEquals(0, config.getInt("cooldown.jab.seconds"));
        assertTrue(config.getBoolean("cooldown.lunge.enabled"));
        assertEquals(7, config.getInt("cooldown.lunge.seconds"));
        assertTrue(config.getBoolean("announcements.chat"));
        assertTrue(config.getBoolean("announcements.title"));
    }

    @Test
    void leavesVersionOneSchemaUntouched() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("limits.wood.enabled", true);
        config.set("limits.wood.amount", 0);
        config.set("cooldown.jab.enabled", true);
        config.set("cooldown.jab.seconds", 0);
        config.set("announcements.chat", true);
        config.set("announcements.title", false);

        assertFalse(PluginSettings.migrateLegacyConfig(config));
        assertTrue(config.getBoolean("limits.wood.enabled"));
        assertTrue(config.getBoolean("cooldown.jab.enabled"));
        assertTrue(config.getBoolean("announcements.chat"));
        assertFalse(config.getBoolean("announcements.title"));
    }
}
