package joshxviii.plantz.platform.fabric

import com.mojang.brigadier.CommandDispatcher
import com.mojang.serialization.Codec
import joshxviii.plantz.platform.PazAttachmentType
import joshxviii.plantz.platform.PazMenuProvider
import joshxviii.plantz.platform.PazSyncedAttachment
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate
import net.fabricmc.api.EnvType
import net.fabricmc.fabric.api.`object`.builder.v1.entity.FabricDefaultAttributeRegistry
import net.fabricmc.fabric.api.`object`.builder.v1.entity.FabricEntityDataRegistry
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry
import net.fabricmc.fabric.api.biome.v1.BiomeModifications
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
import net.fabricmc.fabric.api.event.player.UseBlockCallback
import net.fabricmc.fabric.api.event.player.UseEntityCallback
import net.fabricmc.fabric.api.event.player.UseItemCallback
import net.fabricmc.fabric.api.event.registry.DynamicRegistries
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents
import net.fabricmc.fabric.api.item.v1.ItemComponentTooltipProviderRegistry
import net.fabricmc.fabric.api.loot.v3.LootTableEvents
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.commands.CommandSourceStack
import net.minecraft.core.HolderGetter
import net.minecraft.core.Registry
import net.minecraft.core.component.DataComponentGetter
import net.minecraft.core.component.DataComponentMap
import net.minecraft.core.component.DataComponentType
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.chat.Component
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
import net.minecraft.world.entity.ai.village.poi.PoiTypes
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

object PazPlatformImpl {
    @JvmStatic
    fun isModLoaded(modId: String): Boolean = FabricLoader.getInstance().isModLoaded(modId)

    @JvmStatic
    fun isClient(): Boolean = FabricLoader.getInstance().environmentType == EnvType.CLIENT

    @JvmStatic
    fun getConfigDir(): Path = FabricLoader.getInstance().configDir

    @JvmStatic
    fun <T : Any> registerDynamicRegistry(key: ResourceKey<Registry<T>>, codec: Codec<T>, synced: Boolean) {
        if (synced) DynamicRegistries.registerSynced(key, codec) else DynamicRegistries.register(key, codec)
    }

    @JvmStatic
    fun registerEntityDataSerializer(id: Identifier, serializer: EntityDataSerializer<*>) {
        FabricEntityDataRegistry.register(id, serializer)
    }

    @JvmStatic
    fun <T : LivingEntity> registerEntityAttributes(type: EntityType<T>, attributes: AttributeSupplier.Builder) {
        FabricDefaultAttributeRegistry.register(type, attributes)
    }

    @JvmStatic
    fun <T : Mob> registerSpawnPlacement(type: EntityType<T>, placementType: SpawnPlacementType, heightmap: Heightmap.Types, predicate: SpawnPlacements.SpawnPredicate<T>) {
        SpawnPlacements.register(type, placementType, heightmap, predicate)
    }

    @JvmStatic
    fun <T : Mob> addBiomeSpawn(biomeTag: TagKey<Biome>, category: MobCategory, type: EntityType<T>, weight: Int, minGroupSize: Int, maxGroupSize: Int) {
        BiomeModifications.addSpawn({ it.hasTag(biomeTag) }, category, type, weight, minGroupSize, maxGroupSize)
    }

    @JvmStatic
    fun registerPoiType(key: ResourceKey<PoiType>, states: Set<BlockState>, maxTickets: Int, validRange: Int) {
        PoiTypes.register(BuiltInRegistries.POINT_OF_INTEREST_TYPE, key, states, maxTickets, validRange)
    }

    @JvmStatic
    fun <T : Any> registerAttachment(id: Identifier): PazAttachmentType<T> {
        val type = AttachmentRegistry.create<T>(id)
        return object : PazAttachmentType<T> {
            override fun get(entity: Entity): T? = entity.getAttached(type)
            override fun set(entity: Entity, value: T?) { entity.setAttached(type, value) }
        }
    }

    @JvmStatic
    fun <T : Any> registerSyncedAttachment(id: Identifier, default: () -> T, codec: StreamCodec<in RegistryFriendlyByteBuf, T>): PazSyncedAttachment<T> {
        val type = AttachmentRegistry.create<T>(id) { it.initializer(default).syncWith(codec, AttachmentSyncPredicate.all()) }
        return object : PazSyncedAttachment<T> {
            override fun get(entity: Entity): T = entity.getAttached(type) ?: default()
            override fun set(entity: Entity, value: T) { entity.setAttached(type, value) }
        }
    }

    @JvmStatic
    fun <T : TooltipProvider> registerComponentTooltip(type: DataComponentType<T>, first: Boolean) {
        if (first) ItemComponentTooltipProviderRegistry.addFirst(type) else ItemComponentTooltipProviderRegistry.addLast(type)
    }

