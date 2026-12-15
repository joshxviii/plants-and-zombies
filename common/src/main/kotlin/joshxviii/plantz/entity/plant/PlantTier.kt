package joshxviii.plantz.entity.plant

import com.mojang.serialization.Codec
import io.netty.buffer.ByteBuf
import joshxviii.plantz.PazEntities
import joshxviii.plantz.item.SeedPacketItem
import joshxviii.plantz.pazResource
import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.util.ByIdMap
import net.minecraft.util.StringRepresentable
import net.minecraft.world.item.ItemStack
import java.util.function.IntFunction

enum class PlantTier(val value: Int, val color: Int) : StringRepresentable {
    TIER_1(0, 0x55FF55),
    TIER_2(1, 0x55FFFF),
    TIER_3(2, 0xFF55FF),
    TIER_4(3, 0xE66700),
    TIER_5(4, 0xFFd440);
    fun seedPacketTexture() = pazResource("item/seed_packet/${this.getSerializedName()}")

    val isMax: Boolean get() = this == entries.last()
    val displayName: Component get() = Component.translatable("plantz.tier.${getSerializedName()}").withColor(color)
    val shortName: Component get() = Component.translatable("plantz.tier.${getSerializedName()}.short").withColor(color)
    //val title: Component get() = Component.translatable("chat.square_brackets", displayName).withStyle(ChatFormatting.GRAY)

    fun next(): PlantTier = entries[(ordinal + 1).coerceAtMost(entries.lastIndex)]
    fun previous(): PlantTier = entries[(ordinal - 1).coerceAtLeast(0)]

    override fun getSerializedName(): String = this.name.lowercase()
    companion object {
        @JvmStatic
        fun isTiered(stack: ItemStack): Boolean =
            stack.item is SeedPacketItem &&
                (stack.get(DataComponents.ENTITY_DATA)?.copyTagWithoutId()?.getInt("tier")?.orElse(0) ?: 0) > 0

        fun tierOf(stack: ItemStack): PlantTier =
            fromOrdinal(stack.get(DataComponents.ENTITY_DATA)?.copyTagWithoutId()?.getInt("tier")?.orElse(0) ?: 0)

        fun getDefault(): PlantTier = TIER_1
        fun fromOrdinal(ordinal: Int): PlantTier = entries.getOrElse(ordinal) { getDefault() }

        val CODEC: Codec<PlantTier> = StringRepresentable.fromEnum(PlantTier::values)
        private val BY_ID: IntFunction<PlantTier> = ByIdMap.continuous(PlantTier::value, entries.toTypedArray(), ByIdMap.OutOfBoundsStrategy.ZERO);
        val STREAM_CODEC: StreamCodec<ByteBuf, PlantTier> = ByteBufCodecs.idMapper<PlantTier>(BY_ID, PlantTier::value)
    }
}