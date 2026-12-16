package joshxviii.plantz.client

import joshxviii.plantz.PazConfig
import joshxviii.plantz.PazMain
import joshxviii.plantz.PazNetwork.ZombieRaidClientCache
import joshxviii.plantz.ServerConfig
import joshxviii.plantz.audio.RaidMusicManager
import joshxviii.plantz.inventory.AbstractMailboxMenu
import joshxviii.plantz.inventory.MailCollectionBoxMenu
import joshxviii.plantz.gui.PazOptionsScreen
import joshxviii.plantz.networking.MailboxListResponsePayload
import joshxviii.plantz.networking.OpenOptionsScreenPayload
import joshxviii.plantz.networking.SendMailResponsePayload
import joshxviii.plantz.entity.blueprint_machines.LawnMower
import joshxviii.plantz.networking.ReleaseLawnMowerPayload
import joshxviii.plantz.networking.ServerConfigResponsePayload
import joshxviii.plantz.networking.ZombieRaidResponsePayload
import joshxviii.plantz.raid.ZombieRaid
import joshxviii.plantz.platform.PazClientPlatform
import net.minecraft.client.Minecraft

object PazClientNetwork {
    fun initialize() {
        ZombieRaidClientCache.clear()

        LawnMower.clientGrabHook = { mower ->
            val mc = Minecraft.getInstance()
            if (mower.grabberId == mc.player?.id && !mc.options.keyUse.isDown) {
                PazClientPlatform.sendToServer(ReleaseLawnMowerPayload(mower.id))
            }
        }

        PazClientPlatform.onClientTickStart { client ->
            RaidMusicManager.tick()
        }

        PazClientPlatform.registerClientboundHandler(ZombieRaidResponsePayload.ID) { payload ->
            if (!ZombieRaidClientCache.isActive()) RaidMusicManager.restart()
            ZombieRaidClientCache.put(payload.data)
            if (payload.data.status == ZombieRaid.ZombieRaidStatus.TERMINATE) ZombieRaidClientCache.remove(payload.data.id)
        }

        PazClientPlatform.registerClientboundHandler(OpenOptionsScreenPayload.ID) { _ ->
            Minecraft.getInstance().execute { Minecraft.getInstance().gui.setScreen(PazOptionsScreen()) }
        }

        PazClientPlatform.registerClientboundHandler(SendMailResponsePayload.ID) { payload ->
            Minecraft.getInstance().execute {
                val mc = Minecraft.getInstance()
                val player = mc.player ?: return@execute
                val menu = player.containerMenu as? AbstractMailboxMenu ?: return@execute
                menu.responseMessage = payload.message
                menu.responseTimeout = 30
            }
        }

        PazClientPlatform.registerClientboundHandler(MailboxListResponsePayload.ID) { payload ->
            Minecraft.getInstance().execute {
                val player = Minecraft.getInstance().player ?: return@execute
                val menu = player.containerMenu as? AbstractMailboxMenu ?: return@execute

                if (menu is MailCollectionBoxMenu) {
                    menu.selectedMailboxPos = menu.data.selectedMailbox
                }
                // Rebuild list from positions
                menu.availableMailboxes = payload.mailboxes
                menu.updateFilteredMailboxes()
            }

        }

        PazClientPlatform.registerClientboundHandler(ServerConfigResponsePayload.ID) { payload ->
            Minecraft.getInstance().execute {
                try {
                    PazConfig.server = PazConfig.GSON.fromJson(payload.json, ServerConfig::class.java)
                    PazMain.LOGGER.info("Server config synced!")
                } catch (e: Exception) {
                    PazMain.LOGGER.error("Failed to parse server config", e)
                }
            }
        }

    }
}