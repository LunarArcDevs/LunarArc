package io.lunararcdevs.lunararc.common.mixin.core.entity;

import com.llamalad7.mixinextras.sugar.Local;
import io.lunararcdevs.lunararc.common.bridge.LivingEntityBridge;
import io.lunararcdevs.lunararc.common.event.LunarArcExtraEvents;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Supplies AREA_EFFECT_CLOUD provenance at the vanilla cloud application boundary. */
@Mixin(AreaEffectCloud.class)
public abstract class AreaEffectCloudMixin {
    @Inject(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z"),
            require = 0)
    private void lunararc$cloudCause(CallbackInfo ci, @Local LivingEntity target) {
        ((LivingEntityBridge) target).lunararc$pushEffectCause(EntityPotionEffectEvent.Cause.AREA_EFFECT_CLOUD);
    }

    @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final
    private java.util.Map<net.minecraft.world.entity.Entity, Integer> victims;

    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "tick", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private java.util.List<LivingEntity> lunararc$cloudApply(net.minecraft.world.level.Level level, Class<LivingEntity> type,
            net.minecraft.world.phys.AABB box, com.llamalad7.mixinextras.injector.wrapoperation.Operation<java.util.List<LivingEntity>> original) {
        java.util.List<LivingEntity> found = original.call(level, type, box);
        if (level.isClientSide || !LunarArcExtraEvents.listened(org.bukkit.event.entity.AreaEffectCloudApplyEvent.getHandlerList())) return found;
        AreaEffectCloud cloud = (AreaEffectCloud) (Object) this;
        float radius = cloud.getRadius();
        java.util.Map<org.bukkit.entity.LivingEntity, LivingEntity> eligible = new java.util.LinkedHashMap<>();
        for (LivingEntity target : found) {
            double x = target.getX() - cloud.getX();
            double z = target.getZ() - cloud.getZ();
            if (!this.victims.containsKey(target) && target.isAffectedByPotions() && x * x + z * z <= radius * radius
                    && LunarArcExtraEvents.bukkit(target) instanceof org.bukkit.entity.LivingEntity living) {
                eligible.put(living, target);
            }
        }
        if (eligible.isEmpty()) return found;
        org.bukkit.event.entity.AreaEffectCloudApplyEvent event = new org.bukkit.event.entity.AreaEffectCloudApplyEvent(
                (org.bukkit.entity.AreaEffectCloud) LunarArcExtraEvents.bukkit(cloud), new java.util.ArrayList<>(eligible.keySet()));
        if (LunarArcExtraEvents.fire(event)) return java.util.List.of();
        return event.getAffectedEntities().stream().map(eligible::get).filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toList());
    }
}
