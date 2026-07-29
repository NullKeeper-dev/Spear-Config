/*
 * Spear Config
 * Copyright (C) 2026 NullKeeper-dev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 */
package dev.nullkeeper.spearconfig.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class SpearTierTest {
    @Test
    void exposesAllSevenPaperSpearMaterials() {
        assertEquals(7, SpearTier.values().length);
        assertEquals(
            Set.of(
                Material.WOODEN_SPEAR,
                Material.STONE_SPEAR,
                Material.COPPER_SPEAR,
                Material.IRON_SPEAR,
                Material.GOLDEN_SPEAR,
                Material.DIAMOND_SPEAR,
                Material.NETHERITE_SPEAR
            ),
            Set.of(SpearTier.values()).stream()
                .map(SpearTier::material)
                .collect(Collectors.toSet())
        );
    }

    @Test
    void resolvesCommandKeysAndMaterials() {
        assertEquals(SpearTier.GOLD, SpearTier.fromKey("gold").orElseThrow());
        assertEquals(
            SpearTier.NETHERITE,
            SpearTier.fromMaterial(Material.NETHERITE_SPEAR).orElseThrow()
        );
        assertTrue(SpearTier.fromMaterial(Material.TRIDENT).isEmpty());
    }
}
