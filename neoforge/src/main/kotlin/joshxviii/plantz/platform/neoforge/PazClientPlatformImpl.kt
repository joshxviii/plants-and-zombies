package joshxviii.plantz.platform.neoforge

import com.mojang.math.Transformation
import com.mojang.renderpearl.api.pipeline.RenderPipeline
import joshxviii.plantz.neoforge.PazNeoForge
import joshxviii.plantz.platform.PazRenderDataKey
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
import net.minecraft.client.renderer.block.BlockAndTintGetter
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.state.EntityRenderState
import net.minecraft.client.renderer.item.ItemStackRenderState
import net.minecraft.client.resources.model.geometry.BakedQuad
import net.minecraft.client.resources.model.geometry.ItemQuads
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.particles.ParticleOptions
import net.minecraft.core.particles.ParticleType
import net.minecraft.network.chat.Component
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.PackType
import net.minecraft.server.packs.resources.PreparableReloadListener
import net.minecraft.util.RandomSource
import net.minecraft.util.context.ContextKey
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
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent
import net.neoforged.neoforge.client.event.ClientTickEvent
import net.neoforged.neoforge.client.event.EntityRenderersEvent
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent
import net.neoforged.neoforge.client.event.RegisterParticleGroupsEvent
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent
import net.neoforged.neoforge.client.gui.VanillaGuiLayers
import net.neoforged.neoforge.client.model.quad.QuadTransforms
import net.neoforged.neoforge.client.network.ClientPacketDistributor
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.AddServerReloadListenersEvent
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent
import org.joml.Matrix4f

object PazClientPlatformImpl {
    @JvmStatic
    fun registerModelLayer(location: ModelLayerLocation, definition: () -> LayerDefinition) {
        PazNeoForge.MOD_BUS.addListener { event: EntityRenderersEvent.RegisterLayerDefinitions -> event.registerLayerDefinition(location, definition) }
    }

    @JvmStatic
    fun <T : Entity> registerEntityRenderer(type: EntityType<out T>, provider: EntityRendererProvider<T>) {
        PazNeoForge.MOD_BUS.addListener { event: EntityRenderersEvent.RegisterRenderers -> event.registerEntityRenderer(type, provider) }
    }

    @JvmStatic
    fun <T : BlockEntity, S : BlockEntityRenderState> registerBlockEntityRenderer(type: BlockEntityType<out T>, provider: BlockEntityRendererProvider<T, S>) {
        PazNeoForge.MOD_BUS.addListener { event: EntityRenderersEvent.RegisterRenderers -> event.registerBlockEntityRenderer(type, provider) }
    }

    @JvmStatic
    fun <M : AbstractContainerMenu, U> registerMenuScreen(type: MenuType<out M>, factory: MenuScreens.ScreenConstructor<M, U>) where U : Screen, U : MenuAccess<M> {
        PazNeoForge.MOD_BUS.addListener { event: RegisterMenuScreensEvent -> event.register(type, factory) }
    }

    @JvmStatic
    fun <T : ParticleOptions> registerParticleProvider(type: ParticleType<T>, factory: (SpriteSet) -> ParticleProvider<T>) {
        PazNeoForge.MOD_BUS.addListener { event: RegisterParticleProvidersEvent -> event.registerSpriteSet(type) { factory(it) } }
    }

    @JvmStatic
    fun registerParticleGroup(renderType: ParticleRenderType, factory: (ParticleEngine) -> ParticleGroup<*>) {
        PazNeoForge.MOD_BUS.addListener { event: RegisterParticleGroupsEvent -> event.register(renderType) { factory(it) } }
    }

    @JvmStatic
    fun registerRenderPipeline(pipeline: RenderPipeline): RenderPipeline {
        PazNeoForge.MOD_BUS.addListener { event: RegisterRenderPipelinesEvent -> event.registerPipeline(pipeline) }
        return pipeline
    }

    @JvmStatic
    fun registerHudElementAfterBossBar(id: Identifier, element: (GuiGraphicsExtractor, DeltaTracker) -> Unit) {
        PazNeoForge.MOD_BUS.addListener { event: RegisterGuiLayersEvent ->
            event.registerAbove(VanillaGuiLayers.BOSS_OVERLAY, id) { graphics, deltaTracker -> element(graphics, deltaTracker) }
        }
    }

    @JvmStatic
    fun registerReloadListener(type: PackType, id: Identifier, listener: PreparableReloadListener) {
        when (type) {
            PackType.CLIENT_RESOURCES -> PazNeoForge.MOD_BUS.addListener { event: AddClientReloadListenersEvent -> event.addListener(id, listener) }
            PackType.SERVER_DATA -> NeoForge.EVENT_BUS.addListener { event: AddServerReloadListenersEvent -> event.addListener(id, listener) }
        }
    }

    @JvmStatic
    fun onClientTickStart(listener: (Minecraft) -> Unit) {
        NeoForge.EVENT_BUS.addListener { _: ClientTickEvent.Pre -> listener(Minecraft.getInstance()) }
    }

    @JvmStatic
    fun onClientTickEnd(listener: (Minecraft) -> Unit) {
        NeoForge.EVENT_BUS.addListener { _: ClientTickEvent.Post -> listener(Minecraft.getInstance()) }
    }

    @JvmStatic
    fun onItemTooltip(listener: (ItemStack, Item.TooltipContext, TooltipFlag, MutableList<Component>) -> Unit) {
        NeoForge.EVENT_BUS.addListener { event: ItemTooltipEvent -> listener(event.itemStack, event.context, event.flags, event.toolTip) }
    }

    @JvmStatic
    fun <T : CustomPacketPayload> registerClientboundHandler(type: CustomPacketPayload.Type<T>, handler: (T) -> Unit) {
        PazNeoForge.MOD_BUS.addListener { event: RegisterClientPayloadHandlersEvent -> event.register(type) { payload, _ -> handler(payload) } }
    }

    @JvmStatic
    fun sendToServer(payload: CustomPacketPayload) {
        ClientPacketDistributor.sendToServer(payload)
    }

    @JvmStatic
    fun <T : Any> createRenderDataKey(name: String): PazRenderDataKey<T> = PazRenderDataKey(ContextKey<T>(Identifier.parse(name)))

    @Suppress("UNCHECKED_CAST")
    @JvmStatic
    fun <T : Any> getRenderData(state: EntityRenderState, key: PazRenderDataKey<T>): T? = state.getRenderData(key.handle as ContextKey<T>)

    @Suppress("UNCHECKED_CAST")
    @JvmStatic
    fun <T : Any> setRenderData(state: EntityRenderState, key: PazRenderDataKey<T>, value: T?) {
        state.setRenderData(key.handle as ContextKey<T>, value)
    }

    @JvmStatic
    fun emitBlockModels(layer: ItemStackRenderState.LayerRenderState, level: BlockAndTintGetter, states: List<BlockState>, seed: Long) {
        val quads = mutableListOf<BakedQuad>()
        val parts = mutableListOf<BlockStateModelPart>()
        states.forEachIndexed { index, state ->
            parts.clear()
            Minecraft.getInstance().modelManager.blockStateModelSet.get(state)
                .collectParts(level, BlockPos.ZERO, state, RandomSource.create(seed + index), parts)
            val transformation = Transformation(Matrix4f().translation(0f, index.toFloat(), 0f))
            for (part in parts) {
                for (direction in Direction.entries + null) {
                    part.getQuads(direction).forEach { quads += if (index == 0) it else QuadTransforms.applyTransformation(it, transformation) }
                }
            }
        }
        layer.setQuads(ItemQuads.split(quads))
    }
}
