package pw.cmdev.fox.displayextensions.mixin;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import pw.cmdev.fox.displayextensions.DisplayCollisions;

@Mixin(Display.BlockDisplay.class)
public abstract class BlockDisplayAccessMixin implements DisplayCollisions.BlockDisplayAccess {
    @Shadow @Final private static EntityDataAccessor<BlockState> DATA_BLOCK_STATE_ID;

    @Unique
    @Override
    public BlockState displayExtensions$getBlockState() {
        return ((Display.BlockDisplay) (Object) this).getEntityData().get(DATA_BLOCK_STATE_ID);
    }
}
