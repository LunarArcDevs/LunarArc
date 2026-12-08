package io.lunararcdevs.lunararc.common.mixin.core.world;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.lunararcdevs.lunararc.common.event.LunarArcExtraEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.biome.MobSpawnSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NaturalSpawner.class)
public abstract class PreCreatureSpawnMixin {
    @ModifyReturnValue(method = "isValidSpawnPostitionForType", at = @At("RETURN"), require = 0)
    private static boolean lunararc$preSpawn(boolean valid, @Local(argsOnly = true) ServerLevel level,
            @Local(argsOnly = true) MobSpawnSettings.SpawnerData data, @Local(argsOnly = true) BlockPos.MutableBlockPos pos) {
        return valid && LunarArcExtraEvents.preCreatureSpawn(level, data.type, pos);
    }
}
