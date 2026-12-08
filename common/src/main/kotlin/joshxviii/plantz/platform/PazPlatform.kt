package joshxviii.plantz.platform

import com.mojang.brigadier.CommandDispatcher
import com.mojang.serialization.Codec
import dev.architectury.injectables.annotations.ExpectPlatform
import net.minecraft.commands.CommandSourceStack
import net.minecraft.core.HolderGetter
import net.minecraft.core.Registry
import net.minecraft.core.component.DataComponentGetter
import net.minecraft.core.component.DataComponentMap
import net.minecraft.core.component.DataComponentType
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.network.syncher.EntityDataSerializer
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.tags.TagKey
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.Mob
import net.minecraft.world.entity.MobCategory
import net.minecraft.world.entity.SpawnPlacementType
import net.minecraft.world.entity.SpawnPlacements
import net.minecraft.world.entity.ai.attributes.AttributeSupplier
import net.minecraft.world.entity.ai.village.poi.PoiType
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.MenuType
import net.minecraft.world.item.Item
import net.minecraft.world.item.component.TooltipProvider
import net.minecraft.world.level.Level
import net.minecraft.world.level.biome.Biome
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.levelgen.Heightmap
import net.minecraft.world.level.storage.loot.LootPool
import net.minecraft.world.phys.BlockHitResult
import java.nio.file.Path

object PazPlatform {
    @JvmStatic @ExpectPlatform
    fun isModLoaded(modId: String): Boolean = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun isClient(): Boolean = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun getConfigDir(): Path = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun <T : Any> registerDynamicRegistry(key: ResourceKey<Registry<T>>, codec: Codec<T>, synced: Boolean): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun registerEntityDataSerializer(id: Identifier, serializer: EntityDataSerializer<*>): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun <T : LivingEntity> registerEntityAttributes(type: EntityType<T>, attributes: AttributeSupplier.Builder): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun <T : Mob> registerSpawnPlacement(type: EntityType<T>, placementType: SpawnPlacementType, heightmap: Heightmap.Types, predicate: SpawnPlacements.SpawnPredicate<T>): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun <T : Mob> addBiomeSpawn(biomeTag: TagKey<Biome>, category: MobCategory, type: EntityType<T>, weight: Int, minGroupSize: Int, maxGroupSize: Int): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun registerPoiType(key: ResourceKey<PoiType>, states: Set<BlockState>, maxTickets: Int, validRange: Int): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun <T : Any> registerAttachment(id: Identifier): PazAttachmentType<T> = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun <T : Any> registerSyncedAttachment(id: Identifier, default: () -> T, codec: StreamCodec<in RegistryFriendlyByteBuf, T>): PazSyncedAttachment<T> = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun <T : TooltipProvider> registerComponentTooltip(type: DataComponentType<T>, first: Boolean): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun modifyDefaultComponents(predicate: (Item) -> Boolean, modifier: (DataComponentMap.Builder, DataComponentGetter) -> Unit): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun modifyLootTables(listener: (Identifier, HolderGetter.Provider, (LootPool.Builder) -> Unit) -> Unit): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun <M : AbstractContainerMenu, D : Any> createMenuType(factory: (Int, Inventory, D) -> M, codec: StreamCodec<in RegistryFriendlyByteBuf, D>): MenuType<M> = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun <D : Any> openMenu(player: ServerPlayer, provider: PazMenuProvider<D>, codec: StreamCodec<in RegistryFriendlyByteBuf, D>): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun <T : CustomPacketPayload> registerServerboundPayload(type: CustomPacketPayload.Type<T>, codec: StreamCodec<in RegistryFriendlyByteBuf, T>, handler: (T, ServerPlayer) -> Unit): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun <T : CustomPacketPayload> registerClientboundPayload(type: CustomPacketPayload.Type<T>, codec: StreamCodec<in RegistryFriendlyByteBuf, T>): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun sendToPlayer(player: ServerPlayer, payload: CustomPacketPayload): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun onServerStarting(listener: (MinecraftServer) -> Unit): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun onPlayerJoin(listener: (ServerPlayer) -> Unit): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun onServerTickEnd(listener: (MinecraftServer) -> Unit): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun onLevelTickEnd(listener: (ServerLevel) -> Unit): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun onBlockEntityLoad(listener: (BlockEntity, ServerLevel) -> Unit): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun onEntityLoad(listener: (Entity, ServerLevel) -> Unit): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun onUseBlock(listener: (Player, Level, InteractionHand, BlockHitResult) -> InteractionResult): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun onUseItem(listener: (Player, Level, InteractionHand) -> InteractionResult): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun onUseEntity(listener: (Player, Level, InteractionHand, Entity) -> InteractionResult): Unit = throw AssertionError()

    @JvmStatic @ExpectPlatform
    fun onRegisterCommands(listener: (CommandDispatcher<CommandSourceStack>) -> Unit): Unit = throw AssertionError()
}
