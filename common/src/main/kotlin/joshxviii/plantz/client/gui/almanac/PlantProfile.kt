package joshxviii.plantz.client.gui.almanac

import joshxviii.plantz.PazConfig
import joshxviii.plantz.ai.PlantState
import joshxviii.plantz.api.PlantAffinityManager
import joshxviii.plantz.entity.plant.Plant
import joshxviii.plantz.entity.plant.PlantAffinity
import joshxviii.plantz.entity.plant.PlantTier
import joshxviii.plantz.client.gui.NameLabel
import joshxviii.plantz.client.gui.SpiderChart
import joshxviii.plantz.item.SeedPacketItem
import joshxviii.plantz.pazResource
import joshxviii.plantz.client.renderer.entity.plant.PlantRenderState
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.locale.Language
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.world.entity.AnimationState
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntitySpawnReason
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.item.ItemStack
import org.joml.Quaternionf
import org.joml.Vector3f
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign

object PlantProfile {
    private const val INFO_CENTER_X = 150
    private const val INFO_WIDTH = 80
    private const val NAME_Y = 14
    private const val DISCOVERED_Y = 2
    private const val MODEL_TOP = 28
    private const val MODEL_BOTTOM = 88
    private const val DESCRIPTION_TOP = 105
    private const val TEXT_COLOR = 0xFF3F2A14.toInt()

    private const val ICON_SIZE = 10
    private val ICON_SUN = pazResource("textures/gui/almanac/info_icon_sun.png")
    private val STAT_ICONS = PlantAffinity.Stat.entries.associateWith {
        pazResource("textures/gui/almanac/info_icon_${it.key}.png")
    }
    private const val AFFINITY_ROW_HEIGHT = 10
    private const val RAW_STAT_LEFT = -42
    private const val RAW_STAT_RIGHT = 2
    private const val AFFINITY_GOOD = 0xFF2E7D32.toInt()
    private const val AFFINITY_BAD = 0xFFB3261E.toInt()

    private const val AFFINITY_CHART_RADIUS = 28
    private const val AFFINITY_CHART_MIN = -0.8
    private const val AFFINITY_CHART_MAX = 3.0
    private const val AFFINITY_HEADER_HEIGHT = 0
    private const val AFFINITY_BASE_FILL = 0x66808080
    private const val AFFINITY_BASE_LINE = 0xFF6B6B6B.toInt()
    private const val AFFINITY_TIER_FILL = 0x662E7D32
    private val AFFINITY_CHART = SpiderChart(
        axes = PlantAffinity.Stat.entries.map { SpiderChart.Axis(STAT_ICONS.getValue(it)) },
        radius = AFFINITY_CHART_RADIUS,
        min = AFFINITY_CHART_MIN,
        max = AFFINITY_CHART_MAX,
        gridColor = 0xFFCCB998.toInt(),
        baseline = AFFINITY_CHART_MIN,
    )

    private const val PREVIEW_CHART_RADIUS = 29
    private const val PREVIEW_CHART_TOP = 14
    private const val PREVIEW_NEXT_FILL = 0x66E6A800
    private const val PREVIEW_NEXT_LINE = 0xFFB8860B.toInt()
    private val PREVIEW_CHART = SpiderChart(
        axes = PlantAffinity.Stat.entries.map { SpiderChart.Axis(STAT_ICONS.getValue(it)) },
        radius = PREVIEW_CHART_RADIUS,
        min = AFFINITY_CHART_MIN,
        max = AFFINITY_CHART_MAX,
        gridColor = 0xFFCCB998.toInt(),
        baseline = AFFINITY_CHART_MIN,
    )
    val tierPreviewHeight: Int get() = PREVIEW_CHART_TOP + PREVIEW_CHART.height + 2

    private const val MODEL_BOX_WIDTH = 40
    private const val MODEL_BOX_HEIGHT = 40
    private val MODEL_BOX = pazResource("textures/gui/almanac/model_box.png")

    private const val MODEL_PLATFORM_WIDTH = 83
    private const val MODEL_PLATFORM_HEIGHT = 21
    private val MODEL_PLATFORM = pazResource("textures/gui/almanac/model_platform.png")

    private const val AFFINITY_BOX_WIDTH = 88
    private const val AFFINITY_BOX_HEIGHT = 33
    private val AFFINITY_BOX = pazResource("textures/gui/almanac/info_box.png")

