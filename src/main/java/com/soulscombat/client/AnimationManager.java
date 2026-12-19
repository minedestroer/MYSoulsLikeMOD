package com.soulscombat.client;

import com.mojang.logging.LogUtils;
import com.soulscombat.SoulsCombat;
import com.soulscombat.client.animation.CombatAnimationController;
import com.soulscombat.client.animation.Stance;
import com.soulscombat.client.animation.StanceSelector;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.MirrorModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Connects Minecraft players to their {@link CombatAnimationController}. */
public final class AnimationManager {
    private static final Logger LOG = LogUtils.getLogger();
    private static final ResourceLocation STANCE_LAYER = SoulsCombat.id("stance");
    private static final ResourceLocation ACTION_LAYER = SoulsCombat.id("action");

    private record Tracked(AbstractClientPlayer player, CombatAnimationController controller, Stance[] stance) {}

    private static final Map<Integer, Tracked> PLAYERS = new HashMap<>();

    private static final Set<String> REPORTED_MISSING = new HashSet<>();

    private AnimationManager() {}

    static void register() {
        register(STANCE_LAYER, CombatAnimationController.STANCE_PRIORITY);
        register(ACTION_LAYER, CombatAnimationController.ACTION_PRIORITY);
    }

    private static void register(ResourceLocation id, int priority) {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(id, priority, player -> {
            var layer = new ModifierLayer<IAnimation>();
            var mirror = new MirrorModifier() {
                @Override
                public boolean isEnabled() {
                    return player.getMainArm() == HumanoidArm.LEFT;
                }
            };
            layer.addModifierBefore(mirror);
            return layer;
        });
    }

    @SuppressWarnings("unchecked")
    private static Tracked tracked(AbstractClientPlayer player) {
        var existing = PLAYERS.get(player.getId());
        if (existing != null && existing.player() == player) return existing;

        var data = PlayerAnimationAccess.getPlayerAssociatedData(player);
        var stance = (ModifierLayer<IAnimation>) data.get(STANCE_LAYER);
        var action = (ModifierLayer<IAnimation>) data.get(ACTION_LAYER);
        if (stance == null || action == null) return null;
        var created = new Tracked(player, new CombatAnimationController(stance, action),
                new Stance[]{Stance.NONE});
        PLAYERS.put(player.getId(), created);
        return created;
    }

    private static KeyframeAnimation find(String animationId) {
        if (animationId == null) return null;
        var id = ResourceLocation.parse(animationId);
        if (PlayerAnimationRegistry.getAnimation(id) instanceof KeyframeAnimation animation) return animation;
        if (REPORTED_MISSING.add(animationId)) LOG.warn("Missing animation {}", id);
        return null;
    }

    static void play(AbstractClientPlayer player, String animationId, int startTick, boolean chained) {
        var tracked = tracked(player);
        var animation = find(animationId);
        if (tracked != null && animation != null) tracked.controller().playAction(animation,
                chained ? startTick + CombatAnimationController.CHAIN_SKIP_TICKS : startTick, chained);
    }

    static void finish(AbstractClientPlayer player) {
        var tracked = tracked(player);
        if (tracked != null) tracked.controller().finishAction();
    }

    static void stop(AbstractClientPlayer player) {
        var tracked = tracked(player);
        if (tracked != null) tracked.controller().interruptAction();
    }

    /**
     * Stances are derived from what each client already sees, so they need no packets.
     * Runs every tick for every loaded player.
     */
    static void tickStances() {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        PLAYERS.values().removeIf(t -> level.getEntity(t.player().getId()) != t.player());

        for (AbstractClientPlayer player : level.players()) {
            var tracked = tracked(player);
            if (tracked == null) continue;
            var set = WeaponAnimationRegistry.forStack(player.getMainHandItem()).orElse(null);
            boolean eligible = set != null && ownsPose(player);
            double speed = Math.hypot(player.getX() - player.xo, player.getZ() - player.zo);
            Stance stance = StanceSelector.select(tracked.stance()[0], eligible,
                    !player.onGround(), player.isSprinting(), speed);
            tracked.stance()[0] = stance;

            String id = set == null ? null : set.animation(stance);
            tracked.controller().setStance(id, find(id), StanceSelector.playbackSpeed(stance, speed));
        }
    }

    private static boolean ownsPose(AbstractClientPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isPassenger() && !player.isSleeping()
                && !player.isSwimming() && !player.isFallFlying() && !player.isCrouching()
                && !player.onClimbable() && !player.isUsingItem() && !player.swinging;
    }

    static void clear() {
        PLAYERS.clear();
    }
}
