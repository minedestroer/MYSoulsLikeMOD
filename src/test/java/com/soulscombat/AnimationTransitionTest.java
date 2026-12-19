package com.soulscombat;

import com.google.gson.Gson;
import com.soulscombat.client.animation.*;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.layered.AnimationStack;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.MirrorModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.data.gson.AnimationSerializing;
import dev.kosmx.playerAnim.core.util.Vec3f;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** Runs the controller on Player Animator's real layer stack and samples the right arm. */
@SuppressWarnings("removal")
class AnimationTransitionTest {
    private static final Path RES = Path.of("src/main/resources/assets/soulscombat");
    /** Largest arm change per tick that still reads as a blend and not a pop. */
    private static final double SMOOTH = 25;

    private final AnimationStack stack = new AnimationStack();
    private final CombatAnimationController controller;
    private boolean leftHanded;

    AnimationTransitionTest() {
        var stance = layer(CombatAnimationController.STANCE_PRIORITY);
        var action = layer(CombatAnimationController.ACTION_PRIORITY);
        controller = new CombatAnimationController(stance, action);
    }

    private ModifierLayer<IAnimation> layer(int priority) {
        var layer = new ModifierLayer<IAnimation>();
        layer.addModifierBefore(new MirrorModifier() {
            @Override
            public boolean isEnabled() {
                return leftHanded;
            }
        });
        stack.addAnimLayer(priority, layer);
        return layer;
    }