    private const val UNKNOWN_WIDTH = 34
    private const val UNKNOWN_HEIGHT = 62
    private val UNKNOWN = pazResource("textures/gui/almanac/unknown.png")

    private const val NAMEPLATE_WIDTH = 88
    private const val NAMEPLATE_HEIGHT = 10
    private val NAMEPLATE = pazResource("textures/gui/almanac/info_box_name.png")
    private const val NAME_LABEL_WIDTH = NAMEPLATE_WIDTH - 6
    private const val ARROW_WIDTH = 5
    private const val ARROW_HEIGHT = 6
    private val TIER_ARROW = pazResource("textures/gui/plant_condenser/arrow.png")
    private val NAME_LABEL = NameLabel(NameLabel.Plate(NAMEPLATE, NAMEPLATE_WIDTH, NAMEPLATE_HEIGHT))
    private val DETAIL_NAME_LABEL = NameLabel()

    private const val DISCOVERED_WIDTH = 60
    private val DISCOVERED_PLATE = pazResource("textures/gui/almanac/discovered_box_name.png")
    private val DISCOVERED_LABEL = NameLabel(NameLabel.Plate(DISCOVERED_PLATE, DISCOVERED_WIDTH, NAMEPLATE_HEIGHT))

    val mc = Minecraft.getInstance()
    val font = mc.font

    private val idleAnimationState = AnimationState()
    private val previewData = HashMap<EntityType<*>, Any?>()

    private const val DETAIL_LEFT = 104
    private const val DETAIL_TOP = 47
    private const val DETAIL_RIGHT_MARGIN = 14
    private const val DETAIL_BOTTOM_MARGIN = 14
    private const val SCROLL_THUMB_WIDTH = 6
    private const val SCROLL_THUMB_HEIGHT = 12
    private val SCROLL_THUMB = pazResource("textures/gui/almanac/scroll_thumb.png")

    var scroll = 0f
    var contentHeight = 0
    var viewHeight = 1
    var scrollTrackX = 0
    var scrollTrackY = 0
    val maxScroll: Float get() = max(0, contentHeight - viewHeight).toFloat()

    private fun isKnown(itemStack: ItemStack?) = itemStack != null && !itemStack.isEmpty

    init {
        idleAnimationState.startIfStopped(0)
    }

    fun extractDiscovered(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int, discovered: Int, total: Int) {
        val centerX = x + (width/2) + 48
        DISCOVERED_LABEL.extract(graphics, font, Component.translatable("gui.plantz.almanac.seed_packets.discovered", discovered, total), null, centerX - DISCOVERED_WIDTH / 2, y + DISCOVERED_Y, DISCOVERED_WIDTH, -1, -1)
    }

    fun extractProfile(graphics: GuiGraphicsExtractor, type: EntityType<*>, itemStack: ItemStack?, x: Int, y: Int, width: Int, height: Int, detailedView: Boolean, mouseX: Int, mouseY: Int) {
        val level = mc.level ?: return
        val data = itemStack?.get(DataComponents.ENTITY_DATA)
        if (previewData[type] != data) {
            previewData[type] = data
            SeedPacketItem.previewEntities.remove(type)
        }
        val entity = SeedPacketItem.previewEntities.getOrPut(type) { type.create(level, EntitySpawnReason.LOAD)?.also { it.id = -1 } }
        val known = isKnown(itemStack)

        if (detailedView) {
            val left = x + DETAIL_LEFT
            //graphics.blit(RenderPipelines.GUI_TEXTURED, MODEL_BOX, left + 2, y + 11, 0f, 0f, MODEL_BOX_WIDTH, MODEL_BOX_HEIGHT, MODEL_BOX_WIDTH, MODEL_BOX_HEIGHT)
            renderEntity(graphics, entity, itemStack, left, y + 10, left + MODEL_BOX_WIDTH, y + 12 + MODEL_BOX_HEIGHT, known, -90f)
            val nameLeft = left + MODEL_BOX_WIDTH
            val tierTitle = (entity as? Plant)?.takeIf { known }?.tier
            DETAIL_NAME_LABEL.extract(graphics, font, if (known) type.description else Component.literal("???"), tierTitle, nameLeft, y + NAME_Y, x + width - 9 - nameLeft, mouseX, mouseY)
            if (!known) blitUnknown(graphics, left + 22, y + 40, 0.45f)
            renderDetails(graphics, entity, itemStack, known, x+4, y, width, height, mouseX, mouseY)
        }
        else {
            renderPlantModel(graphics, entity, itemStack, x+(width/2)+5, y+15, width-30, height-30)
            renderPlantInformation(graphics, entity, itemStack, x, y, width, height, mouseX, mouseY)
        }
    }

