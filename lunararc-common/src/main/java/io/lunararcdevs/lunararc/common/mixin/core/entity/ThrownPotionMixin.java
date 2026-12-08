package io.lunararcdevs.lunararc.common.mixin.core.entity;

import com.llamalad7.mixinextras.sugar.Local;
import io.lunararcdevs.lunararc.common.event.LunarArcExtraEvents;
import io.lunararcdevs.lunararc.common.bridge.LivingEntityBridge;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrownPotion;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tags splash-potion effect additions without replacing splash mechanics. */
@Mixin(ThrownPotion.class)
public abstract class ThrownPotionMixin {
    @Inject(
            method = "applySplash",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z"),
            require = 0)
    private void lunararc$splashCause(CallbackInfo ci, @Local LivingEntity target) {
        ((LivingEntityBridge) target).lunararc$pushEffectCause(EntityPotionEffectEvent.Cause.POTION_SPLASH);
    }

    @org.spongepowered.asm.mixin.Unique private net.minecraft.world.phys.HitResult lunararc$hit;
    @org.spongepowered.asm.mixin.Unique private org.bukkit.event.entity.PotionSplashEvent lunararc$splash;

    @Inject(method = "onHit", at = @At("HEAD"), require = 0)
    private void lunararc$rememberHit(net.minecraft.world.phys.HitResult result, CallbackInfo ci) {
        this.lunararc$hit = result;
    }

    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "applySplash", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private java.util.List<LivingEntity> lunararc$potionSplash(net.minecraft.world.level.Level level, Class<LivingEntity> type,
            net.minecraft.world.phys.AABB box, com.llamalad7.mixinextras.injector.wrapoperation.Operation<java.util.List<LivingEntity>> original,
            @Local(argsOnly = true) net.minecraft.world.entity.Entity direct) {
        java.util.List<LivingEntity> found = original.call(level, type, box);
        this.lunararc$splash = null;
        if (!(level instanceof net.minecraft.server.level.ServerLevel serverLevel)
                || !LunarArcExtraEvents.listened(org.bukkit.event.entity.PotionSplashEvent.getHandlerList())) return found;
        ThrownPotion potion = (ThrownPotion) (Object) this;
        java.util.Map<org.bukkit.entity.LivingEntity, Double> affected = new java.util.HashMap<>();
        for (LivingEntity target : found) {
            double distance = potion.distanceToSqr(target);
            if (target.isAffectedByPotions() && distance < 16.0D
                    && LunarArcExtraEvents.bukkit(target) instanceof org.bukkit.entity.LivingEntity living) {
                affected.put(living, target == direct ? 1.0D : 1.0D - Math.sqrt(distance) / 4.0D);
            }
        }
        org.bukkit.block.Block block = null;
        org.bukkit.block.BlockFace face = null;
        if (this.lunararc$hit instanceof net.minecraft.world.phys.BlockHitResult hit
                && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            block = org.bukkit.craftbukkit.block.CraftBlock.at(serverLevel, hit.getBlockPos());
            face = org.bukkit.block.BlockFace.valueOf(hit.getDirection().name());
        }
        org.bukkit.event.entity.PotionSplashEvent event = new org.bukkit.event.entity.PotionSplashEvent(
                (org.bukkit.entity.ThrownPotion) LunarArcExtraEvents.bukkit(potion), LunarArcExtraEvents.bukkit(direct), block, face, affected);
        if (LunarArcExtraEvents.fire(event)) return java.util.List.of();
        this.lunararc$splash = event;
        return found.stream().filter(target -> LunarArcExtraEvents.bukkit(target) instanceof org.bukkit.entity.LivingEntity living
                && event.getIntensity(living) > 0.0D).toList();
    }

    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "applySplash", at = @At("STORE"), ordinal = 1, require = 0)
    private double lunararc$splashIntensity(double intensity, @Local LivingEntity target) {
        return this.lunararc$splash != null && LunarArcExtraEvents.bukkit(target) instanceof org.bukkit.entity.LivingEntity living
                ? this.lunararc$splash.getIntensity(living) : intensity;
    }
}
