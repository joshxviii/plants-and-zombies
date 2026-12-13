package joshxviii.plantz.mixin;

import joshxviii.plantz.PazCriteria;
import joshxviii.plantz.entity.plant.PlantTier;
import net.minecraft.advancements.triggers.InventoryChangeTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryChangeTrigger.class)
public abstract class InventoryChangeTriggerMixin {
    @Inject(method = "trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/item/ItemStack;)V", at = @At("HEAD"))
    private void plantz$tieredSeedObtained(ServerPlayer player, Inventory inventory, ItemStack changedItem, CallbackInfo ci) {
        if (PlantTier.isTiered(changedItem)) PazCriteria.OBTAIN_TIERED_SEED.trigger(player, true);
    }
}