    private fun blitUnknown(graphics: GuiGraphicsExtractor, centerX: Int, centerY: Int, scale: Float) {
        return
        val w = (UNKNOWN_WIDTH * scale).toInt()
        val h = (UNKNOWN_HEIGHT * scale).toInt()
        graphics.blit(RenderPipelines.GUI_TEXTURED, UNKNOWN, centerX - w / 2, centerY - h, 0f, 0f, w, h, w, h)
    }

    private fun renderDetails(graphics: GuiGraphicsExtractor, entity: Entity?, itemStack: ItemStack?, known: Boolean, x: Int, y: Int, width: Int, height: Int, mouseX: Int, mouseY: Int) {
        val type = entity?.type
        val left = x + DETAIL_LEFT
        val right = x + width - DETAIL_RIGHT_MARGIN

        val top = y + DETAIL_TOP
        val bottom = y + height - DETAIL_BOTTOM_MARGIN
        val textWidth = right - left - SCROLL_THUMB_WIDTH - 2
        val lines = if (type == null) emptyList() else if (!known) font.split(Component.literal("???"), right - left) else {
            val key = "almanac.plantz.details.${BuiltInRegistries.ENTITY_TYPE.getKey(type).path}"
            val description = if (Language.getInstance().has(key)) font.split(Component.translatable(key), textWidth) else emptyList()
            description
        }
        val affinity = if (type != null && known) affinityOf(type) else null
        val tier = (entity as? Plant)?.tier
        val affinityHeight = if (affinity == null) 0 else AFFINITY_HEADER_HEIGHT + AFFINITY_CHART.height + 4
        viewHeight = bottom - top
        contentHeight = affinityHeight + lines.size * 9
        scroll = scroll.coerceIn(0f, maxScroll)
        scrollTrackX = right - SCROLL_THUMB_WIDTH
        scrollTrackY = top
        graphics.enableScissor(left, top, right, bottom)
        val textTop = top + affinityHeight - scroll.toInt() + 2
        if (affinity != null && tier != null) {
            renderAffinity(graphics, affinity, tier, entity, left, top - scroll.toInt(), textWidth, mouseX, mouseY, top, bottom)
        }
        lines.forEachIndexed { i, line ->
            graphics.text(font, line, left, textTop + i * 9, TEXT_COLOR, false)
        }
        graphics.disableScissor()

        if (maxScroll > 0) {
            val travel = viewHeight - SCROLL_THUMB_HEIGHT
            val thumbY = top + (travel * (scroll / maxScroll)).toInt()
            graphics.blit(RenderPipelines.GUI_TEXTURED, SCROLL_THUMB, scrollTrackX, thumbY, 0f, 0f, SCROLL_THUMB_WIDTH, SCROLL_THUMB_HEIGHT, SCROLL_THUMB_WIDTH, SCROLL_THUMB_HEIGHT)
        }
    }

    private fun affinityOf(type: EntityType<*>): PlantAffinity? {
        val access = mc.level?.registryAccess() ?: return null
        return PlantAffinityManager.get(access, type).takeUnless { it.isNeutral() }
    }

    private fun percent(value: Double, signed: Boolean = false) = (if (signed) "+" else "") + String.format("%d%%", (value * 100).roundToInt())

    // curve values for a visual drop-off on higher tiers
    private fun chartValue(value: Double): Double = sign(value) * abs(value).pow(.7)

    private fun renderAffinity(graphics: GuiGraphicsExtractor, affinity: PlantAffinity, tier: PlantTier, plant: Plant?, x: Int, y: Int, areaWidth: Int, mouseX: Int, mouseY: Int, clipTop: Int, clipBottom: Int) {
        val stats = PlantAffinity.Stat.entries
        val series = buildList {
            val values = stats.map { chartValue(affinity[it] * (tier.value + 1)) }
            if (tier.value > 0) add(SpiderChart.Series(values, AFFINITY_TIER_FILL, AFFINITY_GOOD))
            else add(SpiderChart.Series(values, AFFINITY_BASE_FILL, AFFINITY_BASE_LINE))
        }
        val chartX = x + (areaWidth - AFFINITY_CHART.width) / 2
        val hoverY = if (mouseY in clipTop until clipBottom) mouseY else Int.MIN_VALUE
        val hovered = AFFINITY_CHART.extract(graphics, chartX, y + AFFINITY_HEADER_HEIGHT, series, mouseX, hoverY)
        if (plant != null && hovered >= 0) {
            val stat = stats[hovered]
            statTooltip(graphics, stat, reading(stat, plant), plant, mouseX, mouseY)
        }
    }

