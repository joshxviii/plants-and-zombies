package joshxviii.plantz.platform

import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.MenuProvider

interface PazMenuProvider<D : Any> : MenuProvider {
    fun getScreenOpeningData(player: ServerPlayer): D
}
