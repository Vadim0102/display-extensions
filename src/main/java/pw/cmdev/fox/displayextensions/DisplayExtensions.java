package pw.cmdev.fox.displayextensions;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.WeakHashMap;

public final class DisplayExtensions implements ModInitializer {
    private static final Map<Player, Long> LAST_TOGGLE_TICK = new WeakHashMap<>();
    private static final Map<Display, Boolean> LAST_SYNCED_STATES = new WeakHashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.clientboundPlay().register(CollisionFlagPayload.TYPE, CollisionFlagPayload.CODEC);

        ServerEntityEvents.ENTITY_LOAD.register(DisplayCollisions::track);
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            DisplayCollisions.untrack(entity, level);
            if (entity instanceof Display display) LAST_SYNCED_STATES.remove(display);
        });
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            DisplayCollisions.tick(level);
            for (Display display : DisplayCollisions.loadedDisplays(level)) {
                boolean disabled = CollisionTags.disablesCollision(display);
                Boolean previous = LAST_SYNCED_STATES.put(display, disabled);
                if (previous != null && previous != disabled) {
                    for (ServerPlayer trackingPlayer : PlayerLookup.tracking(display)) {
                        sendCollisionState(trackingPlayer, display);
                    }
                }
            }
        });

        EntityTrackingEvents.START_TRACKING.register((entity, player) -> {
            if (entity instanceof Display) sendCollisionState(player, entity);
        });

        UseEntityCallback.EVENT.register(DisplayExtensions::toggleCollision);
    }

    private static InteractionResult toggleCollision(
            Player player,
            net.minecraft.world.level.Level level,
            InteractionHand hand,
            Entity entity,
            net.minecraft.world.phys.EntityHitResult hit
    ) {
        if (!player.isCreative() || hand != InteractionHand.MAIN_HAND
                || !(entity instanceof Display display) || !DisplayCollisions.isEnabledFor(display)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) return InteractionResult.PASS;

        long currentTick = level.getGameTime();
        Long previousTick = LAST_TOGGLE_TICK.put(player, currentTick);
        if (previousTick != null && currentTick - previousTick <= 3) return InteractionResult.SUCCESS;

        boolean disabled = !CollisionTags.disablesCollision(entity);
        CollisionTags.setCollisionDisabled(entity, disabled);
        LAST_SYNCED_STATES.put(display, disabled);
        for (ServerPlayer trackingPlayer : PlayerLookup.tracking(entity)) {
            sendCollisionState(trackingPlayer, entity);
        }
        if (player instanceof ServerPlayer serverPlayer && !PlayerLookup.tracking(entity).contains(serverPlayer)) {
            sendCollisionState(serverPlayer, entity);
        }

        return InteractionResult.SUCCESS;
    }

    private static void sendCollisionState(ServerPlayer player, Entity entity) {
        boolean disabled = CollisionTags.disablesCollision(entity);
        CollisionFlagPayload current = CollisionFlagPayload.current(entity.getId(), disabled);
        if (ServerPlayNetworking.canSend(player, current.type())) ServerPlayNetworking.send(player, current);
    }
}
