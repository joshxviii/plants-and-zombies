package joshxviii.plantz.loot

import com.mojang.serialization.MapCodec
import com.mojang.serialization.codecs.RecordCodecBuilder
import joshxviii.plantz.entity.plant.PlantTier
import net.minecraft.core.Holder
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.util.Mth
import net.minecraft.world.entity.EntityType
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.TypedEntityData
import net.minecraft.world.level.storage.loot.LootContext
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders
import java.util.Optional

class SetSeedPacketFunction(
    condition: Optional<Holder<LootItemCondition>>,
    private val entity: EntityType<*>,
    private val tier: Holder<ContextIntProvider>?, // null means tier 0
) : LootItemConditionalFunction(condition) {

    override fun codec(): MapCodec<out LootItemConditionalFunction> = MAP_CODEC

    override fun run(stack: ItemStack, context: LootContext): ItemStack {
        // keep any extra entity data already on the stack, only overwrite the tier
        val tag: CompoundTag = stack.get(DataComponents.ENTITY_DATA)?.copyTagWithoutId() ?: CompoundTag()
        val rolled = tier?.value()?.getInt(context) ?: 0
        tag.putInt("tier", Mth.clamp(rolled, 0, PlantTier.entries.lastIndex))
        stack.set(DataComponents.ENTITY_DATA, TypedEntityData.of(entity, tag))
        return stack
    }

    companion object {
        val MAP_CODEC: MapCodec<SetSeedPacketFunction> = RecordCodecBuilder.mapCodec { instance ->
            commonFields(instance)
                .and(BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("entity").forGetter { it.entity })
                .and(ContextIntProviders.CODEC.optionalFieldOf("tier").forGetter { Optional.ofNullable(it.tier) })
                .apply(instance) { condition, plant, tier -> SetSeedPacketFunction(condition, plant, tier.orElse(null)) }
        }
    }
}
