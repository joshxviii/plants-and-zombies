package joshxviii.plantz.fabric

import joshxviii.plantz.PazMain
import net.fabricmc.api.ModInitializer

object PazFabric : ModInitializer {
    override fun onInitialize() {
        PazMain.initialize()
        PazMain.registerContent()
    }
}