    @JvmStatic
    fun modifyDefaultComponents(predicate: (Item) -> Boolean, modifier: (DataComponentMap.Builder, DataComponentGetter) -> Unit) {
        DefaultItemComponentEvents.MODIFY.register { ctx ->
            ctx.modify(predicate) { builder, _ ->
                modifier(builder, object : DataComponentGetter {
                    @Suppress("UNCHECKED_CAST")
                    override fun <C : Any> get(type: DataComponentType<out C>): C? = builder.get(type as DataComponentType<C>)
                })
            }
        }
    }

    @JvmStatic
    fun modifyLootTables(listener: (Identifier, HolderGetter.Provider, (LootPool.Builder) -> Unit) -> Unit) {
        LootTableEvents.MODIFY.register { key, builder, _, provider ->
            listener(key.identifier(), provider) { builder.withPool(it) }
        }
    }

    @JvmStatic
    fun <M : AbstractContainerMenu, D : Any> createMenuType(factory: (Int, Inventory, D) -> M, codec: StreamCodec<in RegistryFriendlyByteBuf, D>): MenuType<M> =
        ExtendedMenuType(factory, codec)

    @JvmStatic
    fun <D : Any> openMenu(player: ServerPlayer, provider: PazMenuProvider<D>, codec: StreamCodec<in RegistryFriendlyByteBuf, D>) {
        player.openMenu(object : ExtendedMenuProvider<D> {
            override fun getScreenOpeningData(player: ServerPlayer): D = provider.getScreenOpeningData(player)
            override fun getDisplayName(): Component = provider.displayName
            override fun createMenu(containerId: Int, inventory: Inventory, player: Player): AbstractContainerMenu? =
                provider.createMenu(containerId, inventory, player)
        })
    }

    @JvmStatic
    fun <T : CustomPacketPayload> registerServerboundPayload(type: CustomPacketPayload.Type<T>, codec: StreamCodec<in RegistryFriendlyByteBuf, T>, handler: (T, ServerPlayer) -> Unit) {
        PayloadTypeRegistry.serverboundPlay().register(type, codec)
        ServerPlayNetworking.registerGlobalReceiver(type) { payload, context -> handler(payload, context.player()) }
    }

    @JvmStatic
    fun <T : CustomPacketPayload> registerClientboundPayload(type: CustomPacketPayload.Type<T>, codec: StreamCodec<in RegistryFriendlyByteBuf, T>) {
        PayloadTypeRegistry.clientboundPlay().register(type, codec)
    }

    @JvmStatic
    fun sendToPlayer(player: ServerPlayer, payload: CustomPacketPayload) {
        ServerPlayNetworking.send(player, payload)
    }

    @JvmStatic
    fun onServerStarting(listener: (MinecraftServer) -> Unit) {
        ServerLifecycleEvents.SERVER_STARTING.register(listener)
    }

    @JvmStatic
    fun onPlayerJoin(listener: (ServerPlayer) -> Unit) {
        ServerPlayerEvents.JOIN.register(listener)
    }

    @JvmStatic
    fun onServerTickEnd(listener: (MinecraftServer) -> Unit) {
        ServerTickEvents.END_SERVER_TICK.register(listener)
    }

    @JvmStatic
    fun onLevelTickEnd(listener: (ServerLevel) -> Unit) {
        ServerTickEvents.END_LEVEL_TICK.register(listener)
    }

    @JvmStatic
    fun onBlockEntityLoad(listener: (BlockEntity, ServerLevel) -> Unit) {
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register(listener)
    }

    @JvmStatic
    fun onEntityLoad(listener: (Entity, ServerLevel) -> Unit) {
        ServerEntityEvents.ENTITY_LOAD.register(listener)
    }

    @JvmStatic
    fun onUseBlock(listener: (Player, Level, InteractionHand, BlockHitResult) -> InteractionResult) {
        UseBlockCallback.EVENT.register(listener)
    }

    @JvmStatic
    fun onUseItem(listener: (Player, Level, InteractionHand) -> InteractionResult) {
        UseItemCallback.EVENT.register(listener)
    }

    @JvmStatic
    fun onUseEntity(listener: (Player, Level, InteractionHand, Entity) -> InteractionResult) {
        UseEntityCallback.EVENT.register { player, level, hand, entity, _ -> listener(player, level, hand, entity) }
    }

    @JvmStatic
    fun onRegisterCommands(listener: (CommandDispatcher<CommandSourceStack>) -> Unit) {
        CommandRegistrationCallback.EVENT.register { dispatcher, _, _ -> listener(dispatcher) }
    }
}
