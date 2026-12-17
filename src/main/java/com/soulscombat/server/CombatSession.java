package com.soulscombat.server;

import com.soulscombat.core.CombatStateMachine;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Set;

/** Server-side state for one player. */
final class CombatSession {
    final CombatStateMachine state = new CombatStateMachine();
    final Set<Integer> alreadyHit = new HashSet<>();
    ItemStack weapon = ItemStack.EMPTY;
    int slot = -1;
    float facingYaw;
}
