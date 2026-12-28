package joshxviii.plantz.ai.goal

import joshxviii.plantz.PazSounds
import joshxviii.plantz.applyImpulse
import joshxviii.plantz.entity.plant.Plant
import joshxviii.plantz.getHeldBalloons
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvent
import net.minecraft.util.Mth
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.PathfinderMob
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.projectile.Projectile
import net.minecraft.world.item.ItemStack
import net.minecraft.world.phys.Vec3
import java.util.function.Predicate
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class ProjectileAttackGoal(
    usingEntity: PathfinderMob,
    cooldownTime: Double = 1.0,
    actionDelay: Int = 0,
    actionStartEffect: () -> Unit = {},
    actionSuccessEffect: () -> Unit = {},
    actionEndEffect: () -> Unit = {},
    actionPredicate: Predicate<PathfinderMob> = Predicate { true },
    delayedEffectDelay: Int = 0,
    delayedEffect: () -> Unit = {},
    val usePredicate: Predicate<PathfinderMob> = Predicate { true },
    val projectileFactory: () -> Entity,
    val amount: Int = 1,
    val velocity : Double = 0.9,
    val inaccuracy: Float = 0.8f,
    val rotation: Float = 0.0f,
    val spread: Float = 0.0f,
    val attackRadius: Float = usingEntity.attributes.getValue(Attributes.FOLLOW_RANGE).toFloat(),
    val useHighArc: Boolean = false,
    val soundEvent: SoundEvent? = PazSounds.PROJECTILE_SHOOT,
    val leadShots: Boolean = true,
    val aimAtBalloons: Boolean = false,
) : ActionGoal(usingEntity, cooldownTime, actionDelay, actionStartEffect, actionSuccessEffect, actionEndEffect, actionPredicate, delayedEffectDelay, delayedEffect) {
    var distanceSqr: Double = 0.0

    init {
        //flags = EnumSet.of(Flag.LOOK)
    }

    override fun canUse(): Boolean = (
        usingEntity.target?.isAlive == true
            && !(usingEntity is Plant && (usingEntity.isAsleep || usingEntity.isGrowingSeeds))
    )

    override fun stop() {
        super.stop()
        usingEntity.isAggressive = false
        usingEntity.target = null
        usingEntity.releaseUsingItem()
        usingEntity.stopUsingItem()
    }

    override fun canDoAction(): Boolean {// check distance and line of sight
        val target = usingEntity.target ?: return false
        if (!target.isAlive) return false
        if (!usePredicate.test(usingEntity)) return false

        distanceSqr = usingEntity.distanceToSqr(target)

        usingEntity.lookControl.setLookAt(target, 30f, 30f)
        usingEntity.isAggressive = true

        return distanceSqr <= (attackRadius * attackRadius)
    }

    override fun tick() {
        super.tick()

        val target = usingEntity.target
        target?.let {
            usingEntity.lookControl.setLookAt(it, 30.0f, 30.0f)
        }
    }

    override fun doAction() : Boolean {// fire projectile
        var target: Entity = usingEntity.target?: return false

        if (aimAtBalloons) {
            target.getHeldBalloons().firstOrNull()?.let{
                target = it
            }
        }

        val level = usingEntity.level() as ServerLevel
        val projectile = projectileFactory()
        if (projectile is Projectile) Projectile.spawnProjectile(projectile, level, ItemStack.EMPTY)
        else level.addFreshEntity(projectile)

        val targetPosNow = Vec3(
            target.x - projectile.x,
            target.boundingBox.minY + (target.bbHeight*0.5) - projectile.y,
            target.z - projectile.z
        )
        val distanceRatio = (targetPosNow.horizontalDistance() / attackRadius).coerceIn(0.0, 1.0)
        val finalVel = if(useHighArc) Mth.lerp(distanceRatio, velocity * 0.45, velocity) else velocity

        val targetPos = calculateMovingTargetPosition(target, projectile, finalVel)
        val arcs = calculateMotionArcs(targetPos, projectile.gravity, finalVel)
        if (arcs==null) {// lose target if unreachable
            projectile.discard()
            usingEntity.target = null
            return false
        }

        val finalAngle = if(useHighArc) arcs.first else arcs.second

        val horizDist = targetPos.horizontalDistance()

        val horizUnitX = targetPos.x / horizDist
        val horizUnitZ = targetPos.z / horizDist
        val horizComp = Mth.cos(finalAngle)

        val shootX = (horizUnitX * horizComp)
        val shootY = Mth.sin(finalAngle).toDouble()
        val shootZ = (horizUnitZ * horizComp)

        val count = amount.coerceAtLeast(1)
        for (i in 0 until count) {
            val shot = if (i == 0) projectile else projectileFactory().also {
                if (it is Projectile) Projectile.spawnProjectile(it, level, ItemStack.EMPTY) else level.addFreshEntity(it)
            }
            val angle = Math.toRadians((rotation + spreadOffset(i, count)).toDouble())
            val dirX = shootX * cos(angle) - shootZ * sin(angle)
            val dirZ = shootX * sin(angle) + shootZ * cos(angle)
            if (shot is Projectile) shot.shoot(dirX, shootY, dirZ, finalVel.toFloat(), inaccuracy)
            else shot.applyImpulse(dirX, shootY, dirZ, finalVel.toFloat(), inaccuracy)
        }

        if (soundEvent!=null) usingEntity.playSound(soundEvent, 0.7f, 0.4f / (usingEntity.random.nextFloat() * 0.4f + 0.8f))
        return true
    }

    private fun spreadOffset(index: Int, count: Int): Float = when {
        count <= 1 -> 0f
        spread >= 360f -> index * spread / count
        else -> -spread / 2f + index * spread / (count - 1)
    }

    private fun calculateMovingTargetPosition(target: Entity, projectile: Entity, v: Double): Vec3 {
        val basePos = Vec3(
            target.x - projectile.x,
            target.boundingBox.minY + (target.bbHeight*0.5) - projectile.y,
            target.z - projectile.z
        )

        val targetVel = target.knownSpeed
        if (!leadShots || targetVel.lengthSqr() <= 0.000001) return basePos

        val g = projectile.gravity.coerceAtLeast(0.000001)

        var predicted = basePos

        repeat(4) {
            val arcs = calculateMotionArcs(predicted, g, v) ?: return predicted
            val angle = if (useHighArc) arcs.first else arcs.second

            val horizontalSpeed = v * Mth.cos(angle)
            if (horizontalSpeed <= 0.000001) return predicted

            val horizontalDistance = predicted.horizontalDistance()
            val flightTime = horizontalDistance / horizontalSpeed

            predicted = basePos.add(targetVel.scale(flightTime))
        }

        return predicted
    }
    companion object {
        /**
         * Calculates the high-arc (φ₁, steeper) and low-arc (φ₂, flatter) elevation angles (radians)
         * for a projectile to hit the target position with given initial velocity and gravity.
         *
         * @param targetPos Relative target position from launch point (Vec3)
         * @param g Projectile's gravity
         * @param velocity Initial projectile speed (blocks/tick)
         * @return Pair(highArcAngle, lowArcAngle)
         */
        fun calculateMotionArcs(targetPos: Vec3, grav: Double, velocity: Double): Pair<Double, Double>? {
            val g = grav.coerceAtLeast(0.000001)
            val dx = targetPos.x
            val dy = targetPos.y
            val dz = targetPos.z

            val horizDist = sqrt(dx * dx + dz * dz)
            if (horizDist <= 0f) return null

            val v2: Double = velocity*velocity
            val v4 = v2 * v2
            val horiz2_d = horizDist * horizDist
            var discriminant = v4 - g * (g * horiz2_d + 2.0 * v2 * dy)

            //impossible shot
            if (discriminant < 0.0) discriminant = 0.0

            val sqrtDisc = sqrt(discriminant)
            val denom = g * horizDist

            val phi1 = atan((v2 + sqrtDisc) / denom)
            val phi2 = atan((v2 - sqrtDisc) / denom)

            return phi1 to phi2
        }
    }
}