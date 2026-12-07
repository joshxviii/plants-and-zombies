package joshxviii.plantz.entity.plant

import com.mojang.serialization.Codec
import io.netty.buffer.ByteBuf
import joshxviii.plantz.PazEntities
import joshxviii.plantz.item.SeedPacketItem
import joshxviii.plantz.pazResource
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.util.ByIdMap
import net.minecraft.util.StringRepresentable
import net.minecraft.world.item.ItemStack
import java.util.function.IntFunction

enum class PlantTier(val value: Int, val color: Int) : StringRepresentable {
    TIER_1(0, -1),
    TIER_2(1, -1),
    TIER_3(2, -1),
    TIER_4(3, -1),
    TIER_5(4, -1);
    fun seedPacketTexture() = pazResource("item/seed_packet/${this.getSerializedName()}")

    override fun getSerializedName(): String = this.name.lowercase()
    companion object {
        fun getDefault(): PlantTier = TIER_1

        val CODEC: Codec<PlantTier> = StringRepresentable.fromEnum(PlantTier::values)
        private val BY_ID: IntFunction<PlantTier> = ByIdMap.continuous(PlantTier::value, entries.toTypedArray(), ByIdMap.OutOfBoundsStrategy.ZERO);
        val STREAM_CODEC: StreamCodec<ByteBuf, PlantTier> = ByteBufCodecs.idMapper<PlantTier>(BY_ID, PlantTier::value)
    }
}