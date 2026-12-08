package joshxviii.plantz

import joshxviii.plantz.api.SeedMutationData
import joshxviii.plantz.entity.plant.PlantAffinity
import joshxviii.plantz.platform.PazPlatform
import net.minecraft.core.Registry
import net.minecraft.core.registries.Registries
import net.minecraft.core.registries.Registries.ROOT_REGISTRY_NAME
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.resources.ResourceKey.InternKey

object PazRegistries {
    val PAZ_ROOT_REGISTRY: Identifier = pazResource("root")

    @JvmField val SEED_MUTATION: ResourceKey<Registry<SeedMutationData>> = register("seed_mutation")
    @JvmField val PLANT_AFFINITY: ResourceKey<Registry<PlantAffinity>> = register("plant_affinity")

    fun <T : Any> register(name: String): ResourceKey<Registry<T>> {
        return ResourceKey.createRegistryKey(Identifier.withDefaultNamespace(name))
    }

    fun initialize() {
        PazPlatform.registerDynamicRegistry(SEED_MUTATION, SeedMutationData.CODEC, false)
        PazPlatform.registerDynamicRegistry(PLANT_AFFINITY, PlantAffinity.CODEC, true)
    }
}