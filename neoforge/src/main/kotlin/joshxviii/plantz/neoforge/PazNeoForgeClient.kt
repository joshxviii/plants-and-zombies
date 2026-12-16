package joshxviii.plantz.neoforge

import joshxviii.plantz.client.PazClient
import joshxviii.plantz.gui.PazOptionsScreen
import net.neoforged.fml.ModContainer
import net.neoforged.neoforge.client.gui.IConfigScreenFactory

object PazNeoForgeClient {
    fun initialize(container: ModContainer) {
        PazClient.initialize()
        container.registerExtensionPoint(IConfigScreenFactory::class.java, IConfigScreenFactory { _, parent -> PazOptionsScreen(parent) })
    }
}
