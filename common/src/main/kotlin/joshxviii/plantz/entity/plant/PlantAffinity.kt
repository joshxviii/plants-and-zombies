package joshxviii.plantz.entity.plant

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import joshxviii.plantz.pazResource
import net.minecraft.resources.Identifier
import net.minecraft.world.entity.ai.attributes.Attribute
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.core.Holder

/**
 * Per-tier growth of a plant's stats. Each value is the fractional change applied for every tier above [PlantTier.TIER_1],
 * so `0.25` at [PlantTier.TIER_3] is +50%. Negative values reduce the stat as the tier rises.
 */
@JvmRecord
data class PlantAffinity(
    val strength: Double = 0.0,
    val defense: Double = 0.0,
    val health: Double = 0.0,
    val movementSpeed: Double = 0.0,
    val actionSpeed: Double = 0.0,
    val speciality: Double = 0.0,
) {
    enum class Stat(val key: String, val operation: AttributeModifier.Operation, val attribute: Holder<Attribute>?) {
        STRENGTH("strength", AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, Attributes.ATTACK_DAMAGE),
        DEFENSE("defense", AttributeModifier.Operation.ADD_VALUE, Attributes.ARMOR),
        HEALTH("health", AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, Attributes.MAX_HEALTH),
        MOVEMENT_SPEED("movement_speed", AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, Attributes.MOVEMENT_SPEED),
        ACTION_SPEED("action_speed", AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, Attributes.ATTACK_SPEED),
        SPECIALITY("speciality", AttributeModifier.Operation.ADD_VALUE, null);

        val modifierId: Identifier = pazResource("affinity/$key")
        val baseModifierId: Identifier = pazResource("affinity/${key}_base")
        val translationKey: String get() = "plantz.affinity.$key"
    }

    operator fun get(stat: Stat): Double = when (stat) {
        Stat.STRENGTH -> strength
        Stat.DEFENSE -> defense
        Stat.HEALTH -> health
        Stat.MOVEMENT_SPEED -> movementSpeed
        Stat.ACTION_SPEED -> actionSpeed
        Stat.SPECIALITY -> speciality
    }

    /** Change relative to tier 1, e.g. `0.5` means +50%. Never drops below [MIN_SCALE] - 1 so stats can't invert. */
    fun bonusAt(stat: Stat, tier: PlantTier): Double = (this[stat] * tier.value).coerceAtLeast(MIN_SCALE - 1.0)

    /** Multiplier for stats that aren't backed by an attribute (action speed, speciality). */
    fun scaleAt(stat: Stat, tier: PlantTier): Double = 1.0 + bonusAt(stat, tier)

    fun isNeutral(): Boolean = Stat.entries.all { this[it] == 0.0 }

    companion object {
        const val MIN_SCALE = 0.1
        const val ZERO_BASE_FALLBACK = 1.0

        val DEFAULT = PlantAffinity(strength = 1.5, health = 1.25, actionSpeed = 1.1)

        val CODEC: Codec<PlantAffinity> = RecordCodecBuilder.create { inst ->
            inst.group(
                Codec.DOUBLE.optionalFieldOf("strength", 0.0).forGetter { it.strength },
                Codec.DOUBLE.optionalFieldOf("defense", 0.0).forGetter { it.defense },
                Codec.DOUBLE.optionalFieldOf("health", 0.0).forGetter { it.health },
                Codec.DOUBLE.optionalFieldOf("movement_speed", 0.0).forGetter { it.movementSpeed },
                Codec.DOUBLE.optionalFieldOf("action_speed", 0.0).forGetter { it.actionSpeed },
                Codec.DOUBLE.optionalFieldOf("speciality", 0.0).forGetter { it.speciality },
            ).apply(inst, ::PlantAffinity)
        }
    }
}
