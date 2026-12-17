package com.soulscombat.core;

import java.util.Optional;

/**
 * Per-combatant attack state. Pure logic: no Minecraft types, so it is unit-testable and
 * can later drive mobs as well as players.
 *
 * <p>Rules: an attack cannot be cancelled by another attack (commitment). At most one input
 * is buffered, and only inside the buffer window (anti-spam). Combo position survives for
 * {@link #COMBO_GRACE_TICKS} after an attack ends.
 */
public final class CombatStateMachine {
    public static final int COMBO_GRACE_TICKS = 6;

    public enum Phase { IDLE, WINDUP, ACTIVE, RECOVERY }

    private Moveset moveset;
    private AttackDefinition current;
    private AttackType currentType;
    private AttackType buffered;
    private int tick;
    private int step;
    private int graceLeft;
    private int sequence;

    /**
     * Handle an input.
     *
     * @return the attack that started right now, or empty if the input was buffered or dropped
     */
    public Optional<AttackDefinition> input(AttackType type, Moveset weapon) {
        if (current == null) {
            if (weapon != moveset) graceLeft = 0;
            int next = graceLeft > 0 && type == currentType ? step + 1 : 0;
            return Optional.of(start(type, weapon, next));
        }
        if (weapon == moveset && tick >= current.bufferFrom()) buffered = type;
        return Optional.empty();
    }

    /** Advance one game tick. Returns a follow-up attack if a buffered input fired. */
    public Optional<AttackDefinition> tick() {
        if (current == null) {
            if (graceLeft > 0) graceLeft--;
            return Optional.empty();
        }
        tick++;
        if (buffered != null && tick >= current.chainTick()) {
            AttackType type = buffered;
            // Same button continues its chain. Switching button starts the other chain.
            int next = type == currentType ? step + 1 : 0;
            return Optional.of(start(type, moveset, next));
        }
        if (tick >= current.duration()) {
            current = null;
            graceLeft = COMBO_GRACE_TICKS;
        }
        return Optional.empty();
    }

    private AttackDefinition start(AttackType type, Moveset weapon, int requestedStep) {
        var chain = weapon.chain(type);
        moveset = weapon;
        currentType = type;
        step = requestedStep % chain.size();
        current = chain.get(step);
        tick = 0;
        buffered = null;
        graceLeft = 0;
        sequence++;
        return current;
    }

    /** Hard interrupt: death, weapon swap, dimension change, and later stagger. */
    public void reset() {
        current = null;
        currentType = null;
        buffered = null;
        moveset = null;
        tick = step = graceLeft = 0;
    }

    public Phase phase() {
        if (current == null) return Phase.IDLE;
        if (tick < current.activeStart()) return Phase.WINDUP;
        return current.isActive(tick) ? Phase.ACTIVE : Phase.RECOVERY;
    }

    public boolean isAttacking() { return current != null; }
    public AttackDefinition current() { return current; }
    public Moveset moveset() { return moveset; }
    public int tickInAttack() { return tick; }
    /** Changes every time a new attack starts; used to hit each target once per swing. */
    public int sequence() { return sequence; }
}
