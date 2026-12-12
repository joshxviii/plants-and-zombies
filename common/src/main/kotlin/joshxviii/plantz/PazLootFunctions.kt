package joshxviii.plantz

import joshxviii.plantz.loot.SetSeedPacketFunction
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries

object PazLootFunctions {
    @JvmField
    val SET_SEED_PACKET = Registry.register(
        BuiltInRegistries.LOOT_FUNCTION_TYPE,
        pazResource("set_seed_packet"),
        SetSeedPacketFunction.MAP_CODEC
    )

    fun initialize() {}
}
