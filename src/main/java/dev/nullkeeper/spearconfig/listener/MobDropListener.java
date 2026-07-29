/*
 * Spear Config
 * Copyright (C) 2026 NullKeeper-dev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 */
package dev.nullkeeper.spearconfig.listener;

import dev.nullkeeper.spearconfig.config.PluginSettings;
import dev.nullkeeper.spearconfig.model.SpearTier;
import java.util.EnumSet;
import java.util.Set;
import org.bukkit.entity.EntityType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;

public final class MobDropListener implements Listener {
    private static final Set<EntityType> NATURAL_SPEAR_MOBS = EnumSet.of(
        EntityType.ZOMBIE,
        EntityType.HUSK,
        EntityType.ZOMBIE_VILLAGER,
        EntityType.ZOMBIE_HORSE,
        EntityType.CAMEL_HUSK,
        EntityType.PIGLIN,
        EntityType.ZOMBIFIED_PIGLIN
    );

    private final PluginSettings settings;

    public MobDropListener(PluginSettings settings) {
        this.settings = settings;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEntityDeath(EntityDeathEvent event) {
        if (!settings.blockMobDrop() || !NATURAL_SPEAR_MOBS.contains(event.getEntityType())) {
            return;
        }
        event.getDrops().removeIf(item -> SpearTier.fromItem(item).isPresent());
    }
}
