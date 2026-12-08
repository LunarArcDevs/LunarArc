package io.lunararcdevs.lunararc.common.mixin.core.world.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.lunararcdevs.lunararc.common.event.LunarArcExtraEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.block.CrafterBlock;
import org.bukkit.craftbukkit.block.CraftBlock;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.craftbukkit.inventory.CraftRecipeAdapter;
import org.bukkit.event.block.CrafterCraftEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CrafterBlock.class)
public abstract class CrafterCraftMixin {
    @WrapOperation(method = "dispenseFrom", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/crafting/CraftingRecipe;assemble(Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack lunararc$craft(CraftingRecipe recipe, RecipeInput input, HolderLookup.Provider registries, Operation<ItemStack> original,
            @Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) BlockPos pos, @Local RecipeHolder<CraftingRecipe> holder) {
        ItemStack result = original.call(recipe, input, registries);
        if (result.isEmpty() || !LunarArcExtraEvents.listened(CrafterCraftEvent.getHandlerList())
                || !(CraftRecipeAdapter.toBukkit(holder) instanceof org.bukkit.inventory.CraftingRecipe bukkitRecipe)) return result;
        CrafterCraftEvent event = new CrafterCraftEvent(CraftBlock.at(level, pos), bukkitRecipe, CraftItemStack.asBukkitCopy(result));
        return LunarArcExtraEvents.fire(event) ? ItemStack.EMPTY : CraftItemStack.asNMSCopy(event.getResult());
    }
}
