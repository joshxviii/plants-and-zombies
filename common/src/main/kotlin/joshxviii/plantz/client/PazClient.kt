package joshxviii.plantz.client

import joshxviii.plantz.PazConfig
import joshxviii.plantz.PazItems
import joshxviii.plantz.PazItems.DUCKY_TUBE
import joshxviii.plantz.PazItems.DYE_BLASTER
import joshxviii.plantz.PazItems.GARDENING_GLOVE
import joshxviii.plantz.PazItems.PLANT_POT_HELMET
import joshxviii.plantz.PazNetwork
import joshxviii.plantz.audio.LawnMowerSoundManager
import joshxviii.plantz.audio.RaidMusicManager
import joshxviii.plantz.audio.RailGrindSoundManager
import joshxviii.plantz.client.renderer.clearTextureResolutionCache
import joshxviii.plantz.item.DuckTubeItem
import joshxviii.plantz.item.DyeBlasterItem
import joshxviii.plantz.item.GardeningGloveItem
import joshxviii.plantz.item.PlantPotHelmetItem
import joshxviii.plantz.item.SeedPacketItem
import joshxviii.plantz.pazResource
import joshxviii.plantz.platform.PazClientPlatform
import net.minecraft.client.KeyMapping
import joshxviii.plantz.client.renderer.solar.SolarDisplays
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.server.packs.PackType
import net.minecraft.server.packs.resources.ResourceManagerReloadListener

object PazClient {
	/**
	 * Registers platform event listeners (model layers, particles, screens, item-model ids).
	 * Must run during mod construction, before the loader fires its client registration events,
	 * and must not depend on registry-gated initialization.
	 */
	fun registerListeners() {
		PazModels.registerAll()
		PazParticles.registerAll()
		PazScreens.registerAll()
	}

	fun initialize() {
		PazConfig.load()
		PazClientNetwork.initialize()
		PazRenderPipelines.initialize()

		PazClientPlatform.onClientTickEnd {
			RailGrindSoundManager.tick(it)
			LawnMowerSoundManager.tick(it)
		}

		PazClientPlatform.registerReloadListener(
			PackType.SERVER_DATA,
			pazResource("server_data_reload"),
			ResourceManagerReloadListener({ PazNetwork.ZombieRaidClientCache.clear() })
		)
		PazClientPlatform.registerReloadListener(
			PackType.CLIENT_RESOURCES,
			pazResource("client_reload"),
			ResourceManagerReloadListener({
				clearTextureResolutionCache()
				SolarDisplays.clear()
				if (PazNetwork.ZombieRaidClientCache.isActive()) { RaidMusicManager.restart() }
			})
		)

		// custom tooltips
		PazClientPlatform.onItemTooltip { stack, context, type, lines ->
			val minecraft = Minecraft.getInstance()
			val sneakKey = keybindFormat(minecraft.options.keyShift)
			val sprintKey = keybindFormat(minecraft.options.keySprint)
			val rightClick = keybindFormat(minecraft.options.keyAttack)
			val leftClick = keybindFormat(minecraft.options.keyUse)

			if (stack.`is`(GARDENING_GLOVE)) GardeningGloveItem.addToTooltip(lines, stack)
			if (stack.`is`(PLANT_POT_HELMET)) PlantPotHelmetItem.addToTooltip(lines)
			if (stack.`is`(DYE_BLASTER)) DyeBlasterItem.addToTooltip(lines)
			if (stack.`is`(DUCKY_TUBE)) DuckTubeItem.addToTooltip(lines)
			if (stack.`is`(PazItems.SEED_PACKET)) SeedPacketItem.addToTooltip(lines, stack)
		}
	}
	fun keybindFormat(keybind: KeyMapping): Component {
		return Component.translatable("chat.square_brackets", keybind.translatedKeyMessage).withColor(0x51ff53)
	}
}