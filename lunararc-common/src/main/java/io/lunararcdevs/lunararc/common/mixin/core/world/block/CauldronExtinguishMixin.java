package io.lunararcdevs.lunararc.common.mixin.core.world.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.lunararcdevs.lunararc.common.event.LunarArcExtraEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.event.block.CauldronLevelChangeEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LayeredCauldronBlock.class)
public abstract class CauldronExtinguishMixin {
    @WrapOperation(method = "handleEntityOnFireInside", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/LayeredCauldronBlock;lowerFillLevel(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"))
    private void lunararc$extinguish(BlockState state, Level level, BlockPos pos, Operation<Void> original) {
        if (LunarArcExtraEvents.cauldronChange(level, pos, LunarArcExtraEvents.lowered(state), null,
                CauldronLevelChangeEvent.ChangeReason.EXTINGUISH) != null) {
            original.call(state, level, pos);
        }
    }
}
