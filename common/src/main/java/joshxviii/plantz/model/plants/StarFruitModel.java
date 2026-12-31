package joshxviii.plantz.model.plants;// Made with Blockbench 5.2.4
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports

import joshxviii.plantz.animation.plants.GraveBusterAnimation;
import joshxviii.plantz.animation.plants.StarFruitAnimation;
import joshxviii.plantz.client.renderer.entity.plant.PlantRenderState;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

import static joshxviii.plantz.UtilsKt.pazResource;

public class StarFruitModel extends PlantModel{
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(pazResource("star_fruit"), "main");
	private final ModelPart body;
	private final ModelPart point_1;
	private final ModelPart point_2;
	private final ModelPart point_3;
	private final ModelPart point_4;
	private final ModelPart point_5;
	private final ModelPart leaves;

	public StarFruitModel(ModelPart root) {
		super(root);

		initAnimation = StarFruitAnimation.init.bake(root);
		idleAnimation = StarFruitAnimation.idle.bake(root);
		actionAnimation = StarFruitAnimation.action.bake(root);
		sleepAnimation = StarFruitAnimation.sleep.bake(root);

		this.body = root.getChild("body");
		this.point_1 = this.body.getChild("point_1");
		this.point_2 = this.body.getChild("point_2");
		this.point_3 = this.body.getChild("point_3");
		this.point_4 = this.body.getChild("point_4");
		this.point_5 = this.body.getChild("point_5");
		this.leaves = root.getChild("leaves");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -2.5643F, -3.6247F, 7.0F, 3.0F, 7.0F, new CubeDeformation(0.0F))
				.texOffs(28, 0).addBox(-3.5F, -2.5643F, -3.6247F, 7.0F, 3.0F, 7.0F, new CubeDeformation(0.25F)), PartPose.offset(0.0F, 24.05F, -0.3753F));

		PartDefinition point_1 = body.addOrReplaceChild("point_1", CubeListBuilder.create().texOffs(10, 16).addBox(-2.5F, -0.5F, -0.5F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
				.texOffs(28, 16).addBox(-2.5F, -0.5F, -0.5F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.25F))
				.texOffs(1, 10).addBox(-1.0F, -0.5F, 3.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -1.6143F, 2.8753F));

		PartDefinition point_2 = body.addOrReplaceChild("point_2", CubeListBuilder.create(), PartPose.offset(-2.2871F, -1.1143F, 0.7865F));

		PartDefinition cube_r1 = point_2.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(1, 14).addBox(-1.7429F, -0.8875F, 5.9947F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
				.texOffs(28, 10).addBox(-3.2429F, -0.8875F, 1.9947F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.25F))
				.texOffs(10, 10).addBox(-3.2429F, -0.8875F, 1.9947F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.2871F, -0.1125F, 0.1443F, 0.0F, -1.5708F, 0.0F));

		PartDefinition point_3 = body.addOrReplaceChild("point_3", CubeListBuilder.create(), PartPose.offset(1.8322F, -1.1143F, -2.0995F));

		PartDefinition cube_r2 = point_3.addOrReplaceChild("cube_r2", CubeListBuilder.create().texOffs(1, 18).addBox(-2.317F, -0.8875F, 6.7969F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
				.texOffs(28, 34).addBox(-3.817F, -0.8875F, 2.7969F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.25F))
				.texOffs(10, 34).addBox(-3.817F, -0.8875F, 2.7969F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.8322F, -0.1125F, 3.0303F, 0.0F, 3.1416F, 0.0F));

		PartDefinition point_4 = body.addOrReplaceChild("point_4", CubeListBuilder.create(), PartPose.offset(2.2871F, -1.1143F, 0.7865F));

		PartDefinition cube_r3 = point_4.addOrReplaceChild("cube_r3", CubeListBuilder.create().texOffs(1, 26).addBox(-0.2571F, -0.8875F, 5.9947F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
				.texOffs(28, 28).addBox(-1.7571F, -0.8875F, 1.9947F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.25F))
				.texOffs(10, 28).addBox(-1.7571F, -0.8875F, 1.9947F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.2871F, -0.1125F, 0.1443F, 0.0F, 1.5708F, 0.0F));

		PartDefinition point_5 = body.addOrReplaceChild("point_5", CubeListBuilder.create(), PartPose.offset(-1.8322F, -1.1143F, -2.0995F));

		PartDefinition cube_r4 = point_5.addOrReplaceChild("cube_r4", CubeListBuilder.create().texOffs(28, 22).addBox(-1.183F, -0.8875F, 2.7969F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.25F))
				.texOffs(10, 22).addBox(-1.183F, -0.8875F, 2.7969F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
				.texOffs(1, 22).addBox(0.317F, -0.8875F, 6.7969F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.8322F, -0.1125F, 3.0303F, 0.0F, 3.1416F, 0.0F));

		PartDefinition leaves = partdefinition.addOrReplaceChild("leaves", CubeListBuilder.create().texOffs(-5, 30).addBox(-3.5F, 1.0F, -5.5F, 4.0F, 0.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(1.5F, 23.0F, -2.0F));

		PartDefinition cube_r5 = leaves.addOrReplaceChild("cube_r5", CubeListBuilder.create().texOffs(-5, 30).mirror().addBox(-2.0F, 0.0F, -7.0F, 4.0F, 0.0F, 6.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-1.5F, 1.0F, 1.5F, 0.0F, 2.5307F, 0.0F));

		PartDefinition cube_r6 = leaves.addOrReplaceChild("cube_r6", CubeListBuilder.create().texOffs(-5, 30).addBox(-2.0F, 0.0F, -7.0F, 4.0F, 0.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.5F, 1.0F, 1.5F, 0.0F, -2.5744F, 0.0F));

		PartDefinition cube_r7 = leaves.addOrReplaceChild("cube_r7", CubeListBuilder.create().texOffs(-5, 30).addBox(-2.0F, 0.0F, -7.0F, 4.0F, 0.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.5F, 1.0F, 1.5F, 0.0F, -1.3963F, 0.0F));

		PartDefinition cube_r8 = leaves.addOrReplaceChild("cube_r8", CubeListBuilder.create().texOffs(-5, 30).mirror().addBox(-2.0F, 0.0F, -7.0F, 4.0F, 0.0F, 6.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-1.5F, 1.0F, 1.5F, 0.0F, 1.3526F, 0.0F));

		return LayerDefinition.create(meshdefinition, 64, 64);
	}

	@Override
	public void setupAnim(@NotNull PlantRenderState state) {
		super.setupAnim(state);
		this.body.yRot += state.yRot * (float) (Mth.PI / 180.0);
	}
}
