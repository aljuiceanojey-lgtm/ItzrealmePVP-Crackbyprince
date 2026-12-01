package com.probot.module;

import com.probot.util.InventoryUtil;
import com.probot.util.MovementUtil;
import com.probot.util.RotationUtil;
import com.probot.util.TargetUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class AutoSwordModule {
    private boolean enabled = false;
    private boolean targetNearestOnly = true;
    private boolean targetPlayers = true;
    private boolean targetMobs = false;
    private boolean autoWebSingle = true;
    private boolean lowHpWebRunGap = true;

    private int strafeDirection = 1;
    private int strafeSwapTimer = 0;
    private int webbedTargetEntityId = -1;
    private boolean retreatingAndGapping = false;
    private boolean holdingEatKey = false;

    public void onTick(Minecraft mc) {
        if (!enabled) {
            return;
        }

        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null) {
            return;
        }

        LivingEntity target = TargetUtil.findTarget(mc, targetPlayers, targetMobs, targetNearestOnly, 36.0);
        if (target == null) {
            stopEatingIfActive(mc);
            MovementUtil.releaseMovementKeys(mc);
            webbedTargetEntityId = -1;
            retreatingAndGapping = false;
            return;
        }

        if (target.getId() != webbedTargetEntityId) {
            webbedTargetEntityId = -1;
        }

        float currentHp = player.getHealth();
        if (lowHpWebRunGap && currentHp <= 9.0f) {
            retreatingAndGapping = true;
        } else if (retreatingAndGapping && currentHp >= 15.0f) {
            retreatingAndGapping = false;
            stopEatingIfActive(mc);
        }

        if (retreatingAndGapping) {
            handleLowHpWebRunAndGap(mc, player, target);
            return;
        }

        stopEatingIfActive(mc);
        RotationUtil.rotateBodyAndHeadToEntity(player, target);

        if (autoWebSingle && webbedTargetEntityId != target.getId()) {
            if (tryPlaceSingleWebAtEnemyFeet(mc, player, target)) {
                webbedTargetEntityId = target.getId();
            }
        }

        int swordSlot = InventoryUtil.findBestSwordHotbarSlot(player);
        if (swordSlot != -1) {
            InventoryUtil.selectHotbarSlot(player, swordSlot);
        }

        strafeSwapTimer++;
        if (strafeSwapTimer >= 22 || player.hurtTime == 9) {
            strafeDirection = -strafeDirection;
            strafeSwapTimer = 0;
        }

        double distance = player.distanceTo(target);
        float forwardComponent = distance > 3.15 ? 1.0f : (distance < 2.25 ? -0.6f : 0.25f);
        float strafeComponent = distance <= 5.0 ? strafeDirection * 0.9f : 0.0f;
        boolean shouldJumpForCrit = distance <= 3.6 && player.onGround();

        Vec3 targetPos = target.position();
        double dx = targetPos.x - player.getX();
        double dz = targetPos.z - player.getZ();
        float desiredYaw = (float) (Math.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;

        MovementUtil.applyRelativeDirectionalKeys(
                mc,
                player,
                desiredYaw,
                forwardComponent,
                strafeComponent,
                true,
                shouldJumpForCrit || player.horizontalCollision
        );

        if (distance <= 3.25) {
            float charge = player.getAttackStrengthScale(0.5f);
            boolean isFallingForCrit = !player.onGround() && player.fallDistance > 0.075 && player.getDeltaMovement().y < -0.05;
            if (charge >= 0.92f && (isFallingForCrit || (!shouldJumpForCrit && player.fallDistance == 0.0))) {
                float[] rots = RotationUtil.getRotationsTo(player, target.position().add(0.0, target.getBbHeight() * 0.6, 0.0));
                RotationUtil.executeWithSameTickRotation(player, rots[0], rots[1], () -> {
                    mc.gameMode.attack(player, target);
                    player.swing(InteractionHand.MAIN_HAND);
                });
            }
        }
    }

    private void handleLowHpWebRunAndGap(Minecraft mc, LocalPlayer player, LivingEntity target) {
        if (webbedTargetEntityId != target.getId() && player.distanceTo(target) <= 4.3f) {
            if (tryPlaceSingleWebAtEnemyFeet(mc, player, target)) {
                webbedTargetEntityId = target.getId();
            }
        }

        MovementUtil.moveAwayFromWorldPosition(mc, player, target.position(), true, player.horizontalCollision);

        int gapSlot = InventoryUtil.findGoldenAppleHotbarSlot(player);
        if (gapSlot != -1) {
            InventoryUtil.selectHotbarSlot(player, gapSlot);
            mc.options.keyUse.setDown(true);
            holdingEatKey = true;
            if (!player.isUsingItem()) {
                mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
            }
        } else {
            retreatingAndGapping = false;
            stopEatingIfActive(mc);
        }
    }

    private boolean tryPlaceSingleWebAtEnemyFeet(Minecraft mc, LocalPlayer player, LivingEntity target) {
        if (mc.level == null || mc.gameMode == null) {
            return false;
        }
        if (player.distanceTo(target) > 4.25f) {
            return false;
        }
        BlockPos feetPos = target.blockPosition();
        if (mc.level.getBlockState(feetPos).is(Blocks.COBWEB)) {
            return true;
        }
        if (!mc.level.getBlockState(feetPos).canBeReplaced()) {
            return false;
        }
        int webSlot = InventoryUtil.findHotbarSlot(player, Items.COBWEB);
        if (webSlot == -1) {
            return false;
        }

        int previousSlot = player.getInventory().getSelectedSlot();
        InventoryUtil.selectHotbarSlot(player, webSlot);

        Vec3 hitVec = Vec3.atCenterOf(feetPos);
        float[] rots = RotationUtil.getRotationsTo(player, hitVec);
        BlockHitResult hitResult = new BlockHitResult(hitVec, Direction.UP, feetPos, false);

        RotationUtil.executeWithSameTickRotation(player, rots[0], rots[1], () -> {
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hitResult);
            player.swing(InteractionHand.MAIN_HAND);
        });

        InventoryUtil.selectHotbarSlot(player, previousSlot);
        return true;
    }

    private void stopEatingIfActive(Minecraft mc) {
        if (holdingEatKey) {
            mc.options.keyUse.setDown(false);
            holdingEatKey = false;
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            Minecraft mc = Minecraft.getInstance();
            stopEatingIfActive(mc);
            MovementUtil.releaseMovementKeys(mc);
            retreatingAndGapping = false;
            webbedTargetEntityId = -1;
        }
    }

    public boolean isTargetNearestOnly() {
        return targetNearestOnly;
    }

    public void setTargetNearestOnly(boolean targetNearestOnly) {
        this.targetNearestOnly = targetNearestOnly;
    }

    public boolean isTargetPlayers() {
        return targetPlayers;
    }

    public void setTargetPlayers(boolean targetPlayers) {
        this.targetPlayers = targetPlayers;
    }

    public boolean isTargetMobs() {
        return targetMobs;
    }

    public void setTargetMobs(boolean targetMobs) {
        this.targetMobs = targetMobs;
    }

    public boolean isAutoWebSingle() {
        return autoWebSingle;
    }

    public void setAutoWebSingle(boolean autoWebSingle) {
        this.autoWebSingle = autoWebSingle;
    }

    public boolean isLowHpWebRunGap() {
        return lowHpWebRunGap;
    }

    public void setLowHpWebRunGap(boolean lowHpWebRunGap) {
        this.lowHpWebRunGap = lowHpWebRunGap;
    }
}
