package joshxviii.plantz.info

import joshxviii.plantz.PazBlocks
import joshxviii.plantz.PazConfig
import joshxviii.plantz.PazEntities
import joshxviii.plantz.PazItems
import joshxviii.plantz.api.TimeMachineManager
import joshxviii.plantz.block.SolarTubeBlock
import joshxviii.plantz.block.entity.FlagBlockEntity
import joshxviii.plantz.block.entity.PlantCondenserBlockEntity
import joshxviii.plantz.entity.plant.Plant
import joshxviii.plantz.entity.plant.PlantAffinity
import joshxviii.plantz.entity.plant.PlantTier
import joshxviii.plantz.entity.zombie.PazZombie
import joshxviii.plantz.client.gui.bold
import joshxviii.plantz.item.RewardLetterItem
import joshxviii.plantz.item.SeedPacketItem
import joshxviii.plantz.pazResource
import joshxviii.plantz.percentFormat
import joshxviii.plantz.raid.CompletedWave
import joshxviii.plantz.raid.WaveType
import joshxviii.plantz.raid.ZombieRaid
import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.world.entity.EntityType
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.alchemy.PotionContents
import net.minecraft.world.item.alchemy.Potions
import net.minecraft.world.level.block.Block
import kotlin.math.roundToInt

sealed interface InfoIcon {
    val label: Component?

    class OfItem(val stack: ItemStack, override val label: Component? = null) : InfoIcon
    class OfTexture(val texture: Identifier, val width: Int, val height: Int, override val label: Component? = null) : InfoIcon
}

sealed interface InfoBlock {
    class Heading(val text: Component) : InfoBlock
    class Paragraph(val text: Component) : InfoBlock
    class Bullet(val icon: InfoIcon?, val text: Component, val prefix: String? = null) : InfoBlock
    class Tip(val text: Component) : InfoBlock
    class Recipe(val inputs: List<ItemStack>, val output: ItemStack) : InfoBlock
    class Icons(val icons: List<InfoIcon>) : InfoBlock
    class Rows(val rows: List<Row>) : InfoBlock
    class Flow(val from: InfoIcon, val to: InfoIcon, val note: Component, val condition: Component?) : InfoBlock
    object Gap : InfoBlock

    class Row(val icon: InfoIcon?, val left: Component, val right: Component, val stacked: Boolean = false)
}

class InfoSection(
    val id: String,
    val unlock: Identifier?,
    private val titleKey: String?,
    private val build: InfoScope.() -> Unit,
    private val entryId: String,
) {
    val title: Component? get() = titleKey?.let { Component.translatable("almanac.plantz.info.$entryId.$it") }

    fun blocks(): List<InfoBlock> = InfoScope(entryId).apply(build).blocks
}

class InfoEntry(
    val id: String,
    val group: String,
    val unlock: Identifier?,
    private val iconFactory: () -> InfoIcon,
    val sections: List<InfoSection>,
) {
    val icon: InfoIcon by lazy(iconFactory)
    val title: Component get() = Component.translatable("almanac.plantz.info.$id.title")
    val summary: Component get() = Component.translatable("almanac.plantz.info.$id.summary")
    val groupTitle: Component get() = Component.translatable("almanac.plantz.info.group.$group")
}

class InfoScope(private val entryId: String) {
    internal val blocks = ArrayList<InfoBlock>()

    fun label(key: String, vararg args: Any): Component = Component.translatable("almanac.plantz.info.$entryId.$key", *args)

