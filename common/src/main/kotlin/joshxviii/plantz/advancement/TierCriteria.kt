package joshxviii.plantz.advancement

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import joshxviii.plantz.entity.plant.PlantTier
import net.minecraft.core.Holder
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition
import java.util.Optional

class TierCriteria(
    playerCtx: Optional<Holder<LootItemCondition>>,
    val tier: Optional<PlantTier>,
) : SimpleCriterionCondition<PlantTier>(playerCtx) {

    companion object {
        val CODEC: Codec<TierCriteria> = RecordCodecBuilder.create { it.group(
            LootItemCondition.CODEC.optionalFieldOf("player").forGetter(TierCriteria::playerCtx),
            PlantTier.CODEC.optionalFieldOf("tier").forGetter(TierCriteria::tier),
        ).apply(it, ::TierCriteria) }
    }

    override fun matches(player: ServerPlayer, context: PlantTier): Boolean =
        tier.map { context.value >= it.value }.orElse(true)
}