    fun extractTierPreview(graphics: GuiGraphicsExtractor, type: EntityType<*>, tier: PlantTier, x: Int, y: Int, width: Int, mouseX: Int, mouseY: Int) {
        val access = mc.level?.registryAccess() ?: return
        val affinity = PlantAffinityManager.get(access, type)
        val name = type.description
        val nameWidth = font.width(name) + 3
        val arrowWidth = ARROW_WIDTH + 4
        val iconsWidth = NameLabel.TIER_ICON_WIDTH + if (tier.isMax) 0 else arrowWidth + NameLabel.TIER_ICON_WIDTH
        val startX = x + (width - nameWidth - iconsWidth) / 2
        DETAIL_NAME_LABEL.extract(graphics, font, name, null, startX, y, font.width(name), mouseX, mouseY)
        var iconX = startX + nameWidth
        NameLabel.tierIcon(graphics, font, tier, iconX, y, mouseX, mouseY)
        if (!tier.isMax) {
            iconX += NameLabel.TIER_ICON_WIDTH
            graphics.blit(RenderPipelines.GUI_TEXTURED, TIER_ARROW, iconX + 2, y + (NameLabel.TIER_ICON_HEIGHT - ARROW_HEIGHT) / 2, 0f, 0f, ARROW_WIDTH, ARROW_HEIGHT, ARROW_WIDTH, ARROW_HEIGHT)
            NameLabel.tierIcon(graphics, font, tier.next(), iconX + arrowWidth, y, mouseX, mouseY)
        }

        val stats = PlantAffinity.Stat.entries
        fun values(at: PlantTier) = stats.map { chartValue(affinity[it] * (at.value + 1)) }
        val series = buildList {
            add(SpiderChart.Series(values(tier), AFFINITY_BASE_FILL, AFFINITY_BASE_LINE))
            if (!tier.isMax) add(SpiderChart.Series(values(tier.next()), PREVIEW_NEXT_FILL, PREVIEW_NEXT_LINE))
        }
        val chartX = x + (width - PREVIEW_CHART.width) / 2
        val hovered = PREVIEW_CHART.extract(graphics, chartX, y + PREVIEW_CHART_TOP, series, mouseX, mouseY)
        if (hovered >= 0) {
            val stat = stats[hovered]
            val lines = mutableListOf<Component>(Component.translatable("gui.plantz.almanac.stat.${stat.key}"))
            val now = percent(affinity.bonusAt(stat, tier), true)
            lines.add(
                if (tier.isMax) Component.translatable("gui.plantz.condenser.stat_max", now).withStyle(ChatFormatting.GRAY)
                else Component.translatable("gui.plantz.condenser.stat_change", now, percent(affinity.bonusAt(stat, tier.next()), true)).withStyle(ChatFormatting.GRAY)
            )
            graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY)
        }
    }

    fun scrollBy(amount: Float) {
        scroll = (scroll + amount).coerceIn(0f, maxScroll)
    }

    fun scrollToMouse(mouseY: Double) {
        if (maxScroll <= 0) return
        val travel = (viewHeight - SCROLL_THUMB_HEIGHT).coerceAtLeast(1)
        scroll = (((mouseY - scrollTrackY - SCROLL_THUMB_HEIGHT / 2) / travel).toFloat() * maxScroll).coerceIn(0f, maxScroll)
    }

    fun overScrollTrack(mx: Double, my: Double): Boolean =
        maxScroll > 0 && mx >= scrollTrackX && mx < scrollTrackX + SCROLL_THUMB_WIDTH && my >= scrollTrackY && my < scrollTrackY + viewHeight

    private fun renderPlantInformation(graphics: GuiGraphicsExtractor, entity: Entity?, itemStack: ItemStack?, x: Int, y: Int, width: Int, height: Int, mouseX: Int, mouseY: Int) {
        val type = entity?.type
        val centerX = x + (width/2) + 48
        val known = itemStack != null && !itemStack.isEmpty
        val name = if (entity == null || !known) Component.literal("???") else type?.description ?: Component.empty()
        NAME_LABEL.extract(graphics, font, name, if (known && entity is Plant) entity.tier else null, centerX - NAME_LABEL_WIDTH / 2, y + NAME_Y, NAME_LABEL_WIDTH, mouseX, mouseY)

        graphics.blit(RenderPipelines.GUI_TEXTURED, AFFINITY_BOX, centerX - (AFFINITY_BOX_WIDTH/2) - 1, y + DESCRIPTION_TOP - 2, 0f, 0f, AFFINITY_BOX_WIDTH, AFFINITY_BOX_HEIGHT, AFFINITY_BOX_WIDTH, AFFINITY_BOX_HEIGHT)

        if (known && entity is Plant) {
            renderRawStats(graphics, entity, centerX, y + DESCRIPTION_TOP, mouseX, mouseY)
        }

        val sunCost = if (entity == null || !known) "???" else "${PazConfig.getSunCost(type)}"
        //infoStat(graphics, sunCost, ICON_SUN, centerX - 40, y + DESCRIPTION_TOP)
    }

    private fun renderPlantModel(graphics: GuiGraphicsExtractor, entity: Entity?, itemStack: ItemStack?, x: Int, y: Int, width: Int, height: Int) {
        val screenWidth = (width/2)+x
        val screenHeight = (height+y)+30
        //graphics.blit(RenderPipelines.GUI_TEXTURED, MODEL_PLATFORM, ((screenWidth-MODEL_PLATFORM_WIDTH+x)/2), ((screenHeight-MODEL_PLATFORM_HEIGHT+y)/2), 0f, 0f, MODEL_PLATFORM_WIDTH, MODEL_PLATFORM_HEIGHT, MODEL_PLATFORM_WIDTH, MODEL_PLATFORM_HEIGHT)
        if (entity == null) return
        val known = isKnown(itemStack)
        renderEntity(graphics, entity, itemStack, x, y, screenWidth, screenHeight-50, known)
        if (!known) blitUnknown(graphics, (x + screenWidth) / 2, (y + screenHeight) / 2, 1f)
    }

    private fun renderEntity(graphics: GuiGraphicsExtractor, entity: Entity?, itemStack: ItemStack?, x: Int, y: Int, x2: Int, y2: Int, known: Boolean, yRot: Float = 0f) {
        if (entity == null) return
        val name = if (known) itemStack?.get(DataComponents.CUSTOM_NAME)?.string ?: "" else ""
        if (known) itemStack?.get(DataComponents.ENTITY_DATA)?.loadInto(entity)
        if (known && entity is Plant) entity.applyAffinity(healToFull = true)
        val partial = mc.deltaTracker.getGameTimeDeltaPartialTick(true)
        val state = mc.entityRenderDispatcher.extractEntity(entity, 1f)

        state.shadowPieces.clear()
        state.outlineColor = 0
        if (state is PlantRenderState) {
            state.plantState = PlantState.IDLE
            state.silhouette = !known
            state.idleAnimationState.copyFrom(idleAnimationState)
            state.ageInTicks = if (known) mc.gui.hud.guiTicks + partial else 1f
            state.customName = name
            state.bodyRot = yRot
            state.yRot = 0f
            state.prepareTextures()
        }
        val boxHeight = max(state.boundingBoxHeight, 0.1f)
        val boxWidth = max(state.boundingBoxWidth, 0.1f)
        val scale = minOf((y2 - y) * 0.9f / boxHeight, (x2 - x) * 0.9f / (boxWidth * 1.9f))
        val flip = Quaternionf().rotateX(Math.PI.toFloat() * 0.15f).rotateY(Math.PI.toFloat() * -0.75f).rotateZ(Math.PI.toFloat())

        graphics.guiRenderState.addPicturesInPictureState(
            GuiEntityRenderState(state, Vector3f(0f, boxHeight / 2f, 0f), flip, null, x, y, x2, y2, scale, ScreenRectangle(x, y, x2 - x, y2 - y))
        )
    }

    private class StatReading(val value: String, val base: String, val color: Int, val change: Double? = null, val goodIfUp: Boolean = true)

    private fun tint(value: Double, base: Double) = when {
        value > base + 1e-6 -> AFFINITY_GOOD
        value < base - 1e-6 -> AFFINITY_BAD
        else -> TEXT_COLOR
    }

    private fun number(value: Double, decimals: Int): String {
        val text = String.format("%.${decimals}f", value)
        return if (decimals == 0) text else text.trimEnd('0').trimEnd('.')
    }

    private fun seconds(value: Double): String = when {
        value >= 100 -> number(value, 0)
        value >= 10 -> number(value, 1)
        else -> number(value, 2)
    } + "s"

    private fun reading(stat: PlantAffinity.Stat, plant: Plant): StatReading {
        val affinity = plant.affinity[stat]
        val dash = StatReading("-", "-", TEXT_COLOR)
        if (stat == PlantAffinity.Stat.ACTION_SPEED) {
            val base = plant.baseActionSpeed
            if (base <= 0.0) return if (affinity == 0.0) dash else StatReading("0s", "0s", TEXT_COLOR)
            val baseSeconds = 1.0 / base
            val currentSeconds = 1.0 / plant.actionSpeed
            return StatReading(seconds(currentSeconds), seconds(baseSeconds), tint(baseSeconds, currentSeconds), currentSeconds / baseSeconds - 1.0, goodIfUp = false)
        }
        if (stat == PlantAffinity.Stat.SPECIALTY) {
            if (affinity == 0.0) return dash
            val bonus = plant.affinity.bonusAt(stat, plant.tier)
            return StatReading(percent(bonus), percent(0.0), tint(bonus, 0.0), bonus)
        }
        val decimals = when (stat) {
            PlantAffinity.Stat.HEALTH -> 0
            PlantAffinity.Stat.STRENGTH, PlantAffinity.Stat.DEFENSE -> 1
            else -> 2
        }
        val attribute = stat.attribute!!
        val attributeBase = plant.getAttribute(attribute)?.baseValue ?: 0.0
        val attributeValue = plant.getAttributeValue(attribute)
        if (attributeBase == 0.0) {
            if (affinity == 0.0) return dash
            if (stat.operation == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL && plant.tier.value > 0) {
                val bonus = plant.affinity.bonusAt(stat, plant.tier)
                return StatReading(number(1.0 + bonus, decimals), number(1.0, decimals), tint(1.0 + bonus, 1.0), bonus)
            }
            return StatReading(number(attributeValue, decimals), number(0.0, decimals), tint(attributeValue, 0.0))
        }
        return StatReading(number(attributeValue, decimals), number(attributeBase, decimals), tint(attributeValue, attributeBase), attributeValue / attributeBase - 1.0)
    }

    private fun statTooltip(graphics: GuiGraphicsExtractor, stat: PlantAffinity.Stat, reading: StatReading, plant: Plant, mouseX: Int, mouseY: Int) {
        val lines = mutableListOf<Component>(
            Component.translatable("gui.plantz.almanac.stat.${stat.key}"),
            Component.translatable("gui.plantz.almanac.stat.base", reading.base).withStyle(ChatFormatting.GRAY),
        )
        val affinity = Component.translatable("gui.plantz.almanac.stat.affinity", percent(plant.affinity[stat])).withStyle(ChatFormatting.GRAY)
        val change = reading.change
        if (change != null && abs(change) > 1e-6) {
            val good = (change > 0) == reading.goodIfUp
            val text = " (${percent(change, change > 0)})"
            affinity.append(Component.literal(text).withStyle(if (good) ChatFormatting.GREEN else ChatFormatting.RED))
        }
        lines.add(affinity)
        graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY)
    }

    private fun renderRawStats(graphics: GuiGraphicsExtractor, plant: Plant, centerX: Int, y: Int, mouseX: Int, mouseY: Int) {
        PlantAffinity.Stat.entries.forEachIndexed { i, stat ->
            val x = centerX + if (i < 3) RAW_STAT_LEFT else RAW_STAT_RIGHT
            val rowY = y + (i % 3) * AFFINITY_ROW_HEIGHT + 1
            val reading = reading(stat, plant)
            graphics.blit(RenderPipelines.GUI_TEXTURED, STAT_ICONS.getValue(stat), x, rowY - 1, 0f, 0f, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE)
            graphics.text(font, reading.value, x + ICON_SIZE + 3, rowY, reading.color, false)
            if (mouseX in x until x + ICON_SIZE + 3 + font.width(reading.value) && mouseY in (rowY - 1) until (rowY - 1 + ICON_SIZE)) {
                statTooltip(graphics, stat, reading, plant, mouseX, mouseY)
            }
        }
    }

    private fun infoStat(graphics: GuiGraphicsExtractor, text: String, icon: Identifier, x: Int, y: Int) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, icon, x, y - 1, 0f, 0f, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE)
        graphics.text(font, text, x + ICON_SIZE, y, TEXT_COLOR, false)
    }

}