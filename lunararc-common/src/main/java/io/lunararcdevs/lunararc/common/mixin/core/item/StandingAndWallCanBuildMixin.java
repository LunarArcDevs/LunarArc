package io.lunararcdevs.lunararc.common.mixin.core.item;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.lunararcdevs.lunararc.common.event.LunarArcExtraEvents;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(StandingAndWallBlockItem.class)
public abstract class StandingAndWallCanBuildMixin {
    @ModifyReturnValue(method = "getPlacementState", at = @At("RETURN"), require = 0)
    private BlockState lunararc$canBuild(BlockState original, BlockPlaceContext context) {
        return original == null || LunarArcExtraEvents.buildable(context, original, true) ? original : null;
    }
}