    private static KeyframeAnimation load(String name) {
        try (var reader = Files.newBufferedReader(RES.resolve("player_animations/straight_sword/" + name + ".json"))) {
            return AnimationSerializing.deserializeAnimation(reader).get(0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void idle() {
        controller.setStance("idle", load("sword_idle"), 1f);
    }

    private double[] sample(String part) {
        stack.setupAnim(0);
        Vec3f r = stack.get3DTransform(part, TransformType.ROTATION, 0, new Vec3f(0, 0, 0));
        return new double[]{Math.toDegrees(r.getX()), Math.toDegrees(r.getY()), Math.toDegrees(r.getZ())};
    }

    private double[] arm() {
        return sample("rightArm");
    }

    private static double distance(double[] a, double[] b) {
        return Math.max(Math.abs(a[0] - b[0]), Math.max(Math.abs(a[1] - b[1]), Math.abs(a[2] - b[2])));
    }

    /** Advance and return the largest single-tick arm change seen. */
    private double run(int ticks) {
        double worst = 0;
        for (int i = 0; i < ticks; i++) {
            double[] before = arm();
            stack.tick();
            worst = Math.max(worst, distance(before, arm()));
        }
        return worst;
    }

    @Test
    void stanceFadesInWithoutPopping() {
        idle();
        assertTrue(run(10) < SMOOTH);
        assertEquals(-30, arm()[0], 5);
    }

    @Test
    void stanceLoopsAreSeamless() {
        for (String name : new String[]{"idle", "walk", "run"}) {
            controller.setStance(name, load("sword_" + name), 1f);
            run(6);
            assertTrue(run(100) < SMOOTH, name);
        }
    }

    @Test
    void stanceChangesAndSpeedChangesBlend() {
        idle();
        run(10);
        controller.setStance("run", load("sword_run"), 1.4f);
        assertTrue(run(20) < SMOOTH);
        controller.setStance("walk", load("sword_walk"), 0.6f);
        assertTrue(run(20) < SMOOTH);
        controller.setStance(null, null, 1f);
        assertTrue(run(20) < 30);
        assertEquals(0, arm()[0], 0.5);
    }

    @Test
    void playbackSpeedChangesTheLoopRate() {
        controller.setStance("run", load("sword_run"), 1.5f);
        run(20);
        double fast = 0;
        for (int i = 0; i < 24; i++) fast += run(1);
        controller.setStance("run", load("sword_run"), 0.6f);
        double slow = 0;
        for (int i = 0; i < 24; i++) slow += run(1);
        assertTrue(fast > slow * 1.5, "fast=" + fast + " slow=" + slow);
    }

    @Test
    void attackCoversStanceThenReturnsToIt() {
        idle();
        run(10);
        var attack = load("sword_light_1");
        double[] before = arm();
        controller.playAction(attack, 0);
        assertTrue(distance(before, arm()) < 8, "attack must start from the stance");
        run(attack.endTick - CombatAnimationController.RECOVERY_FADE);
        controller.finishAction();
        assertTrue(run(CombatAnimationController.RECOVERY_FADE + 3) < SMOOTH, "recovery pops");
        assertEquals(-30, arm()[0], 6);
        assertEquals(12, arm()[1], 6);
    }

    @Test
    void recoveryBlendsIntoAMovingStance() {
        idle();
        run(10);
        var attack = load("sword_light_3");
        controller.playAction(attack, 0);
        run(attack.endTick - CombatAnimationController.RECOVERY_FADE);
        controller.setStance("run", load("sword_run"), 1f);
        controller.finishAction();
        assertTrue(run(10) < 35);
        assertTrue(arm()[0] > 15, "should now be running");
    }

    @Test
    void comboStepBlendsFromThePreviousSwing() {
        idle();
        run(10);
        controller.playAction(load("sword_light_1"), 0);
        run(12);
        double[] before = arm();
        controller.playAction(load("sword_light_2"), 0);
        assertTrue(distance(before, arm()) < 8);
        run(6);
        assertEquals(-90, arm()[0], 8);
    }

    private double comboWorstStep(boolean chained, String first, int chainTick, String second) {
        idle();
        run(10);
        controller.playAction(load(first), 0);
        run(chainTick);
        controller.playAction(load(second), chained ? CombatAnimationController.CHAIN_SKIP_TICKS : 0, chained);
        double overall = 0;
        for (String part : new String[]{"rightArm", "leftArm", "torso", "rightLeg", "leftLeg", "head"}) {
            double worst = 0;
            double[] before = sample(part);
            for (int i = 0; i < 3; i++) {
                stack.tick();
                double[] now = sample(part);
                worst = Math.max(worst, distance(before, now));
                before = now;
            }
            System.out.printf("   %s %s: %.1f%n", chained ? "chained" : "cold   ", part, worst);
            overall = Math.max(overall, worst);
        }
        return overall;
    }

    @Test
    void chainedSwingsBlendMoreGentlyThanCold() {
        String[][] pairs = {{"sword_light_1", "sword_light_2"}, {"sword_light_2", "sword_light_3"}, {"sword_light_3", "sword_light_1"}};
        int[] chain = {12, 11, 16};
        for (int i = 0; i < 3; i++) {
            var a = new AnimationTransitionTest();
            var b = new AnimationTransitionTest();
            double cold = a.comboWorstStep(false, pairs[i][0], chain[i], pairs[i][1]);
            double warm = b.comboWorstStep(true, pairs[i][0], chain[i], pairs[i][1]);
            System.out.printf("%s -> %s: cold %.1f deg/tick, chained %.1f%n", pairs[i][0], pairs[i][1], cold, warm);
            assertTrue(warm <= cold + 0.01);
        }
    }

    @Test
    void interruptReturnsToStance() {
        idle();
        run(10);
        controller.playAction(load("sword_heavy"), 0);
        run(12);
        controller.interruptAction();
        run(6);
        assertEquals(-30, arm()[0], 6);
    }

    @Test
    void leftHandedMirrorsOntoTheLeftArm() {
        idle();
        run(10);
        double[] right = sample("rightArm");
        leftHanded = true;
        double[] left = sample("leftArm");
        assertEquals(right[0], left[0], 0.5);
        assertEquals(-right[1], left[1], 0.5);
    }

    @Test
    void selectorHasHysteresis() {
        assertEquals(Stance.IDLE, StanceSelector.select(Stance.IDLE, true, false, false, 0.02));
        assertEquals(Stance.WALK, StanceSelector.select(Stance.WALK, true, false, false, 0.02));
        assertEquals(Stance.RUN, StanceSelector.select(Stance.WALK, true, false, true, 0.2));
        assertEquals(Stance.RUN, StanceSelector.select(Stance.RUN, true, true, false, 0));
        assertEquals(Stance.NONE, StanceSelector.select(Stance.RUN, false, false, true, 0.3));
    }

    @Test
    void shippedSetPointsAtExistingLoops() throws IOException {
        var set = new Gson().fromJson(Files.readString(RES.resolve("weapon_animations/straight_sword.json")),
                WeaponAnimationSet.class);
        for (Stance stance : new Stance[]{Stance.IDLE, Stance.WALK, Stance.RUN}) {
            assertTrue(load(set.animation(stance).split(":")[1]).isInfinite, stance.name());
        }
    }
}
