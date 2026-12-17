package com.soulscombat.core;

/**
 * One swing. All times are in game ticks (20 per second), counted from the start of the attack.
 *
 * <p>Timeline: windup [0, activeStart), active [activeStart, activeEnd), recovery [activeEnd, duration).
 * A buffered follow-up fires at {@code chainTick}. Inputs are accepted from {@code bufferFrom}.
 * Angles are degrees relative to the facing at attack start: negative is the attacker's left.
 */
public record AttackDefinition(
        String id, String animation,
        int activeStart, int activeEnd, int duration, int bufferFrom, int chainTick,
        float damageMultiplier, float reach, float sweepFrom, float sweepTo,
        int lungeTick, float lungeStrength, float extraKnockback) {

    public AttackDefinition {
        require(id != null && !id.isBlank(), "attack id is missing");
        require(animation != null && !animation.isBlank(), id + ": animation is missing");
        require(activeStart >= 0 && activeStart < activeEnd, id + ": need 0 <= activeStart < activeEnd");
        require(activeEnd <= chainTick && chainTick <= duration, id + ": need activeEnd <= chainTick <= duration");
        require(bufferFrom >= 0 && bufferFrom < chainTick, id + ": need 0 <= bufferFrom < chainTick");
        require(damageMultiplier >= 0 && reach > 0, id + ": bad damageMultiplier or reach");
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalArgumentException(message);
    }

    public boolean isActive(int tick) {
        return tick >= activeStart && tick < activeEnd;
    }
}