    fun heading(key: String) { blocks += InfoBlock.Heading(label(key)) }
    fun text(key: String, vararg args: Any) { blocks += InfoBlock.Paragraph(label(key, *args)) }
    fun bullet(icon: InfoIcon, key: String, vararg args: Any) { blocks += InfoBlock.Bullet(icon, label(key, *args)) }
    fun step(number: Int, key: String, vararg args: Any) {
        blocks += InfoBlock.Bullet(null, label(key, *args), "$number.")
    }
    fun tip(key: String, vararg args: Any) { blocks += InfoBlock.Tip(label(key, *args)) }
    fun recipe(id: String) { RecipeReader.read(id).let { blocks += InfoBlock.Recipe(it.inputs, it.output) } }
    fun icons(vararg icons: InfoIcon) { blocks += InfoBlock.Icons(icons.toList()) }
    fun rows(vararg rows: InfoBlock.Row) { blocks += InfoBlock.Rows(rows.toList()) }
    fun flow(from: InfoIcon, to: InfoIcon, note: String, condition: String? = null) {
        blocks += InfoBlock.Flow(from, to, Component.literal(note), condition?.let { label(it) })
    }
    fun gap() { blocks += InfoBlock.Gap }
}

private class EntryBuilder(private val id: String) {
    val sections = ArrayList<InfoSection>()

    fun section(sectionId: String, unlock: String? = null, title: String? = null, build: InfoScope.() -> Unit) {
        sections += InfoSection(sectionId, unlock?.let(::pazResource), title, build, id)
    }
}

object AlmanacInfo {
    const val MAX_ENTRIES = 16
    const val MAX_GATES = 30

