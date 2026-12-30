package joshxviii.plantz

import joshxviii.plantz.entity.plant.MarigoldColor
import joshxviii.plantz.item.BlueprintItem
import joshxviii.plantz.item.DoorShieldItem.Companion.stackFor
import joshxviii.plantz.item.RewardLetterItem
import joshxviii.plantz.item.SeedPacketItem
import joshxviii.plantz.item.ZombieSpawnEggs
import joshxviii.plantz.raid.CompletedWave
import joshxviii.plantz.raid.WaveType
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceKey
import net.minecraft.tags.BlockTags
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.CreativeModeTab
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level

object PazCreativeTabs {

    fun plantEntities(output: CreativeModeTab.Output) {
        // plant seed packets
        output.accept(SeedPacketItem.stackFor(PazEntities.SUNFLOWER))
        output.accept(SeedPacketItem.stackFor(PazEntities.PEA_SHOOTER))
        output.accept(SeedPacketItem.stackFor(PazEntities.WALL_NUT))
        output.accept(SeedPacketItem.stackFor(PazEntities.EXPLODE_O_NUT))
        output.accept(SeedPacketItem.stackFor(PazEntities.CHOMPER))
        output.accept(SeedPacketItem.stackFor(PazEntities.CHERRY_BOMB))
        output.accept(SeedPacketItem.stackFor(PazEntities.POTATO_MINE))
        output.accept(SeedPacketItem.stackFor(PazEntities.REPEATER))
        output.accept(SeedPacketItem.stackFor(PazEntities.ICE_PEA_SHOOTER))
        output.accept(SeedPacketItem.stackFor(PazEntities.FIRE_PEA_SHOOTER))
        output.accept(SeedPacketItem.stackFor(PazEntities.ELECTRIC_PEA_SHOOTER))
        output.accept(SeedPacketItem.stackFor(PazEntities.CACTUS))
        output.accept(SeedPacketItem.stackFor(PazEntities.LIGHTNING_REED))
        output.accept(SeedPacketItem.stackFor(PazEntities.CABBAGE_PULT))
        output.accept(SeedPacketItem.stackFor(PazEntities.KERNEL_PULT))
        output.accept(SeedPacketItem.stackFor(PazEntities.MELON_PULT))
        output.accept(SeedPacketItem.stackFor(PazEntities.WINTER_MELON))
        output.accept(SeedPacketItem.stackFor(PazEntities.BONK_CHOY))
        output.accept(SeedPacketItem.stackFor(PazEntities.TANGLE_KELP))
        output.accept(SeedPacketItem.stackFor(PazEntities.SUN_SHROOM))
        output.accept(SeedPacketItem.stackFor(PazEntities.PUFF_SHROOM))
        output.accept(SeedPacketItem.stackFor(PazEntities.FUME_SHROOM))
        output.accept(SeedPacketItem.stackFor(PazEntities.SCAREDY_SHROOM))
        output.accept(SeedPacketItem.stackFor(PazEntities.HYPNOSHROOM))
        output.accept(SeedPacketItem.stackFor(PazEntities.ICE_SHROOM))
        output.accept(SeedPacketItem.stackFor(PazEntities.DOOM_SHROOM))
        output.accept(SeedPacketItem.stackFor(PazEntities.SEA_SHROOM))
        output.accept(SeedPacketItem.stackFor(PazEntities.STAR_FRUIT))
        output.accept(SeedPacketItem.stackFor(PazEntities.COFFEE_BEAN))
        output.accept(SeedPacketItem.stackFor(PazEntities.GRAVE_BUSTER))
        output.accept(SeedPacketItem.stackFor(PazEntities.PUMPKIN))
        output.accept(SeedPacketItem.stackFor(PazEntities.SQUASH))
        output.accept(SeedPacketItem.stackFor(PazEntities.MARIGOLD))
        if (PazConfig.SPLIT_ITEM_TABS) customSpawnItems(output, MarigoldColor.seedPackets())
        if (PazConfig.EXPERIMENTAL_FEATURES_ENABLED) {
            output.accept(SeedPacketItem.stackFor(PazEntities.CITRON))
            output.accept(SeedPacketItem.stackFor(PazEntities.ROYAL_SUNFLOWER))
        }
    }

