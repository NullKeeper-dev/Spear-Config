/*
 * Spear Config
 * Copyright (C) 2026 NullKeeper-dev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 */
package dev.nullkeeper.spearconfig.service;

import dev.nullkeeper.spearconfig.SpearConfigPlugin;
import dev.nullkeeper.spearconfig.config.PluginSettings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

public final class RevealService {
    private final SpearConfigPlugin plugin;
    private final PluginSettings settings;
    private final SpearTracker tracker;

    private BukkitTask task;

    public RevealService(
        SpearConfigPlugin plugin,
        PluginSettings settings,
        SpearTracker tracker
    ) {
        this.plugin = plugin;
        this.settings = settings;
        this.tracker = tracker;
    }

    public void restart() {
        stop();
        if (!settings.revealEnabled()) {
            return;
        }

        long intervalTicks = settings.revealInterval() * 20L;
        task = Bukkit.getScheduler().runTaskTimer(
            plugin,
            this::broadcastWielders,
            intervalTicks,
            intervalTicks
        );
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private void broadcastWielders() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!tracker.playerInventoryContainsSpear(player)) {
                continue;
            }

            Location location = player.getLocation();
            Bukkit.broadcast(
                Component.text("[Spear] ", settings.color().textColor())
                    .append(Component.text(player.getName(), settings.color().textColor()))
                    .append(Component.text(
                        " is in " + player.getWorld().getKey().asString()
                            + " at " + location.getBlockX()
                            + ", " + location.getBlockY()
                            + ", " + location.getBlockZ(),
                        NamedTextColor.GRAY
                    ))
            );
        }
    }
}
