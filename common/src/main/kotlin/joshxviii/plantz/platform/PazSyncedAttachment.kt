package joshxviii.plantz.platform

import net.minecraft.world.entity.Entity

interface PazSyncedAttachment<T : Any> {
    fun get(entity: Entity): T
    fun set(entity: Entity, value: T)
}