    private fun customSpawnItems(output: CreativeModeTab.Output, stacks: List<ItemStack>) {
        stacks.forEach { output.accept(it) }
    }

    fun zombieEntities(output: CreativeModeTab.Output) {
        // zombie spawn eggs
        output.accept(PazItems.BROWN_COAT_SPAWN_EGG)
        if (PazConfig.SPLIT_ITEM_TABS) customSpawnItems(output, ZombieSpawnEggs.brownCoat())
        output.accept(PazItems.NEWSPAPER_ZOMBIE_SPAWN_EGG)
        output.accept(PazItems.DIGGER_ZOMBIE_SPAWN_EGG)
        if (PazConfig.SPLIT_ITEM_TABS) customSpawnItems(output, ZombieSpawnEggs.diggerZombie())
        output.accept(PazItems.ENGINEER_ZOMBIE_SPAWN_EGG)
        output.accept(PazItems.BACKUP_DANCER_SPAWN_EGG)
        output.accept(PazItems.DISCO_ZOMBIE_SPAWN_EGG)
        output.accept(PazItems.ALL_STAR_SPAWN_EGG)
        if (PazConfig.SPLIT_ITEM_TABS) customSpawnItems(output, ZombieSpawnEggs.allStar())
        output.accept(PazItems.GRAVE_DIGGER_SPAWN_EGG)
        output.accept(PazItems.ZOMBIE_YETI_SPAWN_EGG)
        output.accept(PazItems.IMP_SPAWN_EGG)
        if (PazConfig.SPLIT_ITEM_TABS) customSpawnItems(output, ZombieSpawnEggs.imp())
        if (PazConfig.EXPERIMENTAL_FEATURES_ENABLED) output.accept(PazItems.RA_ZOMBIE_SPAWN_EGG)
        output.accept(PazItems.SOLDIER_ZOMBIE_SPAWN_EGG)
        output.accept(PazItems.ROBO_ZOMBIE_SPAWN_EGG)
        if (PazConfig.SPLIT_ITEM_TABS) customSpawnItems(output, ZombieSpawnEggs.roboZombie())
        output.accept(PazItems.PIRATE_CAPTAIN_SPAWN_EGG)
        if (PazConfig.SPLIT_ITEM_TABS) output.accept(PazItems.PIRATE_CAPTAIN_GHOST_SPAWN_EGG)
        output.accept(PazItems.SUPER_BRAINZ_SPAWN_EGG)
        if (PazConfig.SPLIT_ITEM_TABS) customSpawnItems(output, ZombieSpawnEggs.superBrainz())
        output.accept(PazItems.BARON_VON_BATS_SPAWN_EGG)
        output.accept(PazItems.ELECTRIC_SLIDE_SPAWN_EGG)
        if (PazConfig.SPLIT_ITEM_TABS) customSpawnItems(output, ZombieSpawnEggs.electricSlide())
        output.accept(PazItems.GARGANTUAR_SPAWN_EGG)
        if (PazConfig.SPLIT_ITEM_TABS) customSpawnItems(output, ZombieSpawnEggs.gargantuar())
        output.accept(PazItems.ZOMBAT_SPAWN_EGG)

        // Robots
        if (PazConfig.SPLIT_ITEM_TABS) {
            if (PazConfig.EXPERIMENTAL_FEATURES_ENABLED) output.accept(PazItems.ZOMBIE_GOAT_SPAWN_EGG)
            output.accept(PazItems.ZOMBIE_TURRET_SPAWN_EGG)
            output.accept(PazItems.ZOMBIE_DRONE_SPAWN_EGG)
            output.accept(PazItems.ELECTRO_TURRET_SPAWN_EGG)
        }
    }

