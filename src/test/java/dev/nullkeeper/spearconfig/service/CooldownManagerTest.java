/*
 * Spear Config
 * Copyright (C) 2026 NullKeeper-dev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 */
package dev.nullkeeper.spearconfig.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nullkeeper.spearconfig.model.AttackType;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class CooldownManagerTest {
    @Test
    void tracksJabAndLungeIndependently() {
        AtomicLong time = new AtomicLong();
        CooldownManager manager = new CooldownManager(time::get);
        UUID playerId = UUID.randomUUID();

        assertTrue(manager.tryUse(playerId, AttackType.JAB, 3).allowed());
        assertFalse(manager.tryUse(playerId, AttackType.JAB, 3).allowed());
        assertTrue(manager.tryUse(playerId, AttackType.LUNGE, 5).allowed());

        time.addAndGet(Duration.ofSeconds(3).toNanos());
        assertTrue(manager.tryUse(playerId, AttackType.JAB, 3).allowed());
        assertFalse(manager.tryUse(playerId, AttackType.LUNGE, 5).allowed());
    }

    @Test
    void zeroSecondsDisablesCooldown() {
        CooldownManager manager = new CooldownManager(() -> 0L);
        UUID playerId = UUID.randomUUID();

        assertTrue(manager.tryUse(playerId, AttackType.JAB, 0).allowed());
        assertTrue(manager.tryUse(playerId, AttackType.JAB, 0).allowed());
    }
}
