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
import dev.nullkeeper.spearconfig.model.SpearTier;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ItemMergeEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

public final class VisualService implements Listener {
    private static final String TEAM_NAME = "sc_wielders";

    private final SpearConfigPlugin plugin;
    private final PluginSettings settings;
    private final SpearTracker tracker;
    private final Map<UUID, PlayerVisualState> states = new HashMap<>();

    private BukkitTask task;

    public VisualService(
        SpearConfigPlugin plugin,
        PluginSettings settings,
        SpearTracker tracker
    ) {
        this.plugin = plugin;
        this.settings = settings;
        this.tracker = tracker;
    }

    public void start() {
        if (task != null) {
            task.cancel();
        }
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::refreshNow, 1L, 20L);
        updateDroppedItems();
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            restore(player);
        }
        states.clear();

        Scoreboard scoreboard = mainScoreboard();
        Team team = scoreboard == null ? null : scoreboard.getTeam(TEAM_NAME);
        if (team != null && team.getEntries().isEmpty()) {
            team.unregister();
        }
    }

    public void refreshNow() {
        Team glowTeam = settings.glow() ? ensureGlowTeam() : existingGlowTeam();
        if (glowTeam != null) {
            glowTeam.color(settings.color().textColor());
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (tracker.playerInventoryContainsSpear(player)) {
                apply(player, glowTeam);
            } else {
                restore(player);
            }
        }
    }

    public void updateDroppedItems() {
        for (World world : Bukkit.getWorlds()) {
            for (Item item : world.getEntitiesByClass(Item.class)) {
                styleDroppedItem(item);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onItemSpawn(ItemSpawnEvent event) {
        styleDroppedItem(event.getEntity());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onItemMerge(ItemMergeEvent event) {
        styleDroppedItem(event.getTarget());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTask(plugin, this::refreshNow);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        restore(event.getPlayer());
        states.remove(event.getPlayer().getUniqueId());
    }

    private void apply(Player player, Team glowTeam) {
        PlayerVisualState state = states.computeIfAbsent(
            player.getUniqueId(),
            ignored -> new PlayerVisualState()
        );

        if (settings.glow()) {
            if (!state.glowApplied) {
                state.originalGlowing = player.isGlowing();
                Team currentTeam = entryTeam(player);
                state.originalTeamName = currentTeam == null ? null : currentTeam.getName();
                state.glowApplied = true;
            }
            if (glowTeam != null) {
                glowTeam.addEntry(player.getName());
            }
            player.setGlowing(true);
        } else {
            restoreGlow(player, state);
        }

        if (settings.tab()) {
            if (!state.tabApplied) {
                state.originalPlayerListName = player.playerListName();
                state.tabApplied = true;
            }
            player.playerListName(Component.text(player.getName(), settings.color().textColor()));
        } else {
            restoreTab(player, state);
        }

        if (!state.glowApplied && !state.tabApplied) {
            states.remove(player.getUniqueId());
        }
    }

    private void restore(Player player) {
        PlayerVisualState state = states.get(player.getUniqueId());
        if (state == null) {
            return;
        }
        restoreGlow(player, state);
        restoreTab(player, state);
        states.remove(player.getUniqueId());
    }

    private void restoreGlow(Player player, PlayerVisualState state) {
        if (!state.glowApplied) {
            return;
        }

        Team currentTeam = entryTeam(player);
        if (currentTeam != null && TEAM_NAME.equals(currentTeam.getName())) {
            currentTeam.removeEntry(player.getName());
            if (state.originalTeamName != null) {
                Scoreboard scoreboard = mainScoreboard();
                Team original = scoreboard == null ? null : scoreboard.getTeam(state.originalTeamName);
                if (original != null) {
                    original.addEntry(player.getName());
                }
            }
        }
        player.setGlowing(state.originalGlowing);
        state.glowApplied = false;
    }

    private static void restoreTab(Player player, PlayerVisualState state) {
        if (!state.tabApplied) {
            return;
        }
        player.playerListName(state.originalPlayerListName);
        state.tabApplied = false;
    }

    private void styleDroppedItem(Item item) {
        SpearTier.fromItem(item.getItemStack()).ifPresent(tier -> {
            item.customName(Component.text(
                tier.displayName() + " Spear",
                settings.color().textColor()
            ));
            item.setCustomNameVisible(true);
        });
    }

    private Team ensureGlowTeam() {
        Scoreboard scoreboard = mainScoreboard();
        if (scoreboard == null) {
            return null;
        }
        Team team = scoreboard.getTeam(TEAM_NAME);
        return team == null ? scoreboard.registerNewTeam(TEAM_NAME) : team;
    }

    private Team existingGlowTeam() {
        Scoreboard scoreboard = mainScoreboard();
        return scoreboard == null ? null : scoreboard.getTeam(TEAM_NAME);
    }

    private static Team entryTeam(Player player) {
        Scoreboard scoreboard = mainScoreboard();
        return scoreboard == null ? null : scoreboard.getEntryTeam(player.getName());
    }

    private static Scoreboard mainScoreboard() {
        return Bukkit.getScoreboardManager() == null
            ? null
            : Bukkit.getScoreboardManager().getMainScoreboard();
    }

    private static final class PlayerVisualState {
        private boolean originalGlowing;
        private String originalTeamName;
        private Component originalPlayerListName;
        private boolean glowApplied;
        private boolean tabApplied;
    }
}
