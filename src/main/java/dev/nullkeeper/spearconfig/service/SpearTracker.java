/*
 * Spear Config
 * Copyright (C) 2026 NullKeeper-dev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 */
package dev.nullkeeper.spearconfig.service;

import dev.nullkeeper.spearconfig.model.SpearTier;
import java.util.EnumMap;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.block.ShulkerBox;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;

public final class SpearTracker {
    private static final int MAXIMUM_CONTAINER_DEPTH = 32;

    private final EnumMap<SpearTier, Integer> tracked = new EnumMap<>(SpearTier.class);

    public SpearTracker() {
        reset();
    }

    public Map<SpearTier, Integer> refreshOnlinePlayers() {
        reset();
        for (Player player : Bukkit.getOnlinePlayers()) {
            merge(countContents(player.getInventory().getContents()));
            merge(countContents(player.getEnderChest().getContents()));
        }
        return snapshot();
    }

    public int count(SpearTier tier) {
        return tracked.getOrDefault(tier, 0);
    }

    public void increment(SpearTier tier, int amount) {
        if (amount <= 0) {
            return;
        }
        tracked.merge(tier, amount, Integer::sum);
    }

    public boolean playerInventoryContainsSpear(Player player) {
        return countAll(player.getInventory().getContents()) > 0;
    }

    public Map<SpearTier, Integer> snapshot() {
        return Map.copyOf(tracked);
    }

    public static Map<SpearTier, Integer> countContents(ItemStack[] contents) {
        EnumMap<SpearTier, Integer> counts = emptyCounts();
        countContents(contents, counts, 0);
        return Map.copyOf(counts);
    }

    public static int countAll(ItemStack[] contents) {
        return countContents(contents).values().stream().mapToInt(Integer::intValue).sum();
    }

    private static void countContents(
        ItemStack[] contents,
        EnumMap<SpearTier, Integer> counts,
        int depth
    ) {
        if (contents == null || depth > MAXIMUM_CONTAINER_DEPTH) {
            return;
        }

        for (ItemStack item : contents) {
            if (item == null || item.getType().isAir()) {
                continue;
            }

            SpearTier.fromItem(item).ifPresent(tier -> counts.merge(tier, item.getAmount(), Integer::sum));

            if (item.getItemMeta() instanceof BlockStateMeta blockStateMeta
                && blockStateMeta.getBlockState() instanceof ShulkerBox shulkerBox) {
                countContents(shulkerBox.getInventory().getContents(), counts, depth + 1);
            }
        }
    }

    private void merge(Map<SpearTier, Integer> counts) {
        counts.forEach((tier, amount) -> tracked.merge(tier, amount, Integer::sum));
    }

    private void reset() {
        tracked.clear();
        tracked.putAll(emptyCounts());
    }

    private static EnumMap<SpearTier, Integer> emptyCounts() {
        EnumMap<SpearTier, Integer> counts = new EnumMap<>(SpearTier.class);
        for (SpearTier tier : SpearTier.values()) {
            counts.put(tier, 0);
        }
        return counts;
    }
}
