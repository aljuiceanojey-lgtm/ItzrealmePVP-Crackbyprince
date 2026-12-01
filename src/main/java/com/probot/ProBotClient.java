package com.probot;

import com.probot.gui.ClickGuiScreen;
import com.probot.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class ProBotClient implements ClientModInitializer {
    private static final ModuleManager MODULE_MANAGER = new ModuleManager();
    private static boolean wasKeyCDown = false;
    private static boolean wasKeyRightShiftDown = false;

    @Override
    public void onInitializeClient() {
        MODULE_MANAGER.init();
    }

    public static ModuleManager getModuleManager() {
        return MODULE_MANAGER;
    }

    public static void onClientTick(Minecraft mc) {
        if (mc == null) {
            return;
        }

        long windowHandle = GLFW.glfwGetCurrentContext();
        if (windowHandle != 0L) {
            boolean cDown = GLFW.glfwGetKey(windowHandle, GLFW.GLFW_KEY_C) == GLFW.GLFW_PRESS;
            boolean rShiftDown = GLFW.glfwGetKey(windowHandle, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;

            boolean cTriggered = cDown && !wasKeyCDown;
            boolean rShiftTriggered = rShiftDown && !wasKeyRightShiftDown;

            wasKeyCDown = cDown;
            wasKeyRightShiftDown = rShiftDown;

            if (cTriggered || rShiftTriggered) {
                if (mc.screen == null && mc.player != null) {
                    mc.setScreen(new ClickGuiScreen(Component.literal("ProBot ClickGUI")));
                } else if (mc.screen instanceof ClickGuiScreen && rShiftTriggered) {
                    mc.setScreen(null);
                }
            }
        }

        if (mc.player != null && mc.level != null && mc.gameMode != null) {
            MODULE_MANAGER.onTick(mc);
        }
    }
}
