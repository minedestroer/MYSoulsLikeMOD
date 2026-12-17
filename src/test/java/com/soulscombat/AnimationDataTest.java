package com.soulscombat;

import com.google.gson.Gson;
import com.soulscombat.core.AttackDefinition;
import com.soulscombat.core.Moveset;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.core.data.gson.AnimationSerializing;
import dev.kosmx.playerAnim.core.util.Vec3f;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** Runs the shipped JSON through Player Animator's own parser and player. */
@SuppressWarnings("removal")
class AnimationDataTest {
    private static final Path RES = Path.of("src/main/resources");

    @Test
    void everyAttackHasAMatchingPlayableAnimation() throws IOException {
        var moveset = new Gson().fromJson(
                Files.readString(RES.resolve("data/soulscombat/movesets/straight_sword.json")), Moveset.class);
        var attacks = Stream.concat(moveset.light().stream(), moveset.heavy().stream()).toList();
        assertEquals(4, attacks.size());
        for (AttackDefinition attack : attacks) check(attack);
    }

    private static void check(AttackDefinition attack) throws IOException {
        String name = attack.animation().substring(attack.animation().indexOf(':') + 1);
        try (var reader = Files.newBufferedReader(RES.resolve("assets/soulscombat/player_animations/straight_sword/" + name + ".json"))) {
            var list = AnimationSerializing.deserializeAnimation(reader);
            assertEquals(1, list.size());
            var animation = list.get(0);
            assertEquals("\"" + name + "\"", animation.getName());
            assertEquals(attack.duration(), animation.endTick, name + " length differs from combat data");

            var player = new KeyframeAnimationPlayer(animation);
            Vec3f windup = null, follow = null;
            for (int tick = 0; tick <= attack.activeEnd(); tick++) {
                if (tick == attack.activeStart()) windup = armRotation(player);
                if (tick == attack.activeEnd()) follow = armRotation(player);
                player.tick();
            }
            double travel = Math.hypot(follow.getX() - windup.getX(), follow.getY() - windup.getY());
            assertTrue(travel > 0.5, name + " arm does not move during active frames");
        }
    }

    private static Vec3f armRotation(KeyframeAnimationPlayer player) {
        player.setupAnim(0);
        return player.get3DTransform("rightArm", TransformType.ROTATION, 0, new Vec3f(0, 0, 0));
    }
}
