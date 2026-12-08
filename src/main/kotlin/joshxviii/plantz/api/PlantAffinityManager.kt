package joshxviii.plantz.api

import joshxviii.plantz.PazRegistries
import joshxviii.plantz.entity.plant.PlantAffinity
import net.minecraft.core.RegistryAccess
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.ResourceKey
import net.minecraft.world.entity.EntityType
import kotlin.jvm.optionals.getOrDefault

object PlantAffinityManager {
    fun get(access: RegistryAccess, type: EntityType<*>): PlantAffinity {
        val registry = access.lookup(PazRegistries.PLANT_AFFINITY).orElse(null) ?: return PlantAffinity.DEFAULT
        val key = ResourceKey.create(PazRegistries.PLANT_AFFINITY, BuiltInRegistries.ENTITY_TYPE.getKey(type))
        return registry.get(key).map { it.value() }.getOrDefault(PlantAffinity.DEFAULT)
    }
}
