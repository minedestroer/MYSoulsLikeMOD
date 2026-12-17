package com.soulscombat.client;

import com.soulscombat.core.AttackType;
import com.soulscombat.network.Payloads;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Turns vanilla attack clicks into combat inputs and locks movement during swings. */
public final class CombatInputHandler {
    static final KeyMapping HEAVY_ATTACK = new KeyMapping(
            "key.soulscombat.heavy_attack", GLFW.GLFW_KEY_R, "key.categories.soulscombat");
    /** Item tag every combat weapon belongs to; tags are synced to clients by vanilla. */
    private static final TagKey<Item> COMBAT_WEAPONS =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("soulscombat", "combat_weapons"));

    private boolean attackWasDown;

    private static boolean holdingWeapon(LocalPlayer player) {
        return player != null && !player.isSpectator() && player.getMainHandItem().is(COMBAT_WEAPONS);
    }

    @SubscribeEvent
    public void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (event.isUseItem()) {
            if (ClientCombatState.isLocalPlayerAttacking()) {
                event.setCanceled(true);
                event.setSwingHand(false);
            }
            return;
        }
        if (!event.isAttack() || !holdingWeapon(player)) return;
        // Sneak + click on a block still mines it (cobwebs, etc).
        if (player.isShiftKeyDown() && mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK) return;

        event.setCanceled(true);
        event.setSwingHand(false);
        // This event repeats while the button is held over a block; act on the press only.
        if (!attackWasDown) {
            attackWasDown = true;
            PacketDistributor.sendToServer(new Payloads.Input(AttackType.LIGHT));
        }
    }

    @SubscribeEvent
    public void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        attackWasDown = mc.options.keyAttack.isDown();
        while (HEAVY_ATTACK.consumeClick()) {
            if (mc.screen == null && holdingWeapon(mc.player)) {
                PacketDistributor.sendToServer(new Payloads.Input(AttackType.HEAVY));
            }
        }
        if (!mc.isPaused()) {
            ClientCombatState.tick();
            AnimationManager.tickStances();
        }
    }

    @SubscribeEvent
    public void onMovement(MovementInputUpdateEvent event) {
        if (!ClientCombatState.isLocalPlayerAttacking()) return;
        var input = event.getInput();
        input.forwardImpulse = 0;
        input.leftImpulse = 0;
        input.up = input.down = input.left = input.right = false;
        input.jumping = false;
        event.getEntity().setSprinting(false);
    }

    @SubscribeEvent
    public void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientCombatState.clear();
        AnimationManager.clear();
    }
}
