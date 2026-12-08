package joshxviii.plantz.platform.fabric

import com.mojang.renderpearl.api.pipeline.RenderPipeline
import joshxviii.plantz.platform.PazRenderDataKey
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.client.particle.v1.ParticleGroupRegistry
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry
import net.fabricmc.fabric.api.client.renderer.v1.render.FabricLayerRenderState
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements
import net.fabricmc.fabric.api.resource.v1.ResourceLoader
import net.minecraft.client.DeltaTracker
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.MenuScreens
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.inventory.MenuAccess
import net.minecraft.client.model.geom.ModelLayerLocation
import net.minecraft.client.model.geom.builders.LayerDefinition
import net.minecraft.client.particle.ParticleEngine
import net.minecraft.client.particle.ParticleGroup
import net.minecraft.client.particle.ParticleProvider
import net.minecraft.client.particle.ParticleRenderType
import net.minecraft.client.particle.SpriteSet
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.client.renderer.block.BlockAndTintGetter
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.EntityRenderers
import net.minecraft.client.renderer.entity.state.EntityRenderState
import net.minecraft.client.renderer.item.ItemStackRenderState
import net.minecraft.core.BlockPos
import net.minecraft.core.particles.ParticleOptions
import net.minecraft.core.particles.ParticleType
import net.minecraft.network.chat.Component
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.PackType
import net.minecraft.server.packs.resources.PreparableReloadListener
import net.minecraft.util.RandomSource
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.MenuType
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState

object PazClientPlatformImpl {
    @JvmStatic
    fun registerModelLayer(location: ModelLayerLocation, definition: () -> LayerDefinition) {
        ModelLayerRegistry.registerModelLayer(location) { definition() }
    }

    @JvmStatic
    fun <T : Entity> registerEntityRenderer(type: EntityType<out T>, provider: EntityRendererProvider<T>) {
        EntityRenderers.register(type, provider)
    }

    @JvmStatic
    fun <T : BlockEntity, S : BlockEntityRenderState> registerBlockEntityRenderer(type: BlockEntityType<out T>, provider: BlockEntityRendererProvider<T, S>) {
        BlockEntityRenderers.register(type, provider)
    }

    @JvmStatic
    fun <M : AbstractContainerMenu, U> registerMenuScreen(type: MenuType<out M>, factory: MenuScreens.ScreenConstructor<M, U>) where U : Screen, U : MenuAccess<M> {
        MenuScreens.register(type, factory)
    }

    @JvmStatic
    fun <T : ParticleOptions> registerParticleProvider(type: ParticleType<T>, factory: (SpriteSet) -> ParticleProvider<T>) {
        ParticleProviderRegistry.getInstance().register(type, ParticleProviderRegistry.PendingParticleProvider { factory(it) })
    }

    @JvmStatic
    fun registerParticleGroup(renderType: ParticleRenderType, factory: (ParticleEngine) -> ParticleGroup<*>) {
        ParticleGroupRegistry.register(renderType) { factory(it) }
    }

    @JvmStatic
    fun registerRenderPipeline(pipeline: RenderPipeline): RenderPipeline = RenderPipelines.register(pipeline)

    @JvmStatic
    fun registerHudElementAfterBossBar(id: Identifier, element: (GuiGraphicsExtractor, DeltaTracker) -> Unit) {
        HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, id) { graphics, deltaTracker -> element(graphics, deltaTracker) }
    }

    @JvmStatic
    fun registerReloadListener(type: PackType, id: Identifier, listener: PreparableReloadListener) {
        ResourceLoader.get(type).registerReloadListener(id, listener)
    }

    @JvmStatic
    fun onClientTickStart(listener: (Minecraft) -> Unit) {
        ClientTickEvents.START_CLIENT_TICK.register { listener(it) }
    }

    @JvmStatic
    fun onClientTickEnd(listener: (Minecraft) -> Unit) {
        ClientTickEvents.END_CLIENT_TICK.register { listener(it) }
    }

    @JvmStatic
    fun onItemTooltip(listener: (ItemStack, Item.TooltipContext, TooltipFlag, MutableList<Component>) -> Unit) {
        ItemTooltipCallback.EVENT.register { stack, context, flag, lines -> listener(stack, context, flag, lines) }
    }

    @JvmStatic
    fun <T : CustomPacketPayload> registerClientboundHandler(type: CustomPacketPayload.Type<T>, handler: (T) -> Unit) {
        ClientPlayNetworking.registerGlobalReceiver(type) { payload, _ -> handler(payload) }
    }

    @JvmStatic
    fun sendToServer(payload: CustomPacketPayload) {
        ClientPlayNetworking.send(payload)
    }

    @JvmStatic
    fun <T : Any> createRenderDataKey(name: String): PazRenderDataKey<T> = PazRenderDataKey(RenderStateDataKey.create<T> { name })

    @Suppress("UNCHECKED_CAST")
    @JvmStatic
    fun <T : Any> getRenderData(state: EntityRenderState, key: PazRenderDataKey<T>): T? = state.getData(key.handle as RenderStateDataKey<T>)

    @Suppress("UNCHECKED_CAST")
    @JvmStatic
    fun <T : Any> setRenderData(state: EntityRenderState, key: PazRenderDataKey<T>, value: T?) {
        state.setData(key.handle as RenderStateDataKey<T>, value)
    }

    @JvmStatic
    fun emitBlockModels(layer: ItemStackRenderState.LayerRenderState, level: BlockAndTintGetter, states: List<BlockState>, seed: Long) {
        val emitter = (layer as FabricLayerRenderState).emitter()
        states.forEachIndexed { index, state ->
            val model = Minecraft.getInstance().modelManager.blockStateModelSet.get(state)
            val yOffset = index.toFloat()
            if (yOffset != 0f) {
                emitter.pushTransform { quad ->
                    for (vertex in 0..3) quad.pos(vertex, quad.x(vertex), quad.y(vertex) + yOffset, quad.z(vertex))
                    true
                }
            }
            try {
                model.emitQuads(emitter, level, BlockPos.ZERO, state, RandomSource.create(seed + index), { false })
            } finally {
                if (yOffset != 0f) emitter.popTransform()
            }
        }
    }
}
