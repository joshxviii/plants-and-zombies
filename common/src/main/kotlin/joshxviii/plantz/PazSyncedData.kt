package joshxviii.plantz

import joshxviii.plantz.platform.PazPlatform
import joshxviii.plantz.platform.PazSyncedAttachment
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.world.entity.Entity

data class LivingFlags(
    val hypno: Boolean = false,
    val chill: Boolean = false,
    val frozen: Boolean = false,
    val butter: Boolean = false,
    val paintedColors: Map<Int, Int> = emptyMap(),
    val headPlantId: Int = -1
)

data class ZombieRaidData(
    val raidPoints: Int = 0,
    val isFromRaid: Boolean = false,
    val addsHealthToRaid: Boolean = true,
    val isLeader: Boolean = false,
    val isBoss: Boolean = false,
    val ignoreFlag: Boolean = false
)

object PazSyncedData {
    private val LIVING_CODEC: StreamCodec<RegistryFriendlyByteBuf, LivingFlags> = StreamCodec.composite(
        ByteBufCodecs.BOOL, LivingFlags::hypno,
        ByteBufCodecs.BOOL, LivingFlags::chill,
        ByteBufCodecs.BOOL, LivingFlags::frozen,
        ByteBufCodecs.BOOL, LivingFlags::butter,
        ByteBufCodecs.map(::HashMap, ByteBufCodecs.INT, ByteBufCodecs.INT), { HashMap(it.paintedColors) },
        ByteBufCodecs.INT, LivingFlags::headPlantId
    ) { hypno, chill, frozen, butter, colors, plantId -> LivingFlags(hypno, chill, frozen, butter, colors, plantId) }

    private val ZOMBIE_CODEC: StreamCodec<RegistryFriendlyByteBuf, ZombieRaidData> = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, ZombieRaidData::raidPoints,
        ByteBufCodecs.BOOL, ZombieRaidData::isFromRaid,
        ByteBufCodecs.BOOL, ZombieRaidData::addsHealthToRaid,
        ByteBufCodecs.BOOL, ZombieRaidData::isLeader,
        ByteBufCodecs.BOOL, ZombieRaidData::isBoss,
        ByteBufCodecs.BOOL, ZombieRaidData::ignoreFlag,
        ::ZombieRaidData
    )

    @JvmField
    val LIVING: PazSyncedAttachment<LivingFlags> = PazPlatform.registerSyncedAttachment(pazResource("living_flags"), { LivingFlags() }, LIVING_CODEC)

    @JvmField
    val ZOMBIE: PazSyncedAttachment<ZombieRaidData> = PazPlatform.registerSyncedAttachment(pazResource("zombie_raid_data"), { ZombieRaidData() }, ZOMBIE_CODEC)

    @JvmStatic
    fun <T : Any> update(attachment: PazSyncedAttachment<T>, entity: Entity, transform: (T) -> T) {
        if (entity.level().isClientSide) return
        val current = attachment.get(entity)
        val next = transform(current)
        if (next != current) attachment.set(entity, next)
    }

    fun initialize() {}
}
