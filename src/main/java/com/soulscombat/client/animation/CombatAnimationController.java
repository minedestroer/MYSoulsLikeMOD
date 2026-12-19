package com.soulscombat.client.animation;

import dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.api.layered.modifier.SpeedModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;

import java.util.Objects;

/**
 * Drives one player's two combat layers. The stance layer loops underneath; the action layer
 * (higher priority) covers it during attacks and fades out to reveal it again.
 * No Minecraft imports, so transitions are tested against the real library.
 */
public final class CombatAnimationController {
    public static final int STANCE_PRIORITY = 1000;
    public static final int ACTION_PRIORITY = 1500;

    public static final int STANCE_FADE = 5;
    public static final int ATTACK_FADE = 2;
    /** Longer blend when a swing follows another one, so the body flows between them. */
    public static final int CHAIN_FADE = 5;
    /** A chained swing skips this much of its idle lead-in, so it never passes through the idle pose. */
    public static final int CHAIN_SKIP_TICKS = 2;
    public static final int RECOVERY_FADE = 4;
    public static final int INTERRUPT_FADE = 2;

    private final ModifierLayer<IAnimation> stance;
    private final ModifierLayer<IAnimation> action;
    private SpeedModifier stanceSpeed = new SpeedModifier(1f);
    private String stanceId;

    public CombatAnimationController(ModifierLayer<IAnimation> stance, ModifierLayer<IAnimation> action) {
        this.stance = stance;
        this.action = action;
    }

    /** Safe to call every tick: it only transitions when the id changes. Null clears the stance. */
    public void setStance(String id, KeyframeAnimation animation, float speed) {
        String next = animation == null ? null : id;
        if (Objects.equals(next, stanceId)) {
            stanceSpeed.speed = speed;
            return;
        }
        stanceId = next;
        // Stances stay out of first person, where the vanilla hand is clearer.
        // Speed wraps only this loop, never the layer, so it cannot shorten the cross-fade.
        // The outgoing loop keeps its own modifier, and so its own speed, while it fades.
        ModifierLayer<IAnimation> loop = null;
        if (animation != null) {
            stanceSpeed = new SpeedModifier(speed);
            loop = new ModifierLayer<>(null, stanceSpeed);
            loop.setAnimation(new KeyframeAnimationPlayer(animation)); // also links the modifier
        }
        stance.replaceAnimationWithFade(fade(STANCE_FADE), loop, true);
    }

    public void playAction(KeyframeAnimation animation, int startTick) {
        playAction(animation, startTick, false);
    }

    /** @param chained true when this swing starts while the previous one is still on screen */
    public void playAction(KeyframeAnimation animation, int startTick, boolean chained) {
        var player = new KeyframeAnimationPlayer(animation, startTick)
                .setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL)
                .setFirstPersonConfiguration(new FirstPersonConfiguration(true, true, true, true));
        action.replaceAnimationWithFade(fade(chained ? CHAIN_FADE : ATTACK_FADE), player, true);
    }

    /** Blend back to the stance. Call RECOVERY_FADE ticks before the attack ends. */
    public void finishAction() {
        action.replaceAnimationWithFade(fade(RECOVERY_FADE), null);
    }

    public void interruptAction() {
        action.replaceAnimationWithFade(fade(INTERRUPT_FADE), null);
    }

    private static AbstractFadeModifier fade(int ticks) {
        return AbstractFadeModifier.standardFadeIn(ticks, Ease.INOUTSINE);
    }
}
