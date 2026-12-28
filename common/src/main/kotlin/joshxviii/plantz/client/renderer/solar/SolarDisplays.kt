package joshxviii.plantz.client.renderer.solar

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import joshxviii.plantz.api.SolarDisplaySource
import net.minecraft.client.Minecraft
import net.minecraft.core.Direction
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.HorizontalDirectionalBlock
import net.minecraft.world.level.block.entity.BlockEntity
import java.io.InputStreamReader

object SolarDisplays {
    private val cache = HashMap<Identifier, SolarDisplay?>()

    fun clear() = cache.clear()

    fun forBlock(block: Block): SolarDisplay? {
        val id = BuiltInRegistries.BLOCK.getKey(block)
        if (cache.containsKey(id)) return cache[id]
        val display = load(id)
        cache[id] = display
        return display
    }

    fun extract(blockEntity: BlockEntity, source: SolarDisplaySource, state: SolarDisplayRenderState) {
        val blockState = blockEntity.blockState
        state.facing = blockState.getOptionalValue(HorizontalDirectionalBlock.FACING).orElse(Direction.NORTH)
        state.connected = source.solarDisplay.connected
        state.total = source.solarDisplay.total
        state.cost = source.solarDisplay.cost
        state.enough = source.solarDisplay.enough
        state.display = forBlock(blockState.block)
    }

    private fun load(id: Identifier): SolarDisplay? {
        val location = Identifier.fromNamespaceAndPath(id.namespace, "solar_displays/${id.path}.json")
        val resource = Minecraft.getInstance().resourceManager.getResource(location)
        if (resource.isEmpty) return null
        return runCatching {
            val json = resource.get().open().use { JsonParser.parseReader(InputStreamReader(it)).asJsonObject }
            val value = json.string("display", "cost").let { name -> DisplayValue.entries.firstOrNull { it.name.equals(name, true) } ?: DisplayValue.COST }
            val faces = json.getAsJsonArray("faces").map { parseFace(it.asJsonObject) }
            SolarDisplay(faces, value)
        }.getOrNull()
    }

    private fun parseFace(json: JsonObject): SolarDisplayFace {
        val side = json.string("side", "front").let { name -> DisplaySide.entries.firstOrNull { it.name.equals(name, true) } ?: DisplaySide.FRONT }
        val align = json.string("align", "center").let { name -> DisplayAlign.entries.firstOrNull { it.name.equals(name, true) } ?: DisplayAlign.CENTER }
        return SolarDisplayFace(
            side = side,
            x = json.float("x", 0f),
            y = json.float("y", 0f),
            width = json.float("width", 16f),
            height = json.float("height", 16f),
            z = json.float("z", 0f),
            align = align,
            maxScale = json.float("max_scale", Float.MAX_VALUE),
            glyphHeight = json.float("glyph_height", 7f),
            emissive = json.has("emissive").let { if (it) json.get("emissive").asBoolean else true },
        )
    }

    private fun JsonObject.float(key: String, default: Float): Float = if (has(key)) get(key).asFloat else default

    private fun JsonObject.string(key: String, default: String): String = if (has(key)) get(key).asString else default
}
