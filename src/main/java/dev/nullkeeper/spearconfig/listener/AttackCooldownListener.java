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
import dev.nullkeeper.spearconfig.model.AttackType;
import dev.nullkeeper.spearconfig.model.SpearTier;
import dev.nullkeeper.spearconfig.service.CooldownManager;
import io.papermc.paper.event.entity.EntityLungeEvent;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public final class AttackCooldownListener implements Listener {
    private final PluginSettings settings;
    private final CooldownManager cooldowns;

    public AttackCooldownListener(PluginSettings settings, CooldownManager cooldowns) {
        this.settings = settings;
        this.cooldowns = cooldowns;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onJab(PrePlayerAttackEntityEvent event) {
        if (!event.willAttack()
            || SpearTier.fromItem(event.getPlayer().getInventory().getItemInMainHand()).isEmpty()) {
            return;
        }
        check(event.getPlayer(), AttackType.JAB, event::setCancelled);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onLunge(EntityLungeEvent event) {
        if (!(event.getEntity() instanceof Player player)
            || SpearTier.fromItem(player.getInventory().getItemInMainHand()).isEmpty()) {
            return;
        }
        check(player, AttackType.LUNGE, event::setCancelled);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cooldowns.remove(event.getPlayer().getUniqueId());
    }

    private void check(Player player, AttackType type, Cancellation cancellation) {
        if (!settings.cooldownEnabled(type)) {
            return;
        }
        CooldownManager.CooldownResult result = cooldowns.tryUse(
            player.getUniqueId(),
            type,
            settings.cooldown(type)
        );
        if (result.allowed()) {
            return;
        }

        cancellation.cancel(true);
        double seconds = result.remaining().toNanos() / 1_000_000_000.0;
        player.sendActionBar(Component.text(
            type.displayName() + " cooldown: "
                + String.format(Locale.ROOT, "%.1f", seconds) + "s",
            NamedTextColor.RED
        ));
    }

    @FunctionalInterface
    private interface Cancellation {
        void cancel(boolean cancelled);
    }
}
