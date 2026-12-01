package com.probot.module;

import com.probot.util.InventoryUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Items;

public class AutoTotemModule {
    public enum SwapSpeed {
        SPEED_1MS("1ms", 1L),
        SPEED_1S("1s", 1000L),
        SPEED_2S("2s", 2000L);

        private final String label;
        private final long delayMillis;

        SwapSpeed(String label, long delayMillis) {
            this.label = label;
            this.delayMillis = delayMillis;
        }

        public String getLabel() {
            return label;
        }

        public long getDelayMillis() {
            return delayMillis;
        }

        public SwapSpeed next() {
            SwapSpeed[] values = values();
            return values[(this.ordinal() + 1) % values.length];
        }
    }

    private boolean enabled = true;
    private SwapSpeed swapSpeed = SwapSpeed.SPEED_1MS;
    private long missingTotemSinceMillis = -1L;

    public void onTick(Minecraft mc) {
        if (!enabled) {
            missingTotemSinceMillis = -1L;
            return;
        }

        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null) {
            return;
        }

        if (player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
            missingTotemSinceMillis = -1L;
            return;
        }

        int totemMenuSlot = InventoryUtil.findInventoryMenuSlot(player, stack -> stack.is(Items.TOTEM_OF_UNDYING));
        if (totemMenuSlot == -1) {
            missingTotemSinceMillis = -1L;
            return;
        }

        long now = System.currentTimeMillis();
        if (missingTotemSinceMillis < 0L) {
            missingTotemSinceMillis = now;
        }

        if (now - missingTotemSinceMillis >= swapSpeed.getDelayMillis()) {
            InventoryUtil.swapInventorySlotWithContainerSlot(mc, player, totemMenuSlot, InventoryUtil.OFFHAND_SLOT_ID);
            missingTotemSinceMillis = -1L;
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            missingTotemSinceMillis = -1L;
        }
    }

    public SwapSpeed getSwapSpeed() {
        return swapSpeed;
    }

    public void setSwapSpeed(SwapSpeed swapSpeed) {
        this.swapSpeed = swapSpeed;
    }

    public void cycleSwapSpeed() {
        this.swapSpeed = this.swapSpeed.next();
    }
}
