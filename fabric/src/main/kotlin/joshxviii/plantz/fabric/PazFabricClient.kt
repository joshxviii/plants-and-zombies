package joshxviii.plantz.fabric

import joshxviii.plantz.PazClient
import net.fabricmc.api.ClientModInitializer

object PazFabricClient : ClientModInitializer {
    override fun onInitializeClient() {
        PazClient.registerListeners()
        PazClient.initialize()
    }
}
