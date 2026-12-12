package pw.cmdev.fox.displayextensions;

import net.minecraft.world.entity.Entity;

import java.util.Set;

public final class CollisionTags {
    public static final String NO_COLLISION = "no_collision";

    private static final Set<String> DISABLED_TAGS = Set.of(
            NO_COLLISION,
            "no-collision",
            "disable_collision",
            "collision_disabled",
            "collision:disabled"
    );

    private CollisionTags() {}

    public static boolean disablesCollision(Entity entity) {
        return entity.entityTags().stream().anyMatch(DISABLED_TAGS::contains);
    }

    public static void setCollisionDisabled(Entity entity, boolean disabled) {
        for (String tag : DISABLED_TAGS) {
            if (tag.equals(NO_COLLISION) && disabled) continue;
            entity.removeTag(tag);
        }
        if (disabled) entity.addTag(NO_COLLISION);
    }
}
