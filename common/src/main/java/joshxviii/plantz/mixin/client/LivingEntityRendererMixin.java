package joshxviii.plantz.mixin.client;

import joshxviii.plantz.client.renderer.*;
import joshxviii.plantz.platform.PazClientPlatform;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import joshxviii.plantz.item.RollerSkatesItem;
import joshxviii.plantz.mixin.LivingEntityAccessor;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static joshxviii.plantz.client.PazModels.*;

@Mixin(LivingEntityRenderer.class)
abstract public class LivingEntityRendererMixin<T extends LivingEntity, S extends LivingEntityRenderState, M extends EntityModel<? super S>> implements RenderLayerParent<S, M> {

    @Shadow
    protected abstract boolean addLayer(RenderLayer<S, M> layer);

    @Inject(method = "<init>", at = @At("TAIL"))
    private void plantz$addDuckyTubeLayer(EntityRendererProvider.Context context, M model, float shadow, CallbackInfo ci) {
        //TODO try to consolidate these into one render layer
        this.addLayer(new DuckyTubeRenderLayer<>(this));
        this.addLayer(new DyeVatRenderLayer<>(this));
        this.addLayer(new BodyBlockerRenderLayer<>(this));
        this.addLayer(new RollerSkateRenderLayer<>(this));
        this.addLayer(new PlantHeadAttachmentRenderLayer<>(this));

        this.addLayer(new SpecialEffectsLayer<>(this));
    }

    @Inject(method = "extractRenderState*", at = @At("TAIL"))
    private void checkForHypnoEffect(@Coerce Entity entity, @Coerce EntityRenderState entityRenderState, float v, CallbackInfo ci) {
        boolean hasHypno = ((LivingEntityAccessor) entity).plantz$getHypnoId();
        PazClientPlatform.setRenderData(entityRenderState, HAS_HYPNO_KEY, hasHypno);
        boolean hasChill = ((LivingEntityAccessor) entity).plantz$getChillId();
        PazClientPlatform.setRenderData(entityRenderState, HAS_CHILL_KEY, hasChill);
        boolean hasFrozen = ((LivingEntityAccessor) entity).plantz$getFrozenId();
        PazClientPlatform.setRenderData(entityRenderState, HAS_FROZEN_KEY, hasFrozen);
        boolean hasButter = ((LivingEntityAccessor) entity).plantz$getButterId();
        PazClientPlatform.setRenderData(entityRenderState, HAS_BUTTER_KEY, hasButter);
        Map<Integer, Integer> paintColors = ((LivingEntityAccessor) entity).plantz$getPaintedColors();
        PazClientPlatform.setRenderData(entityRenderState, PAINT_COLORS_KEY, paintColors);

        if (entity instanceof LivingEntity living && entityRenderState instanceof LivingEntityRenderState livingState) {
            PlantHeadAttachmentRenderLayer.extractWornPlant(living, livingState, v, this.getModel());
            PazClientPlatform.setRenderData(entityRenderState, IS_SKATING, RollerSkatesItem.Companion.isSkating(living));
            PazClientPlatform.setRenderData(entityRenderState, IS_RAIL_GRINDING, RollerSkatesItem.Companion.isRailGrinding(living));
        }

        if (entityRenderState instanceof LivingEntityRenderState state) {
            if (hasFrozen && plantz$hasPreviousState) {
                state.ageInTicks = plantz$ageInTicks;
                state.walkAnimationPos = plantz$walkAnimationPos;
                state.walkAnimationSpeed = plantz$walkAnimationSpeed;
                state.bodyRot = plantz$bodyRot;
                state.yRot = plantz$yRot;
                state.xRot = plantz$xRot;
            } else {
                plantz$ageInTicks = state.ageInTicks;
                plantz$walkAnimationPos = state.walkAnimationPos;
                plantz$walkAnimationSpeed = state.walkAnimationSpeed;
                plantz$bodyRot = state.bodyRot;
                plantz$yRot = state.yRot;
                plantz$xRot = state.xRot;
            }
            plantz$hasPreviousState = true;
        }
    }

    @Unique private boolean plantz$hasPreviousState;
    @Unique private float plantz$ageInTicks;
    @Unique private float plantz$walkAnimationPos;
    @Unique private float plantz$walkAnimationSpeed;
    @Unique private float plantz$bodyRot;
    @Unique private float plantz$yRot;
    @Unique private float plantz$xRot;

    @Unique
    private static final int PLANTZ_HYPNO_TINT = ARGB.opaque(0xD036FF);
    @Unique
    private static final int PLANTZ_FREEZE_TINT = ARGB.opaque(0x0098DC);
    @Unique
    private static final int PLANTZ_BUTTER_TINT = ARGB.opaque(0xdbdc8c);

    @ModifyExpressionValue(
        method = "submit*",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;multiply(II)I")
    )
    private int plantz$applyHypnoTint(int tintedColor, S state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        AtomicInteger finalColor = new AtomicInteger(tintedColor);

        if (PazClientPlatform.getRenderDataOrDefault(state, HAS_HYPNO_KEY, false)) {
            finalColor.set(ARGB.multiply(finalColor.get(), PLANTZ_HYPNO_TINT));
        }
        if (PazClientPlatform.getRenderDataOrDefault(state, HAS_CHILL_KEY, false) || PazClientPlatform.getRenderDataOrDefault(state, HAS_FROZEN_KEY, false)) {
            finalColor.set(ARGB.multiply(finalColor.get(), PLANTZ_FREEZE_TINT));
        }
        if (PazClientPlatform.getRenderDataOrDefault(state, HAS_BUTTER_KEY, false)) {
            finalColor.set(ARGB.multiply(finalColor.get(), PLANTZ_BUTTER_TINT));
        }

        // multiple colors end up just looking black. not gonna use this for now.
//        Map<Integer, Integer> colors = state.getDataOrDefault(PAINT_COLORS_KEY, new HashMap<>());
//        colors.forEach( (color, amplifier) -> {
//            if (color != -1) finalColor.set(ARGB.multiply(finalColor.get(), ARGB.opaque(color)));
//        });

        return finalColor.get();
    }
}
