package joshxviii.plantz

import net.minecraft.world.inventory.MenuType
import joshxviii.plantz.inventory.AlmanacMenu
import joshxviii.plantz.inventory.LetterMenu
import joshxviii.plantz.inventory.MailCollectionBoxMenu
import joshxviii.plantz.inventory.MailboxMenu
import joshxviii.plantz.inventory.PlantCondenserMenu
import joshxviii.plantz.inventory.TimeMachineMenu
import joshxviii.plantz.platform.PazPlatform
import net.minecraft.core.BlockPos
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.ComponentSerialization
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import java.util.Optional
import kotlin.jvm.optionals.getOrNull


object PazMenus {

    @JvmField val LETTER_MENU: MenuType<LetterMenu> = PazPlatform.createMenuType(
        { containerId, inventory, data -> LetterMenu(containerId, inventory, data) },
        ByteBufCodecs.INT
    )

    @JvmField val ALMANAC_MENU: MenuType<AlmanacMenu> = PazPlatform.createMenuType(
        { containerId, inventory, data -> AlmanacMenu(containerId, inventory, data) },
        ByteBufCodecs.INT
    )

    @JvmField val MAILBOX_MENU: MenuType<MailboxMenu> = PazPlatform.createMenuType(
        { containerId, inventory, data -> MailboxMenu(containerId, inventory, data) },
        MailboxData.STREAM_CODEC
    )

    @JvmField val MAIL_COLLECTION_BOX_MENU: MenuType<MailCollectionBoxMenu> = PazPlatform.createMenuType(
        { containerId, inventory, data -> MailCollectionBoxMenu(containerId, inventory, data) },
        MailCollectionBoxData.STREAM_CODEC
    )

    @JvmField val TIME_MACHINE_MENU: MenuType<TimeMachineMenu> = PazPlatform.createMenuType(
        { containerId, inventory, data -> TimeMachineMenu(containerId, inventory, data.blockPos) },
        TimeMachineData.STREAM_CODEC
    )

    @JvmField val PLANT_CONDENSER_MENU: MenuType<PlantCondenserMenu> = PazPlatform.createMenuType(
        { containerId, inventory, data -> PlantCondenserMenu(containerId, inventory, data) },
        PlantCondenserData.STREAM_CODEC
    )

    fun initialize() {
        Registry.register(BuiltInRegistries.MENU, pazResource("letter"), LETTER_MENU)
        Registry.register(BuiltInRegistries.MENU, pazResource("almanac"), ALMANAC_MENU)
        Registry.register(BuiltInRegistries.MENU, pazResource("mailbox"), MAILBOX_MENU)
        Registry.register(BuiltInRegistries.MENU, pazResource("collection_box"), MAIL_COLLECTION_BOX_MENU)
        Registry.register(BuiltInRegistries.MENU, pazResource("time_machine"), TIME_MACHINE_MENU)
        Registry.register(BuiltInRegistries.MENU, pazResource("plant_condenser"), PLANT_CONDENSER_MENU)
    }
}

@JvmRecord
data class TimeMachineData(val blockPos: BlockPos) {
    companion object {
        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, TimeMachineData> =
            StreamCodec.composite(
                BlockPos.STREAM_CODEC,
                TimeMachineData::blockPos
            ) { blockPos: BlockPos -> TimeMachineData(blockPos) }
    }
}

@JvmRecord
data class PlantCondenserData(val blockPos: BlockPos, val outerSlots: Int) {
    companion object {
        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, PlantCondenserData> =
            StreamCodec.composite(
                BlockPos.STREAM_CODEC,
                PlantCondenserData::blockPos,
                ByteBufCodecs.VAR_INT,
                PlantCondenserData::outerSlots,
                ::PlantCondenserData
            )
    }
}

@JvmRecord
data class MailboxData(val blockPos: BlockPos, val color: Int, val name: Component) {
    companion object {
        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, MailboxData> =
            StreamCodec.composite(
                BlockPos.STREAM_CODEC,
                MailboxData::blockPos,
                ByteBufCodecs.INT,
                MailboxData::color,
                ComponentSerialization.STREAM_CODEC,
                MailboxData::name,
                ::MailboxData
            )
    }
}

@JvmRecord
data class MailCollectionBoxData(val blockPos: BlockPos, val name: Component, val selectedMailbox: BlockPos?) {
    companion object {
        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, MailCollectionBoxData> =
            StreamCodec.composite(
                BlockPos.STREAM_CODEC,
                MailCollectionBoxData::blockPos,
                ComponentSerialization.STREAM_CODEC,
                MailCollectionBoxData::name,
                ByteBufCodecs.optional(BlockPos.STREAM_CODEC),
                { Optional.ofNullable(it.selectedMailbox) },
                { pos, name, selectedMailbox -> MailCollectionBoxData(pos, name, selectedMailbox.getOrNull()) }
            )
    }
}