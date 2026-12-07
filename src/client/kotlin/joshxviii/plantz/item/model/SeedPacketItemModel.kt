package joshxviii.plantz.item.model

import com.mojang.serialization.MapCodec
import joshxviii.plantz.entity.plant.PlantTier
import net.minecraft.client.data.models.model.ItemModelUtils
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.renderer.item.ItemModel
import net.minecraft.client.renderer.item.ItemModelResolver
import net.minecraft.client.renderer.item.ItemStackRenderState
import net.minecraft.client.resources.model.ResolvableModel
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.ItemOwner
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import org.joml.Matrix4fc

class SeedPacketItemModel(
    private val tierModels: Map<PlantTier, ItemModel>,
) : ItemModel {
    override fun update(
        output: ItemStackRenderState,
        item: ItemStack,
        resolver: ItemModelResolver,
        displayContext: ItemDisplayContext,
        level: ClientLevel?,
        owner: ItemOwner?,
        seed: Int
    ) {
        val tagTier = item.get(DataComponents.ENTITY_DATA)?.copyTagWithoutId()?.getInt("tier")?.orElse(0) ?: 0
        val tier = PlantTier.entries.getOrElse(tagTier) { PlantTier.getDefault() }
        val model = tierModels[tier] ?: return
        output.appendModelIdentityElement(model)
        model.update(output, item, resolver, displayContext, level, owner, seed)
    }

    class Unbaked : ItemModel.Unbaked {
        companion object {
            val MAP_CODEC: MapCodec<Unbaked> = MapCodec.unit(Unbaked())
        }

        override fun type(): MapCodec<Unbaked> = MAP_CODEC

        override fun bake(context: ItemModel.BakingContext, transformation: Matrix4fc): ItemModel {
            val models = PlantTier.entries.associateWith { tier ->
                ItemModelUtils.plainModel(tier.seedPacketTexture()).bake(context, transformation)
            }
            return SeedPacketItemModel(models)
        }

        override fun resolveDependencies(resolver: ResolvableModel.Resolver) {
            PlantTier.entries.forEach { resolver.markDependency(it.seedPacketTexture()) }
        }
    }
}
