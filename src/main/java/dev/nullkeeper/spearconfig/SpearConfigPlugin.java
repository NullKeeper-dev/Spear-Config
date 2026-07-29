/*
 * Spear Config
 * Copyright (C) 2026 NullKeeper-dev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 */
package dev.nullkeeper.spearconfig;

import dev.nullkeeper.spearconfig.command.SpearConfigCommand;
import dev.nullkeeper.spearconfig.config.PluginSettings;
import dev.nullkeeper.spearconfig.gui.ChatInputManager;
import dev.nullkeeper.spearconfig.gui.ConfigGui;
import dev.nullkeeper.spearconfig.listener.AttackCooldownListener;
import dev.nullkeeper.spearconfig.listener.CraftLimitListener;
import dev.nullkeeper.spearconfig.listener.EnchantmentListener;
import dev.nullkeeper.spearconfig.listener.MobDropListener;
import dev.nullkeeper.spearconfig.service.CooldownManager;
import dev.nullkeeper.spearconfig.service.RevealService;
import dev.nullkeeper.spearconfig.service.SpearTracker;
import dev.nullkeeper.spearconfig.service.VisualService;
import java.util.Map;
import java.util.Objects;
import dev.nullkeeper.spearconfig.model.SpearTier;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class SpearConfigPlugin extends JavaPlugin {
    private PluginSettings settings;
    private SpearTracker tracker;
    private CooldownManager cooldowns;
    private VisualService visualService;
    private RevealService revealService;
    private ChatInputManager chatInputManager;
    private ConfigGui configGui;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        settings = new PluginSettings(this);
        tracker = new SpearTracker();
        cooldowns = new CooldownManager();
        visualService = new VisualService(this, settings, tracker);
        revealService = new RevealService(this, settings, tracker);
        chatInputManager = new ChatInputManager(this);
        configGui = new ConfigGui(this, settings, tracker, chatInputManager);

        settings.reload();
        tracker.refreshOnlinePlayers();

        PluginManager pluginManager = getServer().getPluginManager();
        pluginManager.registerEvents(new CraftLimitListener(this, settings, tracker), this);
        pluginManager.registerEvents(new MobDropListener(settings), this);
        pluginManager.registerEvents(new AttackCooldownListener(settings, cooldowns), this);
        pluginManager.registerEvents(new EnchantmentListener(settings), this);
        pluginManager.registerEvents(visualService, this);
        pluginManager.registerEvents(chatInputManager, this);
        pluginManager.registerEvents(configGui, this);

        SpearConfigCommand commandHandler = new SpearConfigCommand(this, settings, tracker, configGui);
        PluginCommand command = Objects.requireNonNull(
            getCommand("spearconfig"),
            "spearconfig command is missing from plugin.yml"
        );
        command.setExecutor(commandHandler);
        command.setTabCompleter(commandHandler);

        visualService.start();
        revealService.restart();
        getLogger().info("Spear Config is enabled for Paper 26.1-26.2.");
    }

    @Override
    public void onDisable() {
        if (revealService != null) {
            revealService.stop();
        }
        if (visualService != null) {
            visualService.stop();
        }
        if (chatInputManager != null) {
            chatInputManager.clear();
        }
    }

    public void applyConfigurationChanges() {
        saveConfig();
        settings.reload();
        cooldowns.clear();
        revealService.restart();
        visualService.refreshNow();
        visualService.updateDroppedItems();
    }

    public void reloadPluginConfiguration() {
        reloadConfig();
        settings.reload();
        cooldowns.clear();
        revealService.restart();
        visualService.refreshNow();
        visualService.updateDroppedItems();
    }

    public Map<SpearTier, Integer> refreshTrackedSpears() {
        Map<SpearTier, Integer> counts = tracker.refreshOnlinePlayers();
        visualService.refreshNow();
        return counts;
    }

    public VisualService getVisualService() {
        return visualService;
    }
}
