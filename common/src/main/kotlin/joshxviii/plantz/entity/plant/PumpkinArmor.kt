package joshxviii.plantz.entity.plant

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import joshxviii.plantz.PazEntities
import joshxviii.plantz.item.SeedPacketItem
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.ComponentSerialization
import net.minecraft.tags.DamageTypeTags
import net.minecraft.world.damagesource.CombatRules
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.EntitySpawnReason
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import java.util.Optional
import kotlin.jvm.optionals.getOrNull

data class PumpkinArmor(
    val tier: PlantTier,
    val health: Float,
    val armor: Float,
    val customName: Component? = null,
) {
    fun absorb(victim: LivingEntity, source: DamageSource, damage: Float): Float =
        if (source.`is`(DamageTypeTags.BYPASSES_ARMOR)) damage
        else CombatRules.getDamageAfterAbsorb(victim, damage, source, armor, 0f)

    fun damaged(amount: Float): PumpkinArmor? = copy(health = health - amount).takeIf { it.health > 0f }

    fun toEntity(level: Level): Pumpkin? = newPumpkin(level, tier)?.also {
        it.health = health.coerceAtMost(it.maxHealth)
        it.customName = customName
    }

    fun toSeedPacket(): ItemStack {
        val data = CompoundTag()
        if (tier.value > 0) data.putInt("tier", tier.ordinal)
        return SeedPacketItem.stackFor(PazEntities.PUMPKIN, data).also { stack ->
            customName?.let { stack.set(DataComponents.CUSTOM_NAME, it) }
        }
    }

    companion object {
        val CODEC: Codec<PumpkinArmor> = RecordCodecBuilder.create { instance ->
            instance.group(
                PlantTier.CODEC.fieldOf("tier").forGetter { it.tier },
                Codec.FLOAT.fieldOf("health").forGetter { it.health },
                Codec.FLOAT.fieldOf("armor").forGetter { it.armor },
                ComponentSerialization.CODEC.optionalFieldOf("name").forGetter { Optional.ofNullable(it.customName) },
            ).apply(instance) { tier, health, armor, name -> PumpkinArmor(tier, health, armor, name.getOrNull()) }
        }

        private fun newPumpkin(level: Level, tier: PlantTier): Pumpkin? =
            PazEntities.PUMPKIN.create(level, EntitySpawnReason.LOAD)?.also { it.tier = tier }

        fun create(level: Level, tier: PlantTier, health: Float? = null, customName: Component? = null): PumpkinArmor? {
            val pumpkin = newPumpkin(level, tier) ?: return null
            return PumpkinArmor(
                tier,
                (health ?: pumpkin.maxHealth).coerceAtMost(pumpkin.maxHealth),
                pumpkin.getAttributeValue(Attributes.ARMOR).toFloat(),
                customName,
            )
        }

        fun fromSeedPacket(level: Level, stack: ItemStack): PumpkinArmor? =
            create(level, PlantTier.tierOf(stack), customName = stack.get(DataComponents.CUSTOM_NAME))

        fun fromEntity(level: Level, pumpkin: Pumpkin): PumpkinArmor? =
            create(level, pumpkin.tier, pumpkin.health, pumpkin.customName)
    }
}
