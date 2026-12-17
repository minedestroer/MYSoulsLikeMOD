package com.soulscombat.network;

import com.soulscombat.SoulsCombat;
import com.soulscombat.core.AttackType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Wire formats. */
public final class Payloads {
    private Payloads() {}

    /** Client to server: a button press, nothing else. */
    public record Input(AttackType attack) implements CustomPacketPayload {
        public static final Type<Input> TYPE = new Type<>(SoulsCombat.id("input"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Input> CODEC = StreamCodec.of(
                (buf, p) -> buf.writeEnum(p.attack),
                buf -> new Input(buf.readEnum(AttackType.class)));

        @Override
        public Type<Input> type() { return TYPE; }
    }

    /** Server to clients: this player started an attack (or is startTick ticks into one). */
    public record Attack(int entityId, String animation, int duration, int startTick,
                         int lungeTick, float lungeStrength, float facingYaw) implements CustomPacketPayload {
        public static final Type<Attack> TYPE = new Type<>(SoulsCombat.id("attack"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Attack> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeVarInt(p.entityId);
                    buf.writeUtf(p.animation);
                    buf.writeVarInt(p.duration);
                    buf.writeVarInt(p.startTick);
                    buf.writeVarInt(p.lungeTick);
                    buf.writeFloat(p.lungeStrength);
                    buf.writeFloat(p.facingYaw);
                },
                buf -> new Attack(buf.readVarInt(), buf.readUtf(), buf.readVarInt(), buf.readVarInt(),
                        buf.readVarInt(), buf.readFloat(), buf.readFloat()));

        @Override
        public Type<Attack> type() { return TYPE; }
    }

    /** Server to clients: the attack was interrupted. */
    public record Stop(int entityId) implements CustomPacketPayload {
        public static final Type<Stop> TYPE = new Type<>(SoulsCombat.id("stop"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Stop> CODEC = StreamCodec.of(
                (buf, p) -> buf.writeVarInt(p.entityId),
                buf -> new Stop(buf.readVarInt()));

        @Override
        public Type<Stop> type() { return TYPE; }
    }
}
