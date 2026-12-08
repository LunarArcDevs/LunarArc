package io.lunararcdevs.lunararc.common.mixin.core.inventory;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.lunararcdevs.lunararc.common.event.LunarArcExtraEvents;
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractContainerMenu.class)
public abstract class SlotChangeMixin {
    @WrapOperation(method = "triggerSlotListeners", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/core/NonNullList;set(ILjava/lang/Object;)Ljava/lang/Object;"))
    private Object lunararc$slotChange(NonNullList<Object> slots, int index, Object stack, Operation<Object> original) {
        Object before = original.call(slots, index, stack);
        AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
        if (LunarArcExtraEvents.listened(PlayerInventorySlotChangeEvent.getHandlerList())
                && menu.getSlot(index).container instanceof Inventory inventory
                && inventory.player instanceof ServerPlayer player && player.containerMenu == menu) {
            LunarArcExtraEvents.slotChange(player, index, (ItemStack) before, (ItemStack) stack);
        }
        return before;
    }
}
