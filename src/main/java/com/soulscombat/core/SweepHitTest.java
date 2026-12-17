package com.soulscombat.core;

/**
 * Sweeping-blade hit test in the horizontal plane. Each active tick covers only the slice of
 * the arc the blade passes through during that tick, so the hit lands when the blade arrives.
 */
public final class SweepHitTest {
    private SweepHitTest() {}

    /**
     * @param dx        target centre x minus attacker x
     * @param dz        target centre z minus attacker z
     * @param radius    target half-width
     * @param facingYaw Minecraft yaw in degrees (0 = +Z, 90 = -X), locked at attack start
     */
    public static boolean hits(AttackDefinition attack, int tick, double dx, double dz,
                               double radius, float facingYaw) {
        if (!attack.isActive(tick)) return false;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance - radius > attack.reach()) return false;
        if (distance <= radius) return true; // overlapping the attacker

        double targetYaw = Math.toDegrees(Math.atan2(-dx, dz));
        double relative = wrap(targetYaw - facingYaw);
        double halfWidth = Math.toDegrees(Math.asin(radius / distance));

        int activeTicks = attack.activeEnd() - attack.activeStart();
        int i = tick - attack.activeStart();
        double span = attack.sweepTo() - attack.sweepFrom();
        double a = attack.sweepFrom() + span * i / activeTicks;
        double b = attack.sweepFrom() + span * (i + 1) / activeTicks;
        return relative >= Math.min(a, b) - halfWidth && relative <= Math.max(a, b) + halfWidth;
    }

    static double wrap(double degrees) {
        double d = degrees % 360;
        if (d >= 180) d -= 360;
        if (d < -180) d += 360;
        return d;
    }
}
