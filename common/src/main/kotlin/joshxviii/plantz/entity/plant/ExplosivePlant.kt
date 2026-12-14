package joshxviii.plantz.entity.plant

import joshxviii.plantz.NukeBlastParticleOptions
import joshxviii.plantz.NukeSmokeParticleOptions
import joshxviii.plantz.NukeWaveParticleOptions
import joshxviii.plantz.PazConfig
import joshxviii.plantz.PazDamageTypes
import joshxviii.plantz.PazSounds
import net.minecraft.ChatFormatting
import net.minecraft.core.Holder
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.network.syncher.EntityDataAccessor
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.resources.ResourceKey
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.util.Mth
import net.minecraft.util.random.WeightedList
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.damagesource.DamageType
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Items
import net.minecraft.world.level.ExplosionDamageCalculator
import net.minecraft.world.level.Level
import net.minecraft.world.level.SimpleExplosionDamageCalculator
import java.util.Optional
import kotlin.math.sqrt
import kotlin.time.times

abstract class ExplosivePlant(type: EntityType<out ExplosivePlant>, level: Level) : Plant(type, level) {
    companion object {

        fun Entity.scaledExplosion(
            waveColor: Int = 0xBD110B,
            blastColor: Int = 0xF88704,
            smokeColor: Int = 0xB87878,
            scale: Float = if (this is LivingEntity) this.scale else 1.0f,
            playSound: Boolean = false,
            x: Double = this.x,
            y: Double = this.y+(this.bbHeight*0.5),
            z: Double = this.z
        ) {
            val level = level() as? ServerLevel ?: return
            level.sendParticles(
                ParticleTypes.LARGE_SMOKE,
                x, y, z,
                (20*sqrt(scale).toInt()..24*sqrt(scale).toInt()).random(),
                0.5, 0.5, 0.5, 0.02
            )
            level.sendParticles(NukeWaveParticleOptions(color = waveColor, scale = 2f * scale),
                x, y, z, 1, 0.0, 0.0, 0.0, 0.0
            )
            level.sendParticles(NukeBlastParticleOptions(color = blastColor, scale = 1.5f * scale),
                x, y, z, 1, 0.0, 0.0, 0.0, 0.0
            )
            level.sendParticles(NukeSmokeParticleOptions(color = smokeColor, scale = 0.4f * scale),
                x, y+1, z, 6, 0.0, 0.5, 0.0, 0.0
            )
            if (playSound) level.playSound(null, x, y, z, PazSounds.MISSILE_EXPLODE, SoundSource.BLOCKS, 0.5f, 2.0f)
        }


        val EXPLOSION_CALCULATOR: ExplosionDamageCalculator = SimpleExplosionDamageCalculator(false, true, Optional.of<Float>(1f), Optional.ofNullable(null))
        val DESTRUCTIVE_EXPLOSION_CALCULATOR: ExplosionDamageCalculator = SimpleExplosionDamageCalculator(true, false, Optional.of<Float>(1.5f), Optional.ofNullable(null))

        val SWELL_DIR: EntityDataAccessor<Int> = SynchedEntityData.defineId<Int>(ExplosivePlant::class.java, EntityDataSerializers.INT)
    }

    var swellDir: Int
        get() = this.entityData.get(SWELL_DIR)
        set(value) {
            this.entityData.set(SWELL_DIR, value)
        }

    override fun defineSynchedData(entityData: SynchedEntityData.Builder) {
        super.defineSynchedData(entityData)
        entityData.define(SWELL_DIR, 0)
    }

    override fun tick() {
        super.tick()
        if (swell == getMaxSwellTime() && !isRemoved) explode()
        calculateSwell()
    }

    override fun mobInteract(player: Player, hand: InteractionHand): InteractionResult {
        val itemStack = player.getItemInHand(hand)
        val level = level()
        if (level is ServerLevel) {
            // flint and steel interaction
            if (itemStack.`is`(Items.FLINT_AND_STEEL)) {
                if (cooldown<0) {
                    if (isAsleep) {
                        player.sendOverlayMessage(Component.translatable("message.plantz.sleeping", name.copy().withStyle(ChatFormatting.RED)).withStyle(ChatFormatting.DARK_RED))
                        return InteractionResult.FAIL
                    }
                    swellDir=2
                    playSound(SoundEvents.FLINTANDSTEEL_USE)
                    return InteractionResult.SUCCESS_SERVER
                }
            }
        }
        return super.mobInteract(player, hand)
    }

    fun getMaxSwellTime(): Int = actionTicks(1.0).coerceAtLeast(3)
    var oldSwell = 0; var swell = 0
    fun getSwelling(a: Float): Float = Mth.lerp(a, oldSwell.toFloat(), swell.toFloat()) / (getMaxSwellTime() - 2).toFloat()

    fun calculateSwell() {
        oldSwell = swell
        swell = (swell + swellDir.coerceIn(-1,1)).coerceIn(0, getMaxSwellTime())
    }

    open fun explode(
        radius: Float = 4.0f,
        sound: Holder.Reference<SoundEvent> = PazSounds.PLANT_EXPLODE,
        damageType: ResourceKey<DamageType> = PazDamageTypes.PLANT_EXPLODE,
        destroyBlocks: Boolean = false,
        discardOnExplode: Boolean = discardOnExplode()
    ) {
        swellDir = -1
        swell = 0
        val level = this.level()
        val source = this.damageSources().source(damageType, this,
            if (PazConfig.PLAYER_CREDIT_FOR_PLANT_KILLS) this.rootOwner else this)
        level.explode(
            this,
            source,
            EXPLOSION_CALCULATOR,
            x, y, z,
            radius*sqrt(scale)*affinity.scaleAt(PlantAffinity.Stat.STRENGTH, tier).toFloat(),
            false,
            Level.ExplosionInteraction.MOB,
            ParticleTypes.SMOKE,
            ParticleTypes.EXPLOSION,
            WeightedList.of(),
            sound
        )
        if (destroyBlocks) level.explode(
            this,
            null,
            DESTRUCTIVE_EXPLOSION_CALCULATOR,
            x, y, z,
            radius*.5f*sqrt(scale),
            false,
            Level.ExplosionInteraction.MOB,
            ParticleTypes.SMOKE,
            ParticleTypes.EXPLOSION,
            WeightedList.of(),
            SoundEvents.ITEM_BREAK
        )
        if (discardOnExplode()) {
            restorePumpkinFromArmor()
            discard()
        }
    }
    open fun discardOnExplode(): Boolean = true
}