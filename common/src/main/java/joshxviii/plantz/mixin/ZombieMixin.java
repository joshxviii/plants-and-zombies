package joshxviii.plantz.mixin;

import joshxviii.plantz.*;
import joshxviii.plantz.entity.zombie.PazZombie;
import joshxviii.plantz.raid.ZombieRaider;
import joshxviii.plantz.PazSyncedData;
import joshxviii.plantz.ZombieRaidData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * @author Josh
 */
@Mixin(Zombie.class)
public class ZombieMixin implements ZombieRaider {

    @Override
    public boolean plantz$getIsFromRaid() {
        return PazSyncedData.ZOMBIE.get((Entity) (Object) this).isFromRaid();
    }

    @Override
    public void plantz$setIsFromRaid(boolean value) {
        PazSyncedData.update(PazSyncedData.ZOMBIE, (Entity) (Object) this, d -> new ZombieRaidData(d.getRaidPoints(), value, d.getAddsHealthToRaid(), d.isLeader(), d.isBoss(), d.getIgnoreFlag()));
    }

    @Override
    public boolean plantz$getAddsHealthToRaid() {
        return PazSyncedData.ZOMBIE.get((Entity) (Object) this).getAddsHealthToRaid();
    }

    @Override
    public void plantz$setAddsHealthToRaid(boolean value) {
        PazSyncedData.update(PazSyncedData.ZOMBIE, (Entity) (Object) this, d -> new ZombieRaidData(d.getRaidPoints(), d.isFromRaid(), value, d.isLeader(), d.isBoss(), d.getIgnoreFlag()));
    }

    @Override
    public void plantz$setRaidPoints(int value) {
        PazSyncedData.update(PazSyncedData.ZOMBIE, (Entity) (Object) this, d -> new ZombieRaidData(value, d.isFromRaid(), d.getAddsHealthToRaid(), d.isLeader(), d.isBoss(), d.getIgnoreFlag()));
    }

    @Override
    public int plantz$getRaidPoints() {
        return PazSyncedData.ZOMBIE.get((Entity) (Object) this).getRaidPoints();
    }

    @Override
    public void plantz$setIsLeader(boolean value) {
        PazSyncedData.update(PazSyncedData.ZOMBIE, (Entity) (Object) this, d -> new ZombieRaidData(d.getRaidPoints(), d.isFromRaid(), d.getAddsHealthToRaid(), value, d.isBoss(), d.getIgnoreFlag()));
    }

    @Override
    public boolean plantz$getIsLeader() {
        return PazSyncedData.ZOMBIE.get((Entity) (Object) this).isLeader();
    }

    @Override
    public boolean plantz$getIsBoss() {
        return PazSyncedData.ZOMBIE.get((Entity) (Object) this).isBoss();
    }

    @Override
    public void plantz$setIsBoss(boolean value) {
        PazSyncedData.update(PazSyncedData.ZOMBIE, (Entity) (Object) this, d -> new ZombieRaidData(d.getRaidPoints(), d.isFromRaid(), d.getAddsHealthToRaid(), d.isLeader(), value, d.getIgnoreFlag()));
    }

    @Override
    public boolean plantz$getIgnoreFlag() {
        return PazSyncedData.ZOMBIE.get((Entity) (Object) this).getIgnoreFlag();
    }

    @Override
    public void plantz$setIgnoreFlag(boolean value) {
        PazSyncedData.update(PazSyncedData.ZOMBIE, (Entity) (Object) this, d -> new ZombieRaidData(d.getRaidPoints(), d.isFromRaid(), d.getAddsHealthToRaid(), d.isLeader(), d.isBoss(), value));
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void saveCustomFlags(ValueOutput output, CallbackInfo ci) {
        output.putInt("plantz:raidPoints", this.plantz$getRaidPoints());
        output.putBoolean("plantz:IsFromRaid", this.plantz$getIsFromRaid());
        output.putBoolean("plantz:AddsHealthToRaid", this.plantz$getAddsHealthToRaid());
        output.putBoolean("plantz:IsLeader", this.plantz$getIsLeader());
        output.putBoolean("plantz:IsBoss", this.plantz$getIsBoss());
        output.putBoolean("plantz:IgnoreFlag", this.plantz$getIgnoreFlag());
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void loadCustomFlags(ValueInput input, CallbackInfo ci) {
        this.plantz$setRaidPoints(input.getIntOr("plantz:raidPoints", 0));
        this.plantz$setIsFromRaid(input.getBooleanOr("plantz:IsFromRaid", false));
        this.plantz$setAddsHealthToRaid(input.getBooleanOr("plantz:AddsHealthToRaid", true));
        this.plantz$setIsLeader(input.getBooleanOr("plantz:IsLeader", false));
        this.plantz$setIsBoss(input.getBooleanOr("plantz:IsBoss", false));
        this.plantz$setIgnoreFlag(input.getBooleanOr("plantz:IgnoreFlag", false));
    }

    @ModifyArgs(method = "hurtServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Monster;hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private void updateDamage(Args args) {
        DamageSource source = args.get(1);
        float damage = args.get(2);
        if (source.is(PazDamageTypes.PLANT_EXPLODE)) args.set(2, damage*3f);
    }

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    public void zombieAoeIgnore(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
        Zombie entity = (Zombie) (Object) this;
        if (source.is(PazDamageTypes.ZOMBIE_SMASH) && !entity.hasEffect(PazEffects.HYPNOTIZE)) {
            cir.setReturnValue(false);
            cir.cancel();
        }
    }


    @Unique
    private static final float BONUS_LEADER_CHANCE = 0.0015F;
    @Unique
    private static final int LEADER_GROUP_SIZE = 3;

    @Inject( method = "finalizeSpawn", at = @At("RETURN"))
    public void checkForLeader(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData, CallbackInfoReturnable<SpawnGroupData> cir) {
        if (spawnReason == EntitySpawnReason.REINFORCEMENT || spawnReason == EntitySpawnReason.EVENT) return;

        Zombie entity = (Zombie) (Object) this;
        if (!entity.is(PazTags.EntityTypes.CAN_BE_LEADER)) {
            PazZombie.Companion.removeLeaderModifiers(entity);
            return;
        }

        boolean isBornLeader = PazZombie.Companion.isBornLeader(entity);
        boolean bonusPromotionChance = level.getRandom().nextFloat() < BONUS_LEADER_CHANCE;

        if (isBornLeader || bonusPromotionChance) promoteToLeader(entity, spawnReason);
    }

    @Unique
    private void promoteToLeader(Zombie entity, EntitySpawnReason spawnReason) {
        entity.setItemSlot(EquipmentSlot.OFFHAND, PazBlocks.BRAINZ_FLAG_BLOCK.asItem().getDefaultInstance());
        entity.setDropChance(EquipmentSlot.OFFHAND, 1.0F);

        if (spawnReason == EntitySpawnReason.NATURAL) PazZombie.Companion.spawnZombieGroup(entity, LEADER_GROUP_SIZE);
    }
}
