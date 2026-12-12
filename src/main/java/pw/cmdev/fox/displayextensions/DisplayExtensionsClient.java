package pw.cmdev.fox.displayextensions;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class DisplayExtensionsClient implements ClientModInitializer {
    private static final Map<Integer, Boolean> PENDING_STATES = new ConcurrentHashMap<>();

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level != null) DisplayCollisions.tick(client.level);
        });
        ClientEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            DisplayCollisions.track(entity, level);
            if (entity instanceof Display) {
                Boolean disabled = PENDING_STATES.remove(entity.getId());
                if (disabled != null) CollisionTags.setCollisionDisabled(entity, disabled);
            }
        });
        ClientEntityEvents.ENTITY_UNLOAD.register(DisplayCollisions::untrack);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> PENDING_STATES.clear());

        ClientPlayNetworking.registerGlobalReceiver(CollisionFlagPayload.TYPE, DisplayExtensionsClient::receiveCollisionState);
    }

    private static void receiveCollisionState(
            CollisionFlagPayload payload,
            ClientPlayNetworking.Context context
    ) {
        context.client().execute(() -> {
            if (context.client().level == null) {
                PENDING_STATES.put(payload.entityId(), payload.disabled());
                return;
            }

            Entity entity = context.client().level.getEntity(payload.entityId());
            if (entity != null) {
                CollisionTags.setCollisionDisabled(entity, payload.disabled());
            } else {
                PENDING_STATES.put(payload.entityId(), payload.disabled());
            }
        });
    }
}
