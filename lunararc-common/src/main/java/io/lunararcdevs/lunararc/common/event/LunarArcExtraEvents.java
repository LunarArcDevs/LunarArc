package io.lunararcdevs.lunararc.common.event;

import com.destroystokyo.paper.event.entity.PreCreatureSpawnEvent;
import com.destroystokyo.paper.event.entity.PreSpawnerSpawnEvent;
import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent;
import io.lunararcdevs.lunararc.common.LunarArcServerAccess;
import io.lunararcdevs.lunararc.common.bridge.EntityBridge;
import io.lunararcdevs.lunararc.common.server.LunarArcDynamicBukkitEnums;
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.craftbukkit.block.CraftBlock;
import org.bukkit.craftbukkit.block.CraftBlockState;
import org.bukkit.craftbukkit.block.CraftBlockStates;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.craftbukkit.util.CraftMagicNumbers;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.event.block.CauldronLevelChangeEvent;
import org.bukkit.event.block.CauldronLevelChangeEvent.ChangeReason;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.player.PlayerStatisticIncrementEvent;

import java.util.Set;

@SuppressWarnings({"deprecation", "removal"})
public final class LunarArcExtraEvents {
    private LunarArcExtraEvents() {}

    private static BlockPos combustPos;

    private static final Set<Statistic> SILENT_STATISTICS = java.util.EnumSet.of(
            Statistic.FALL_ONE_CM, Statistic.BOAT_ONE_CM, Statistic.CLIMB_ONE_CM, Statistic.WALK_ON_WATER_ONE_CM,
            Statistic.WALK_UNDER_WATER_ONE_CM, Statistic.FLY_ONE_CM, Statistic.SWIM_ONE_CM, Statistic.MINECART_ONE_CM,
            Statistic.PIG_ONE_CM, Statistic.HORSE_ONE_CM, Statistic.AVIATE_ONE_CM, Statistic.SPRINT_ONE_CM,
            Statistic.CROUCH_ONE_CM, Statistic.WALK_ONE_CM, Statistic.PLAY_ONE_MINUTE, Statistic.TOTAL_WORLD_TIME,
            Statistic.SNEAK_TIME, Statistic.TIME_SINCE_DEATH, Statistic.TIME_SINCE_REST);

    public static boolean listened(HandlerList handlers) {
        return handlers.getRegisteredListeners().length != 0;
    }

    public static boolean fire(Event event) {
        LunarArcServerAccess.getCraftServer().getPluginManager().callEvent(event);
        return event instanceof Cancellable cancellable && cancellable.isCancelled();
    }

    public static org.bukkit.entity.Entity bukkit(net.minecraft.world.entity.Entity entity) {
        return entity != null && ((EntityBridge) entity).lunararc$getBukkitEntity() instanceof org.bukkit.entity.Entity found ? found : null;
    }

    private static Location location(ServerLevel level, double x, double y, double z) {
        return new Location(LunarArcServerAccess.getCraftWorld(level), x, y, z);
    }

    public static void combustByBlock(BlockPos pos, Runnable ignite) {
        BlockPos previous = combustPos;
        combustPos = pos;
        try {
            ignite.run();
        } finally {
            combustPos = previous;
        }
    }

    public static org.bukkit.event.entity.EntityCombustEvent combustEvent(net.minecraft.world.entity.Entity entity, float seconds) {
        BlockPos pos = combustPos;
        combustPos = null;
        if (pos != null && entity.level() instanceof ServerLevel level) {
            return new org.bukkit.event.entity.EntityCombustByBlockEvent(CraftBlock.at(level, pos), bukkit(entity), seconds);
        }
        return new org.bukkit.event.entity.EntityCombustEvent(bukkit(entity), seconds);
    }

    public static boolean preCreatureSpawn(ServerLevel level, net.minecraft.world.entity.EntityType<?> type, BlockPos pos) {
        if (!listened(PreCreatureSpawnEvent.getHandlerList()) || !Bukkit.isPrimaryThread()) return true;
        org.bukkit.entity.EntityType bukkitType = LunarArcDynamicBukkitEnums.entityType(BuiltInRegistries.ENTITY_TYPE.getKey(type));
        if (bukkitType == null) return true;
        PreCreatureSpawnEvent event = new PreCreatureSpawnEvent(location(level, pos.getX(), pos.getY(), pos.getZ()),
                bukkitType, CreatureSpawnEvent.SpawnReason.NATURAL);
        return !fire(event) && !event.shouldAbortSpawn();
    }

    public static boolean preSpawnerSpawn(ServerLevel level, net.minecraft.world.entity.EntityType<?> type,
                                          double x, double y, double z, BlockPos spawner) {
        if (!listened(PreSpawnerSpawnEvent.getHandlerList()) && !listened(PreCreatureSpawnEvent.getHandlerList())) return true;
        org.bukkit.entity.EntityType bukkitType = LunarArcDynamicBukkitEnums.entityType(BuiltInRegistries.ENTITY_TYPE.getKey(type));
        if (bukkitType == null) return true;
        PreSpawnerSpawnEvent event = new PreSpawnerSpawnEvent(location(level, x, y, z), bukkitType,
                location(level, spawner.getX(), spawner.getY(), spawner.getZ()));
        return !fire(event) && !event.shouldAbortSpawn();
    }

