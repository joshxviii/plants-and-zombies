package joshxviii.plantz.platform

import com.mojang.renderpearl.api.pipeline.RenderPipeline
import dev.architectury.injectables.annotations.ExpectPlatform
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
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.state.EntityRenderState
import net.minecraft.client.renderer.item.ItemStackRenderState
import net.minecraft.core.particles.ParticleOptions
import net.minecraft.core.particles.ParticleType
import net.minecraft.network.chat.Component
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.PackType
import net.minecraft.server.packs.resources.PreparableReloadListener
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

class PazRenderDataKey<T : Any>(val handle: Any)

object PazClientPlatform {
    @JvmStatic @ExpectPlatform
    fun registerModelLayer(location: ModelLayerLocation, definition: () -> LayerDefinition): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun <T : Entity> registerEntityRenderer(type: EntityType<out T>, provider: EntityRendererProvider<T>): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun <T : BlockEntity, S : BlockEntityRenderState> registerBlockEntityRenderer(type: BlockEntityType<out T>, provider: BlockEntityRendererProvider<T, S>): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun <M : AbstractContainerMenu, U> registerMenuScreen(type: MenuType<out M>, factory: MenuScreens.ScreenConstructor<M, U>): Unit where U : Screen, U : MenuAccess<M> = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun <T : ParticleOptions> registerParticleProvider(type: ParticleType<T>, factory: (SpriteSet) -> ParticleProvider<T>): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun registerParticleGroup(renderType: ParticleRenderType, factory: (ParticleEngine) -> ParticleGroup<*>): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun registerRenderPipeline(pipeline: RenderPipeline): RenderPipeline = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun registerHudElementAfterBossBar(id: Identifier, element: (GuiGraphicsExtractor, DeltaTracker) -> Unit): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun registerReloadListener(type: PackType, id: Identifier, listener: PreparableReloadListener): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun onClientTickStart(listener: (Minecraft) -> Unit): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun onClientTickEnd(listener: (Minecraft) -> Unit): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun onItemTooltip(listener: (ItemStack, Item.TooltipContext, TooltipFlag, MutableList<Component>) -> Unit): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun <T : CustomPacketPayload> registerClientboundHandler(type: CustomPacketPayload.Type<T>, handler: (T) -> Unit): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun sendToServer(payload: CustomPacketPayload): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun <T : Any> createRenderDataKey(name: String): PazRenderDataKey<T> = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun <T : Any> getRenderData(state: EntityRenderState, key: PazRenderDataKey<T>): T? = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun <T : Any> setRenderData(state: EntityRenderState, key: PazRenderDataKey<T>, value: T?): Unit = throw AssertionError()

    @JvmStatic
    fun <T : Any> getRenderDataOrDefault(state: EntityRenderState, key: PazRenderDataKey<T>, default: T): T = getRenderData(state, key) ?: default

    @JvmStatic @ExpectPlatform
    fun emitBlockModels(layer: ItemStackRenderState.LayerRenderState, level: BlockAndTintGetter, states: List<BlockState>, seed: Long): Unit = throw AssertionError()
}
