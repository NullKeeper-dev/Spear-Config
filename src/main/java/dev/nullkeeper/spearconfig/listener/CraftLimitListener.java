/*
 * Spear Config
 * Copyright (C) 2026 NullKeeper-dev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 */
package dev.nullkeeper.spearconfig.listener;

import dev.nullkeeper.spearconfig.SpearConfigPlugin;
import dev.nullkeeper.spearconfig.config.PluginSettings;
import dev.nullkeeper.spearconfig.model.SpearTier;
import dev.nullkeeper.spearconfig.service.SpearTracker;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class CraftLimitListener implements Listener {
    private final SpearConfigPlugin plugin;
    private final PluginSettings settings;
    private final SpearTracker tracker;

    public CraftLimitListener(
        SpearConfigPlugin plugin,
        PluginSettings settings,
        SpearTracker tracker
    ) {
        this.plugin = plugin;
        this.settings = settings;
        this.tracker = tracker;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        SpearTier tier = recipeTier(event.getRecipe() == null ? null : event.getRecipe().getResult());
        if (tier == null || !isAtLimit(tier)) {
            return;
        }
        event.getInventory().setResult(blockedIndicator(tier));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        SpearTier tier = recipeTier(event.getRecipe().getResult());
        if (tier == null) {
            return;
        }

        int craftedAmount = calculateCraftedAmount(event);
        int limit = settings.limit(tier);
        int tracked = tracker.count(tier);
        int remaining = limit == 0 ? Integer.MAX_VALUE : Math.max(0, limit - tracked);

        if (remaining == 0 || craftedAmount > remaining) {
            event.setCancelled(true);
            if (event.getWhoClicked() instanceof Player player) {
                player.sendMessage(Component.text(
                    remaining == 0
                        ? tier.displayName() + " spear crafting has reached its limit."
                        : "That batch would exceed the " + tier.displayName().toLowerCase()
                            + " spear limit. Craft at most " + remaining + ".",
                    NamedTextColor.RED
                ));
            }
            return;
        }

    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSuccessfulCraft(CraftItemEvent event) {
        SpearTier tier = recipeTier(event.getRecipe().getResult());
        if (tier == null) {
            return;
        }

        int craftedAmount = calculateCraftedAmount(event);
        int limit = settings.limit(tier);
        tracker.increment(tier, craftedAmount);
        if (settings.announcements()) {
            Bukkit.broadcast(Component.text(
                event.getWhoClicked().getName() + " crafted "
                    + craftedAmount + " " + tier.displayName().toLowerCase()
                    + " spear" + (craftedAmount == 1 ? "" : "s") + ".",
                settings.color().textColor()
            ));
            if (limit > 0 && tracker.count(tier) >= limit) {
                Bukkit.broadcast(Component.text(
                    tier.displayName() + " spear crafting has reached its limit of " + limit + ".",
                    NamedTextColor.RED
                ));
            }
        }

        plugin.getServer().getScheduler().runTask(plugin, plugin.getVisualService()::refreshNow);
    }

    private boolean isAtLimit(SpearTier tier) {
        int limit = settings.limit(tier);
        return limit > 0 && tracker.count(tier) >= limit;
    }

    private static SpearTier recipeTier(ItemStack result) {
        return SpearTier.fromItem(result).orElse(null);
    }

    private static int calculateCraftedAmount(CraftItemEvent event) {
        int resultAmount = Math.max(1, event.getRecipe().getResult().getAmount());
        if (!event.isShiftClick()) {
            return resultAmount;
        }

        CraftingInventory inventory = event.getInventory();
        int possibleCrafts = Integer.MAX_VALUE;
        for (ItemStack ingredient : inventory.getMatrix()) {
            if (ingredient != null && !ingredient.getType().isAir()) {
                possibleCrafts = Math.min(possibleCrafts, ingredient.getAmount());
            }
        }
        if (possibleCrafts == Integer.MAX_VALUE) {
            possibleCrafts = 1;
        }
        return Math.max(1, possibleCrafts * resultAmount);
    }

    private ItemStack blockedIndicator(SpearTier tier) {
        int limit = settings.limit(tier);
        ItemStack barrier = new ItemStack(Material.BARRIER);
        ItemMeta meta = barrier.getItemMeta();
        meta.displayName(Component.text(
            tier.displayName() + " Spear Limit Reached",
            NamedTextColor.RED,
            TextDecoration.BOLD
        ));
        meta.lore(List.of(
            Component.text("This recipe is currently unavailable.", NamedTextColor.GRAY),
            Component.text(
                "Tracked: " + tracker.count(tier) + " / " + limit,
                NamedTextColor.YELLOW
            ),
            Component.text(
                "Run /spearconfig refresh after removing spears.",
                NamedTextColor.DARK_GRAY
            )
        ));
        barrier.setItemMeta(meta);
        return barrier;
    }
}