    fun miscItems(output: CreativeModeTab.Output) {
        // items
        output.accept(PazItems.SUN)
        output.accept(PazItems.BRAIN)
        output.accept(PazItems.SUN_BOTTLE)
        output.accept(PazItems.WATERING_CAN)
        output.accept(PazItems.GARDENING_GLOVE)
        output.accept(PazBlocks.PLANT_POT)
        output.accept(PazBlocks.ZEN_PLANT_POT)
        output.accept(PazItems.PLANT_POT_MINECART)
        output.accept(PazItems.PLANT_POT_HELMET)
        output.accept(PazItems.DUCKY_TUBE)
        output.accept(PazItems.COFFIN)
        output.accept(PazBlocks.CONE)
        output.accept(PazItems.NEWSPAPER)
        output.accept(PazItems.FOOTBALL_HELMET)
        output.accept(PazItems.PARTY_HAT)
        output.accept(PazItems.DYE_BLASTER)
        output.accept(PazItems.ROLLER_SKATES)
        if (PazConfig.EXPERIMENTAL_FEATURES_ENABLED) output.accept(PazItems.SUN_STAFF)
        output.accept(PazItems.BARON_STAFF)
        if (PazConfig.SPLIT_ITEM_TABS) BuiltInRegistries.BLOCK.forEach { if (it.defaultBlockState().`is`(BlockTags.DOORS)) output.accept(stackFor(it)) }
        else output.accept(PazItems.DOOR_SHIELD)
        output.accept(PazBlocks.BRAINZ_FLAG_BLOCK)
        output.accept(PazBlocks.PLANTZ_FLAG_BLOCK)
        output.accept(PazItems.TACO)
        output.accept(PazItems.ZOMBURGER)
        output.accept(PazItems.ALMANAC)
        output.accept(PazItems.LETTER)
        if (PazConfig.SPLIT_ITEM_TABS) {
            output.accept(RewardLetterItem.create(CompletedWave(WaveType.BUCKET_BRIGADE)))
            output.accept(RewardLetterItem.create(CompletedWave(WaveType.HALFTIME_SHOWDOWN)))
            output.accept(RewardLetterItem.create(CompletedWave(WaveType.DISCO_PARTY)))
            output.accept(RewardLetterItem.create(CompletedWave(WaveType.WINTER_WONDERLAND)))
            output.accept(RewardLetterItem.create(CompletedWave(WaveType.PIRATE_INVASION)))
            output.accept(RewardLetterItem.create(CompletedWave(WaveType.ROBO_ARMY)))
            output.accept(RewardLetterItem.create(CompletedWave(WaveType.LEAGUE_OF_AWESOME)))
            output.accept(RewardLetterItem.create(CompletedWave(WaveType.ZOMBOWEEN)))
        }

        // music
        output.accept(PazItems.MUSIC_DISC_GRASSY_GROOVE)

        // balloons
        PazItems.balloonByColor.forEach { output.accept(it.value) }

        // mailboxes
        PazBlocks.mailboxByColor.forEach { output.accept(it.value) }
        output.accept(PazBlocks.MAIL_COLLECTION_BOX)

        // blocks
        if (PazConfig.EXPERIMENTAL_FEATURES_ENABLED) output.accept(PazItems.BRAINZIUM)
        output.accept(PazItems.BRAINZ_ALLOY)
        output.accept(PazBlocks.BRAINZ_ALLOY_BLOCK)
        output.accept(PazBlocks.BRAINZ_ALLOY_STAIRS)
        output.accept(PazBlocks.BRAINZ_ALLOY_SLAB)
        output.accept(PazBlocks.TREADED_BRAINZ_ALLOY_BLOCK)
        output.accept(PazBlocks.REINFORCED_BRAINZ_ALLOY_BLOCK)
        output.accept(PazBlocks.BRAINZ_ALLOY_FENCE)
        output.accept(PazBlocks.BRAINZ_ALLOY_DOOR)
        output.accept(PazBlocks.BRAINZ_ALLOY_TRAPDOOR)
        output.accept(PazItems.SUN_BATTERY)
        if (PazConfig.EXPERIMENTAL_FEATURES_ENABLED) {
            output.accept(PazBlocks.SOLAR_TUBE)
            output.accept(PazBlocks.SOLAR_CONVERTER)
            output.accept(PazBlocks.SOLAR_MONITOR)
            output.accept(PazBlocks.PLANT_CONDENSER_BLOCK)
            output.accept(PazBlocks.TIME_MACHINE)
        }
        output.accept(PazBlocks.GRAVESTONE)
        output.accept(PazBlocks.BLUE_GARDEN_GNOME)
        output.accept(PazBlocks.GREEN_GARDEN_GNOME)
        output.accept(PazBlocks.RED_GARDEN_GNOME)
        output.accept(PazBlocks.YELLOW_GARDEN_GNOME)
        output.accept(PazBlocks.GOLDEN_GARDEN_GNOME)
        output.accept(PazBlocks.LAWN_FLAMINGO)

        // gnome
        if (PazConfig.SPLIT_ITEM_TABS && PazConfig.EXPERIMENTAL_FEATURES_ENABLED) output.accept(PazItems.GNOME_SPAWN_EGG)

        // blueprints
        if (PazConfig.SPLIT_ITEM_TABS && PazConfig.EXPERIMENTAL_FEATURES_ENABLED) {
            output.accept(BlueprintItem.stackFor(PazEntities.ZOMBIE_TURRET))
            output.accept(BlueprintItem.stackFor(PazEntities.ELECTRO_TURRET))
            output.accept(BlueprintItem.stackFor(PazEntities.ZOMBIE_DRONE))
            output.accept(BlueprintItem.stackFor(PazEntities.LAWN_MOWER))
        }
    }

