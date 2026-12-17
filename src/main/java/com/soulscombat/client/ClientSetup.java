package com.soulscombat.client;

import com.soulscombat.SoulsCombat;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client-only entry point. */
@Mod(value = SoulsCombat.MOD_ID, dist = Dist.CLIENT)
public final class ClientSetup {
    public ClientSetup(IEventBus modBus) {
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(AnimationManager::register));
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(CombatInputHandler.HEAVY_ATTACK));
        modBus.addListener((RegisterClientReloadListenersEvent event) ->
                event.registerReloadListener(WeaponAnimationRegistry.INSTANCE));
        NeoForge.EVENT_BUS.register(new CombatInputHandler());
    }
}
