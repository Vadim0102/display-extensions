package pw.cmdev.fox.displayextensions.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.EntityGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pw.cmdev.fox.displayextensions.DisplayCollisions;

import java.util.ArrayList;
import java.util.List;

@Mixin(EntityGetter.class)
public interface EntityGetterMixin {
    @Inject(method = "getEntityCollisions", at = @At("RETURN"), cancellable = true)
    default void displayExtensions$addDisplayCollisions(
            Entity entity,
            AABB query,
            CallbackInfoReturnable<List<VoxelShape>> cir
    ) {
        if (!((Object) this instanceof Level level)) return;
        List<VoxelShape> added = DisplayCollisions.getCollisions(level, entity, query);
        if (added.isEmpty()) return;

        List<VoxelShape> all = new ArrayList<>(cir.getReturnValue());
        all.addAll(added);
        cir.setReturnValue(all);
    }
}
