package com.soulscombat.server;

import com.soulscombat.core.AttackDefinition;
import com.soulscombat.core.AttackType;
import com.soulscombat.network.NetworkManager;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Authoritative combat loop. The client only says "I pressed light/heavy"; everything about
 * timing, targets and damage is decided here.
 */
public final class CombatManager {
    private static final Map<UUID, CombatSession> SESSIONS = new HashMap<>();

    public static void handleInput(ServerPlayer player, AttackType type) {
        if (!canFight(player)) return;
        var moveset = WeaponMovesetManager.forStack(player.getMainHandItem()).orElse(null);
        if (moveset == null) return;

        var session = SESSIONS.computeIfAbsent(player.getUUID(), id -> new CombatSession());
        if (session.state.isAttacking() && weaponChanged(player, session)) interrupt(player, session);
        session.state.input(type, moveset).ifPresent(attack -> begin(player, session, attack));
    }

    private static void begin(ServerPlayer player, CombatSession session, AttackDefinition attack) {
        session.weapon = player.getMainHandItem();
        session.slot = player.getInventory().selected;
        session.facingYaw = player.getYRot();
        session.alreadyHit.clear();
        player.stopUsingItem();
        NetworkManager.broadcastAttack(player, attack, session.facingYaw, 0);
    }

    private static boolean canFight(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isSleeping() && !player.isPassenger();
    }

    private static boolean weaponChanged(ServerPlayer player, CombatSession session) {
        return player.getInventory().selected != session.slot || player.getMainHandItem() != session.weapon;
    }

    private static void interrupt(ServerPlayer player, CombatSession session) {
        if (session.state.isAttacking()) NetworkManager.broadcastStop(player);
        session.state.reset();
        session.alreadyHit.clear();
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var session = SESSIONS.get(player.getUUID());
        if (session == null) return;

        if (session.state.isAttacking() && (!canFight(player) || weaponChanged(player, session))) {
            interrupt(player, session);
            return;
        }
        // Resolve hits for the current tick first, then advance, so tick 0 is never skipped.
        if (session.state.phase() == com.soulscombat.core.CombatStateMachine.Phase.ACTIVE) {
            HitDetectionManager.resolve(player, session);
        }
        session.state.tick().ifPresent(attack -> begin(player, session, attack));
    }

    /** Vanilla melee is disabled while holding a combat weapon, even for modified clients. */
    @SubscribeEvent
    public void onVanillaAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && WeaponMovesetManager.forStack(player.getMainHandItem()).isPresent()) {
            event.setCanceled(true);
        }
    }

    /** Late joiners see the rest of an attack that is already in progress. */
    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer) {
            var session = SESSIONS.get(target.getUUID());
            if (session != null && session.state.isAttacking()) {
                NetworkManager.sendAttack(viewer, target, session.state.current(),
                        session.facingYaw, session.state.tickInAttack());
            }
        }
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            var session = SESSIONS.get(player.getUUID());
            if (session != null) interrupt(player, session);
        }
    }

    @SubscribeEvent
    public void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            var session = SESSIONS.remove(player.getUUID());
            if (session != null) NetworkManager.broadcastStop(player);
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SESSIONS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        SESSIONS.remove(event.getEntity().getUUID());
    }
}