    private val PAZ_TAB_KEY: ResourceKey<CreativeModeTab> = ResourceKey.create(Registries.CREATIVE_MODE_TAB, pazResource("plantz_tab"))
    private val PLANT_TAB_KEY: ResourceKey<CreativeModeTab> = ResourceKey.create(Registries.CREATIVE_MODE_TAB, pazResource("seed_packet_tab"))
    private val ZOMBIE_TAB_KEY: ResourceKey<CreativeModeTab> = ResourceKey.create(Registries.CREATIVE_MODE_TAB, pazResource("zombie_tab"))

    val PAZ_TAB: CreativeModeTab = Registry.register(
        BuiltInRegistries.CREATIVE_MODE_TAB, PAZ_TAB_KEY,
        CreativeModeTab.builder(CreativeModeTab.Row.BOTTOM, 0)
            .title(Component.translatable("itemGroup.plantz.item_tab"))
            .icon { ItemStack(PazItems.SUN) }
            .displayItems { parameters, output ->
                if (!PazConfig.SPLIT_ITEM_TABS) {
                    plantEntities(output)
                    zombieEntities(output)
                }
                miscItems(output)
            }.build()
    )
    val PLANT_TAB: CreativeModeTab = Registry.register(
        BuiltInRegistries.CREATIVE_MODE_TAB, PLANT_TAB_KEY,
        CreativeModeTab.builder(CreativeModeTab.Row.BOTTOM, 1)
            .title(Component.translatable("itemGroup.plantz.seed_packet_tab"))
            .icon { SeedPacketItem.stackFor(PazEntities.SUNFLOWER) }
            .displayItems { parameters, output ->
                if (PazConfig.SPLIT_ITEM_TABS) plantEntities(output)
            }.build()
    )
    val ZOMBIE_TAB: CreativeModeTab = Registry.register(
        BuiltInRegistries.CREATIVE_MODE_TAB, ZOMBIE_TAB_KEY,
        CreativeModeTab.builder(CreativeModeTab.Row.BOTTOM, 2)
            .title(Component.translatable("itemGroup.plantz.zombie_tab"))
            .icon { ItemStack(PazItems.BROWN_COAT_SPAWN_EGG) }
            .displayItems { parameters, output ->
                if (PazConfig.SPLIT_ITEM_TABS) zombieEntities(output)
            }.build()
    )

    fun rebuildTabs(level: Level?, player: Player?) {
        if (level == null || player == null) return
        val parameters = CreativeModeTab.ItemDisplayParameters(
            level.enabledFeatures(),
            player.canUseGameMasterBlocks(),
            level.registryAccess()
        )
        listOf(PAZ_TAB, PLANT_TAB, ZOMBIE_TAB).forEach { it.buildContents(parameters) }
    }

    fun initialize() {}
}
