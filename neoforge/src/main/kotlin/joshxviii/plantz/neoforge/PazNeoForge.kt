package joshxviii.plantz.neoforge

import joshxviii.plantz.PazClient
import joshxviii.plantz.PazMain
import joshxviii.plantz.effect.PazMobEffect
import joshxviii.plantz.pazResource
import net.neoforged.bus.api.EventPriority
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.ModContainer
import net.neoforged.fml.common.Mod
import net.neoforged.fml.loading.FMLEnvironment
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.entity.living.MobEffectEvent
import net.neoforged.neoforge.registries.GameData
import net.neoforged.neoforge.registries.NeoForgeRegistries
import net.neoforged.neoforge.registries.RegisterEvent

@Mod(PazMain.MODID)
class PazNeoForge(modBus: IEventBus, container: ModContainer) {
    companion object {
        lateinit var MOD_BUS: IEventBus
    }

    private val lastRegistry by lazy { GameData.getRegistrationOrder().last() }

    init {
        MOD_BUS = modBus
        PazMain.initialize()

        modBus.addListener(EventPriority.LOWEST) { event: RegisterEvent ->
            if (event.registryKey.identifier() == lastRegistry) {
                PazMain.registerContent()
                // Client listeners reference PazEntities, whose static init creates entity types.
                // That must happen while registries are unfrozen, so it runs here and not in init.
                // It still completes before the first resource reload.
                if (FMLEnvironment.getDist().isClient) {
                    PazClient.registerListeners()
                    PazNeoForgeClient.initialize(container)
                }
            }
        }
        modBus.addListener { event: RegisterEvent ->
            event.register(NeoForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, pazResource("spawns")) { PazBiomeModifier.CODEC }
        }

        NeoForge.EVENT_BUS.addListener { event: MobEffectEvent.Added ->
            val effect = event.effectInstance.effect.value() as? PazMobEffect ?: return@addListener
            if (event.entity.level().isClientSide) return@addListener
            effect.onEffectAdded(event.effectInstance, event.entity)
            if (event.oldEffectInstance == null) effect.onEffectStarted(event.effectInstance, event.entity)
        }
        NeoForge.EVENT_BUS.addListener { event: MobEffectEvent.Remove ->
            val instance = event.effectInstance ?: return@addListener
            if (event.entity.level().isClientSide) return@addListener
            (instance.effect.value() as? PazMobEffect)?.onEffectRemoved(instance, event.entity)
        }
        NeoForge.EVENT_BUS.addListener { event: MobEffectEvent.Expired ->
            val instance = event.effectInstance ?: return@addListener
            if (event.entity.level().isClientSide) return@addListener
            (instance.effect.value() as? PazMobEffect)?.onEffectRemoved(instance, event.entity)
        }
    }
}
