package com.soulscombat;

import com.soulscombat.network.NetworkManager;
import com.soulscombat.server.CombatManager;
import com.soulscombat.server.WeaponMovesetManager;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

@Mod(SoulsCombat.MOD_ID)
public final class SoulsCombat {
    public static final String MOD_ID = "soulscombat";

    public SoulsCombat(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, CombatConfig.SPEC);
        modBus.addListener(NetworkManager::register);
        NeoForge.EVENT_BUS.register(new CombatManager());
        NeoForge.EVENT_BUS.addListener(WeaponMovesetManager::addReloadListener);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
