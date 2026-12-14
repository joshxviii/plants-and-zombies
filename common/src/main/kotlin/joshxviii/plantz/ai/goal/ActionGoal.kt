package joshxviii.plantz.ai.goal

import joshxviii.plantz.PazConfig.POWERED_UP_COOLDOWN_REDUCTION
import joshxviii.plantz.ai.PlantState
import joshxviii.plantz.entity.plant.Plant
import net.minecraft.util.Mth
import net.minecraft.world.entity.PathfinderMob
import net.minecraft.world.entity.ai.goal.Goal
import java.util.function.Predicate

/**
 * Defines an action goal for plants.
 * Used for triggering animations and action timing
 * @param cooldownTime time between actions, as a multiple of the plant's attack_speed period (20 / attack_speed ticks)
 * @param actionDelay amount of time in ticks before [doAction] is called from when the action started.
 * @param actionStartEffect Callback function used to add effects at the start of the action
 * @param actionSuccessEffect Callback function used to add effects at the end of the action
 */
abstract class ActionGoal(
    val usingEntity: PathfinderMob,
    var cooldownTime: Double = 1.0,
    val actionDelay: Int = 0,
    val actionStartEffect: () -> Unit = {},
    val actionSuccessEffect: () -> Unit = {},
    val actionEndEffect: () -> Unit = {},
    val actionPredicate: Predicate<PathfinderMob> = Predicate { true },
    val delayedEffectDelay: Int = 0,
    val delayedEffect: () -> Unit = {},
    val cooldownVariationRange: IntRange = 0..0
): Goal() {
    val baseCooldownTicks: Int
        get() = (usingEntity as? Plant)?.baseActionTicks(cooldownTime) ?: (cooldownTime * 20.0).toInt()

    var isDoingAction = false
    var actionTimer = -1

    init {
        (usingEntity as? Plant)?.let { it.cooldown = if (startOnCooldown()) it.baseActionTicks(cooldownTime) else 0 }
    }

    override fun start() {}

    override fun stop() {
        isDoingAction = false
        actionTimer = -1
    }

    final override fun requiresUpdateEveryTick(): Boolean = true
    final override fun canContinueToUse(): Boolean = actionTimer > 0 || canUse()

    override fun tick() {
        if (
            canDoAction()
            && !(usingEntity is Plant && usingEntity.cooldown > 0)
            && actionTimer == -1
        ) {
            actionTimer = actionDelay.coerceAtLeast(2)
            actionStartEffect()
            isDoingAction = true
            (usingEntity as? Plant)?.cooldown = -1 // set -1 for action animation state
        }

        if (actionTimer > 0) {
            --actionTimer
        }
        if (actionTimer == delayedEffectDelay) delayedEffect()
        if (actionTimer == 0) {// do action
            if (actionPredicate.test(usingEntity)) if (doAction()) actionSuccessEffect()

            (usingEntity as? Plant)?.let {
                it.cooldown = it.actionTicks(
                    cooldownTime,
                    cooldownVariationRange.random(),
                    if (it.poweredUp) POWERED_UP_COOLDOWN_REDUCTION else 1.0
                ).coerceAtLeast(actionDelay)
            }

            isDoingAction = false
            actionTimer = -1
            actionEndEffect()
        }
    }

    open fun startOnCooldown(): Boolean = true
    abstract fun canDoAction() : Boolean
    abstract fun doAction() : Boolean
}