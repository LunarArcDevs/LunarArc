package io.lunararcdevs.lunararc.common.mixin.core.entity;

import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent;
import io.lunararcdevs.lunararc.common.event.LunarArcExtraEvents;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class ArmorChangeMixin {
    @Shadow protected abstract ItemStack getLastArmorItem(EquipmentSlot slot);

    @Inject(method = "handleEquipmentChanges", at = @At("HEAD"), require = 0)
    private void lunararc$armorChange(Map<EquipmentSlot, ItemStack> changes, CallbackInfo ci) {
        if (!((Object) this instanceof ServerPlayer player)
                || !LunarArcExtraEvents.listened(PlayerArmorChangeEvent.getHandlerList())) return;
        changes.forEach((slot, stack) -> {
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                LunarArcExtraEvents.armorChange(player, slot, this.getLastArmorItem(slot), stack);
            }
        });
    }
}
