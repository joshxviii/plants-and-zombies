package joshxviii.plantz.entity.projectile

import joshxviii.plantz.PazDamageTypes
import joshxviii.plantz.PazEntities
import joshxviii.plantz.PazServerParticles
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec2

class StarShot(
    level: Level,
    owner: LivingEntity? = null,
    spawnOffset: Vec2 = Vec2.ZERO,
) : PazProjectile(PazEntities.STAR_SHOT, level, owner, spawnOffset,
    PazDamageTypes.PLANT_PIERCE
) {
    override fun getPierceLevel(): Byte = 1
    override fun getDefaultGravity(): Double { return 0.04 }

    override fun onHit(hitResult: HitResult) {
        super.onHit(hitResult)
    }
}