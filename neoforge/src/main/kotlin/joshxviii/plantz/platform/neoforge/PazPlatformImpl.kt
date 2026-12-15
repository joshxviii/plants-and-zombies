package joshxviii.plantz.platform.neoforge

import com.mojang.brigadier.CommandDispatcher
import com.mojang.serialization.Codec
import joshxviii.plantz.neoforge.PazBiomeModifier
import joshxviii.plantz.neoforge.PazNeoForge
import joshxviii.plantz.platform.PazAttachmentType
import joshxviii.plantz.platform.PazMenuProvider
import joshxviii.plantz.platform.PazSyncedAttachment
import net.minecraft.commands.CommandSourceStack
import net.minecraft.core.HolderGetter
import net.minecraft.core.Registry
import net.minecraft.core.component.DataComponentGetter
import net.minecraft.core.component.DataComponentMap
import net.minecraft.core.component.DataComponentType
import net.minecraft.core.registries.BuiltInRegistries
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
import net.neoforged.fml.loading.LoadingModList
import net.neoforged.fml.loading.FMLEnvironment
import net.neoforged.fml.loading.FMLPaths
import net.neoforged.neoforge.attachment.AttachmentType
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension
import net.neoforged.neoforge.common.tooltip.TooltipAppender
import net.neoforged.neoforge.event.LootTableLoadEvent
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent
import net.neoforged.neoforge.event.RegisterCommandsEvent
import net.neoforged.neoforge.event.RegisterTooltipAppendersEvent
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent
import net.neoforged.neoforge.event.entity.player.PlayerEvent
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent
import net.neoforged.neoforge.event.server.ServerStartingEvent
import net.neoforged.neoforge.event.tick.LevelTickEvent
import net.neoforged.neoforge.event.tick.ServerTickEvent
import net.neoforged.neoforge.network.PacketDistributor
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent
import net.neoforged.neoforge.registries.NeoForgeRegistries
import net.neoforged.neoforge.registries.NewDatapackRegistryEvent
import java.nio.file.Path
import java.util.function.Supplier

object PazPlatformImpl {
    private const val NETWORK_VERSION = "1"
    private val blockEntityLoadListeners = mutableListOf<(BlockEntity, ServerLevel) -> Unit>()

    @JvmStatic
    fun fireBlockEntityLoad(blockEntity: BlockEntity, level: ServerLevel) {
        blockEntityLoadListeners.forEach { it(blockEntity, level) }
    }

    @JvmStatic
    fun isModLoaded(modId: String): Boolean = LoadingModList.get().getModFileById(modId) != null

    @JvmStatic
    fun isClient(): Boolean = FMLEnvironment.getDist().isClient

    @JvmStatic
    fun getConfigDir(): Path = FMLPaths.CONFIGDIR.get()

    @JvmStatic
    fun <T : Any> registerDynamicRegistry(key: ResourceKey<Registry<T>>, codec: Codec<T>, synced: Boolean) {
        PazNeoForge.MOD_BUS.addListener { event: NewDatapackRegistryEvent ->
            if (synced) event.worldRegistry(key, codec, codec) else event.worldRegistry(key, codec)
        }
    }

    @JvmStatic
    fun registerEntityDataSerializer(id: Identifier, serializer: EntityDataSerializer<*>) {
        Registry.register(NeoForgeRegistries.ENTITY_DATA_SERIALIZERS, id, serializer)
    }

    @JvmStatic
    fun <T : LivingEntity> registerEntityAttributes(type: EntityType<T>, attributes: AttributeSupplier.Builder) {
        PazNeoForge.MOD_BUS.addListener { event: EntityAttributeCreationEvent -> event.put(type, attributes.build()) }
    }

    @JvmStatic
    fun <T : Mob> registerSpawnPlacement(type: EntityType<T>, placementType: SpawnPlacementType, heightmap: Heightmap.Types, predicate: SpawnPlacements.SpawnPredicate<T>) {
        PazNeoForge.MOD_BUS.addListener { event: RegisterSpawnPlacementsEvent ->
            event.register(type, placementType, heightmap, predicate, RegisterSpawnPlacementsEvent.Operation.REPLACE)
        }
    }