    val entries: List<InfoEntry> by lazy {
        listOf(
            entry("almanac", "basics", { item(PazItems.ALMANAC) }) {
                section("guide") {
                    heading("seed_packets")
                    bullet(texture("tab_icon_plant", 14, 13), "seed_packets.about")
                    bullet(texture("details_button", 12, 10), "seed_packets.details")
                    heading("info")
                    bullet(texture("tab_icon_info", 14, 13), "info.about")
                    bullet(texture("info_lock", 11, 10), "info.locked")
                }
            },
            entry("wild", "plants", { seed(PazEntities.PEA_SHOOTER) }) {
                section("spawn") {
                    heading("spawn")
                    bullet(seed(PazEntities.SUNFLOWER), "biomes")
                }
                section("taming") {
                    heading("taming")
                    text("taming_how")
                    text("taming_cost")
                    rows(
                        *listOf(0, 5, 10, 15).map { cost ->
                            InfoBlock.Row(
                                item(PazItems.SUN),
                                label("sun_cost", cost),
                                Component.literal(percent(PazConfig.tameChanceForCost(cost))),
                            )
                        }.toTypedArray()
                    )
                    tip("taming_after")
                }
            },
            entry("planting", "plants", { item(PazBlocks.PLANT_POT) }) {
                section("ground") {
                    heading("ground")
                    text("ground_how")
                    bullet(item(Items.GRASS_BLOCK), "ground_soil")
                    bullet(seed(PazEntities.WALL_NUT), "ground_any")
                    bullet(seed(PazEntities.CACTUS), "ground_sand")
                    bullet(seed(PazEntities.TANGLE_KELP), "ground_water")
                }
                section("pot") {
                    heading("pot")
                    bullet(item(PazBlocks.PLANT_POT), "pot_how", percent(PazConfig.server.plantPotDamageReduction))
                    recipe("plant_pot")
                }
            },
            entry("growing", "plants", { item(PazBlocks.ZEN_PLANT_POT) }) {
                section("steps") {
                    heading("steps")
                    text("steps_intro")
                    step(1, "step_1")
                    step(2, "step_2")
                    step(3, "step_3")
                    step(4, "step_4")
                    tip("busy")
                }
                section("water") {
                    heading("water")
                    text("water_intro")
                    text("water_light")
                    bullet(waterBottle(), "water_light_example")
                    text("water_strong")
                    bullet(item(Items.WATER_BUCKET), "water_strong_example")
                    gap()
                    bullet(item(PazItems.WATERING_CAN), "water_can")
                }
                section("pot") {
                    heading("pot")
                    recipe("zen_plant_pot")
                    text("pot_bonus", percent(PazConfig.server.zenPotTimeReduction))
                }
                section("rewards") {
                    heading("rewards")
                    bullet(seed(PazEntities.SUNFLOWER), "reward_seed")
                    bullet(seed(PazEntities.MARIGOLD), "reward_marigold")
                }
                section("mutations", unlock = "grow_plant_seeds", title = "mutations") {
                    heading("mutations")
                    text("mutations_intro")
                }
                section("zen_tiers", unlock = "level_up", title = "zen_tiers") {
                    heading("zen_tiers")
                    text("zen_tiers_intro")
                    icons(tierSeed(PlantTier.TIER_3), tierSeed(PlantTier.TIER_2), tierSeed(PlantTier.TIER_1))
                    text("zen_tiers_example_1", PlantTier.TIER_3.shortName.bold(), PlantTier.TIER_2.shortName.bold(), PlantTier.TIER_1.shortName.bold())
                    text("zen_tiers_example_2", PlantTier.TIER_2.shortName.bold(), PlantTier.TIER_1.shortName.bold(), PlantTier.TIER_1.shortName.bold())
                    tip("zen_tiers_mutations")
                }
            },
            entry("tiers", "plants", { seed(PazEntities.WINTER_MELON, PlantTier.TIER_3) }, unlock = "level_up") {
                section("tiers") {
                    heading("tiers")
                    text("tiers_intro")
                    icons(*PlantTier.entries.map { tierSeed(it) }.toTypedArray())
                    bullet(item(PazBlocks.ZEN_PLANT_POT), "tiers_zen")
                    bullet(item(PazBlocks.PLANTZ_FLAG_BLOCK), "tiers_raid")
                }
                section("affinity") {
                    heading("affinity")
                    text("affinity_intro")
                    PlantAffinity.Stat.entries.forEach { stat ->
                        bullet(texture("info_icon_${stat.key}", 10, 10), "stat_${stat.key}")
                    }
                }
                section("read") {
                    heading("read")
                    text("read_math")
                    text("read_how")
                }
            },
            entry("zombies", "zombies", { texture("tab_icon_zombie", 14, 13) }) {
                section("spawn") {
                    heading("spawn")
                    bullet(item(Items.ZOMBIE_HEAD), "dark")
                    bullet(item(PazBlocks.GRAVESTONE), "gravestone")
                }
                section("loot", unlock = "obtain_brain", title = "loot") {
                    heading("loot")
                    bullet(item(PazItems.BRAIN), "brains", PazConfig.BRAIN_DROP_CHANCE.percentFormat())
                    bullet(seed(PazEntities.SUNFLOWER), "seeds")
                    text("special_items")
                    icons(item(PazItems.DUCKY_TUBE), item(PazItems.FOOTBALL_HELMET), item(PazItems.DYE_BLASTER))
                }
            },
            entry("raids", "zombies", { item(PazBlocks.PLANTZ_FLAG_BLOCK) }) {
                section("find") {
                    heading("find")
                    bullet(item(PazBlocks.BRAINZ_FLAG_BLOCK), "find_where")
                    bullet(item(PazBlocks.PLANTZ_FLAG_BLOCK), "find_craft")
                    recipe("plantz_flag")
                }
                section("start", unlock = "craft_plant_flag", title = "start") {
                    heading("start")
                    step(1, "start_place")
                    step(2, "start_omen", FlagBlockEntity.MAX_FLAG_OMEN_DISTANCE.roundToInt())
                    step(3, "start_wait")
                    tip("start_bottle")
                }
            },
            entry("difficulty", "zombies", { item(Items.OMINOUS_BOTTLE) }) {
                section("count", unlock = "craft_plant_flag", title = "count") {
                    heading("count")
                    text("count_intro")
                    text("count_max", ZombieRaid.MAXIMUM_WAVE_COUNT)
                    tip("count_extend")
                    tip("count_credits")
                }
                section("boss", unlock = "win_zombie_raid", title = "boss") {
                    heading("boss")
                    bullet(texture("boss_chance", 12, 12, "raid"), "boss_chance")
                    tip("boss_time")
                }
                section("special", unlock = "taco_time", title = "special") {
                    heading("special")
                    text("special_intro")
                    rows(
                        *WaveType.entries.filter { it != WaveType.DEFAULT && it != WaveType.ZOMBOSS }
                            .map { wave(it) }.toTypedArray()
                    )
                }
            },
            entry("inraid", "zombies", { item(Items.SHIELD) }) {
                section("during", unlock = "craft_plant_flag", title = "during") {
                    heading("during")
                    bullet(item(Items.ZOMBIE_HEAD), "waves", minutes(ZombieRaid.WAVE_DURATION))
                    bullet(item(PazBlocks.PLANTZ_FLAG_BLOCK), "lose")
                    bullet(item(Items.CLOCK), "final", minutes(ZombieRaid.FINAL_WAVE_DURATION))
                    bullet(seed(PazEntities.PEA_SHOOTER), "boost", percent(PazConfig.server.poweredUpCooldownReduction))
                    bullet(seed(PazEntities.PUFF_SHROOM), "wild")
                }
                section("rewards", unlock = "win_zombie_raid", title = "rewards") {
                    heading("rewards")
                    bullet(item(PazItems.LETTER), "hero", minutes(ZombieRaid.GARDEN_HERO_EFFECT_DURATION))
                    bullet(item(PazBlocks.MAILBOX), "claim")
                    bullet(seed(PazEntities.WINTER_MELON, PlantTier.TIER_3), "seeds")
                    bullet(item(PazItems.TACO), "party")
                }
            },
            entry("glove", "items", { item(PazItems.GARDENING_GLOVE) }, unlock = "obtain_gardening_glove") {
                section("get") {
                    heading("get")
                    bullet(item(Items.EMERALD), "get_how")
                }
                section("use") {
                    heading("use")
                    bullet(seed(PazEntities.SUNFLOWER), "pet")
                    bullet(seed(PazEntities.PEA_SHOOTER), "pick")
                    bullet(item(Items.WHEAT), "harvest")
                    bullet(item(Items.ENCHANTED_BOOK), "lobbing")
                }
            },
            entry("mail", "items", { item(PazBlocks.MAILBOX) }) {
                section("send") {
                    heading("send")
                    recipe("mailbox/mailbox")
                    bullet(item(PazBlocks.MAILBOX), "address")
                    bullet(item(Items.COMPASS), "range")
                }
                section("box", unlock = "send_mail", title = "box") {
                    heading("box")
                    bullet(item(PazBlocks.MAIL_COLLECTION_BOX), "box_how")
                    bullet(item(Items.REDSTONE), "box_redstone")
                }
            },
            entry("tech", "items", { item(PazBlocks.PLANT_CONDENSER_BLOCK) }, unlock = "obtain_brainz_alloy") {
                section("alloy") {
                    heading("alloy")
                    recipe("brainz_alloy")
                    text("alloy_use")
                }
                section("battery", unlock = "obtain_sun_battery", title = "battery") {
                    heading("battery")
                    recipe("sun_battery")
                    text("battery_use")
                }
                if (PazConfig.EXPERIMENTAL_FEATURES_ENABLED) {
                    section("tube", unlock = "obtain_sun_battery", title = "tube") {
                        heading("tube")
                        recipe("solar_tube")
                        text("tube_how")
                        text("tube_range", SolarTubeBlock.MAX_NETWORK_SIZE)
                    }
                    section("converter", unlock = "obtain_sun_battery", title = "converter") {
                        heading("converter")
                        recipe("solar_converter")
                        text("converter_how")
                        text("converter_power")
                        tip("converter_hopper")
                    }
                    section("condenser", unlock = "obtain_plant_condenser", title = "condenser") {
                        heading("condenser")
                        recipe("plant_condenser")
                        text("condenser_how")
                        bullet(item(PazItems.SUN_BATTERY), "condenser_power", PlantCondenserBlockEntity.SUN_PER_TIER)
                        tip("condenser_tiers")
                    }
                    section("time_machine", unlock = "time_machine", title = "time_machine") {
                        heading("time_machine")
                        recipe("time_machine")
                        text("time_machine_how", TimeMachineManager.ACTIVATION_SUN_COST)
                        text("time_machine_portal", minutes(TimeMachineManager.ACTIVE_DURATION_TICKS))
                    }
                }
            },
        ).also { check(it.size <= MAX_ENTRIES && gatesOf(it).size <= MAX_GATES) }
    }

