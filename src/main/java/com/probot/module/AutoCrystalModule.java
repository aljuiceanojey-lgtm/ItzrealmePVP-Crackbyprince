package com.probot.module;

import com.probot.util.InventoryUtil;
import com.probot.util.MovementUtil;
import com.probot.util.RotationUtil;
import com.probot.util.TargetUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class AutoCrystalModule {
    private boolean enabled = false;
    private boolean targetPlayers = true;
    private boolean targetMobs = false;
    private boolean safePathAutoPearl = true;
    private boolean smartAutoObsidian = true;
    private boolean safeHoleAutoAnchor = true;

    private int pearlCooldownTicks = 0;
    private boolean swordHitPrimedForCrystal = false;
    private BlockPos activeObsidianBase = null;
    private int actionCooldownTicks = 0;

    public void onTick(Minecraft mc) {
        if (pearlCooldownTicks > 0) {
            pearlCooldownTicks--;
        }
        if (actionCooldownTicks > 0) {
            actionCooldownTicks--;
        }

        if (!enabled) {
            return;
        }

        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null) {
            return;
        }

        LivingEntity target = TargetUtil.findTarget(mc, targetPlayers, targetMobs, true, 48.0);
        if (target == null) {
            MovementUtil.releaseMovementKeys(mc);
            swordHitPrimedForCrystal = false;
            activeObsidianBase = null;
            return;
        }

        RotationUtil.rotateBodyAndHeadToEntity(player, target);

        double dist = player.distanceTo(target);
        MovementUtil.moveTowardWorldPosition(
                mc,
                player,
                target.position(),
                0.0f,
                true,
                player.horizontalCollision
        );

        if (safePathAutoPearl && dist > 7.5 && pearlCooldownTicks == 0) {
            if (tryThrowSafePathPearl(mc, player, target)) {
                pearlCooldownTicks = 25;
                return;
            }
        }

        EndCrystal nearbyCrystal = findEndCrystalNearTarget(mc, player, target);
        if (nearbyCrystal != null) {
            detonateEndCrystal(mc, player, nearbyCrystal);
            swordHitPrimedForCrystal = false;
            return;
        }

        if (safeHoleAutoAnchor && isEntityInOrNearHole(mc, target) && dist <= 4.5) {
            if (executeSafeHoleAnchorSequence(mc, player, target)) {
                return;
            }
        }

        boolean sameYLevel = Math.abs(player.getY() - target.getY()) <= 1.25;
        if (sameYLevel && dist <= 3.3 && !swordHitPrimedForCrystal) {
            int swordSlot = InventoryUtil.findBestSwordHotbarSlot(player);
            if (swordSlot != -1 && player.getAttackStrengthScale(0.5f) >= 0.85f) {
                InventoryUtil.selectHotbarSlot(player, swordSlot);
                float[] rots = RotationUtil.getRotationsTo(player, target.position().add(0.0, target.getBbHeight() * 0.6, 0.0));
                RotationUtil.executeWithSameTickRotation(player, rots[0], rots[1], () -> {
                    mc.gameMode.attack(player, target);
                    player.swing(InteractionHand.MAIN_HAND);
                });
                swordHitPrimedForCrystal = true;
                return;
            }
        }

        if (dist <= 4.8) {
            BlockPos crystalBase = findExistingCrystalBase(mc, player, target);
            if (crystalBase == null && smartAutoObsidian) {
                crystalBase = placeSingleSmartObsidianBase(mc, player, target);
            }
            if (crystalBase != null) {
                placeEndCrystalOnBase(mc, player, crystalBase);
            }
        }
    }

    private static AABB boxForBlock(BlockPos pos) {
        return new AABB(
                pos.getX(),
                pos.getY(),
                pos.getZ(),
                pos.getX() + 1.0,
                pos.getY() + 1.0,
                pos.getZ() + 1.0
        );
    }

    private static Vec3 centerOfBlock(BlockPos pos) {
        return new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
    }

    private boolean tryThrowSafePathPearl(Minecraft mc, LocalPlayer player, LivingEntity target) {
        int pearlSlot = InventoryUtil.findHotbarSlot(player, Items.ENDER_PEARL);
        if (pearlSlot == -1 || mc.level == null || mc.gameMode == null) {
            return false;
        }

        Vec3 targetGoal = target.position().add(0.0, 0.5, 0.0);
        float[] baseRots = RotationUtil.getRotationsTo(player, targetGoal);
        float baseYaw = baseRots[0];

        float[] candidatePitches = new float[]{-52.0f, -45.0f, -38.0f, -32.0f, -26.0f, -20.0f, -15.0f, -60.0f};
        float[] yawOffsets = new float[]{0.0f, -4.0f, 4.0f, -8.0f, 8.0f};

        for (float pitch : candidatePitches) {
            for (float yawOffset : yawOffsets) {
                float testYaw = Mth.wrapDegrees(baseYaw + yawOffset);
                if (simulateClearPearlArc(mc, player, testYaw, pitch, targetGoal)) {
                    int prevSlot = player.getInventory().getSelectedSlot();
                    InventoryUtil.selectHotbarSlot(player, pearlSlot);
                    RotationUtil.executeWithSameTickRotation(player, testYaw, pitch, () -> {
                        mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
                        player.swing(InteractionHand.MAIN_HAND);
                    });
                    InventoryUtil.selectHotbarSlot(player, prevSlot);
                    return true;
                }
            }
        }
        return false;
    }

    private boolean simulateClearPearlArc(Minecraft mc, LocalPlayer player, float yaw, float pitch, Vec3 destination) {
        if (mc.level == null) {
            return false;
        }
        Vec3 currentPos = player.getEyePosition();
        float yawRad = yaw * ((float) Math.PI / 180.0f);
        float pitchRad = pitch * ((float) Math.PI / 180.0f);

        double vx = -Mth.sin(yawRad) * Mth.cos(pitchRad) * 1.5;
        double vy = -Mth.sin(pitchRad) * 1.5;
        double vz = Mth.cos(yawRad) * Mth.cos(pitchRad) * 1.5;
        Vec3 velocity = new Vec3(vx, vy, vz);

        for (int step = 0; step < 50; step++) {
            Vec3 nextPos = currentPos.add(velocity);
            BlockHitResult clip = mc.level.clip(new ClipContext(
                    currentPos,
                    nextPos,
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    player
            ));

            if (clip.getType() != HitResult.Type.MISS) {
                if (step < 4) {
                    return false;
                }
                double impactDist = clip.getLocation().distanceTo(destination);
                return impactDist <= 2.6;
            }

            if (nextPos.distanceTo(destination) <= 1.85) {
                return true;
            }

            currentPos = nextPos;
            velocity = velocity.scale(0.99).subtract(0.0, 0.03, 0.0);
        }
        return false;
    }

    private EndCrystal findEndCrystalNearTarget(Minecraft mc, LocalPlayer player, LivingEntity target) {
        if (mc.level == null) {
            return null;
        }
        AABB searchBox = target.getBoundingBox().inflate(4.5);
        List<EndCrystal> crystals = mc.level.getEntitiesOfClass(EndCrystal.class, searchBox, Entity::isAlive);
        for (EndCrystal crystal : crystals) {
            if (player.distanceTo(crystal) <= 4.5f) {
                return crystal;
            }
        }
        return null;
    }

    private void detonateEndCrystal(Minecraft mc, LocalPlayer player, EndCrystal crystal) {
        if (mc.gameMode == null) {
            return;
        }
        float[] rots = RotationUtil.getRotationsTo(player, crystal.position().add(0.0, 0.5, 0.0));
        RotationUtil.executeWithSameTickRotation(player, rots[0], rots[1], () -> {
            mc.gameMode.attack(player, crystal);
            player.swing(InteractionHand.MAIN_HAND);
        });
    }

    private BlockPos findExistingCrystalBase(Minecraft mc, LocalPlayer player, LivingEntity target) {
        if (mc.level == null) {
            return null;
        }
        if (activeObsidianBase != null && isValidCrystalBase(mc, player, activeObsidianBase)
                && target.position().distanceTo(centerOfBlock(activeObsidianBase.above())) <= 4.2) {
            return activeObsidianBase;
        }

        BlockPos targetBlock = target.blockPosition();
        BlockPos bestPos = null;
        double bestScore = Double.MAX_VALUE;

        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 1; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos pos = targetBlock.offset(dx, dy, dz);
                    if (isValidCrystalBase(mc, player, pos)) {
                        double distToTarget = target.position().distanceToSqr(centerOfBlock(pos.above()));
                        if (distToTarget < bestScore) {
                            bestScore = distToTarget;
                            bestPos = pos;
                        }
                    }
                }
            }
        }
        activeObsidianBase = bestPos;
        return bestPos;
    }

    private BlockPos placeSingleSmartObsidianBase(Minecraft mc, LocalPlayer player, LivingEntity target) {
        if (mc.level == null || mc.gameMode == null) {
            return null;
        }
        int obsidianSlot = InventoryUtil.findHotbarSlot(player, Items.OBSIDIAN);
        if (obsidianSlot == -1) {
            return null;
        }

        BlockPos targetFeet = target.blockPosition();
        Direction[] horizontalDirs = new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
        for (Direction dir : horizontalDirs) {
            BlockPos candidate = targetFeet.relative(dir).below();
            BlockPos crystalSpace = candidate.above();
            if (player.position().distanceTo(centerOfBlock(candidate)) <= 4.3
                    && mc.level.getBlockState(candidate).canBeReplaced()
                    && mc.level.getBlockState(crystalSpace).isAir()
                    && mc.level.getEntities((Entity) null, boxForBlock(crystalSpace)).isEmpty()) {

                InventoryUtil.selectHotbarSlot(player, obsidianSlot);
                Vec3 hitVec = centerOfBlock(candidate);
                float[] rots = RotationUtil.getRotationsTo(player, hitVec);
                BlockHitResult placeHit = new BlockHitResult(hitVec, Direction.UP, candidate, false);

                RotationUtil.executeWithSameTickRotation(player, rots[0], rots[1], () -> {
                    mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, placeHit);
                    player.swing(InteractionHand.MAIN_HAND);
                });

                activeObsidianBase = candidate;
                return candidate;
            }
        }
        return null;
    }

    private void placeEndCrystalOnBase(Minecraft mc, LocalPlayer player, BlockPos basePos) {
        if (mc.gameMode == null) {
            return;
        }
        int crystalSlot = InventoryUtil.findHotbarSlot(player, Items.END_CRYSTAL);
        if (crystalSlot == -1) {
            return;
        }

        InventoryUtil.selectHotbarSlot(player, crystalSlot);
        Vec3 topCenter = new Vec3(basePos.getX() + 0.5, basePos.getY() + 1.0, basePos.getZ() + 0.5);
        float[] rots = RotationUtil.getRotationsTo(player, topCenter);
        BlockHitResult hitResult = new BlockHitResult(topCenter, Direction.UP, basePos, false);

        RotationUtil.executeWithSameTickRotation(player, rots[0], rots[1], () -> {
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hitResult);
            player.swing(InteractionHand.MAIN_HAND);
        });
    }

    private boolean isValidCrystalBase(Minecraft mc, LocalPlayer player, BlockPos pos) {
        if (mc.level == null) {
            return false;
        }
        if (player.position().distanceTo(centerOfBlock(pos)) > 4.4) {
            return false;
        }
        BlockState state = mc.level.getBlockState(pos);
        if (!state.is(Blocks.OBSIDIAN) && !state.is(Blocks.BEDROCK)) {
            return false;
        }
        BlockPos above = pos.above();
        if (!mc.level.getBlockState(above).isAir()) {
            return false;
        }
        return mc.level.getEntities((Entity) null, boxForBlock(above)).isEmpty();
    }

    private boolean isEntityInOrNearHole(Minecraft mc, LivingEntity entity) {
        if (mc.level == null) {
            return false;
        }
        BlockPos feet = entity.blockPosition();
        int solidNeighbors = 0;
        Direction[] dirs = new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
        for (Direction dir : dirs) {
            BlockState state = mc.level.getBlockState(feet.relative(dir));
            if (!state.isAir()) {
                solidNeighbors++;
            }
        }
        return solidNeighbors >= 3;
    }

    private boolean executeSafeHoleAnchorSequence(Minecraft mc, LocalPlayer player, LivingEntity target) {
        if (mc.level == null || mc.gameMode == null || actionCooldownTicks > 0) {
            return false;
        }
        int anchorSlot = InventoryUtil.findHotbarSlot(player, Items.RESPAWN_ANCHOR);
        int glowstoneSlot = InventoryUtil.findHotbarSlot(player, Items.GLOWSTONE);
        int obsidianSlot = InventoryUtil.findHotbarSlot(player, Items.OBSIDIAN);
        int swordSlot = InventoryUtil.findBestSwordHotbarSlot(player);

        if (anchorSlot == -1 || glowstoneSlot == -1) {
            return false;
        }

        BlockPos targetFeet = target.blockPosition();
        BlockPos anchorPos = findOrSelectAnchorSpot(mc, player, targetFeet);
        if (anchorPos == null) {
            return false;
        }

        if (obsidianSlot != -1) {
            BlockPos shieldPos = player.blockPosition().relative(player.getDirection());
            if (!shieldPos.equals(anchorPos)
                    && mc.level.getBlockState(shieldPos).canBeReplaced()
                    && player.position().distanceTo(centerOfBlock(anchorPos)) < 2.6) {
                InventoryUtil.selectHotbarSlot(player, obsidianSlot);
                Vec3 shieldVec = centerOfBlock(shieldPos);
                float[] shieldRots = RotationUtil.getRotationsTo(player, shieldVec);
                BlockHitResult shieldHit = new BlockHitResult(shieldVec, Direction.UP, shieldPos, false);
                RotationUtil.executeWithSameTickRotation(player, shieldRots[0], shieldRots[1], () -> {
                    mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, shieldHit);
                    player.swing(InteractionHand.MAIN_HAND);
                });
            }
        }

        BlockState currentAnchorState = mc.level.getBlockState(anchorPos);
        Vec3 anchorVec = centerOfBlock(anchorPos);
        float[] anchorRots = RotationUtil.getRotationsTo(player, anchorVec);
        BlockHitResult anchorHit = new BlockHitResult(anchorVec, Direction.UP, anchorPos, false);

        if (!currentAnchorState.is(Blocks.RESPAWN_ANCHOR)) {
            InventoryUtil.selectHotbarSlot(player, anchorSlot);
            RotationUtil.executeWithSameTickRotation(player, anchorRots[0], anchorRots[1], () -> {
                mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, anchorHit);
                player.swing(InteractionHand.MAIN_HAND);
            });
            actionCooldownTicks = 1;
            return true;
        }

        int charges = currentAnchorState.getValue(RespawnAnchorBlock.CHARGE);
        if (charges == 0) {
            InventoryUtil.selectHotbarSlot(player, glowstoneSlot);
            RotationUtil.executeWithSameTickRotation(player, anchorRots[0], anchorRots[1], () -> {
                mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, anchorHit);
                player.swing(InteractionHand.MAIN_HAND);
            });
            actionCooldownTicks = 1;
            return true;
        }

        int detonateSlot = obsidianSlot != -1 ? obsidianSlot : (swordSlot != -1 ? swordSlot : anchorSlot);
        InventoryUtil.selectHotbarSlot(player, detonateSlot);
        RotationUtil.executeWithSameTickRotation(player, anchorRots[0], anchorRots[1], () -> {
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, anchorHit);
            player.swing(InteractionHand.MAIN_HAND);
        });
        actionCooldownTicks = 2;
        return true;
    }

    private BlockPos findOrSelectAnchorSpot(Minecraft mc, LocalPlayer player, BlockPos targetFeet) {
        if (mc.level == null) {
            return null;
        }
        BlockPos[] candidates = new BlockPos[]{
                targetFeet.above(2),
                targetFeet.north(),
                targetFeet.south(),
                targetFeet.east(),
                targetFeet.west()
        };
        for (BlockPos pos : candidates) {
            if (player.position().distanceTo(centerOfBlock(pos)) <= 4.3
                    && mc.level.getBlockState(pos).is(Blocks.RESPAWN_ANCHOR)) {
                return pos;
            }
        }
        for (BlockPos pos : candidates) {
            if (player.position().distanceTo(centerOfBlock(pos)) <= 4.3
                    && mc.level.getBlockState(pos).canBeReplaced()) {
                return pos;
            }
        }
        return null;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            MovementUtil.releaseMovementKeys(Minecraft.getInstance());
            swordHitPrimedForCrystal = false;
            activeObsidianBase = null;
        }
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

    public boolean isSafePathAutoPearl() {
        return safePathAutoPearl;
    }

    public void setSafePathAutoPearl(boolean safePathAutoPearl) {
        this.safePathAutoPearl = safePathAutoPearl;
    }

    public boolean isSmartAutoObsidian() {
        return smartAutoObsidian;
    }

    public void setSmartAutoObsidian(boolean smartAutoObsidian) {
        this.smartAutoObsidian = smartAutoObsidian;
    }

    public boolean isSafeHoleAutoAnchor() {
        return safeHoleAutoAnchor;
    }

    public void setSafeHoleAutoAnchor(boolean safeHoleAutoAnchor) {
        this.safeHoleAutoAnchor = safeHoleAutoAnchor;
    }
}
