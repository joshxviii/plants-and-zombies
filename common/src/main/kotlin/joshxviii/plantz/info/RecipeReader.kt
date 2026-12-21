package joshxviii.plantz.info

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import joshxviii.plantz.pazResource
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.resources.Identifier
import net.minecraft.tags.TagKey
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

object RecipeReader {
    class Parsed(val inputs: List<ItemStack>, val output: ItemStack)

    fun read(recipe: String): Parsed {
        val id = pazResource(recipe)
        val stream = RecipeReader::class.java.getResourceAsStream("/data/${id.namespace}/recipe/${id.path}.json")
            ?: error("Missing recipe $id")
        val json = stream.use { JsonParser.parseReader(it.reader()) }.asJsonObject
        val inputs = when (json["type"].asString) {
            "minecraft:crafting_shapeless" -> json["ingredients"].asJsonArray.map { stackOf(it) }.merged()
            else -> shaped(json)
        }
        val result = json["result"].asJsonObject
        return Parsed(inputs, ItemStack(itemOf(result["id"].asString), result["count"]?.asInt ?: 1))
    }

    private fun shaped(json: JsonObject): List<ItemStack> {
        val key = json["key"].asJsonObject
        return json["pattern"].asJsonArray
            .flatMap { it.asString.toList() }
            .filter { it != ' ' }
            .map { stackOf(key[it.toString()]) }
            .merged()
    }

    private fun List<ItemStack>.merged(): List<ItemStack> {
        val out = ArrayList<ItemStack>()
        for (stack in this) {
            val existing = out.firstOrNull { ItemStack.isSameItem(it, stack) }
            if (existing != null) existing.grow(stack.count) else out += stack.copy()
        }
        return out
    }

    private fun stackOf(element: JsonElement): ItemStack {
        val value = if (element.isJsonArray) element.asJsonArray[0].asString else element.asString
        if (!value.startsWith("#")) return ItemStack(itemOf(value))
        val tag = TagKey.create(Registries.ITEM, Identifier.parse(value.substring(1)))
        val first = BuiltInRegistries.ITEM.get(tag).flatMap { named -> named.stream().findFirst() }
        return first.map { ItemStack(it.value()) }.orElse(ItemStack(Items.BARRIER))
    }

    private fun itemOf(id: String): Item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id))
}
