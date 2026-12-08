package io.lunararcdevs.lunararc.common.mixin.core.server;

import io.lunararcdevs.lunararc.common.event.LunarArcExtraEvents;
import net.minecraft.stats.Stat;
import net.minecraft.stats.StatsCounter;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(StatsCounter.class)
public abstract class StatisticIncrementMixin {
    @Shadow public abstract int getValue(Stat<?> stat);

    @Inject(method = "increment", at = @At("HEAD"), cancellable = true, require = 0)
    private void lunararc$statistic(Player player, Stat<?> stat, int amount, CallbackInfo ci) {
        if (!LunarArcExtraEvents.statistic(player, stat, this.getValue(stat), amount)) ci.cancel();
    }
}
