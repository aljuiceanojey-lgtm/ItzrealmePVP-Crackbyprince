package com.probot.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class MovementUtil {
    private MovementUtil() {
    }

    public static void moveTowardWorldPosition(Minecraft mc, LocalPlayer player, Vec3 targetPos, float strafeAmount, boolean sprint, boolean jump) {
        double dx = targetPos.x - player.getX();
        double dz = targetPos.z - player.getZ();
        float desiredWorldYaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
        applyRelativeDirectionalKeys(mc, player, desiredWorldYaw, 1.0f, strafeAmount, sprint, jump);
    }

    public static void moveAwayFromWorldPosition(Minecraft mc, LocalPlayer player, Vec3 threatPos, boolean sprint, boolean jump) {
        double dx = player.getX() - threatPos.x;
        double dz = player.getZ() - threatPos.z;
        float awayWorldYaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
        applyRelativeDirectionalKeys(mc, player, awayWorldYaw, 1.0f, 0.0f, sprint, jump);
    }

    public static void applyRelativeDirectionalKeys(Minecraft mc, LocalPlayer player, float desiredWorldYaw, float forwardDrive, float strafeDrive, boolean sprint, boolean jump) {
        float relativeAngleRad = (desiredWorldYaw - player.getYRot()) * Mth.DEG_TO_RAD;
        float cos = Mth.cos(relativeAngleRad);
        float sin = Mth.sin(relativeAngleRad);

        float localForward = forwardDrive * cos - strafeDrive * sin;
        float localLeft = -forwardDrive * sin - strafeDrive * cos;

        boolean pressUp = localForward > 0.25f;
        boolean pressDown = localForward < -0.25f;
        boolean pressLeft = localLeft > 0.25f;
        boolean pressRight = localLeft < -0.25f;

        mc.options.keyUp.setDown(pressUp);
        mc.options.keyDown.setDown(pressDown);
        mc.options.keyLeft.setDown(pressLeft);
        mc.options.keyRight.setDown(pressRight);
        mc.options.keySprint.setDown(sprint && pressUp);
        mc.options.keyJump.setDown(jump);
    }

    public static void releaseMovementKeys(Minecraft mc) {
        mc.options.keyUp.setDown(false);
        mc.options.keyDown.setDown(false);
        mc.options.keyLeft.setDown(false);
        mc.options.keyRight.setDown(false);
        mc.options.keyJump.setDown(false);
        mc.options.keySprint.setDown(false);
    }
}
```

---

### 12. `src/main/java/com/probot/util/TargetUtil.java`

```java
package com.probot.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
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
