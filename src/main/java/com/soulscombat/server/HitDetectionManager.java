package com.soulscombat.server;

import com.soulscombat.CombatConfig;
import com.soulscombat.core.AttackDefinition;
import com.soulscombat.core.SweepHitTest;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.AABB;

/** Server-side targets and damage for the active frames of an attack. */
final class HitDetectionManager {
    private HitDetectionManager() {}

    static void resolve(ServerPlayer attacker, CombatSession session) {
        AttackDefinition attack = session.state.current();
        int tick = session.state.tickInAttack();
        AABB search = attacker.getBoundingBox().inflate(attack.reach() + 1.0, 1.0, attack.reach() + 1.0);

        for (LivingEntity target : attacker.serverLevel().getEntitiesOfClass(LivingEntity.class, search,
                e -> isValidTarget(attacker, e))) {
            if (session.alreadyHit.contains(target.getId())) continue;
            AABB box = target.getBoundingBox();
            // Blade height band: knees to just above the head.
            if (box.maxY < attacker.getY() + 0.2 || box.minY > attacker.getEyeY() + 0.6) continue;
            if (!SweepHitTest.hits(attack, tick, target.getX() - attacker.getX(), target.getZ() - attacker.getZ(),
                    box.getXsize() / 2, session.facingYaw)) continue;
            if (!attacker.hasLineOfSight(target)) continue;

            session.alreadyHit.add(target.getId());
            damage(attacker, target, session, attack);
        }
    }

    private static boolean isValidTarget(ServerPlayer attacker, LivingEntity target) {
        if (target == attacker || !target.isAlive() || !target.isAttackable()) return false;
        if (target instanceof ArmorStand) return false;
        if (target instanceof ServerPlayer other && !attacker.server.isPvpAllowed()) return false;
        if (CombatConfig.FRIENDLY_FIRE.get()) return true;
        if (attacker.isAlliedTo((Entity) target)) return false;
        return !(target instanceof OwnableEntity pet && attacker.getUUID().equals(pet.getOwnerUUID()));
    }

    private static void damage(ServerPlayer attacker, LivingEntity target, CombatSession session,
                               AttackDefinition attack) {
        var level = attacker.serverLevel();
        var source = attacker.damageSources().playerAttack(attacker);
        float base = (float) attacker.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float amount = EnchantmentHelper.modifyDamage(level, session.weapon, target, source, base)
                * attack.damageMultiplier();

        // Each swing is already limited to one hit per target, so vanilla's post-hit
        // invulnerability must not silently swallow the next hit of a combo.
        target.invulnerableTime = 0;
        if (!target.hurt(source, amount)) return; // armor and resistances apply inside hurt()

        if (attack.extraKnockback() > 0) {
            float yaw = session.facingYaw * Mth.DEG_TO_RAD;
            target.knockback(attack.extraKnockback(), Mth.sin(yaw), -Mth.cos(yaw));
            target.hurtMarked = true;
        }
        EnchantmentHelper.doPostAttackEffects(level, target, source);
        session.weapon.hurtAndBreak(1, attacker, EquipmentSlot.MAINHAND);
        attacker.setLastHurtMob(target);
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.0f, 1.0f);
    }
}