    val gates: List<Identifier> by lazy { gatesOf(entries) }

    private fun gatesOf(list: List<InfoEntry>): List<Identifier> =
        list.flatMap { entry -> listOfNotNull(entry.unlock) + entry.sections.mapNotNull { it.unlock } }.distinct()

    fun isUnlocked(unlock: Identifier?, mask: Int): Boolean {
        if (unlock == null) return true
        val bit = gates.indexOf(unlock)
        return bit >= 0 && mask and (1 shl bit) != 0
    }

    fun isEntryLocked(entry: InfoEntry, mask: Int): Boolean =
        !isUnlocked(entry.unlock, mask) || entry.sections.none { isUnlocked(it.unlock, mask) }

    fun isSectionLocked(entry: InfoEntry, section: InfoSection, mask: Int): Boolean =
        !isUnlocked(entry.unlock, mask) || !isUnlocked(section.unlock, mask)

    fun entryGates(entry: InfoEntry): List<Identifier> =
        (listOfNotNull(entry.unlock) + entry.sections.mapNotNull { it.unlock }).distinct()

    fun unlockedGateCount(mask: Int): Int = gates.indices.count { mask and (1 shl it) != 0 }

    fun hintFor(unlock: Identifier): Component =
        Component.translatable("advancements.${unlock.namespace}.${unlock.path}.description")

