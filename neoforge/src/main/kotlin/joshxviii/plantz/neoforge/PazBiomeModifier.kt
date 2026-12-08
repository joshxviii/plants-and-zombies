package joshxviii.plantz.neoforge

import com.mojang.serialization.MapCodec
import net.minecraft.core.Holder
import net.minecraft.core.RegistryAccess
import net.minecraft.tags.TagKey
import net.minecraft.util.valueproviders.UniformInt
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.MobCategory
import net.minecraft.world.level.biome.Biome
import net.neoforged.neoforge.common.world.BiomeModifier
import net.neoforged.neoforge.common.world.ModifiableBiomeInfo

object PazBiomeModifier : BiomeModifier {
    val CODEC: MapCodec<PazBiomeModifier> = MapCodec.unit(this)

    class BiomeSpawn(val biomeTag: TagKey<Biome>, val category: MobCategory, val type: EntityType<*>, val weight: Int, val minGroupSize: Int, val maxGroupSize: Int)

    val SPAWNS = mutableListOf<BiomeSpawn>()

    override fun modify(registries: RegistryAccess, biome: Holder<Biome>, phase: BiomeModifier.Phase, builder: ModifiableBiomeInfo.BiomeInfo.Builder) {
        if (phase != BiomeModifier.Phase.ADD) return
        SPAWNS.filter { biome.`is`(it.biomeTag) }.forEach {
            builder.mobSpawnSettings.addSpawn(it.type, it.category, it.weight, UniformInt.of(it.minGroupSize, it.maxGroupSize))
        }
    }

    override fun codec(): MapCodec<out BiomeModifier> = CODEC
}
