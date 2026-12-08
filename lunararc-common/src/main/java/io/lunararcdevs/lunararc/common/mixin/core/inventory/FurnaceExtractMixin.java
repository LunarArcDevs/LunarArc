package io.lunararcdevs.lunararc.common.mixin.core.inventory;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.lunararcdevs.lunararc.common.event.LunarArcExtraEvents;
import io.lunararcdevs.lunararc.common.event.LunarArcFurnaceExtract;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.bukkit.event.inventory.FurnaceExtractEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FurnaceResultSlot.class)
public abstract class FurnaceExtractMixin {
    @Shadow private int removeCount;

    @WrapOperation(method = "checkTakeAchievements", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity;awardUsedRecipesAndPopExperience(Lnet/minecraft/server/level/ServerPlayer;)V"))
    private void lunararc$extract(AbstractFurnaceBlockEntity furnace, ServerPlayer player, Operation<Void> original,
            @Local(argsOnly = true) ItemStack taken) {
        if (!LunarArcExtraEvents.listened(FurnaceExtractEvent.getHandlerList()) || !(furnace.getLevel() instanceof ServerLevel level)) {
            original.call(furnace, player);
            return;
        }
        int amount = this.removeCount;
        LunarArcFurnaceExtract.run(experience -> LunarArcExtraEvents.furnaceExtract(player, level, furnace.getBlockPos(), taken, amount, experience),
                () -> original.call(furnace, player));
    }
}
