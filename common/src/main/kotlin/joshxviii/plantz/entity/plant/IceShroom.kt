package joshxviii.plantz.entity.plant

import joshxviii.plantz.*
import joshxviii.plantz.ai.goal.ExplodeGoal
import net.minecraft.core.Holder
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.resources.ResourceKey
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.tags.BlockTags
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.damagesource.DamageType
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.entity.AreaEffectCloud
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal
import net.minecraft.world.entity.monster.Enemy
import net.minecraft.world.entity.monster.zombie.Zombie
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.Vec3

class IceShroom(type: EntityType<out ExplosivePlant>, level: Level) : ExplosivePlant(type, level) {
    override val blastRadius: Float = 6f

    override fun registerGoals() {
        super.registerGoals()
        this.goalSelector.addGoal(1, ExplodeGoal(
            explosiveEntity = this,
            activateRange = 4.0,
            startSound = SoundEvents.EMPTY,
            actionEndEffect = { cooldown = actionTicks(1.0) },
            actionPredicate = { cooldown <= 0 }
        ))
        this.targetSelector.addGoal(4, NearestAttackableTargetGoal(this, LivingEntity::class.java, 5, true, false) { target, level ->
            target !is Plant
                    && (target is Zombie
                    || (target is Enemy && isTame)
                    || (target is Player && !isTame))
        })
    }

    override fun discardOnExplode(): Boolean = false

    override fun falloff(distance: Double, radius: Double): Double = 1.0

    override fun onBlastHit(level: ServerLevel, target: LivingEntity, damage: Float, direction: Vec3, factor: Float) {
        if (!target.hurtServer(level, damageSources().source(PazDamageTypes.PLANT_FREEZE), damage)) return
        target.addEffect(MobEffectInstance(PazEffects.FROZEN, 260, 0))
        target.applyImpulse(direction.x, direction.y + 0.2, direction.z, pow = factor)
    }

    override fun playBlastEffects(level: ServerLevel, center: Vec3) {
        playSound(SoundEvents.PLAYER_HURT_FREEZE, 1.0f, 0.5f)
        addParticlesAroundSelf(
            particle = PazServerParticles.ICE_PEA_HIT,
            amount = 60..80,
            horizontalSpreadScale = 1.6,
            verticalSpreadScale = 0.6,
            height = 0.6f,
            speed = 1.4
        )
    }

    override fun canSurviveOn(block: BlockState): Boolean {
        return super.canSurviveOn(block) || block.`is`(BlockTags.SNOW)
    }
}