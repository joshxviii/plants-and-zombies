package joshxviii.plantz.mixin;

import net.minecraft.SharedConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.biome.BiomeData;
import net.minecraft.data.worldgen.biome.OverworldBiomes;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BiomeData.class)
public abstract class BiomeDataMixin {
    @Inject(method = "bootstrap", at = @At("HEAD"))
    private static void plantz$bootstrapGraveyardPlaceholder(BootstrapContext<Biome> context, CallbackInfo ci) {
        if (!SharedConstants.IS_RUNNING_IN_IDE) return;
        Biome placeholder = OverworldBiomes.plains(context.lookup(Registries.PLACED_FEATURE), context.lookup(Registries.CARVER), false, false, false);
        context.register(ResourceKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("plantz", "graveyard")), placeholder);
    }
}
