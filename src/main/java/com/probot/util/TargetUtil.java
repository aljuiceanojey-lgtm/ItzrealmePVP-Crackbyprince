package com.probot.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

import java.util.Comparator;
import java.util.stream.StreamSupport;

public final class TargetUtil {
    private TargetUtil() {
    }

    public static LivingEntity findTarget(Minecraft mc, boolean targetPlayers, boolean targetMobs, boolean nearestOnly, double maxRange) {
        if (mc.level == null || mc.player == null) {
            return null;
        }
        LocalPlayer self = mc.player;
        double maxDistSqr = maxRange * maxRange;

        Comparator<LivingEntity> comparator = nearestOnly
                ? Comparator.comparingDouble(self::distanceToSqr)
                : Comparator.comparingDouble((LivingEntity e) -> e.getHealth() + e.getAbsorptionAmount())
                .thenComparingDouble(self::distanceToSqr);

        return StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false)
                .filter(entity -> entity instanceof LivingEntity)
                .map(entity -> (LivingEntity) entity)
                .filter(entity -> isValidTarget(self, entity, targetPlayers, targetMobs, maxDistSqr))
                .min(comparator)
                .orElse(null);
    }

    private static boolean isValidTarget(LocalPlayer self, LivingEntity entity, boolean targetPlayers, boolean targetMobs, double maxDistSqr) {
        if (entity == self || !entity.isAlive() || entity.isSpectator()) {
            return false;
        }
        if (self.distanceToSqr(entity) > maxDistSqr) {
            return false;
        }
        if (entity instanceof Player otherPlayer) {
            return targetPlayers && !otherPlayer.isCreative();
        }
        if (entity instanceof Mob) {
            return targetMobs;
        }
        return false;
    }
}
