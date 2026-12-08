package joshxviii.plantz.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.Codec;
import joshxviii.plantz.*;
import joshxviii.plantz.effect.PaintedMobEffect;
import joshxviii.plantz.entity.plant.Plant;
import joshxviii.plantz.entity.plant.Pumpkin;
import joshxviii.plantz.entity.zombie.PazZombie;
import joshxviii.plantz.item.DuckTubeItem;
import joshxviii.plantz.raid.CompletedWave;
import joshxviii.plantz.raid.GardenHeroRewards;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.*;


@Mixin(LivingEntity.class)
abstract public class LivingEntityMixin implements PlantHeadAttachment, GardenHeroRewards, joshxviii.plantz.item.RailGrindHolder {

    @Unique
    private joshxviii.plantz.item.RailGrindState plantz$grindState = null;

    @Override
    public joshxviii.plantz.item.RailGrindState plantz$getGrindState() { return plantz$grindState; }

    @Override
    public void plantz$setGrindState(joshxviii.plantz.item.RailGrindState value) { plantz$grindState = value; }

    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void plantz$railGrind(Vec3 input, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.isLocalInstanceAuthoritative() && joshxviii.plantz.item.RailGrinding.tick(self)) ci.cancel();
    }


    @Shadow
    public abstract boolean hasEffect(Holder<MobEffect> effect);

    @Shadow
    public abstract @org.jspecify.annotations.Nullable MobEffectInstance getEffect(Holder<MobEffect> effect);

    /** Transient, non-authoritative pointer to the worn plant; see {@link PlantHeadAttachment}. */
    @Unique
    private @Nullable Plant plantz$wornPlant = null;
    /** Serialized worn plant waiting to be spawned (after loading, dimension change, ...). */
    @Unique
    private CompoundTag plantz$pendingPlant = new CompoundTag();

    @Unique
    private List<CompletedWave> completedRaidWaveList = List.of();

    @Override
    public @Nullable Plant plantz$getPlantPointer() {
        return plantz$wornPlant;
    }

    @Override
    public void plantz$setPlantPointer(@Nullable Plant value) {
        plantz$wornPlant = value;
        int id = value == null ? -1 : value.getId();
        PazSyncedData.update(PazSyncedData.LIVING, (Entity) (Object) this, f -> new LivingFlags(f.getHypno(), f.getChill(), f.getFrozen(), f.getButter(), f.getPaintedColors(), id));
    }

    @Override
    public int plantz$getPlantId() {
        return PazSyncedData.LIVING.get((Entity) (Object) this).getHeadPlantId();
    }

    @Override
    public @NotNull CompoundTag plantz$getPendingPlant() {
        return plantz$pendingPlant;
    }

    @Override
    public void plantz$setPendingPlant(@NotNull CompoundTag value) {
        plantz$pendingPlant = value;
    }

    @Override
    public @NotNull List<CompletedWave> plantz$getWaveList() {
        return completedRaidWaveList;
    }

    @Override
    public void plantz$setWaveList(@NotNull List<CompletedWave> value) {
        completedRaidWaveList = value;
    }

    @Unique
    public boolean plantz$getHypnoId() {
        return PazSyncedData.LIVING.get((Entity) (Object) this).getHypno();
    }
    @Unique
    public boolean plantz$getChillId() {
        return PazSyncedData.LIVING.get((Entity) (Object) this).getChill();
    }
    @Unique
    public boolean plantz$getFrozenId() {
        return PazSyncedData.LIVING.get((Entity) (Object) this).getFrozen();
    }
    @Unique
    public boolean plantz$getButterId() {
        return PazSyncedData.LIVING.get((Entity) (Object) this).getButter();
    }
    @Unique
    public Map<Integer, Integer> plantz$getPaintedColors() {
        return PazSyncedData.LIVING.get((Entity) (Object) this).getPaintedColors();
    }

    @Unique
    private boolean prevFloatTag = false;
    @Unique
    private float prevWaterMalus = 0f;

    @Inject(method = "dropAllDeathLoot", at = @At("TAIL"))
    private void plantz$dropBrainFromZombie(ServerLevel level, DamageSource source, CallbackInfo ci) {
        PazZombie.Companion.brainDropChance((LivingEntity) (Object) this, level, source);
    }

    @Inject(method = "onEquipItem", at = @At("TAIL"))
    private void plantz$checkFloatTag(EquipmentSlot slot, ItemStack oldStack, ItemStack stack, CallbackInfo ci) {
        if ((LivingEntity) (Object) this instanceof PathfinderMob mob) {
            if (stack.is(PazItems.DUCKY_TUBE) && slot == EquipmentSlot.LEGS) {
                prevFloatTag = mob.getNavigation().canFloat();
                prevWaterMalus = mob.getPathfindingMalus(PathType.WATER);
                mob.getNavigation().setCanFloat(true);
            }
            else if (oldStack.is(PazItems.DUCKY_TUBE) && slot == EquipmentSlot.LEGS) {
                mob.getNavigation().setCanFloat(prevFloatTag);
                mob.setPathfindingMalus(PathType.WATER, 0.0F);
            }
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void plantz$tickWornPlant(CallbackInfo ci) {
        PlantHeadAttachment.tickWearer((LivingEntity) (Object) this);
    }

    @Inject(method = "onRemoval", at = @At("HEAD"))
    private void plantz$onWearerRemoved(Entity.RemovalReason reason, CallbackInfo ci) {
        PlantHeadAttachment.onWearerRemoved((LivingEntity) (Object) this, reason);
    }

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void plantz$applyDuckyTubeBuoyancy(CallbackInfo ci) {
        DuckTubeItem.Companion.floatOnWater((LivingEntity) (Object) this);
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void saveCustomFlags(ValueOutput output, CallbackInfo ci) {
        var self = (LivingEntity) (Object) this;
        LivingFlags flags = PazSyncedData.LIVING.get(self);
        output.putBoolean("plantz:IsHypnotized", flags.getHypno());
        output.putBoolean("plantz:IsChilled", flags.getChill());
        output.putBoolean("plantz:IsFrozen", flags.getFrozen());
        output.putBoolean("plantz:IsButtered", flags.getButter());
        output.store("plantz:PaintedColor", Codec.unboundedMap(Codec.INT, Codec.INT), flags.getPaintedColors());
        CompoundTag wornPlant = PlantHeadAttachment.dataToSave(self);
        if (wornPlant != null) output.store("plantz:AttachedPlant", CompoundTag.CODEC, wornPlant);
        if (self instanceof ServerPlayer) output.store("plantz:CompletedWaveList", Codec.list(CompletedWave.Companion.getCODEC()), this.plantz$getWaveList());
    }
    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void loadCustomFlags(ValueInput input, CallbackInfo ci) {
        var self = (LivingEntity) (Object) this;
        PazSyncedData.LIVING.set(self, new LivingFlags(
            input.getBooleanOr("plantz:IsHypnotized", false),
            input.getBooleanOr("plantz:IsChilled", false),
            input.getBooleanOr("plantz:IsFrozen", false),
            input.getBooleanOr("plantz:IsButtered", false),
            new HashMap<>(input.read("plantz:PaintedColor", Codec.unboundedMap(Codec.INT, Codec.INT)).orElseGet(HashMap::new)),
            PazSyncedData.LIVING.get(self).getHeadPlantId()
        ));
        // spawned on the next server tick by PlantHeadAttachment.tickWearer
        plantz$setPendingPlant(input.read("plantz:AttachedPlant", CompoundTag.CODEC).orElseGet(CompoundTag::new));
        if (self instanceof ServerPlayer) {
            plantz$setWaveList(input.read("plantz:CompletedWaveList", Codec.list(CompletedWave.Companion.getCODEC())).map(java.util.ArrayList::new).orElseGet(java.util.ArrayList::new));
        }

        if (self instanceof PathfinderMob mob) {
            prevFloatTag = mob.getNavigation().canFloat();
            prevWaterMalus = mob.getPathfindingMalus(PathType.WATER);
            if (mob.getItemBySlot(EquipmentSlot.LEGS).is(PazItems.DUCKY_TUBE)) {
                mob.getNavigation().setCanFloat(true);
                mob.setPathfindingMalus(PathType.WATER, 0.0F);
            }
        }
    }

    @Inject(method = "onEffectAdded", at = @At(value = "TAIL"))
    public void onHypnoAdded(MobEffectInstance effect, Entity source, CallbackInfo ci) {
        updateEffects();
    }
    @Inject(method = "onEffectsRemoved", at = @At(value = "TAIL"))
    public void onHypnoRemoved(Collection<MobEffectInstance> effects, CallbackInfo ci) {
        updateEffects();
    }
    @Unique
    public void updateEffects() {
        var self = (LivingEntity) (Object) this;

        boolean hypno = this.hasEffect(PazEffects.HYPNOTIZE);
        boolean chill = this.hasEffect(PazEffects.CHILLED);
        boolean frozen = this.hasEffect(PazEffects.FROZEN);
        boolean butter = this.hasEffect(PazEffects.BUTTERED);
        Map<Integer, Integer> colors = new HashMap<>(PaintedMobEffect.getPaintColors(self));
        PazSyncedData.update(PazSyncedData.LIVING, self, f -> new LivingFlags(hypno, chill, frozen, butter, colors, f.getHeadPlantId()));
    }

    @Inject(method = "canBeAffected", at = @At(value = "RETURN"), cancellable = true)
    public void immuneToHypnosisOrFreeze(MobEffectInstance newEffect, CallbackInfoReturnable<Boolean> cir) {
        var entity = (LivingEntity) (Object) this;
        if (newEffect.is(PazEffects.HYPNOTIZE)) {
            cir.setReturnValue(!entity.is(PazTags.EntityTypes.CANNOT_HYPNOTIZE));
        }
        if (newEffect.is(PazEffects.CHILLED) || newEffect.is(PazEffects.FROZEN)) {
            cir.setReturnValue(entity.canFreeze());
        }
        updateEffects();
    }

    @Inject(method = "canAttack", at = @At(value = "RETURN"), cancellable = true)
    public void noStopAttackingEffects(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (this.hasEffect(PazEffects.FROZEN) || this.hasEffect(PazEffects.BUTTERED)) {
            cir.setReturnValue(false);
        }
        if (this.hasEffect(PazEffects.HYPNOTIZE) && (target instanceof Plant || target instanceof Player || target.hasEffect(PazEffects.HYPNOTIZE))) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "onEffectUpdated", at = @At("TAIL"))
    public void updateEffect(CallbackInfo ci) {
        updateEffects();
    }

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    public void plantz$pumpkinTanksWearerDamage(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
        var self = (LivingEntity) (Object) this;
        if (source.is(PazTags.DamageTypes.BYPASSES_PUMPKIN_ARMOR)) return;
        if (!(PlantHeadAttachment.wornPlant(self) instanceof Pumpkin pumpkin)) return;
        self.playSound(SoundEvents.WOOD_HIT, 0.5f, 1.0f);
        cir.setReturnValue(pumpkin.hurtServer(level, source, damage));
        cir.cancel();
    }

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    public void ownerIgnorePlantAttacks(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
        var self = (LivingEntity) (Object) this;
        var sourceEntity = source.getEntity();
        var directEntity = source.getDirectEntity();
        if (source.is(DamageTypes.LIGHTNING_BOLT)) self.addEffect(new MobEffectInstance(PazEffects.ELECTRIFIED, 300, 1));
        if (source.is(PazTags.DamageTypes.IS_ELECTRIC) && self.is(PazTags.EntityTypes.IMMUNE_TO_ELECTRICITY)) {
            cir.setReturnValue(false);
            cir.cancel();
        }
        if (sourceEntity instanceof Plant plant) {
            if (plant.hasSameOwner(self)) {
                cir.setReturnValue(false);
                cir.cancel();
            }
        }
        else if (directEntity instanceof Plant plant) {
            if (plant.hasSameOwner(self)) {
                cir.setReturnValue(false);
                cir.cancel();
            }
        }
    }

    @Inject(method = "getItemBlockingWith", at = @At("RETURN"), cancellable = true)
    private void plantz$wornBodyBlockerAlwaysBlocks(CallbackInfoReturnable<ItemStack> cir) {
        if (cir.getReturnValue() != null) return;
        var chest = ((LivingEntity) (Object) this).getItemBySlot(EquipmentSlot.CHEST);
        if (chest.has(PazComponents.WORN_BODY_BLOCKER) && chest.has(DataComponents.BLOCKS_ATTACKS)) cir.setReturnValue(chest);
    }

    @Inject(method = "applyItemBlocking", at = @At("RETURN"), cancellable = true)
    private void plantz$applyWornBodyBlockerAfterHeldItem(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Float> cir) {
        var self = (LivingEntity) (Object) this;
        ItemStack chest = self.getItemBySlot(EquipmentSlot.CHEST);
        if (!chest.has(PazComponents.WORN_BODY_BLOCKER)) return;
        if (self.getItemBlockingWith() == chest) return;

        var blocksAttacks = chest.get(DataComponents.BLOCKS_ATTACKS);
        if (blocksAttacks == null) return;
        if (blocksAttacks.bypassedBy().map(t -> t.contains(source.typeHolder())).orElse(false)) return;
        if (source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow && arrow.getPierceLevel() > 0) return;

        float alreadyBlocked = cir.getReturnValue();
        float remaining = damage - alreadyBlocked;
        if (remaining <= 0.0F) return;

        double angle;
        Vec3 sourcePosition = source.getSourcePosition();
        if (sourcePosition != null) {
            Vec3 view = self.calculateViewVector(0.0F, self.getYHeadRot());
            Vec3 to = sourcePosition.subtract(self.position());
            to = new Vec3(to.x, 0.0, to.z).normalize();
            angle = Math.acos(Math.max(-1.0, Math.min(1.0, to.dot(view))));
        } else {
            angle = Math.PI;
        }

        float blocked = blocksAttacks.resolveBlockedDamage(source, remaining, angle);
        if (blocked <= 0.0F) return;
        blocksAttacks.hurtBlockingItem(self.level(), chest, self, net.minecraft.world.InteractionHand.MAIN_HAND, blocked);
        cir.setReturnValue(alreadyBlocked + blocked);
    }

    @ModifyVariable(method = "hurtServer", at = @At("STORE"), name = "itemInUse")
    private ItemStack plantz$useWornBlockerForBlockFeedback(ItemStack itemInUse) {
        if (itemInUse.has(DataComponents.BLOCKS_ATTACKS)) return itemInUse;
        ItemStack chest = ((LivingEntity) (Object) this).getItemBySlot(EquipmentSlot.CHEST);
        return chest.has(PazComponents.WORN_BODY_BLOCKER) ? chest : itemInUse;
    }

    @WrapOperation(
        method = "hurtServer",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;playHurtSound(Lnet/minecraft/world/damagesource/DamageSource;)V"
        )
    )
    private void plantz$suppressHurtSoundWhenFullyBlocked(
        LivingEntity entity,
        DamageSource source,
        Operation<Void> original,
        @Local(name = "damage", argsOnly = true) float damage,
        @Local(name = "blocked") boolean blocked
    ) {
        if (!blocked || damage > 0.0F) original.call(entity, source);
    }

    @Inject(method = "blockedByItem", at = @At("HEAD"), cancellable = true)
    private void plantz$preventKnockbackWhileBlocking(LivingEntity defender, DamageSource source, float damage, boolean fullyBlocked, CallbackInfo ci) {
        ci.cancel();
    }

}