    public static void armorChange(ServerPlayer player, EquipmentSlot slot, ItemStack before, ItemStack after) {
        if (!(bukkit(player) instanceof org.bukkit.entity.Player found)) return;
        fire(new PlayerArmorChangeEvent(found, PlayerArmorChangeEvent.SlotType.valueOf(slot.name()),
                CraftItemStack.asBukkitCopy(before), CraftItemStack.asBukkitCopy(after)));
    }

    public static void slotChange(ServerPlayer player, int rawSlot, ItemStack before, ItemStack after) {
        if (!(bukkit(player) instanceof org.bukkit.entity.Player found)) return;
        fire(new PlayerInventorySlotChangeEvent(found, rawSlot, CraftItemStack.asBukkitCopy(before), CraftItemStack.asBukkitCopy(after)));
    }

    public static boolean statistic(net.minecraft.world.entity.player.Player player, net.minecraft.stats.Stat<?> stat, int current, int amount) {
        if (!listened(PlayerStatisticIncrementEvent.getHandlerList()) || !Bukkit.isPrimaryThread()
                || !(bukkit(player) instanceof org.bukkit.entity.Player found)) return true;
        Statistic statistic = toBukkit(stat);
        if (statistic == null || SILENT_STATISTICS.contains(statistic)) return true;
        int updated = (int) Math.min((long) current + amount, Integer.MAX_VALUE);
        Object value = stat.getValue();
        PlayerStatisticIncrementEvent event;
        if (value instanceof net.minecraft.world.level.block.Block block) {
            event = new PlayerStatisticIncrementEvent(found, statistic, current, updated, CraftMagicNumbers.getMaterial(block));
        } else if (value instanceof net.minecraft.world.item.Item item) {
            event = new PlayerStatisticIncrementEvent(found, statistic, current, updated, CraftMagicNumbers.getMaterial(item));
        } else if (value instanceof net.minecraft.world.entity.EntityType<?> type) {
            org.bukkit.entity.EntityType bukkitType = LunarArcDynamicBukkitEnums.entityType(BuiltInRegistries.ENTITY_TYPE.getKey(type));
            if (bukkitType == null) return true;
            event = new PlayerStatisticIncrementEvent(found, statistic, current, updated, bukkitType);
        } else {
            event = new PlayerStatisticIncrementEvent(found, statistic, current, updated);
        }
        return !fire(event);
    }

    private static Statistic toBukkit(net.minecraft.stats.Stat<?> stat) {
        net.minecraft.stats.StatType<?> type = stat.getType();
        if (type == net.minecraft.stats.Stats.BLOCK_MINED) return Statistic.MINE_BLOCK;
        if (type == net.minecraft.stats.Stats.ITEM_CRAFTED) return Statistic.CRAFT_ITEM;
        if (type == net.minecraft.stats.Stats.ITEM_USED) return Statistic.USE_ITEM;
        if (type == net.minecraft.stats.Stats.ITEM_BROKEN) return Statistic.BREAK_ITEM;
        if (type == net.minecraft.stats.Stats.ITEM_PICKED_UP) return Statistic.PICKUP;
        if (type == net.minecraft.stats.Stats.ITEM_DROPPED) return Statistic.DROP;
        if (type == net.minecraft.stats.Stats.ENTITY_KILLED) return Statistic.KILL_ENTITY;
        if (type == net.minecraft.stats.Stats.ENTITY_KILLED_BY) return Statistic.ENTITY_KILLED_BY;
        if (type != net.minecraft.stats.Stats.CUSTOM) return null;
        String key = String.valueOf(stat.getValue());
        for (Statistic candidate : Statistic.values()) {
            if (candidate.getType() == Statistic.Type.UNTYPED && candidate.getKey().toString().equals(key)) return candidate;
        }
        return null;
    }

    public static boolean dropItem(net.minecraft.world.entity.Entity source, net.minecraft.world.entity.Entity item) {
        if (!listened(org.bukkit.event.entity.EntityDropItemEvent.getHandlerList()) || !Bukkit.isPrimaryThread()
                || source instanceof net.minecraft.world.entity.player.Player
                || source instanceof net.minecraft.world.entity.LivingEntity living && living.isDeadOrDying()) return true;
        org.bukkit.entity.Entity dropper = bukkit(source);
        if (dropper == null || !(bukkit(item) instanceof org.bukkit.entity.Item found)) return true;
        return !fire(new org.bukkit.event.entity.EntityDropItemEvent(dropper, found));
    }

