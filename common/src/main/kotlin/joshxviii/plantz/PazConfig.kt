package joshxviii.plantz

import com.google.gson.GsonBuilder
import joshxviii.plantz.platform.PazPlatform
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.EntityType
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.reader
import kotlin.io.path.writer
import kotlin.math.pow

data class ServerConfig(
    var coopPlanting: Boolean = true,
    var playerCreditForPlantKills: Boolean = false,
    var seedGrowTime: Int = 12000,
    var extraGrowTimePerSun: Int = 2400,
    var zenPotTimeReduction: Double = 0.25,
    var hydrationSunReduction: Double = 0.5,
    var plantPotDamageReduction: Double = 0.5,
    var poweredUpCooldownReduction: Double = 0.2,
    var coffeeBuffDuration: Int = 48_000,
    var sunCostTamingThreshold: Int = 30,
    var plantCooldownEnabled: Boolean = false,
    var plantCooldownTime: Double = 4.0,
    var plantCooldownTimePerSun: Double = 2.5,
    var solarBatteryMax: Int = 512,
    var plantCondenserCost: Int = 32,
    var timeMachineCost: Int = 100,
    var defaultPlantEntityLimit: Int = 30,
    var customPlantEntityLimits: MutableMap<String, Int> = mutableMapOf(
        "plantz:melonpult"              to 20,
        "plantz:winter_melon"           to 20,
        "plantz:doomshroom"             to 20,
        "plantz:coffeebean"             to -1,
        "plantz:grave_buster"           to -1,
    ),
    var alloyCosts: MutableMap<String, Int> = mutableMapOf(
        "plantz:zombie_turret"          to 12,
        "plantz:zombie_drone"           to 8,
        "plantz:electro_turret"         to 10,
        "plantz:lawn_mower"             to 14,
    ),
    var sunCosts: MutableMap<String, Int> = mutableMapOf(
        "plantz:sunflower"              to 5,
        "plantz:marigold"               to 5,
        "plantz:peashooter"             to 5,
        "plantz:wallnut"                to 5,
        "plantz:explode_o_nut"          to 5,
        "plantz:chomper"                to 7,
        "plantz:cherrybomb"             to 7,
        "plantz:potatomine"             to 3,
        "plantz:repeater"               to 7,
        "plantz:ice_peashooter"         to 7,
        "plantz:fire_peashooter"        to 7,
        "plantz:electric_peashooter"    to 8,
        "plantz:cactus"                 to 6,
        "plantz:lightning_reed"         to 8,
        "plantz:cabbagepult"            to 5,
        "plantz:kernelpult"             to 6,
        "plantz:melonpult"              to 10,
        "plantz:winter_melon"           to 12,
        "plantz:bonkchoy"               to 4,
        "plantz:tanglekelp"             to 2,
        "plantz:puffshroom"             to 0,
        "plantz:scaredyshroom"          to 3,
        "plantz:fumeshroom"             to 6,
        "plantz:sunshroom"              to 6,
        "plantz:hypnoshroom"            to 7,
        "plantz:iceshroom"              to 5,
        "plantz:doomshroom"             to 14,
        "plantz:seashroom"              to 0,
        "plantz:star_fruit"             to 5,
        "plantz:coffeebean"             to 2,
        "plantz:grave_buster"           to 3,
        "plantz:pumpkin"                to 6,
        "plantz:squash"                 to 4
    ),
    var brainDropChance: Double = 0.03,
    var graveStoneActivationRange: Double = 24.0,
    var enableExperimentalFeatures: Boolean = false
)
data class ClientConfig(
    var showDebugInfo: Boolean = false,
    var splitItemTabs: Boolean = true,
    var showRaidUi: Boolean = true,
    var showSunInfo: Boolean = true,
    var raidMusicChannel: String = "MUSIC"
)

object PazConfig {

    const val SERVER_CONFIG_PATH = "plants-and-zombies/paz-server.json"
    const val CLIENT_CONFIG_PATH = "plants-and-zombies/paz-client.json"

    val GSON = GsonBuilder()
        .setPrettyPrinting()
        .disableHtmlEscaping()
        .create()

    private val serverConfigPath: Path = PazPlatform.getConfigDir().resolve(SERVER_CONFIG_PATH)
    private val clientConfigPath: Path = PazPlatform.getConfigDir().resolve(CLIENT_CONFIG_PATH)

    private val defaultServerConfig = ServerConfig()
    var server = defaultServerConfig

    private val defaultClientConfig = ClientConfig()
    var client = defaultClientConfig

    fun load() {
        if (PazPlatform.isClient()) {
            client = loadConfig(clientConfigPath, ClientConfig())
        }
        server = loadConfig(serverConfigPath, ServerConfig())
    }

    fun saveClient() = saveConfig(clientConfigPath, client)
    fun saveServer() = saveConfig(serverConfigPath, server)

    private inline fun <reified T> loadConfig(path: Path, default: T): T {
        return if (path.exists()) {
            try {
                path.reader().use { GSON.fromJson(it, T::class.java) } ?: default
            } catch (e: Exception) {
                PazMain.LOGGER.error("Failed to load config", e)
                default
            }
        } else default.also { saveConfig(path, it) }
    }

