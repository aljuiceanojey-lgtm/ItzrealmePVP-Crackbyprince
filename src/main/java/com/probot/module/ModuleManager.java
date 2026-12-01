package com.probot.module;

import net.minecraft.client.Minecraft;

public class ModuleManager {
    private final AutoSwordModule autoSwordModule = new AutoSwordModule();
    private final AutoCrystalModule autoCrystalModule = new AutoCrystalModule();
    private final AutoElytraMaceModule autoElytraMaceModule = new AutoElytraMaceModule();
    private final AutoTotemModule autoTotemModule = new AutoTotemModule();

    public void init() {
    }

    public void onTick(Minecraft mc) {
        autoTotemModule.onTick(mc);
        autoSwordModule.onTick(mc);
        autoCrystalModule.onTick(mc);
        autoElytraMaceModule.onTick(mc);
    }

    public AutoSwordModule getAutoSwordModule() {
        return autoSwordModule;
    }

    public AutoCrystalModule getAutoCrystalModule() {
        return autoCrystalModule;
    }

    public AutoElytraMaceModule getAutoElytraMaceModule() {
        return autoElytraMaceModule;
    }

    public AutoTotemModule getAutoTotemModule() {
        return autoTotemModule;
    }
}
