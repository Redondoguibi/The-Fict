package com.redondoguibi.fict;

import java.util.function.Consumer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

record SiftVisual(Kind kind, Vec3 origin, Vec3 end, int actor, int target, float size, int tint)
        implements CustomPacketPayload {
    private static final Type<SiftVisual> TYPE = new Type<>(TheFict.id("combat_visual"));
    private static final StreamCodec<RegistryFriendlyByteBuf, SiftVisual> CODEC = StreamCodec.of(
            (buffer, visual) -> {
                buffer.writeEnum(visual.kind);
                writeVector(buffer, visual.origin);
                writeVector(buffer, visual.end);
                buffer.writeVarInt(visual.actor);
                buffer.writeVarInt(visual.target);
                buffer.writeFloat(visual.size);
                buffer.writeInt(visual.tint);
            },
            buffer -> new SiftVisual(buffer.readEnum(Kind.class), readVector(buffer), readVector(buffer),
                    buffer.readVarInt(), buffer.readVarInt(), buffer.readFloat(), buffer.readInt()));
    private static Consumer<SiftVisual> clientReceiver = visual -> {};

    enum Kind {
        SINGER(28), NESTER_CHARGE(12), STALKER_CHARGE(16), NESTER_DASH(16), STALKER_DASH(20),
        NESTER_HIT(18), STALKER_HIT(22), SWIPE(15), TONGUE(12),
        PROJECTILE_IMPACT(24), GLOB_BURST(32),
        SPROUT_CHARGE(18), SPROUT_BEAM(86), SPROUT_BREAK(22), ENRAGE(28), FUSEFLY(32);

        final int lifetime;

        Kind(int lifetime) {
            this.lifetime = lifetime;
        }

        boolean followsTrail() {
            return this == NESTER_DASH || this == STALKER_DASH;
        }
    }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("2").playToClient(TYPE, CODEC, (visual, context) -> clientReceiver.accept(visual));
    }

    static void receiveOnClient(Consumer<SiftVisual> receiver) {
        clientReceiver = receiver;
    }

    void send(ServerLevel level) {
        if (!level.players().isEmpty()) {
            PacketDistributor.sendToPlayersNear(level, null, origin.x, origin.y, origin.z, 72, this);
        }
    }

    @Override
    public Type<SiftVisual> type() {
        return TYPE;
    }

    private static void writeVector(RegistryFriendlyByteBuf buffer, Vec3 vector) {
        buffer.writeDouble(vector.x).writeDouble(vector.y).writeDouble(vector.z);
    }

    private static Vec3 readVector(RegistryFriendlyByteBuf buffer) {
        return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
    }
}
