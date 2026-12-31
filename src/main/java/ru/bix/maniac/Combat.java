package ru.bix.maniac;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class Combat {
    private static final int TIMEOUT_TICKS = 60 * 20;
    private static final Set<UUID> OPPONENTS = new LinkedHashSet<>();
    private static boolean active;
    private static boolean testMode;
    private static int ticksLeft;

    public static boolean isActive() {
        return active;
    }

    /** Called on the client thread for every damage packet. */
    public static void onDamage(Entity victim, DamageSource source) {
        PlayerEntity me = MinecraftClient.getInstance().player;
        if (me == null || !(victim instanceof PlayerEntity target)) return;
        if (!(source.getAttacker() instanceof PlayerEntity attacker) || attacker == target) return;

        if (target == me) {
            ticksLeft = TIMEOUT_TICKS;
            engage(attacker);
        } else if (attacker == me) {
            if (Config.get().hitsExtendCombat) ticksLeft = TIMEOUT_TICKS;
            engage(target);
        }
    }

    private static void engage(PlayerEntity opponent) {
        // Re-adding moves this player to the end: the last one is the "current" opponent.
        OPPONENTS.remove(opponent.getUuid());
        OPPONENTS.add(opponent.getUuid());
        if (testMode) {
            testMode = false;
            ticksLeft = TIMEOUT_TICKS;
        }
        if (!active) start();
    }

    private static void start() {
        active = true;
        ticksLeft = TIMEOUT_TICKS;
        Monitor.onCombatStart();
        Music.start();
    }

    static void toggleTest() {
        if (!active) {
            testMode = true;
            start();
        } else if (testMode) {
            end();
        }
    }

    static void tick(MinecraftClient client) {
        if (!active) return;
        if (client.player.isDead()) {
            end();
            return;
        }
        if (testMode) return;
        for (PlayerEntity player : client.world.getPlayers()) {
            if (player.isDead()) OPPONENTS.remove(player.getUuid());
        }
        if (OPPONENTS.isEmpty() || --ticksLeft <= 0) end();
    }

    static void end() {
        active = false;
        testMode = false;
        OPPONENTS.clear();
        Music.stop();
    }

    static boolean isOpponent(Entity entity) {
        return entity != null && OPPONENTS.contains(entity.getUuid());
    }

    /** Opponents that are loaded right now, the most recent one last. */
    static List<PlayerEntity> opponents(MinecraftClient client) {
        List<PlayerEntity> result = new ArrayList<>();
        for (UUID uuid : OPPONENTS) {
            for (PlayerEntity player : client.world.getPlayers()) {
                if (player.getUuid().equals(uuid)) result.add(player);
            }
        }
        return result;
    }
}
