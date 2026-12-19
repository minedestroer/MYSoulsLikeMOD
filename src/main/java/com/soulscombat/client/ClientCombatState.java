package com.soulscombat.client;

import com.soulscombat.network.Payloads;
import com.soulscombat.client.animation.CombatAnimationController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;

/** Client mirror of who is mid-attack. Cosmetic and movement only; the server owns hits. */
public final class ClientCombatState {
    private static final Map<Integer, Active> ATTACKS = new HashMap<>();

    private static final class Active {
        final Payloads.Attack info;
        int tick;

        Active(Payloads.Attack info) {
            this.info = info;
            this.tick = info.startTick();
        }
    }

    private ClientCombatState() {}

    public static void onAttack(Payloads.Attack payload) {
        var player = find(payload.entityId());
        if (player == null) return;
        // Still mid-swing when the next one arrives: blend the two instead of restarting from idle.
        boolean chained = payload.startTick() == 0 && ATTACKS.containsKey(payload.entityId());
        ATTACKS.put(payload.entityId(), new Active(payload));
        AnimationManager.play(player, payload.animation(), payload.startTick(), chained);
    }

    public static void onStop(int entityId) {
        ATTACKS.remove(entityId);
        var player = find(entityId);
        if (player != null) AnimationManager.stop(player);
    }

    static boolean isLocalPlayerAttacking() {
        var player = Minecraft.getInstance().player;
        return player != null && ATTACKS.containsKey(player.getId());
    }

    static void clear() {
        ATTACKS.clear();
    }

    static void tick() {
        ATTACKS.entrySet().removeIf(entry -> {
            var player = find(entry.getKey());
            if (player == null) return true;
            Active attack = entry.getValue();
            player.yBodyRot = attack.info.facingYaw(); // body commits to the swing direction
            // Movement is client-authoritative in Minecraft, so the owner applies the lunge.
            if (player == Minecraft.getInstance().player && attack.tick == attack.info.lungeTick()
                    && attack.info.lungeStrength() > 0 && player.onGround()) {
                float yaw = attack.info.facingYaw() * Mth.DEG_TO_RAD;
                float power = attack.info.lungeStrength();
                player.push(-Mth.sin(yaw) * power, 0, Mth.cos(yaw) * power);
            }
            attack.tick++;
            // Start blending back to the stance before the attack animation runs out.
            if (attack.tick == attack.info.duration() - CombatAnimationController.RECOVERY_FADE) {
                AnimationManager.finish(player);
            }
            return attack.tick >= attack.info.duration();
        });
    }

    private static AbstractClientPlayer find(int entityId) {
        var level = Minecraft.getInstance().level;
        return level != null && level.getEntity(entityId) instanceof AbstractClientPlayer p ? p : null;
    }
}
