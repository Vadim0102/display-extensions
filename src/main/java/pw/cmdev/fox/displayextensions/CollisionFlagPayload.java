package pw.cmdev.fox.displayextensions;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record CollisionFlagPayload(int entityId, boolean disabled) implements CustomPacketPayload {
    public static final Type<CollisionFlagPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("entity_collision", "sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CollisionFlagPayload> CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeInt(payload.entityId);
                buffer.writeBoolean(payload.disabled);
            },
            buffer -> new CollisionFlagPayload(buffer.readInt(), buffer.readBoolean())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static CollisionFlagPayload current(int entityId, boolean disabled) {
        return new CollisionFlagPayload(entityId, disabled);
    }
}
