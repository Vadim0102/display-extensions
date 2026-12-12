package pw.cmdev.fox.displayextensions.mixin;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Display;
import org.joml.Quaternionfc;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import pw.cmdev.fox.displayextensions.DisplayCollisions;

@Mixin(Display.class)
public abstract class DisplayTransformMixin implements DisplayCollisions.DisplayTransformAccess {
    @Shadow @Final private static EntityDataAccessor<Vector3fc> DATA_TRANSLATION_ID;
    @Shadow @Final private static EntityDataAccessor<Vector3fc> DATA_SCALE_ID;
    @Shadow @Final private static EntityDataAccessor<Quaternionfc> DATA_LEFT_ROTATION_ID;
    @Shadow @Final private static EntityDataAccessor<Quaternionfc> DATA_RIGHT_ROTATION_ID;

    @Unique
    @Override
    public Vector3fc displayExtensions$getTranslation() {
        return ((Display) (Object) this).getEntityData().get(DATA_TRANSLATION_ID);
    }

    @Unique
    @Override
    public Vector3fc displayExtensions$getScale() {
        return ((Display) (Object) this).getEntityData().get(DATA_SCALE_ID);
    }

    @Unique
    @Override
    public Quaternionfc displayExtensions$getLeftRotation() {
        return ((Display) (Object) this).getEntityData().get(DATA_LEFT_ROTATION_ID);
    }

    @Unique
    @Override
    public Quaternionfc displayExtensions$getRightRotation() {
        return ((Display) (Object) this).getEntityData().get(DATA_RIGHT_ROTATION_ID);
    }
}
