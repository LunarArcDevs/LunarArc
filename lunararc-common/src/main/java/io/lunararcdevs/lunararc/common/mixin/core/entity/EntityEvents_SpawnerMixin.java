package io.lunararcdevs.lunararc.common.mixin.core.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.lunararcdevs.lunararc.common.event.LunarArcMoreEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BaseSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BaseSpawner.class)
public abstract class EntityEvents_SpawnerMixin {
    @WrapOperation(method = "serverTick", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;tryAddFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean lunararc$spawn(ServerLevel level, Entity entity, Operation<Boolean> original,
            @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) BlockPos pos) {
        return LunarArcMoreEvents.spawnerSpawn(entity, level, pos) && original.call(level, entity);
    }

    @org.spongepowered.asm.mixin.Unique private net.minecraft.world.entity.EntityType<?> lunararc$type;
    @org.spongepowered.asm.mixin.Unique private net.minecraft.world.phys.Vec3 lunararc$at;

    @WrapOperation(method = "serverTick", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/EntityType;getSpawnAABB(DDD)Lnet/minecraft/world/phys/AABB;"))
    private net.minecraft.world.phys.AABB lunararc$candidate(net.minecraft.world.entity.EntityType<?> type, double x, double y, double z,
            Operation<net.minecraft.world.phys.AABB> original) {
        this.lunararc$type = type;
        this.lunararc$at = new net.minecraft.world.phys.Vec3(x, y, z);
        return original.call(type, x, y, z);
    }

    @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = "serverTick", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;noCollision(Lnet/minecraft/world/phys/AABB;)Z"))
    private boolean lunararc$preSpawner(boolean free, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) ServerLevel level,
            @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) BlockPos pos) {
        return free && (this.lunararc$type == null || io.lunararcdevs.lunararc.common.event.LunarArcExtraEvents.preSpawnerSpawn(
                level, this.lunararc$type, this.lunararc$at.x, this.lunararc$at.y, this.lunararc$at.z, pos));
    }
}
