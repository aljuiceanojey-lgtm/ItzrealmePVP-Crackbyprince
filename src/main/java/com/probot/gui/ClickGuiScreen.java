package com.probot.gui;

import com.probot.ProBotClient;
import com.probot.module.AutoCrystalModule;
import com.probot.module.AutoElytraMaceModule;
import com.probot.module.AutoSwordModule;
import com.probot.module.AutoTotemModule;
import com.probot.module.ModuleManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ClickGuiScreen extends Screen {
    private static int selectedTab = 0;

    private int panelX;
    private int panelY;
    private final int panelWidth = 430;
    private final int panelHeight = 250;

    public ClickGuiScreen(Component title) {
        super(title);
    }

    @Override
    protected void init() {
        super.init();
        this.clearWidgets();

        this.panelX = (this.width - this.panelWidth) / 2;
        this.panelY = (this.height - this.panelHeight) / 2;

        ModuleManager mm = ProBotClient.getModuleManager();
        AutoSwordModule sword = mm.getAutoSwordModule();
        AutoCrystalModule crystal = mm.getAutoCrystalModule();
        AutoElytraMaceModule mace = mm.getAutoElytraMaceModule();
        AutoTotemModule totem = mm.getAutoTotemModule();

        int sidebarX = panelX + 12;
        int tabStartY = panelY + 42;
        int tabHeight = 24;
        int tabGap = 6;

        addModuleSidebarRow(sidebarX, tabStartY, 0, "Auto CPVP Sword", sword.isEnabled(), () -> sword.setEnabled(!sword.isEnabled()));
        addModuleSidebarRow(sidebarX, tabStartY + (tabHeight + tabGap), 1, "Auto Crystal PvP", crystal.isEnabled(), () -> crystal.setEnabled(!crystal.isEnabled()));
        addModuleSidebarRow(sidebarX, tabStartY + (tabHeight + tabGap) * 2, 2, "Auto Elytra Mace", mace.isEnabled(), () -> mace.setEnabled(!mace.isEnabled()));
        addModuleSidebarRow(sidebarX, tabStartY + (tabHeight + tabGap) * 3, 3, "Auto Totem", totem.isEnabled(), () -> totem.setEnabled(!totem.isEnabled()));

        int cfgX = panelX + 198;
        int cfgY = panelY + 62;
        int cfgWidth = 216;
        int rowStep = 28;

        if (selectedTab == 0) {
            addSettingButton(cfgX, cfgY, cfgWidth, "Target Nearest Only", sword.isTargetNearestOnly(), () -> sword.setTargetNearestOnly(!sword.isTargetNearestOnly()));
            addSettingButton(cfgX, cfgY + rowStep, cfgWidth, "Target Players", sword.isTargetPlayers(), () -> sword.setTargetPlayers(!sword.isTargetPlayers()));
            addSettingButton(cfgX, cfgY + rowStep * 2, cfgWidth, "Target Mobs", sword.isTargetMobs(), () -> sword.setTargetMobs(!sword.isTargetMobs()));
            addSettingButton(cfgX, cfgY + rowStep * 3, cfgWidth, "Auto Web (1 Web Only)", sword.isAutoWebSingle(), () -> sword.setAutoWebSingle(!sword.isAutoWebSingle()));
            addSettingButton(cfgX, cfgY + rowStep * 4, cfgWidth, "Low HP Web + Run + Gap", sword.isLowHpWebRunGap(), () -> sword.setLowHpWebRunGap(!sword.isLowHpWebRunGap()));
        } else if (selectedTab == 1) {
            addSettingButton(cfgX, cfgY, cfgWidth, "Target Players", crystal.isTargetPlayers(), () -> crystal.setTargetPlayers(!crystal.isTargetPlayers()));
            addSettingButton(cfgX, cfgY + rowStep, cfgWidth, "Target Mobs", crystal.isTargetMobs(), () -> crystal.setTargetMobs(!crystal.isTargetMobs()));
            addSettingButton(cfgX, cfgY + rowStep * 2, cfgWidth, "Safe Path Auto Pearl", crystal.isSafePathAutoPearl(), () -> crystal.setSafePathAutoPearl(!crystal.isSafePathAutoPearl()));
            addSettingButton(cfgX, cfgY + rowStep * 3, cfgWidth, "Smart Auto Obsidian", crystal.isSmartAutoObsidian(), () -> crystal.setSmartAutoObsidian(!crystal.isSmartAutoObsidian()));
            addSettingButton(cfgX, cfgY + rowStep * 4, cfgWidth, "Safe Hole Auto Anchor", crystal.isSafeHoleAutoAnchor(), () -> crystal.setSafeHoleAutoAnchor(!crystal.isSafeHoleAutoAnchor()));
        } else if (selectedTab == 2) {
            addSettingButton(cfgX, cfgY, cfgWidth, "Mace Target Players", mace.isMaceTargetPlayers(), () -> mace.setMaceTargetPlayers(!mace.isMaceTargetPlayers()));
            addSettingButton(cfgX, cfgY + rowStep, cfgWidth, "Mace Target Mobs", mace.isMaceTargetMobs(), () -> mace.setMaceTargetMobs(!mace.isMaceTargetMobs()));
        } else if (selectedTab == 3) {
            addSettingButton(cfgX, cfgY, cfgWidth, "Auto Totem", totem.isEnabled(), () -> totem.setEnabled(!totem.isEnabled()));
            this.addRenderableWidget(
                    Button.builder(
                            Component.literal("Totem Swap Speed: " + totem.getSwapSpeed().getLabel()),
                            btn -> {
                                totem.cycleSwapSpeed();
                                this.init();
                            }
                    ).bounds(cfgX, cfgY + rowStep, cfgWidth, 22).build()
            );
        }
    }

    private void addModuleSidebarRow(int x, int y, int tabIndex, String name, boolean moduleEnabled, Runnable onToggle) {
        String stateTag = moduleEnabled ? "[ON]" : "[OFF]";
        this.addRenderableWidget(
                Button.builder(
                        Component.literal(name + " " + stateTag),
                        btn -> {
                            onToggle.run();
                            this.init();
                        }
                ).bounds(x, y, 132, 22).build()
        );

        String cfgTag = (selectedTab == tabIndex) ? "> CFG <" : "CFG";
        this.addRenderableWidget(
                Button.builder(
                        Component.literal(cfgTag),
                        btn -> {
                            selectedTab = tabIndex;
                            this.init();
                        }
                ).bounds(x + 136, y, 40, 22).build()
        );
    }

    private void addSettingButton(int x, int y, int width, String settingName, boolean currentValue, Runnable onClick) {
        String statusText = currentValue ? "ON" : "OFF";
        this.addRenderableWidget(
                Button.builder(
                        Component.literal(settingName + ": " + statusText),
                        btn -> {
                            onClick.run();
                            this.init();
                        }
                ).bounds(x, y, width, 22).build()
        );
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0x88080A10);

        graphics.fill(panelX - 2, panelY - 2, panelX + panelWidth + 2, panelY + panelHeight + 2, 0xFF00C8FF);
        graphics.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0xF212151E);

        graphics.fill(panelX, panelY, panelX + panelWidth, panelY + 30, 0xFF1A2030);
        graphics.drawCenteredString(this.font, "PROBOT 1.21.11 PVP CLIENT  |  ANTI-CHEAT SAFE", panelX + panelWidth / 2, panelY + 11, 0xFF00E5FF);

        graphics.fill(panelX + 190, panelY + 34, panelX + 192, panelY + panelHeight - 10, 0xFF283246);

        String activeTitle = switch (selectedTab) {
            case 0 -> "CFG: AUTO CPVP SWORD";
            case 1 -> "CFG: AUTO CRYSTAL PVP";
            case 2 -> "CFG: AUTO ELYTRA MACE (" + ProBotClient.getModuleManager().getAutoElytraMaceModule().getCurrentPhase().name() + ")";
            default -> "CFG: AUTO TOTEM";
        };
        graphics.drawString(this.font, activeTitle, panelX + 200, panelY + 42, 0xFFFFFFFF, true);

        String footerText = "Silent Same-Tick Rotations  |  Legit Keys  |  Press C / Right Shift / ESC";
        graphics.drawCenteredString(this.font, footerText, panelX + panelWidth / 2, panelY + panelHeight - 16, 0xFF8CA0B8);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