    private inline fun <reified T> saveConfig(path: Path, config: T) {
        try {
            Files.createDirectories(path.parent)
            path.writer().use { GSON.toJson(config, it) }
        } catch (exception: Exception) {
            PazMain.LOGGER.error("Failed to save plantz config.", exception)
        }
    }

    val SHOW_DEBUG_INFO: Boolean
        get() = client.showDebugInfo

    val SPLIT_ITEM_TABS: Boolean
        get() = client.splitItemTabs

    val SHOW_RAID_UI: Boolean
        get() = client.showRaidUi

    val SHOW_SUN_INFO: Boolean
        get() = client.showSunInfo

    val RAID_MUSIC_CHANNEL: String
        get() = client.raidMusicChannel


    val COFFEE_BUFF_DURATION: Int
        get() = server.coffeeBuffDuration.coerceAtLeast(0)

    val SUN_BATTERY_MAX: Int
        get() = server.solarBatteryMax.coerceAtLeast(0)

    val PLANT_CONDENSER_COST: Int
        get() = server.plantCondenserCost.coerceAtLeast(0)

    val TIME_MACHINE_COST: Int
        get() = server.timeMachineCost.coerceAtLeast(0)

    val COOP_PLANTING: Boolean
        get() = server.coopPlanting

    val PLAYER_CREDIT_FOR_PLANT_KILLS: Boolean
        get() = server.playerCreditForPlantKills

    val HYDRATION_SUN_REDUCTION: Double
        get() = 1f - server.hydrationSunReduction.coerceIn(0.0, 1.0)

    val PLANT_POT_DAMAGE_REDUCTION: Double
        get() = 1f - server.plantPotDamageReduction.coerceIn(0.0, 1.0)

    val POWERED_UP_COOLDOWN_REDUCTION: Double
        get() = 1f - server.poweredUpCooldownReduction.coerceIn(0.0, 1.0)

    val PLANT_COOLDOWN_ENABLED: Boolean
        get() = server.plantCooldownEnabled

    val BRAIN_DROP_CHANCE: Double
        get() = server.brainDropChance

    val GRAVESTONE_ACTIVATION_RANGE: Double
        get() = server.graveStoneActivationRange

    val EXPERIMENTAL_FEATURES_ENABLED: Boolean
        get() = server.enableExperimentalFeatures

    fun getGrowTime(sunCost: Int, zenBuff: Boolean): Int {
        val time = server.seedGrowTime.coerceAtLeast(0) + (sunCost * server.extraGrowTimePerSun.coerceAtLeast(0))
        return if (zenBuff) (time * (1f - server.zenPotTimeReduction.coerceIn(0.0, 1.0))).toInt() else time
    }

    fun getCooldownTime(sunCost: Int): Float {
        val time = server.plantCooldownTime + (sunCost * server.plantCooldownTimePerSun)
        return time.toFloat().coerceAtLeast(1f)
    }

    fun getSunCost(type: EntityType<*>?): Int {
        val id = type?.let { BuiltInRegistries.ENTITY_TYPE.getKey(it) }
        if (id == null) return 0
        val key = id.toString()
        val value = server.sunCosts[key]?:// config
        defaultServerConfig.sunCosts[key]?.let {// default
            putDefaultSunCost(id, it)
            it
        }
        ?: -1 // not in id list
        return value.coerceAtLeast(-1)
    }

    fun getAlloyCost(type: EntityType<*>?): Int {
        val id = type?.let { BuiltInRegistries.ENTITY_TYPE.getKey(it) }
        if (id == null) return 0
        val key = id.toString()
        val value = server.alloyCosts[key]?:// config
        defaultServerConfig.alloyCosts[key]?.let {// default
            putDefaultAlloyCost(id, it)
            it
        }
        ?: -1 // not in id list
        return value.coerceAtLeast(-1)
    }

    fun getEntityLimit(type: EntityType<*>?): Int {
        val id = type?.let { BuiltInRegistries.ENTITY_TYPE.getKey(it) }
        val default = server.defaultPlantEntityLimit
        val key = id?.toString()?: return default
        val value = server.customPlantEntityLimits[key]?: default
        return value.coerceAtLeast(-1)
    }

    fun getTameChance(type: EntityType<*>?): Double {
        return tameChanceForCost(getSunCost(type))
    }

    fun tameChanceForCost(cost: Int): Double {
        val a = server.sunCostTamingThreshold
        val sunCost = cost.coerceAtMost(a)
        val weight = 3 // higher weight = harder to tame
        return ((a - sunCost).toDouble() / (a + sunCost).toDouble()).pow(weight).coerceIn(0.02, 1.0)
    }

    fun putDefaultSunCost(entityId: Identifier, sunCost: Int) {
        server.sunCosts.putIfAbsent(entityId.toString(), sunCost.coerceAtLeast(0))
        saveServer()
    }

    fun putDefaultAlloyCost(entityId: Identifier, alloyCost: Int) {
        server.alloyCosts.putIfAbsent(entityId.toString(), alloyCost.coerceAtLeast(0))
        saveServer()
    }

    fun raidMusicChannel(): SoundSource = when (RAID_MUSIC_CHANNEL.uppercase()) {
        "AMBIENT" -> SoundSource.AMBIENT
        "UI" -> SoundSource.UI
        else -> SoundSource.MUSIC
    }
}