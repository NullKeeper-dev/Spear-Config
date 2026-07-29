/*
 * Spear Config
 * Copyright (C) 2026 NullKeeper-dev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 */
package dev.nullkeeper.spearconfig.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.nullkeeper.spearconfig.model.SpearTier;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.inventory.ItemStackMock;

@Disabled("MockBukkit 4.110.0 does not yet provide Paper 26.1+ registry data")
class SpearTrackerMockBukkitTest {
    @Test
    void countsSpearStacksByTierAndIgnoresOtherItems() {
        ItemStack wood = new ItemStackMock(Material.WOODEN_SPEAR, 2);
        ItemStack diamond = new ItemStackMock(Material.DIAMOND_SPEAR, 1);
        ItemStack other = new ItemStackMock(Material.TRIDENT, 4);

        Map<SpearTier, Integer> counts = SpearTracker.countContents(
            new ItemStack[] {wood, diamond, other}
        );

        assertEquals(2, counts.get(SpearTier.WOOD));
        assertEquals(1, counts.get(SpearTier.DIAMOND));
        assertEquals(0, counts.get(SpearTier.NETHERITE));
    }
}
