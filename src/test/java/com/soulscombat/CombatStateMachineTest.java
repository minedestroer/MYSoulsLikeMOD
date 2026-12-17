package com.soulscombat;

import com.soulscombat.core.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CombatStateMachineTest {
    // active [4,6), duration 12, buffer from 3, chain at 9
    private static AttackDefinition attack(String id) {
        return new AttackDefinition(id, "x:" + id, 4, 6, 12, 3, 9, 1f, 3f, 60, -60, 4, 0f, 0f);
    }

    private final Moveset sword = new Moveset("x:swords",
            List.of(attack("l1"), attack("l2"), attack("l3")), List.of(attack("h1")));
    private final CombatStateMachine sm = new CombatStateMachine();

    private String ticks(int n) {
        String started = null;
        for (int i = 0; i < n; i++) {
            var next = sm.tick();
            if (next.isPresent()) started = next.get().id();
        }
        return started;
    }

    private String press(AttackType type) {
        return sm.input(type, sword).map(AttackDefinition::id).orElse(null);
    }

    @Test
    void phasesFollowTheTimeline() {
        assertEquals("l1", press(AttackType.LIGHT));
        assertEquals(CombatStateMachine.Phase.WINDUP, sm.phase());
        ticks(4);
        assertEquals(CombatStateMachine.Phase.ACTIVE, sm.phase());
        ticks(2);
        assertEquals(CombatStateMachine.Phase.RECOVERY, sm.phase());
        ticks(6);
        assertEquals(CombatStateMachine.Phase.IDLE, sm.phase());
    }

    @Test
    void earlyMashingIsDropped() {
        press(AttackType.LIGHT);
        ticks(2);
        assertNull(press(AttackType.LIGHT));
        assertNull(ticks(20));
    }

    @Test
    void bufferedInputChainsAtChainTick() {
        press(AttackType.LIGHT);
        ticks(5);
        assertNull(press(AttackType.LIGHT));
        assertNull(ticks(3));
        assertEquals("l2", ticks(1));
    }

    @Test
    void comboLoopsAfterLastHit() {
        press(AttackType.LIGHT);
        for (String expected : new String[]{"l2", "l3", "l1"}) {
            ticks(5);
            press(AttackType.LIGHT);
            assertEquals(expected, ticks(4));
        }
    }

    @Test
    void comboSurvivesAShortPauseOnly() {
        press(AttackType.LIGHT);
        ticks(12 + CombatStateMachine.COMBO_GRACE_TICKS - 1);
        assertEquals("l2", press(AttackType.LIGHT));
        ticks(12 + CombatStateMachine.COMBO_GRACE_TICKS);
        assertEquals("l1", press(AttackType.LIGHT));
    }

    @Test
    void heavyCanFinishALightChain() {
        press(AttackType.LIGHT);
        ticks(5);
        press(AttackType.HEAVY);
        assertEquals("h1", ticks(4));
    }

    @Test
    void resetClearsEverything() {
        press(AttackType.LIGHT);
        ticks(5);
        press(AttackType.LIGHT);
        sm.reset();
        assertFalse(sm.isAttacking());
        assertNull(ticks(20));
        assertEquals("l1", press(AttackType.LIGHT));
    }

    @Test
    void invalidTimingIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new AttackDefinition("bad", "x:bad", 6, 4, 12, 3, 9, 1f, 3f, 0, 0, 0, 0f, 0f));
    }

    @Test
    void sweepOnlyHitsWhereTheBladeIs() {
        var a = attack("s"); // sweeps +60 (right) to -60 (left) over ticks 4 and 5
        // Facing +Z (yaw 0): the attacker's right is -X.
        assertTrue(SweepHitTest.hits(a, 4, -1.5, 1.5, 0.3, 0));
        assertFalse(SweepHitTest.hits(a, 4, 1.5, 1.5, 0.3, 0));
        assertTrue(SweepHitTest.hits(a, 5, 1.5, 1.5, 0.3, 0));
        assertFalse(SweepHitTest.hits(a, 3, 0, 2, 0.3, 0), "windup must not hit");
        assertFalse(SweepHitTest.hits(a, 6, 0, 2, 0.3, 0), "recovery must not hit");
        assertFalse(SweepHitTest.hits(a, 4, 0, -2, 0.3, 0), "behind");
        assertFalse(SweepHitTest.hits(a, 4, 0, 4, 0.3, 0), "out of reach");
        // Same geometry rotated to yaw 90 (facing -X).
        assertTrue(SweepHitTest.hits(a, 4, -2, 0, 0.3, 90));
    }
}
