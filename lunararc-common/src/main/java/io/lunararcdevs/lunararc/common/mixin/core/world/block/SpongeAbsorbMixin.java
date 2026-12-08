package io.lunararcdevs.lunararc.common.mixin.core.world.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.lunararcdevs.lunararc.common.event.LunarArcBlockCapture;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.SpongeBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SpongeBlock.class)
public abstract class SpongeAbsorbMixin {
    @WrapOperation(method = "tryAbsorbWater", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/SpongeBlock;removeWaterBreadthFirstSearch(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean lunararc$absorb(SpongeBlock sponge, Level level, BlockPos pos, Operation<Boolean> original) {
        if (!(level instanceof ServerLevel serverLevel)) return original.call(sponge, level, pos);
        return LunarArcBlockCapture.absorb(serverLevel, pos, () -> original.call(sponge, level, pos));
    }

    @WrapOperation(method = "*", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/SpongeBlock;dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;)V"))
    private static void lunararc$deferDrops(BlockState state, LevelAccessor level, BlockPos pos, BlockEntity entity, Operation<Void> original) {
        BlockPos fixed = pos.immutable();
        if (!LunarArcBlockCapture.deferDrop(() -> original.call(state, level, fixed, entity))) {
            original.call(state, level, pos, entity);
        }
    }
}
