package com.soulscombat.client.animation;

/** Pure stance rules. Speeds are horizontal blocks per tick. */
public final class StanceSelector {
    // Separate enter and leave thresholds stop the stance flickering near a boundary.
    static final double WALK_ENTER = 0.03, WALK_LEAVE = 0.015;
    static final double RUN_ENTER = 0.25, RUN_LEAVE = 0.22;

    private StanceSelector() {}

    /**
     * @param eligible false when something else owns the pose (swimming, using an item, ...)
     * @param airborne jumping keeps the current stance; jump animations come in a later phase
     */
    public static Stance select(Stance previous, boolean eligible, boolean airborne,
                                boolean sprinting, double speed) {
        if (!eligible) return Stance.NONE;
        if (airborne && previous != Stance.NONE) return previous;
        if (sprinting && speed > WALK_ENTER) return Stance.RUN;
        if (speed > (previous == Stance.RUN ? RUN_LEAVE : RUN_ENTER)) return Stance.RUN;
        boolean moving = previous == Stance.WALK || previous == Stance.RUN;
        return speed > (moving ? WALK_LEAVE : WALK_ENTER) ? Stance.WALK : Stance.IDLE;
    }

    /** Matches the arm bob to how fast the player is really moving. */
    public static float playbackSpeed(Stance stance, double speed) {
        double reference = switch (stance) {
            case WALK -> 0.21;
            case RUN -> 0.28;
            default -> 0;
        };
        if (reference == 0) return 1f;
        return (float) Math.max(0.6, Math.min(1.5, speed / reference));
    }
}