    public static BlockState cauldronChange(Level level, BlockPos pos, BlockState proposed, net.minecraft.world.entity.Entity entity, ChangeReason reason) {
        if (!listened(CauldronLevelChangeEvent.getHandlerList()) || !(level instanceof ServerLevel serverLevel) || !Bukkit.isPrimaryThread()) return proposed;
        CraftBlockState state = CraftBlockStates.getBlockState(serverLevel, pos);
        state.setData(proposed);
        CauldronLevelChangeEvent event = new CauldronLevelChangeEvent(CraftBlock.at(serverLevel, pos), bukkit(entity), reason, state);
        return fire(event) ? null : ((CraftBlockState) event.getNewState()).getHandle();
    }

    public static boolean cauldronUse(Level level, BlockPos pos, BlockState state, ServerPlayer player, ItemStack stack) {
        if (!listened(CauldronLevelChangeEvent.getHandlerList())) return true;
        boolean water = state.is(Blocks.WATER_CAULDRON);
        int fill = state.hasProperty(LayeredCauldronBlock.LEVEL) ? state.getValue(LayeredCauldronBlock.LEVEL) : 0;
        boolean empty = state.is(Blocks.CAULDRON);
        BlockState next = null;
        ChangeReason reason = null;
        if (stack.is(Items.BUCKET) && (state.is(Blocks.LAVA_CAULDRON) || fill == LayeredCauldronBlock.MAX_FILL_LEVEL)) {
            next = Blocks.CAULDRON.defaultBlockState();
            reason = ChangeReason.BUCKET_FILL;
        } else if (stack.is(Items.WATER_BUCKET) || stack.is(Items.LAVA_BUCKET) || stack.is(Items.POWDER_SNOW_BUCKET)) {
            next = stack.is(Items.LAVA_BUCKET) ? Blocks.LAVA_CAULDRON.defaultBlockState()
                    : (stack.is(Items.WATER_BUCKET) ? Blocks.WATER_CAULDRON : Blocks.POWDER_SNOW_CAULDRON).defaultBlockState()
                    .setValue(LayeredCauldronBlock.LEVEL, LayeredCauldronBlock.MAX_FILL_LEVEL);
            reason = ChangeReason.BUCKET_EMPTY;
        } else if (stack.is(Items.POTION) && (empty || water && fill < LayeredCauldronBlock.MAX_FILL_LEVEL)
                && stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER)) {
            next = Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, fill + 1);
            reason = ChangeReason.BOTTLE_EMPTY;
        } else if (water) {
            if (stack.is(Items.GLASS_BOTTLE)) reason = ChangeReason.BOTTLE_FILL;
            else if (stack.has(DataComponents.DYED_COLOR)) reason = ChangeReason.ARMOR_WASH;
            else if (stack.getItem() instanceof BannerItem
                    && !stack.getOrDefault(DataComponents.BANNER_PATTERNS, net.minecraft.world.level.block.entity.BannerPatternLayers.EMPTY).layers().isEmpty()) reason = ChangeReason.BANNER_WASH;
            else if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof ShulkerBoxBlock box && box.getColor() != null) reason = ChangeReason.SHULKER_WASH;
            if (reason != null) next = lowered(state);
        }
        return next == null || cauldronChange(level, pos, next, player, reason) != null;
    }

    public static BlockState lowered(BlockState state) {
        int fill = state.getValue(LayeredCauldronBlock.LEVEL) - 1;
        return fill == 0 ? Blocks.CAULDRON.defaultBlockState() : state.setValue(LayeredCauldronBlock.LEVEL, fill);
    }

    public static boolean buildable(net.minecraft.world.item.context.BlockPlaceContext context, BlockState state, boolean original) {
        if (!listened(org.bukkit.event.block.BlockCanBuildEvent.getHandlerList()) || !(context.getLevel() instanceof ServerLevel level)) return original;
        org.bukkit.entity.Player player = bukkit(context.getPlayer()) instanceof org.bukkit.entity.Player found ? found : null;
        org.bukkit.event.block.BlockCanBuildEvent event = new org.bukkit.event.block.BlockCanBuildEvent(
                CraftBlock.at(level, context.getClickedPos()), player, org.bukkit.craftbukkit.block.data.CraftBlockData.fromData(state), original,
                context.getHand() == net.minecraft.world.InteractionHand.OFF_HAND
                        ? org.bukkit.inventory.EquipmentSlot.OFF_HAND : org.bukkit.inventory.EquipmentSlot.HAND);
        fire(event);
        return event.isBuildable();
    }

    public static int furnaceExtract(ServerPlayer player, ServerLevel level, BlockPos pos, ItemStack taken, int amount, int experience) {
        if (!(bukkit(player) instanceof org.bukkit.entity.Player found)) return experience;
        Material material = CraftMagicNumbers.getMaterial(taken.getItem());
        org.bukkit.event.inventory.FurnaceExtractEvent event = new org.bukkit.event.inventory.FurnaceExtractEvent(
                found, CraftBlock.at(level, pos), material, amount, experience);
        fire(event);
        return event.getExpToDrop();
    }
}
