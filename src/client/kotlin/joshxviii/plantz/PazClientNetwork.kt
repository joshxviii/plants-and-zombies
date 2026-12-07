package joshxviii.plantz

import joshxviii.plantz.PazNetwork.ZombieRaidClientCache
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
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.Minecraft

object PazClientNetwork {
    fun initialize() {
        ZombieRaidClientCache.clear()

        LawnMower.clientGrabHook = { mower ->
            val mc = Minecraft.getInstance()
            if (mower.grabberId == mc.player?.id && !mc.options.keyUse.isDown) {
                ClientPlayNetworking.send(ReleaseLawnMowerPayload(mower.id))
            }
        }

        ClientTickEvents.START_CLIENT_TICK.register { client ->
            RaidMusicManager.tick()
        }

        ClientPlayNetworking.registerGlobalReceiver(ZombieRaidResponsePayload.ID) { payload, context ->
            if (!ZombieRaidClientCache.isActive()) RaidMusicManager.restart()
            ZombieRaidClientCache.put(payload.data)
            if (payload.data.status == ZombieRaid.ZombieRaidStatus.TERMINATE) ZombieRaidClientCache.remove(payload.data.id)
        }

        ClientPlayNetworking.registerGlobalReceiver(OpenOptionsScreenPayload.ID) { _, context ->
            context.client().execute { context.client().gui.setScreen(PazOptionsScreen()) }
        }

        ClientPlayNetworking.registerGlobalReceiver(SendMailResponsePayload.ID) { payload, context ->
            context.client().execute {
                val mc = context.client()
                val player = mc.player ?: return@execute
                val menu = player.containerMenu as? AbstractMailboxMenu ?: return@execute
                menu.responseMessage = payload.message
                menu.responseTimeout = 30
            }
        }

        ClientPlayNetworking.registerGlobalReceiver(MailboxListResponsePayload.ID) { payload, context ->
            context.client().execute {
                val player = context.player()
                val menu = player.containerMenu as? AbstractMailboxMenu ?: return@execute

                if (menu is MailCollectionBoxMenu) {
                    menu.selectedMailboxPos = menu.data.selectedMailbox
                }
                // Rebuild list from positions
                menu.availableMailboxes = payload.mailboxes
                menu.updateFilteredMailboxes()
            }

        }

        ClientPlayNetworking.registerGlobalReceiver(ServerConfigResponsePayload.ID) { payload, context ->
            context.client().execute {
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