    @JvmStatic
    fun <T : Mob> addBiomeSpawn(biomeTag: TagKey<Biome>, category: MobCategory, type: EntityType<T>, weight: Int, minGroupSize: Int, maxGroupSize: Int) {
        PazBiomeModifier.SPAWNS += PazBiomeModifier.BiomeSpawn(biomeTag, category, type, weight, minGroupSize, maxGroupSize)
    }

    @JvmStatic
    fun registerPoiType(key: ResourceKey<PoiType>, states: Set<BlockState>, maxTickets: Int, validRange: Int) {
        Registry.register(BuiltInRegistries.POINT_OF_INTEREST_TYPE, key, PoiType(states, maxTickets, validRange))
    }

    @JvmStatic
    fun <T : Any> registerAttachment(id: Identifier): PazAttachmentType<T> {
        val type = AttachmentType.builder(Supplier<T> { throw IllegalStateException("No default value for attachment $id") }).build()
        Registry.register(NeoForgeRegistries.ATTACHMENT_TYPES, id, type)
        return object : PazAttachmentType<T> {
            override fun get(entity: Entity): T? = entity.getExistingDataOrNull(type)
            override fun set(entity: Entity, value: T?) {
                if (value == null) entity.removeData(type) else entity.setData(type, value)
            }
        }
    }

    @JvmStatic
    fun <T : Any> registerSyncedAttachment(id: Identifier, default: () -> T, codec: StreamCodec<in RegistryFriendlyByteBuf, T>): PazSyncedAttachment<T> {
        val type = AttachmentType.builder(Supplier<T> { default() })
            .sync({ _, player -> java.util.Objects.nonNull(player.connection) }, codec)
            .build()
        Registry.register(NeoForgeRegistries.ATTACHMENT_TYPES, id, type)
        return object : PazSyncedAttachment<T> {
            override fun get(entity: Entity): T = entity.getData(type)
            override fun set(entity: Entity, value: T) { entity.setData(type, value) }
        }
    }

    @JvmStatic
    fun <T : TooltipProvider> registerComponentTooltip(type: DataComponentType<T>, first: Boolean) {
        PazNeoForge.MOD_BUS.addListener { event: RegisterTooltipAppendersEvent ->
            val appender = TooltipAppender.createComponentAppender(type)
            if (first) event.registerComponentAppenderBeforeAll(type, appender) else event.registerComponentAppenderAfterAll(type, appender)
        }
    }

    @JvmStatic
    fun modifyDefaultComponents(predicate: (Item) -> Boolean, modifier: (DataComponentMap.Builder, DataComponentGetter) -> Unit) {
        PazNeoForge.MOD_BUS.addListener { event: ModifyDefaultComponentsEvent ->
            event.modifyMatching({ item, _ -> predicate(item) }) { builder, _, _ -> modifier(builder, builder) }
        }
    }

    @JvmStatic
    fun modifyLootTables(listener: (Identifier, HolderGetter.Provider, (LootPool.Builder) -> Unit) -> Unit) {
        NeoForge.EVENT_BUS.addListener { event: LootTableLoadEvent ->
            listener(event.name, event.registries) { event.table.addPool(it.build()) }
        }
    }

    @JvmStatic
    fun <M : AbstractContainerMenu, D : Any> createMenuType(factory: (Int, Inventory, D) -> M, codec: StreamCodec<in RegistryFriendlyByteBuf, D>): MenuType<M> =
        IMenuTypeExtension.create { containerId, inventory, buf -> factory(containerId, inventory, codec.decode(buf)) }

    @JvmStatic
    fun <D : Any> openMenu(player: ServerPlayer, provider: PazMenuProvider<D>, codec: StreamCodec<in RegistryFriendlyByteBuf, D>) {
        player.openMenu(provider) { buf -> codec.encode(buf, provider.getScreenOpeningData(player)) }
    }

