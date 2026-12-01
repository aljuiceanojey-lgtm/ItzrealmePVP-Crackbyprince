package com.probot.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.function.Predicate;

public final class InventoryUtil {
    public static final int CHEST_ARMOR_SLOT_ID = 6;
    public static final int OFFHAND_SLOT_ID = 45;

    private InventoryUtil() {
    }

    public static boolean selectHotbarSlot(LocalPlayer player, int slot) {
        if (slot < 0 || slot > 8) {
            return false;
        }
        if (player.getInventory().getSelectedSlot() != slot) {
            player.getInventory().setSelectedSlot(slot);
        }
        return true;
    }

    public static int findHotbarSlot(LocalPlayer player, Item item) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                return i;
            }
        }
        return -1;
    }

    public static int findHotbarSlotMatching(LocalPlayer player, Predicate<ItemStack> predicate) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && predicate.test(stack)) {
                return i;
            }
        }
        return -1;
    }

    public static int findBestSwordHotbarSlot(LocalPlayer player) {
        Item[] priority = new Item[]{
                Items.NETHERITE_SWORD,
                Items.DIAMOND_SWORD,
                Items.IRON_SWORD,
                Items.STONE_SWORD,
                Items.GOLDEN_SWORD,
                Items.WOODEN_SWORD
        };
        for (Item sword : priority) {
            int slot = findHotbarSlot(player, sword);
            if (slot != -1) {
                return slot;
            }
        }
        return findHotbarSlotMatching(player, stack -> stack.is(ItemTags.SWORDS));
    }

    public static int findGoldenAppleHotbarSlot(LocalPlayer player) {
        int enchanted = findHotbarSlot(player, Items.ENCHANTED_GOLDEN_APPLE);
        if (enchanted != -1) {
            return enchanted;
        }
        return findHotbarSlot(player, Items.GOLDEN_APPLE);
    }

    public static int findSpearOrTridentHotbarSlot(LocalPlayer player) {
        int trident = findHotbarSlot(player, Items.TRIDENT);
        if (trident != -1) {
            return trident;
        }
        return findHotbarSlotMatching(player, stack -> {
            String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            return path.contains("spear");
        });
    }

    public static int findInventoryMenuSlot(LocalPlayer player, Predicate<ItemStack> predicate) {
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && predicate.test(stack)) {
                return i < 9 ? i + 36 : i;
            }
        }
        return -1;
    }

    public static boolean isChestplateItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return stack.is(Items.NETHERITE_CHESTPLATE)
                || stack.is(Items.DIAMOND_CHESTPLATE)
                || stack.is(Items.IRON_CHESTPLATE)
                || stack.is(Items.GOLDEN_CHESTPLATE)
                || stack.is(Items.CHAINMAIL_CHESTPLATE)
                || stack.is(Items.LEATHER_CHESTPLATE)
                || stack.is(ItemTags.CHEST_ARMOR);
    }

    public static void swapInventorySlotWithContainerSlot(Minecraft mc, LocalPlayer player, int sourceMenuSlot, int targetContainerSlot) {
        if (mc.gameMode == null || sourceMenuSlot < 0) {
            return;
        }
        int containerId = player.inventoryMenu.containerId;
        mc.gameMode.handleInventoryMouseClick(containerId, sourceMenuSlot, 0, ClickType.PICKUP, player);
        mc.gameMode.handleInventoryMouseClick(containerId, targetContainerSlot, 0, ClickType.PICKUP, player);
        mc.gameMode.handleInventoryMouseClick(containerId, sourceMenuSlot, 0, ClickType.PICKUP, player);
    }
}
