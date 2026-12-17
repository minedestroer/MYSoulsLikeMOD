package com.soulscombat.network;

import com.soulscombat.client.ClientCombatState;
import com.soulscombat.core.AttackDefinition;
import com.soulscombat.server.CombatManager;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class NetworkManager {
    private NetworkManager() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(Payloads.Input.TYPE, Payloads.Input.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                CombatManager.handleInput(player, payload.attack());
            }
        });
        // Lambdas, not method refs, so a dedicated server never loads the client class.
        registrar.playToClient(Payloads.Attack.TYPE, Payloads.Attack.CODEC,
                (payload, context) -> ClientCombatState.onAttack(payload));
        registrar.playToClient(Payloads.Stop.TYPE, Payloads.Stop.CODEC,
                (payload, context) -> ClientCombatState.onStop(payload.entityId()));
    }

    private static Payloads.Attack message(ServerPlayer player, AttackDefinition a, float yaw, int startTick) {
        return new Payloads.Attack(player.getId(), a.animation(), a.duration(), startTick,
                a.lungeTick(), a.lungeStrength(), yaw);
    }

    public static void broadcastAttack(ServerPlayer player, AttackDefinition attack, float yaw, int startTick) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, message(player, attack, yaw, startTick));
    }

    public static void sendAttack(ServerPlayer viewer, ServerPlayer attacker, AttackDefinition attack,
                                  float yaw, int startTick) {
        PacketDistributor.sendToPlayer(viewer, message(attacker, attack, yaw, startTick));
    }

    public static void broadcastStop(ServerPlayer player) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new Payloads.Stop(player.getId()));
    }
}