    fun pageOf(entryIndex: Int): Int = if (entryIndex < 0) 0 else entryIndex + 1

    fun entryOfPage(page: Int): Int = page - 1

    private fun entry(id: String, group: String, icon: () -> InfoIcon, unlock: String? = null, build: EntryBuilder.() -> Unit): InfoEntry =
        InfoEntry(id, group, unlock?.let(::pazResource), icon, EntryBuilder(id).apply(build).sections)

    private fun item(item: Item) = InfoIcon.OfItem(ItemStack(item))
    private fun item(block: Block) = InfoIcon.OfItem(ItemStack(block.asItem()))
    private fun seed(type: EntityType<*>, tier: PlantTier = PlantTier.TIER_1) = InfoIcon.OfItem(SeedPacketItem.stackFor(type, CompoundTag().apply { putInt("tier", tier.ordinal) }), type.description)
    private fun tierSeed(tier: PlantTier): InfoIcon.OfItem {
        val stack = SeedPacketItem.stackFor(PazEntities.PEA_SHOOTER, CompoundTag().apply { putInt("tier", tier.ordinal) })
        stack.set(DataComponents.CUSTOM_NAME, tier.displayName)
        return InfoIcon.OfItem(stack, tier.displayName)
    }
    private fun waterBottle() = InfoIcon.OfItem(
        PotionContents.createItemStack(Items.POTION, Potions.WATER),
        Component.translatable("item.minecraft.potion.effect.water"),
    )
    private fun texture(name: String, width: Int, height: Int, folder: String = "almanac") =
        InfoIcon.OfTexture(pazResource("textures/gui/$folder/$name.png"), width, height)

    private fun percent(value: Double) = "${(value * 100).roundToInt()}%"

    private fun minutes(ticks: Int): String {
        val value = ticks / 1200f
        return if (value == value.toInt().toFloat()) value.toInt().toString() else "%.1f".format(value)
    }

    private fun wave(type: WaveType): InfoBlock.Row {
        val range = if (type.minWave == type.maxWave) "${type.minWave}" else "${type.minWave}-${type.maxWave}"
        return InfoBlock.Row(
            InfoIcon.OfItem(RewardLetterItem.create(CompletedWave(type))),
            Component.translatable("event.plantz.zombie_raid.wave.${type.name.lowercase()}"),
            Component.translatable("almanac.plantz.info.difficulty.wave_range", range),
            stacked = true,
        )
    }
}
