package joshxviii.plantz

import joshxviii.plantz.entity.blueprint_machines.LawnMower
import joshxviii.plantz.command.PazCommands
import joshxviii.plantz.block.entity.MailboxBlockEntity
import joshxviii.plantz.api.MailboxManager
import joshxviii.plantz.api.getMailboxMailQueue
import joshxviii.plantz.api.getTimeMachineManager
import joshxviii.plantz.block.entity.TimeMachineBlockEntity
import joshxviii.plantz.networking.ServerConfigResponsePayload
import joshxviii.plantz.recipe.DoorShieldRecipe
import joshxviii.plantz.raid.ZombieRaids
import joshxviii.plantz.raid.getZombieRaids
import joshxviii.plantz.platform.PazPlatform
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger


object PazMain {
	const val MODID = "plantz"
	@JvmField
	val LOGGER: Logger = LogManager.getLogger("Plants & Zombies")

	fun initialize() {
		PazRegistries.initialize()
	}

	fun registerContent() {
		DoorShieldRecipe.register()
		PazEnchantments.initialize()
		PazConfig.load()
		// clear client raid cache + load config
		PazPlatform.onServerStarting {
			ZombieRaids.clearActiveRaidCenters()
			PazConfig.load()
		}
		// config sync
		PazPlatform.onPlayerJoin { player ->
			val json = PazConfig.let { it.GSON.toJson(it.server) }
			val payload = ServerConfigResponsePayload(json)
			PazPlatform.sendToPlayer(player, payload)

			LOGGER.info("Sent server config to ${player.name.string}")
		}
		// raid ticking
		PazPlatform.onLevelTickEnd { it.getZombieRaids().tick(it) }
		PazPlatform.onServerTickEnd { it.overworld().getTimeMachineManager().tick(it) }

		// mailbox managing
		PazPlatform.onBlockEntityLoad { blockEntity, level ->
			(blockEntity as? TimeMachineBlockEntity)?.let { level.getTimeMachineManager().register(it) }
			(blockEntity as? MailboxBlockEntity)?.let {
				MailboxManager.registerMailbox(level, it)
				level.getMailboxMailQueue().deliverTo(it)
			}
		}

		PazCommands.initialize()
		PazServerParticles.initialize()
		PazBlocks.initialize()
		PazItems.initialize()
		PazLootTables.initialize()
		PazLootFunctions.initialize()
		PazEffects.initialize()
		PazSyncedData.initialize()
		PazCreativeTabs.initialize()
		PazEntities.initialize()
		LawnMower.registerInteractionLock()
		PazDamageTypes.initialize()
		PazCriteria.initialize()
		PazDataSerializers.initialize()
		PazAttributes.initialize()
		PazSounds.initialize()
		PazSpawnPlacements.initialize()
		PazMenus.initialize()
		PazNetwork.initialize()
		PazJukeboxSongs.initialize()
		PazPoiTypes.initialize()
		PazWorldGen.initialize()
		PlantHeadAttachment.register()
	}
}
