package io.lunararcdevs.lunararc.common.mixin.core.entity;

import io.lunararcdevs.lunararc.common.bridge.CommandSourceBridge;
import io.lunararcdevs.lunararc.common.bridge.EntityBridge;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.craftbukkit.entity.CraftEntity;
import org.bukkit.craftbukkit.persistence.CraftPersistentDataContainer;
import org.bukkit.persistence.PersistentDataContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin implements EntityBridge, CommandSourceBridge {

    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(
            method = "handlePortal",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;canChangeDimensions(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/Level;)Z"),
            require = 0)
    private boolean lunararc$playersMayAlwaysChangeDimension(Entity entity, Level from, Level to,
            Operation<Boolean> original) {
        boolean vanilla = original.call(entity, from, to);
        if (vanilla || !((Object) this instanceof net.minecraft.server.level.ServerPlayer)) return vanilla;
        return true;
    }

    @Shadow private int portalCooldown;
    @Shadow private int remainingFireTicks;
    @Shadow private boolean hasVisualFire;
    @Shadow private Entity vehicle;
    public boolean generation;
    public boolean valid;
    public org.bukkit.projectiles.ProjectileSource projectileSource;
    @Shadow public abstract net.minecraft.world.level.Level level();

    @Override public int lunararc$getPortalCooldown() { return this.portalCooldown; }
    @Override public void lunararc$setPortalCooldown(int cooldown) { this.portalCooldown = cooldown; }
    @Override public int lunararc$getRemainingFireTicks() { return this.remainingFireTicks; }
    @Override public void lunararc$setRemainingFireTicks(int ticks) { this.remainingFireTicks = ticks; }

    private org.bukkit.entity.Entity lunararc$bukkitEntity;
    private CreatureSpawnEvent.SpawnReason lunararc$spawnReason;
    private boolean lunararc$fromMobSpawner;
    private Vec3 lunararc$origin;
    private java.util.UUID lunararc$originWorld;
    private boolean lunararc$inWorld;
    private boolean lunararc$persistent = true;
    @Override public void lunararc$setBukkitEntity(org.bukkit.entity.Entity entity) { this.lunararc$bukkitEntity = entity; }
    @Override public org.bukkit.entity.Entity lunararc$peekBukkitEntity() { return this.lunararc$bukkitEntity; }
    @Override public CreatureSpawnEvent.SpawnReason lunararc$getSpawnReason() { return this.lunararc$spawnReason; }
    @Override public void lunararc$setSpawnReason(CreatureSpawnEvent.SpawnReason reason) { this.lunararc$spawnReason = reason; }
    @Override public boolean lunararc$fromMobSpawner() { return this.lunararc$fromMobSpawner; }
    @Override public void lunararc$setFromMobSpawner(boolean fromMobSpawner) { this.lunararc$fromMobSpawner = fromMobSpawner; }
    @Override public Vec3 lunararc$getOrigin() { return this.lunararc$origin; }
    @Override public java.util.UUID lunararc$getOriginWorld() { return this.lunararc$originWorld; }
    @Override public void lunararc$setOrigin(Vec3 origin, java.util.UUID worldId) {
        this.lunararc$origin = origin;
        this.lunararc$originWorld = worldId;
    }
    @Override public boolean lunararc$isInWorld() { return this.lunararc$inWorld; }
    @Override public void lunararc$setInWorld(boolean inWorld) {
        this.lunararc$inWorld = inWorld;
        this.valid = inWorld;
    }
    @Override public org.bukkit.projectiles.ProjectileSource lunararc$getProjectileSource() { return this.projectileSource; }
    @Override public void lunararc$setProjectileSource(org.bukkit.projectiles.ProjectileSource source) { this.projectileSource = source; }

    @Inject(method = "move", at = @At("HEAD"), cancellable = true)
    private void lunararc$movementLock(net.minecraft.world.entity.MoverType type, Vec3 movement, CallbackInfo ci) {
        if ((Object) this instanceof io.lunararcdevs.lunararc.common.bridge.entity.MovementLockBridge lock && !lock.lunararc$canMove()) {
            ci.cancel();
        }
    }
    @Override public boolean lunararc$isVisualFire() { return this.hasVisualFire; }
    @Override public void lunararc$setVisualFire(boolean visualFire) { this.hasVisualFire = visualFire; }
    @Override public boolean lunararc$isPersistent() { return this.lunararc$persistent; }
    @Override public void lunararc$setPersistent(boolean persistent) { this.lunararc$persistent = persistent; }
    @Override public void lunararc$setLevel(Level level) { ((Entity) (Object) this).setLevel(level); }
    @Override public boolean lunararc$saveAsPassenger(CompoundTag tag) { return ((Entity) (Object) this).saveAsPassenger(tag); }

    private CraftPersistentDataContainer lunararc$pdc = new CraftPersistentDataContainer();
    @Override public PersistentDataContainer lunararc$getPersistentDataContainer() { return lunararc$pdc; }
    @Override public org.bukkit.entity.Entity lunararc$getBukkitEntity() {
        if (lunararc$bukkitEntity == null) {
            net.minecraft.server.MinecraftServer minecraftServer = ((Entity) (Object) this).getServer();
            if (minecraftServer == null) {
                throw new IllegalStateException("Cannot create a Bukkit entity wrapper without a server");
            }
            lunararc$bukkitEntity = CraftEntity.getEntity(
                    io.lunararcdevs.lunararc.common.LunarArcServerAccess.getCraftServer(minecraftServer),
                    (Entity) (Object) this);
        }
        return lunararc$bukkitEntity;
    }

    public CraftEntity getBukkitEntity() {
        return (CraftEntity) this.lunararc$getBukkitEntity();
    }


    @Override
    public org.bukkit.command.CommandSender lunararc$getBukkitSender(net.minecraft.commands.CommandSourceStack stack) {
        org.bukkit.entity.Entity entity = this.lunararc$getBukkitEntity();
        if (entity instanceof org.bukkit.command.CommandSender sender) {
            return sender;
        }
        throw new IllegalStateException("Entity command source is not a Bukkit CommandSender: " + entity.getType());
    }

    @Inject(method = "load", at = @At("RETURN"), require = 0)
    private void lunararc$loadEntityData(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains("BukkitValues")) {
            lunararc$pdc.fromTag(tag.getCompound("BukkitValues"));
        }
        this.lunararc$fromMobSpawner = tag.getBoolean("Paper.FromMobSpawner");
        if (tag.contains("Paper.SpawnReason")) {
            String name = tag.getString("Paper.SpawnReason");
            try {
                this.lunararc$spawnReason = CreatureSpawnEvent.SpawnReason.valueOf(name);
            } catch (IllegalArgumentException exception) {
                this.lunararc$spawnReason = CreatureSpawnEvent.SpawnReason.DEFAULT;
            }
        }
        ListTag origin = tag.getList("Paper.Origin", 6);
        if (!origin.isEmpty() && origin.size() >= 3) {
            this.lunararc$origin = new Vec3(origin.getDouble(0), origin.getDouble(1), origin.getDouble(2));
            this.lunararc$originWorld = tag.hasUUID("Paper.OriginWorld") ? tag.getUUID("Paper.OriginWorld") : null;
        }
        this.lunararc$persistent = !tag.contains("Bukkit.persist") || tag.getBoolean("Bukkit.persist");
        if (this.lunararc$spawnReason == null) {
            Entity entity = (Entity) (Object) this;
            if (this.lunararc$fromMobSpawner) {
                this.lunararc$spawnReason = CreatureSpawnEvent.SpawnReason.SPAWNER;
            } else if (entity instanceof Mob mob
                    && (entity instanceof Animal || entity instanceof AbstractFish)
                    && !mob.removeWhenFarAway(0.0)
                    && !tag.getBoolean("PersistenceRequired")) {
                this.lunararc$spawnReason = CreatureSpawnEvent.SpawnReason.NATURAL;
            } else {
                this.lunararc$spawnReason = CreatureSpawnEvent.SpawnReason.DEFAULT;
            }
        }
    }

    @Inject(method = "saveWithoutId", at = @At("RETURN"), require = 0)
    private void lunararc$saveEntityData(CompoundTag tag, CallbackInfoReturnable<CompoundTag> cir) {
        CompoundTag bukkitValues = lunararc$pdc.toTag();
        if (!bukkitValues.isEmpty()) {
            tag.put("BukkitValues", bukkitValues);
        }
        if (!this.lunararc$persistent) {
            tag.putBoolean("Bukkit.persist", false);
        }
        if (this.lunararc$spawnReason != null) {
            tag.putString("Paper.SpawnReason", this.lunararc$spawnReason.name());
        }
        if (this.lunararc$fromMobSpawner) {
            tag.putBoolean("Paper.FromMobSpawner", true);
        }
        if (this.lunararc$origin != null) {
            if (this.lunararc$originWorld != null) {
                tag.putUUID("Paper.OriginWorld", this.lunararc$originWorld);
            }
            ListTag origin = new ListTag();
            origin.add(net.minecraft.nbt.DoubleTag.valueOf(this.lunararc$origin.x));
            origin.add(net.minecraft.nbt.DoubleTag.valueOf(this.lunararc$origin.y));
            origin.add(net.minecraft.nbt.DoubleTag.valueOf(this.lunararc$origin.z));
            tag.put("Paper.Origin", origin);
        }
    }
    @Inject(method = "startRiding(Lnet/minecraft/world/entity/Entity;Z)Z", cancellable = true,
            at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/world/entity/Entity;isPassenger()Z"))
    private void lunararc$vehicleEnter(Entity vehicle, boolean force, CallbackInfoReturnable<Boolean> cir) {
        if (!this.lunararc$inWorld || level().isClientSide) return;
        org.bukkit.entity.Entity bukkitVehicle = ((EntityBridge) vehicle).lunararc$getBukkitEntity();
        org.bukkit.entity.Entity bukkitPassenger = this.lunararc$getBukkitEntity();
        var pluginManager = org.bukkit.Bukkit.getPluginManager();
        if (bukkitVehicle instanceof org.bukkit.entity.Vehicle bukkitVehicleEntity
                && bukkitPassenger instanceof org.bukkit.entity.LivingEntity) {
            var event = new org.bukkit.event.vehicle.VehicleEnterEvent(bukkitVehicleEntity, bukkitPassenger);
            pluginManager.callEvent(event);
            if (event.isCancelled()) {
                cir.setReturnValue(false);
                return;
            }
        }
        var event = new org.bukkit.event.entity.EntityMountEvent(bukkitPassenger, bukkitVehicle);
        pluginManager.callEvent(event);
        if (event.isCancelled()) {
            cir.setReturnValue(false);
        }
    }

    @WrapOperation(method = "removeVehicle",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;removePassenger(Lnet/minecraft/world/entity/Entity;)V"))
    private void lunararc$vehicleExit(Entity vehicle, Entity passenger, Operation<Void> original) {
        if (lunararc$dismountCancelled(vehicle)) {
            this.vehicle = vehicle;
            return;
        }
        original.call(vehicle, passenger);
    }

    @Unique
    private boolean lunararc$dismountCancelled(Entity vehicle) {
        if (!this.lunararc$inWorld || level().isClientSide) return false;
        org.bukkit.entity.Entity bukkitVehicle = ((EntityBridge) vehicle).lunararc$getBukkitEntity();
        org.bukkit.entity.Entity bukkitPassenger = this.lunararc$getBukkitEntity();
        var pluginManager = org.bukkit.Bukkit.getPluginManager();
        if (bukkitVehicle instanceof org.bukkit.entity.Vehicle bukkitVehicleEntity
                && bukkitPassenger instanceof org.bukkit.entity.LivingEntity livingPassenger) {
            var event = new org.bukkit.event.vehicle.VehicleExitEvent(bukkitVehicleEntity, livingPassenger, true);
            pluginManager.callEvent(event);
            if (event.isCancelled() && this.vehicle == null) return true;
        }
        var event = new org.bukkit.event.entity.EntityDismountEvent(bukkitPassenger, bukkitVehicle, true);
        pluginManager.callEvent(event);
        return event.isCancelled();
    }

    @Unique private boolean lunararc$dropLeashOnPlayerUnleash;

    @Inject(
            method = "interact",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Leashable;dropLeash(ZZ)V"),
            cancellable = true,
            require = 0)
    private void lunararc$playerUnleash(
            net.minecraft.world.entity.player.Player player,
            net.minecraft.world.InteractionHand hand,
            CallbackInfoReturnable<net.minecraft.world.InteractionResult> cir) {
        Entity self = (Entity) (Object) this;
        Object bukkit = this.lunararc$getBukkitEntity();
        Object bukkitPlayer = ((EntityBridge) player).lunararc$getBukkitEntity();
        if (!(bukkit instanceof org.bukkit.entity.Entity bukkitEntity)
                || !(bukkitPlayer instanceof org.bukkit.entity.Player human)) {
            return;
        }
        var event = new org.bukkit.event.player.PlayerUnleashEntityEvent(
                bukkitEntity, human, org.bukkit.craftbukkit.CraftEquipmentSlot.getHand(hand),
                !player.hasInfiniteMaterials());
        org.bukkit.Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer
                    && self instanceof net.minecraft.world.entity.Leashable leashable) {
                serverPlayer.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityLinkPacket(
                        self, leashable.getLeashHolder()));
            }
            cir.setReturnValue(net.minecraft.world.InteractionResult.PASS);
            return;
        }
        this.lunararc$dropLeashOnPlayerUnleash = event.isDropLeash();
    }

    @ModifyArg(
            method = "interact",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Leashable;dropLeash(ZZ)V"),
            index = 1,
            require = 0)
    private boolean lunararc$playerUnleashDrop(boolean vanilla) {
        boolean result = this.lunararc$dropLeashOnPlayerUnleash;
        this.lunararc$dropLeashOnPlayerUnleash = false;
        return result;
    }

    @Unique private boolean lunararc$combustEventFired;

    @WrapOperation(method = "thunderHit", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;igniteForSeconds(F)V"))
    private void lunararc$lightningCombust(Entity self, float seconds, Operation<Void> original,
            net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.LightningBolt lightning) {
        var event = new org.bukkit.event.entity.EntityCombustByEntityEvent(
                ((EntityBridge) lightning).lunararc$getBukkitEntity(), this.lunararc$getBukkitEntity(), seconds);
        org.bukkit.Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return;
        this.lunararc$combustEventFired = true;
        try {
            original.call(self, event.getDuration());
        } finally {
            this.lunararc$combustEventFired = false;
        }
    }

    @Inject(method = "thunderHit", cancellable = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private void lunararc$lightningHangingBreak(net.minecraft.server.level.ServerLevel level,
            net.minecraft.world.entity.LightningBolt lightning, CallbackInfo ci) {
        if (this.lunararc$getBukkitEntity() instanceof org.bukkit.entity.Hanging hanging) {
            var event = new org.bukkit.event.hanging.HangingBreakByEntityEvent(hanging,
                    ((EntityBridge) lightning).lunararc$getBukkitEntity());
            org.bukkit.Bukkit.getPluginManager().callEvent(event);
            if (event.isCancelled()) ci.cancel();
        }
    }

    @WrapMethod(method = "igniteForSeconds")
    private void lunararc$combust(float seconds, Operation<Void> original) {
        Entity self = (Entity) (Object) this;
        if (self.level().isClientSide || !org.bukkit.Bukkit.isPrimaryThread() || this.lunararc$combustEventFired) {
            original.call(seconds);
            return;
        }
        var event = io.lunararcdevs.lunararc.common.event.LunarArcExtraEvents.combustEvent(self, seconds);
        org.bukkit.Bukkit.getPluginManager().callEvent(event);
        if (!event.isCancelled()) {
            original.call(event.getDuration());
        }
    }

    @Inject(method = "remove", at = @At("HEAD"), require = 0)
    private void lunararc$markRemoved(Entity.RemovalReason reason, CallbackInfo ci) {
        io.lunararcdevs.lunararc.common.event.LunarArcPaperEvents.removed((Entity) (Object) this, reason);
        this.lunararc$inWorld = false;
    }

    @Shadow @org.spongepowered.asm.mixin.Final private static net.minecraft.network.syncher.EntityDataAccessor<Integer> DATA_AIR_SUPPLY_ID;
    @Shadow @org.spongepowered.asm.mixin.Final protected net.minecraft.network.syncher.SynchedEntityData entityData;

    @Inject(method = "setPose", at = @At("HEAD"), require = 0)
    private void lunararc$poseChange(net.minecraft.world.entity.Pose pose, CallbackInfo ci) {
        io.lunararcdevs.lunararc.common.event.LunarArcPaperEvents.poseChange((Entity) (Object) this, pose);
    }

    @Inject(method = "setAirSupply", at = @At("HEAD"), cancellable = true, require = 0)
    private void lunararc$airChange(int amount, CallbackInfo ci) {
        int changed = io.lunararcdevs.lunararc.common.event.LunarArcPaperEvents.airChange((Entity) (Object) this, amount);
        if (changed == amount) return;
        ci.cancel();
        this.entityData.set(DATA_AIR_SUPPLY_ID, changed);
    }

    @Inject(method = "setSwimming", at = @At("HEAD"), cancellable = true, require = 0)
    private void lunararc$toggleSwim(boolean swimming, CallbackInfo ci) {
        if (io.lunararcdevs.lunararc.common.event.LunarArcPaperEvents.toggleSwim((Entity) (Object) this, swimming)) ci.cancel();
    }

    @WrapOperation(method = "lavaHurt", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;igniteForSeconds(F)V"))
    private void lunararc$lavaCombust(Entity self, float seconds, Operation<Void> original) {
        io.lunararcdevs.lunararc.common.event.LunarArcExtraEvents.combustByBlock(self.blockPosition(), () -> original.call(self, seconds));
    }
}
