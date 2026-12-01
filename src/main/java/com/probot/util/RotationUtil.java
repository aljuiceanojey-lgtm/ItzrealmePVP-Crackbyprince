package com.probot.util;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class RotationUtil {
    private RotationUtil() {
    }

    public static float[] getRotationsTo(LocalPlayer player, Vec3 targetPos) {
        Vec3 eyePos = player.getEyePosition();
        double diffX = targetPos.x - eyePos.x;
        double diffY = targetPos.y - eyePos.y;
        double diffZ = targetPos.z - eyePos.z;
        double horizontalDist = Math.sqrt(diffX * diffX + diffZ * diffZ);

        float yaw = (float) (Mth.atan2(diffZ, diffX) * (180.0 / Math.PI)) - 90.0f;
        float pitch = (float) (-(Mth.atan2(diffY, horizontalDist) * (180.0 / Math.PI)));

        return new float[]{Mth.wrapDegrees(yaw), Mth.clamp(pitch, -90.0f, 90.0f)};
    }

    public static void rotateBodyAndHeadOnly(LocalPlayer player, Vec3 targetPos) {
        float[] rots = getRotationsTo(player, targetPos);
        player.yBodyRot = rots[0];
        player.yHeadRot = rots[0];
    }

    public static void rotateBodyAndHeadToEntity(LocalPlayer player, Entity target) {
        Vec3 aimPoint = target.position().add(0.0, target.getBbHeight() * 0.65, 0.0);
        rotateBodyAndHeadOnly(player, aimPoint);
    }

    public static void executeWithSameTickRotation(LocalPlayer player, float targetYaw, float targetPitch, Runnable action) {
        float originalYaw = player.getYRot();
        float originalPitch = player.getXRot();
        try {
            player.setYRot(targetYaw);
            player.setXRot(targetPitch);
            player.yHeadRot = targetYaw;
            player.yBodyRot = targetYaw;
            action.run();
        } finally {
            player.setYRot(originalYaw);
            player.setXRot(originalPitch);
        }
    }
}
