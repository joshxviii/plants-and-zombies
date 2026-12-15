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
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import joshxviii.plantz.applyImpulse
import joshxviii.plantz.hasSameRootOwner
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


        val DESTRUCTIVE_EXPLOSION_CALCULATOR: ExplosionDamageCalculator = SimpleExplosionDamageCalculator(true, false, Optional.of<Float>(1.5f), Optional.ofNullable(null))

        private const val FIXED_SWELL_TICKS = 30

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

    fun getMaxSwellTime(): Int = if (discardOnExplode()) actionTicks(1.0).coerceAtLeast(3) else FIXED_SWELL_TICKS
    var oldSwell = 0; var swell = 0
    fun getSwelling(a: Float): Float = Mth.lerp(a, oldSwell.toFloat(), swell.toFloat()) / (getMaxSwellTime() - 2).toFloat()

    fun calculateSwell() {
        oldSwell = swell
        swell = (swell + swellDir.coerceIn(-1,1)).coerceIn(0, getMaxSwellTime())
    }

    open val blastRadius: Float = 2.5f
    open val blastSound: SoundEvent = SoundEvents.GENERIC_EXPLODE.value()
    open val blastDamageType: ResourceKey<DamageType> = PazDamageTypes.PLANT_EXPLODE
    open val blastBreaksBlocks: Boolean = false

    open fun falloff(distance: Double, radius: Double): Double = (1.0 - distance / radius).coerceIn(0.0, 1.0)

    open fun explode(
        radius: Float = blastRadius,
        destroyBlocks: Boolean = blastBreaksBlocks,
        discardOnExplode: Boolean = discardOnExplode()
    ) {
        val level = level() as? ServerLevel ?: return
        swellDir = -1
        swell = 0
        detonateBlast(
            radius = radius,
            damage = getAttributeValue(Attributes.ATTACK_DAMAGE).toFloat(),
            damageType = blastDamageType,
            destroyBlocks = destroyBlocks,
            falloff = this::falloff,
            onHit = this::onBlastHit,
        )
        playBlastEffects(level, blastCenter())
        if (discardOnExplode) {
            restorePumpkinFromArmor()
            discard()
        }
    }

    open fun onBlastHit(level: ServerLevel, target: LivingEntity, damage: Float, direction: Vec3, factor: Float) {
        hurtInBlast(level, target, damage, direction, factor, blastDamageType)
    }

    open fun playBlastEffects(level: ServerLevel, center: Vec3) {
        playBlastSound(level, center)
        scaledExplosion()
    }

    fun playBlastSound(level: ServerLevel, center: Vec3) {
        level.playSound(null, center.x, center.y, center.z, blastSound, SoundSource.BLOCKS, 4f, (1f + (random.nextFloat() - random.nextFloat()) * 0.2f) * 0.7f)
    }

    open fun discardOnExplode(): Boolean = true
}