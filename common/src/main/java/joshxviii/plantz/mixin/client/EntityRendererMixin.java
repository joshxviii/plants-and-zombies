package joshxviii.plantz.mixin.client;

import joshxviii.plantz.client.renderer.PlantHeadAttachmentRenderLayer;
import joshxviii.plantz.item.RollerSkatesItem;
import joshxviii.plantz.mixin.LivingEntityAccessor;
import joshxviii.plantz.platform.PazClientPlatform;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static joshxviii.plantz.client.PazModels.*;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    @Inject(
        method = "createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;",
        at = @At("RETURN")
    )
    private void plantz$applyRenderData(Entity entity, float partialTick, CallbackInfoReturnable<EntityRenderState> cir) {
        if (!(entity instanceof LivingEntity living)) return;
        if (!(cir.getReturnValue() instanceof LivingEntityRenderState state)) return;
        if (!((Object) this instanceof RenderLayerParent<?, ?> parent)) return;

        LivingEntityAccessor accessor = (LivingEntityAccessor) living;
        PazClientPlatform.setRenderData(state, HAS_HYPNO_KEY, accessor.plantz$getHypnoId());
        PazClientPlatform.setRenderData(state, HAS_CHILL_KEY, accessor.plantz$getChillId());
        PazClientPlatform.setRenderData(state, HAS_FROZEN_KEY, accessor.plantz$getFrozenId());
        PazClientPlatform.setRenderData(state, HAS_BUTTER_KEY, accessor.plantz$getButterId());
        PazClientPlatform.setRenderData(state, PAINT_COLORS_KEY, accessor.plantz$getPaintedColors());
        PazClientPlatform.setRenderData(state, IS_SKATING, RollerSkatesItem.Companion.isSkating(living));
        PazClientPlatform.setRenderData(state, IS_RAIL_GRINDING, RollerSkatesItem.Companion.isRailGrinding(living));
        PlantHeadAttachmentRenderLayer.extractWornPlant(living, state, partialTick, parent.getModel());
    }
}
