package com.probot.module;

import com.probot.util.InventoryUtil;
import com.probot.util.MovementUtil;
import com.probot.util.RotationUtil;
import com.probot.util.TargetUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class AutoElytraMaceModule {
    public enum Phase {
        GROUND,
        CLIMBING_HIGH,
        DIVING_SMASH
    }

    private boolean enabled = false;
    private boolean maceTargetPlayers = true;
    private boolean maceTargetMobs = false;

    private Phase currentPhase = Phase.GROUND;
    private int phaseTicks = 0;
    private int rocketCooldownTicks = 0;
    private boolean windChargeUsedThisCycle = false;

    public void onTick(Minecraft mc) {
        if (rocketCooldownTicks > 0) {
            rocketCooldownTicks--;
        }

        if (!enabled) {
            return;
        }

        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null) {
            return;
        }

        LivingEntity target = TargetUtil.findTarget(mc, maceTargetPlayers, maceTargetMobs, true, 48.0);
        if (target == null) {
            ensureChestplateEquipped(mc, player);
            MovementUtil.releaseMovementKeys(mc);
            resetState();
            return;
        }

        RotationUtil.rotateBodyAndHeadToEntity(player, target);
        phaseTicks++;

        switch (currentPhase) {
            case GROUND -> handleGroundPhase(mc, player, target);
            case CLIMBING_HIGH -> handleClimbingHighPhase(mc, player, target);
            case DIVING_SMASH -> handleDivingSmashPhase(mc, player, target);
        }
    }

    private void handleGroundPhase(Minecraft mc, LocalPlayer player, LivingEntity target) {
        double horizontalDist = horizontalDistanceTo(player, target);
        if (horizontalDist > 12.0) {
            MovementUtil.moveTowardWorldPosition(mc, player, target.position(), 0.0f, true, player.horizontalCollision);
            return;
        }

        MovementUtil.moveTowardWorldPosition(mc, player, target.position(), 0.0f, true, true);

        int windChargeSlot = InventoryUtil.findHotbarSlot(player, Items.WIND_CHARGE);
        if (windChargeSlot != -1 && !windChargeUsedThisCycle) {
            int previousSlot = player.getInventory().getSelectedSlot();
            InventoryUtil.selectHotbarSlot(player, windChargeSlot);
            RotationUtil.executeWithSameTickRotation(player, player.getYRot(), 90.0f, () -> {
                mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
                player.swing(InteractionHand.MAIN_HAND);
            });
            InventoryUtil.selectHotbarSlot(player, previousSlot);
            windChargeUsedThisCycle = true;
        }

        if (!player.onGround() || phaseTicks >= 6) {
            transitionTo(Phase.CLIMBING_HIGH);
        }
    }

    private void handleClimbingHighPhase(Minecraft mc, LocalPlayer player, LivingEntity target) {
        equipElytraInChestSlot(mc, player);

        if (!player.isFallFlying() && !player.onGround()) {
            mc.options.keyJump.setDown(phaseTicks % 2 == 0);
            player.tryToStartFallFlying();
        } else {
            mc.options.keyJump.setDown(false);
        }

        Vec3 highApex = new Vec3(target.getX(), target.getY() + 20.0, target.getZ());
        MovementUtil.moveTowardWorldPosition(mc, player, highApex, 0.0f, true, false);

        double altitudeAboveTarget = player.getY() - target.getY();
        if (altitudeAboveTarget < 16.0 && rocketCooldownTicks == 0) {
            int rocketSlot = InventoryUtil.findHotbarSlot(player, Items.FIREWORK_ROCKET);
            if (rocketSlot != -1 && player.isFallFlying()) {
                float[] apexRots = RotationUtil.getRotationsTo(player, highApex);
                float steepClimbPitch = Math.min(-76.0f, apexRots[1]);
                int prevSlot = player.getInventory().getSelectedSlot();
                InventoryUtil.selectHotbarSlot(player, rocketSlot);
                RotationUtil.executeWithSameTickRotation(player, apexRots[0], steepClimbPitch, () -> {
                    mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
                    player.swing(InteractionHand.MAIN_HAND);
                });
                InventoryUtil.selectHotbarSlot(player, prevSlot);
                rocketCooldownTicks = 14;
            } else {
                int spearOrTridentSlot = InventoryUtil.findSpearOrTridentHotbarSlot(player);
                if (spearOrTridentSlot != -1) {
                    float[] apexRots = RotationUtil.getRotationsTo(player, highApex);
                    InventoryUtil.selectHotbarSlot(player, spearOrTridentSlot);
                    RotationUtil.executeWithSameTickRotation(player, apexRots[0], -75.0f, () -> {
                        mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
                    });
                    rocketCooldownTicks = 12;
                }
            }
        }

        boolean reachedPeakHeight = altitudeAboveTarget >= 15.0;
        boolean timedOutOrGrounded = (phaseTicks > 55) || (phaseTicks > 12 && player.onGround());

        if (reachedPeakHeight || timedOutOrGrounded) {
            ensureChestplateEquipped(mc, player);
            mc.options.keyJump.setDown(false);
            transitionTo(Phase.DIVING_SMASH);
        }
    }

    private void handleDivingSmashPhase(Minecraft mc, LocalPlayer player, LivingEntity target) {
        ensureChestplateEquipped(mc, player);
        mc.options.keyJump.setDown(false);

        int maceSlot = InventoryUtil.findHotbarSlot(player, Items.MACE);
        if (maceSlot != -1) {
            InventoryUtil.selectHotbarSlot(player, maceSlot);
        }

        MovementUtil.moveTowardWorldPosition(mc, player, target.position(), 0.0f, true, false);

        double distToTarget = player.distanceTo(target);
        if (distToTarget <= 3.7 && player.fallDistance > 1.5) {
            float[] rots = RotationUtil.getRotationsTo(player, target.position().add(0.0, target.getBbHeight() * 0.5, 0.0));
            RotationUtil.executeWithSameTickRotation(player, rots[0], rots[1], () -> {
                mc.gameMode.attack(player, target);
                player.swing(InteractionHand.MAIN_HAND);
            });
            resetState();
            return;
        }

        if (player.onGround() && phaseTicks > 3) {
            resetState();
        }
    }

    private void equipElytraInChestSlot(Minecraft mc, LocalPlayer player) {
        ItemStack chestStack = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chestStack.is(Items.ELYTRA)) {
            return;
        }
        int elytraMenuSlot = InventoryUtil.findInventoryMenuSlot(player, stack -> stack.is(Items.ELYTRA));
        if (elytraMenuSlot != -1) {
            InventoryUtil.swapInventorySlotWithContainerSlot(mc, player, elytraMenuSlot, InventoryUtil.CHEST_ARMOR_SLOT_ID);
        }
    }

    private void ensureChestplateEquipped(Minecraft mc, LocalPlayer player) {
        ItemStack chestStack = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!chestStack.is(Items.ELYTRA)) {
            return;
        }
        int chestplateMenuSlot = InventoryUtil.findInventoryMenuSlot(player, InventoryUtil::isChestplateItem);
        if (chestplateMenuSlot != -1) {
            InventoryUtil.swapInventorySlotWithContainerSlot(mc, player, chestplateMenuSlot, InventoryUtil.CHEST_ARMOR_SLOT_ID);
        } else {
            int emptyMenuSlot = InventoryUtil.findInventoryMenuSlot(player, ItemStack::isEmpty);
            if (emptyMenuSlot != -1) {
                InventoryUtil.swapInventorySlotWithContainerSlot(mc, player, emptyMenuSlot, InventoryUtil.CHEST_ARMOR_SLOT_ID);
            }
        }
    }

    private double horizontalDistanceTo(LocalPlayer player, LivingEntity target) {
        double dx = player.getX() - target.getX();
        double dz = player.getZ() - target.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private void transitionTo(Phase nextPhase) {
        this.currentPhase = nextPhase;
        this.phaseTicks = 0;
    }

    private void resetState() {
        this.currentPhase = Phase.GROUND;
        this.phaseTicks = 0;
        this.windChargeUsedThisCycle = false;
    }

    public Phase getCurrentPhase() {
        return currentPhase;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        Minecraft mc = Minecraft.getInstance();
        if (!enabled) {
            if (mc.player != null) {
                ensureChestplateEquipped(mc, mc.player);
            }
            MovementUtil.releaseMovementKeys(mc);
            resetState();
        }
    }

    public boolean isMaceTargetPlayers() {
        return maceTargetPlayers;
    }

    public void setMaceTargetPlayers(boolean maceTargetPlayers) {
        this.maceTargetPlayers = maceTargetPlayers;
    }

    public boolean isMaceTargetMobs() {
        return maceTargetMobs;
    }

    public void setMaceTargetMobs(boolean maceTargetMobs) {
        this.maceTargetMobs = maceTargetMobs;
    }
          }