    @JvmStatic
    fun <T : CustomPacketPayload> registerServerboundPayload(type: CustomPacketPayload.Type<T>, codec: StreamCodec<in RegistryFriendlyByteBuf, T>, handler: (T, ServerPlayer) -> Unit) {
        PazNeoForge.MOD_BUS.addListener { event: RegisterPayloadHandlersEvent ->
            event.registrar(NETWORK_VERSION).playToServer(type, codec) { payload, context -> handler(payload, context.player() as ServerPlayer) }
        }
    }

    @JvmStatic
    fun <T : CustomPacketPayload> registerClientboundPayload(type: CustomPacketPayload.Type<T>, codec: StreamCodec<in RegistryFriendlyByteBuf, T>) {
        PazNeoForge.MOD_BUS.addListener { event: RegisterPayloadHandlersEvent ->
            event.registrar(NETWORK_VERSION).playToClient(type, codec)
        }
    }

    @JvmStatic
    fun sendToPlayer(player: ServerPlayer, payload: CustomPacketPayload) {
        PacketDistributor.sendToPlayer(player, payload)
    }

    @JvmStatic
    fun onServerStarting(listener: (MinecraftServer) -> Unit) {
        NeoForge.EVENT_BUS.addListener { event: ServerStartingEvent -> listener(event.server) }
    }

    @JvmStatic
    fun onPlayerJoin(listener: (ServerPlayer) -> Unit) {
        NeoForge.EVENT_BUS.addListener { event: PlayerEvent.PlayerLoggedInEvent -> (event.entity as? ServerPlayer)?.let(listener) }
    }

    @JvmStatic
    fun onServerTickEnd(listener: (MinecraftServer) -> Unit) {
        NeoForge.EVENT_BUS.addListener { event: ServerTickEvent.Post -> listener(event.server) }
    }

    @JvmStatic
    fun onLevelTickEnd(listener: (ServerLevel) -> Unit) {
        NeoForge.EVENT_BUS.addListener { event: LevelTickEvent.Post -> (event.level as? ServerLevel)?.let(listener) }
    }

    @JvmStatic
    fun onBlockEntityLoad(listener: (BlockEntity, ServerLevel) -> Unit) {
        blockEntityLoadListeners += listener
    }

    @JvmStatic
    fun onEntityLoad(listener: (Entity, ServerLevel) -> Unit) {
        NeoForge.EVENT_BUS.addListener { event: EntityJoinLevelEvent -> (event.level as? ServerLevel)?.let { listener(event.entity, it) } }
    }

    @JvmStatic
    fun onUseBlock(listener: (Player, Level, InteractionHand, BlockHitResult) -> InteractionResult) {
        NeoForge.EVENT_BUS.addListener { event: PlayerInteractEvent.RightClickBlock ->
            val result = listener(event.entity, event.level, event.hand, event.hitVec)
            if (result != InteractionResult.PASS) {
                event.isCanceled = true
                event.cancellationResult = result
            }
        }
    }

    @JvmStatic
    fun onUseItem(listener: (Player, Level, InteractionHand) -> InteractionResult) {
        NeoForge.EVENT_BUS.addListener { event: PlayerInteractEvent.RightClickItem ->
            val result = listener(event.entity, event.level, event.hand)
            if (result != InteractionResult.PASS) {
                event.isCanceled = true
                event.cancellationResult = result
            }
        }
    }

    @JvmStatic
    fun onUseEntity(listener: (Player, Level, InteractionHand, Entity) -> InteractionResult) {
        NeoForge.EVENT_BUS.addListener { event: PlayerInteractEvent.EntityInteract ->
            val result = listener(event.entity, event.level, event.hand, event.target)
            if (result != InteractionResult.PASS) {
                event.isCanceled = true
                event.cancellationResult = result
            }
        }
    }

    @JvmStatic
    fun onRegisterCommands(listener: (CommandDispatcher<CommandSourceStack>) -> Unit) {
        NeoForge.EVENT_BUS.addListener { event: RegisterCommandsEvent -> listener(event.dispatcher) }
    }
}
