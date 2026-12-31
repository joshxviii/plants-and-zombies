package joshxviii.plantz.client

import joshxviii.plantz.DoorShieldItemModel
import joshxviii.plantz.GnomeArmorSet
import joshxviii.plantz.PazBlocks
import joshxviii.plantz.PazEntities
import joshxviii.plantz.item.model.PlantIconItemModel
import joshxviii.plantz.item.model.SeedPacketItemModel
import joshxviii.plantz.model.BalloonModel
import joshxviii.plantz.model.FlagBlockModel
import joshxviii.plantz.model.GnomeArmorModel
import joshxviii.plantz.model.GnomeModel
import joshxviii.plantz.model.blueprint_machines.ElectroTurretModel
import joshxviii.plantz.model.blueprint_machines.LawnMowerModel
import net.minecraft.client.renderer.entity.NoopRenderer
import joshxviii.plantz.model.blueprint_machines.ZombieDroneModel
import joshxviii.plantz.model.blueprint_machines.ZombieTurretModel
import joshxviii.plantz.model.plants.*
import joshxviii.plantz.model.projectiles.*
import joshxviii.plantz.model.zombies.*
import joshxviii.plantz.pazResource
import joshxviii.plantz.client.renderer.entity.BalloonRenderer
import joshxviii.plantz.client.renderer.FlagRenderer
import joshxviii.plantz.client.renderer.GardenGnomeBlockRenderer
import joshxviii.plantz.client.renderer.entity.GnomeRenderer
import joshxviii.plantz.client.renderer.entity.zombie.PazZombieRenderer
import joshxviii.plantz.client.renderer.PlantPotMinecartRenderer
import joshxviii.plantz.client.renderer.entity.ProjectileRenderer
import joshxviii.plantz.client.renderer.SunBatteryRenderer
import joshxviii.plantz.client.renderer.entity.SunRenderer
import joshxviii.plantz.client.renderer.MailboxRenderer
import joshxviii.plantz.client.renderer.TimeMachineRenderer
import joshxviii.plantz.client.renderer.solar.SolarDisplayRenderer
import joshxviii.plantz.client.renderer.TimePortalRenderer
import joshxviii.plantz.block.entity.PlantCondenserBlockEntity
import joshxviii.plantz.block.entity.SolarMonitorBlockEntity
import joshxviii.plantz.client.renderer.WornPlantRenderData
import joshxviii.plantz.client.renderer.entity.zombie.GargantuarRenderer
import joshxviii.plantz.client.renderer.entity.zombie.PirateCaptainRenderer
import joshxviii.plantz.client.renderer.entity.*
import joshxviii.plantz.client.renderer.entity.plant.PlantRenderer
import joshxviii.plantz.client.renderer.entity.plant.PumpkinRenderer
import joshxviii.plantz.client.renderer.entity.plant.RoyalSunflowerRenderer
import joshxviii.plantz.client.renderer.entity.zombie.*
import joshxviii.plantz.platform.PazClientPlatform
import joshxviii.plantz.platform.PazRenderDataKey
import net.minecraft.client.model.geom.ModelLayerLocation
import net.minecraft.client.model.geom.ModelLayers
import net.minecraft.client.model.geom.builders.LayerDefinition
import net.minecraft.client.model.geom.builders.MeshDefinition
import net.minecraft.client.renderer.entity.ArmorModelSet
import net.minecraft.client.renderer.entity.ThrownItemRenderer
import net.minecraft.client.renderer.item.ItemModels
import net.minecraft.resources.Identifier

object PazModels {

    @JvmField
    val HAS_HYPNO_KEY: PazRenderDataKey<Boolean> = PazClientPlatform.createRenderDataKey("plantz:hypnotized")
    @JvmField
    val HAS_CHILL_KEY: PazRenderDataKey<Boolean> = PazClientPlatform.createRenderDataKey("plantz:chill")
    @JvmField
    val HAS_FROZEN_KEY: PazRenderDataKey<Boolean> = PazClientPlatform.createRenderDataKey("plantz:frozen")
    @JvmField
    val HAS_BUTTER_KEY: PazRenderDataKey<Boolean> = PazClientPlatform.createRenderDataKey("plantz:buttered")
    @JvmField
    val HEAD_PLANT_KEY: PazRenderDataKey<WornPlantRenderData> = PazClientPlatform.createRenderDataKey("plantz:head_plant")
    @JvmField
    val PAINT_COLORS_KEY: PazRenderDataKey<Map<Int, Int>> = PazClientPlatform.createRenderDataKey("plantz:painted")
    @JvmField
    val IS_SKATING: PazRenderDataKey<Boolean> = PazClientPlatform.createRenderDataKey("plantz:skating")
    @JvmField
    val IS_RAIL_GRINDING: PazRenderDataKey<Boolean> = PazClientPlatform.createRenderDataKey("plantz:rail_grinding")

    private val PAINT_OVERLAY_TEXTURE_1: Identifier = pazResource("textures/gui/overlay/paint1.png")
    private val PAINT_OVERLAY_TEXTURE_2: Identifier = pazResource("textures/gui/overlay/paint2.png")
    private val PAINT_OVERLAY_TEXTURE_3: Identifier = pazResource("textures/gui/overlay/paint3.png")
    private val PAINT_OVERLAY_TEXTURE_4: Identifier = pazResource("textures/gui/overlay/paint4.png")
    private val PAINT_OVERLAY_TEXTURE_5: Identifier = pazResource("textures/gui/overlay/paint5.png")
    fun getOverlayTexture(value: Float): Identifier {
        return when {
            value < 0.2 -> PAINT_OVERLAY_TEXTURE_1
            value < 0.4 -> PAINT_OVERLAY_TEXTURE_2
            value < 0.6 -> PAINT_OVERLAY_TEXTURE_3
            value < 0.8 -> PAINT_OVERLAY_TEXTURE_4
            else -> PAINT_OVERLAY_TEXTURE_5
        }
    }

    val EMPTY_LAYER: ModelLayerLocation = ModelLayerLocation(pazResource("empty"), "empty")

    val EMPTY_ARMOR_SET = ArmorModelSet(
        EMPTY_LAYER,
        EMPTY_LAYER,
        EMPTY_LAYER,
        EMPTY_LAYER
    )

    val ARMOR_LAYER_HEAD   = ModelLayerLocation(pazResource("gnome_armor"), "head")
    val ARMOR_LAYER_CHEST  = ModelLayerLocation(pazResource("gnome_armor"), "chest")
    val ARMOR_LAYER_LEGS   = ModelLayerLocation(pazResource("gnome_armor"), "legs")
    val ARMOR_LAYER_FEET   = ModelLayerLocation(pazResource("gnome_armor"), "boots")

    val ARMOR_LAYER_LOCATION = GnomeArmorSet(
        head = ARMOR_LAYER_HEAD,
        chest = ARMOR_LAYER_CHEST,
        legs = ARMOR_LAYER_LEGS,
        feet = ARMOR_LAYER_FEET
    )

    fun registerAll() {
        ItemModels.ID_MAPPER.put(pazResource("plant_icon"), PlantIconItemModel.Unbaked.MAP_CODEC)
        ItemModels.ID_MAPPER.put(pazResource("seed_packet"), SeedPacketItemModel.Unbaked.MAP_CODEC)
        ItemModels.ID_MAPPER.put(pazResource("door_shield_model"), DoorShieldItemModel.Unbaked.MAP_CODEC)

        PazClientPlatform.registerModelLayer(EMPTY_LAYER) { LayerDefinition.create(MeshDefinition(), 0, 0) }

        // REGISTER MODELS
        PazClientPlatform.registerModelLayer(PeaShooterModel.LAYER_LOCATION) { PeaShooterModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(SunflowerModel.LAYER_LOCATION) { SunflowerModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(MarigoldModel.LAYER_LOCATION) { MarigoldModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(WallNutModel.LAYER_LOCATION) { WallNutModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(ChomperModel.LAYER_LOCATION) { ChomperModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(CherryBombModel.LAYER_LOCATION) { CherryBombModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(PotatoMineModel.LAYER_LOCATION) { PotatoMineModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(RepeaterModel.LAYER_LOCATION) { RepeaterModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(IcePeaShooterModel.LAYER_LOCATION) { IcePeaShooterModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(FirePeaShooterModel.LAYER_LOCATION) { FirePeaShooterModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(ElectricPeaShooterModel.LAYER_LOCATION) { ElectricPeaShooterModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(CactusModel.LAYER_LOCATION) { CactusModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(LightningReedModel.LAYER_LOCATION) { LightningReedModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(CabbagePultModel.LAYER_LOCATION) { CabbagePultModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(KernelPultModel.LAYER_LOCATION) { KernelPultModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(MelonPultModel.LAYER_LOCATION) { MelonPultModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(WinterMelonModel.LAYER_LOCATION) { WinterMelonModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(BonkChoyModel.LAYER_LOCATION) { BonkChoyModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(TangleKelpModel.LAYER_LOCATION) { TangleKelpModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(PuffShroomModel.LAYER_LOCATION) { PuffShroomModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(ScaredyShroomModel.LAYER_LOCATION) { ScaredyShroomModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(FumeShroomModel.LAYER_LOCATION) { FumeShroomModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(SunShroomModel.LAYER_LOCATION) { SunShroomModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(SunShroomBabyModel.LAYER_LOCATION) { SunShroomBabyModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(HypnoShroomModel.LAYER_LOCATION) { HypnoShroomModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(IceShroomModel.LAYER_LOCATION) { IceShroomModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(DoomShroomModel.LAYER_LOCATION) { DoomShroomModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(SeaShroomModel.LAYER_LOCATION) { SeaShroomModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(StarFruitModel.LAYER_LOCATION) { StarFruitModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(CoffeeBeanModel.LAYER_LOCATION) { CoffeeBeanModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(GraveBusterModel.LAYER_LOCATION) { GraveBusterModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(PumpkinModel.LAYER_LOCATION) { PumpkinModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(SquashModel.LAYER_LOCATION) { SquashModel.createBodyLayer() }

        PazClientPlatform.registerModelLayer(CitronModel.LAYER_LOCATION) { CitronModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(RoyalSunflowerModel.LAYER_LOCATION) { RoyalSunflowerModel.createBodyLayer() }

        PazClientPlatform.registerModelLayer(PeaModel.LAYER_LOCATION) { PeaModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(NeedleModel.LAYER_LOCATION) { NeedleModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(CabbageModel.LAYER_LOCATION) { CabbageModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(KernelModel.LAYER_LOCATION) { KernelModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(ButterModel.LAYER_LOCATION) { ButterModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(MelonModel.LAYER_LOCATION) { MelonModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(SmallProjectileModel.LAYER_LOCATION) { SmallProjectileModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(DiscProjectileModel.LAYER_LOCATION) { DiscProjectileModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(LaserBulletModel.LAYER_LOCATION) { LaserBulletModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(MissileModel.LAYER_LOCATION) { MissileModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(PumpkinHelmetModel.LAYER_LOCATION) { PumpkinHelmetModel.createBodyLayer() }

        PazClientPlatform.registerModelLayer(PazZombieModel.LAYER_LOCATION) { PazZombieModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(DiggerZombieModel.LAYER_LOCATION) { DiggerZombieModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(EngineerZombieModel.LAYER_LOCATION) { EngineerZombieModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(ZombieYetiModel.LAYER_LOCATION) { ZombieYetiModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(DiscoZombieModel.LAYER_LOCATION) { DiscoZombieModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(AllStarModel.LAYER_LOCATION) { AllStarModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(GraveDiggerModel.LAYER_LOCATION) { GraveDiggerModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(RaZombieModel.LAYER_LOCATION) { RaZombieModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(SoldierZombieModel.LAYER_LOCATION) { SoldierZombieModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(PirateCaptainModel.LAYER_LOCATION) { PirateCaptainModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(PirateCaptainGhostModel.LAYER_LOCATION) { PirateCaptainGhostModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(RoboZombieModel.LAYER_LOCATION) { RoboZombieModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(SuperBrainzModel.LAYER_LOCATION) { SuperBrainzModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(ImpModel.LAYER_LOCATION) { ImpModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(GargantuarModel.LAYER_LOCATION) { GargantuarModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(BaronVonBatsModel.LAYER_LOCATION) { BaronVonBatsModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(ElectricSlideModel.LAYER_LOCATION) { ElectricSlideModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(ZombatModel.LAYER_LOCATION) { ZombatModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(ZombieGoatModel.LAYER_LOCATION) { ZombieGoatModel.createBodyLayer() }

        PazClientPlatform.registerModelLayer(ZombieTurretModel.LAYER_LOCATION) { ZombieTurretModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(ElectroTurretModel.LAYER_LOCATION) { ElectroTurretModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(ZombieDroneModel.LAYER_LOCATION) { ZombieDroneModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(LawnMowerModel.LAYER_LOCATION) { LawnMowerModel.createBodyLayer() }

        PazClientPlatform.registerModelLayer(GnomeModel.LAYER_LOCATION) { GnomeModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(ARMOR_LAYER_LOCATION.head)  { GnomeArmorModel.createHeadLayer() }
        PazClientPlatform.registerModelLayer(ARMOR_LAYER_LOCATION.chest) { GnomeArmorModel.createChestLayer() }
        PazClientPlatform.registerModelLayer(ARMOR_LAYER_LOCATION.legs)  { GnomeArmorModel.createLegsLayer() }
        PazClientPlatform.registerModelLayer(ARMOR_LAYER_LOCATION.feet)  { GnomeArmorModel.createBootsLayer() }

        PazClientPlatform.registerModelLayer(BalloonModel.LAYER_LOCATION) { BalloonModel.createBodyLayer() }
        PazClientPlatform.registerModelLayer(FlagBlockModel.LAYER_LOCATION) { FlagBlockModel.createBodyLayer() }


        // REGISTER ENTITY RENDERERS
        PazClientPlatform.registerEntityRenderer(PazEntities.PEA_SHOOTER) { PlantRenderer(PeaShooterModel(it.bakeLayer(PeaShooterModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.SUNFLOWER) { PlantRenderer(SunflowerModel(it.bakeLayer(SunflowerModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.MARIGOLD) { PlantRenderer(MarigoldModel(it.bakeLayer(MarigoldModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.WALL_NUT) { PlantRenderer(WallNutModel(it.bakeLayer(WallNutModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.EXPLODE_O_NUT) { PlantRenderer(WallNutModel(it.bakeLayer(WallNutModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.CHOMPER) { PlantRenderer(ChomperModel(it.bakeLayer(ChomperModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.CHERRY_BOMB) { PlantRenderer(CherryBombModel(it.bakeLayer(CherryBombModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.POTATO_MINE) { PlantRenderer(PotatoMineModel(it.bakeLayer(PotatoMineModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.REPEATER) { PlantRenderer(RepeaterModel(it.bakeLayer(RepeaterModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.ICE_PEA_SHOOTER) { PlantRenderer(IcePeaShooterModel(it.bakeLayer(IcePeaShooterModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.FIRE_PEA_SHOOTER) { PlantRenderer(FirePeaShooterModel(it.bakeLayer(FirePeaShooterModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.ELECTRIC_PEA_SHOOTER) { PlantRenderer(ElectricPeaShooterModel(it.bakeLayer(ElectricPeaShooterModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.CACTUS) { PlantRenderer(CactusModel(it.bakeLayer(CactusModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.LIGHTNING_REED) { PlantRenderer(LightningReedModel(it.bakeLayer(LightningReedModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.CABBAGE_PULT) { PlantRenderer(CabbagePultModel(it.bakeLayer(CabbagePultModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.KERNEL_PULT) { PlantRenderer(KernelPultModel(it.bakeLayer(KernelPultModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.MELON_PULT) { PlantRenderer(MelonPultModel(it.bakeLayer(MelonPultModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.WINTER_MELON) { PlantRenderer(WinterMelonModel(it.bakeLayer(WinterMelonModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.BONK_CHOY) { PlantRenderer(BonkChoyModel(it.bakeLayer(BonkChoyModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.TANGLE_KELP) { PlantRenderer(TangleKelpModel(it.bakeLayer(TangleKelpModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.PUFF_SHROOM) { PlantRenderer(PuffShroomModel(it.bakeLayer(PuffShroomModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.SCAREDY_SHROOM) { PlantRenderer(ScaredyShroomModel(it.bakeLayer(ScaredyShroomModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.FUME_SHROOM) { PlantRenderer(FumeShroomModel(it.bakeLayer(FumeShroomModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.HYPNOSHROOM) { PlantRenderer(HypnoShroomModel(it.bakeLayer(HypnoShroomModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.ICE_SHROOM) { PlantRenderer(IceShroomModel(it.bakeLayer(IceShroomModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.DOOM_SHROOM) { PlantRenderer(DoomShroomModel(it.bakeLayer(DoomShroomModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.SEA_SHROOM) { PlantRenderer(SeaShroomModel(it.bakeLayer(SeaShroomModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.STAR_FRUIT) { PlantRenderer(StarFruitModel(it.bakeLayer(StarFruitModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.COFFEE_BEAN) { PlantRenderer(CoffeeBeanModel(it.bakeLayer(CoffeeBeanModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.GRAVE_BUSTER) { PlantRenderer(GraveBusterModel(it.bakeLayer(GraveBusterModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.PUMPKIN) { PumpkinRenderer(it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.SQUASH) { PlantRenderer(SquashModel(it.bakeLayer(SquashModel.LAYER_LOCATION)), it) }

        PazClientPlatform.registerEntityRenderer(PazEntities.SUN_SHROOM) { PlantRenderer(SunShroomModel(it.bakeLayer(SunShroomModel.LAYER_LOCATION)), it, SunShroomBabyModel(it.bakeLayer(SunShroomBabyModel.LAYER_LOCATION))) }

        PazClientPlatform.registerEntityRenderer(PazEntities.CITRON) { PlantRenderer(CitronModel(it.bakeLayer(CitronModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.ROYAL_SUNFLOWER) { RoyalSunflowerRenderer(it) }

        PazClientPlatform.registerEntityRenderer(PazEntities.PEA) { ProjectileRenderer(PeaModel(it.bakeLayer(PeaModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.PEA_ICE) { ProjectileRenderer(PeaModel(it.bakeLayer(PeaModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.PEA_FIRE) { ProjectileRenderer(PeaModel(it.bakeLayer(PeaModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.PEA_ELECTRIC) { ProjectileRenderer(PeaModel(it.bakeLayer(PeaModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.SPORE) { ProjectileRenderer(SmallProjectileModel(it.bakeLayer(SmallProjectileModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.WATER_SPORE) { ProjectileRenderer(SmallProjectileModel(it.bakeLayer(SmallProjectileModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.STAR_SHOT) { ProjectileRenderer(DiscProjectileModel(it.bakeLayer(DiscProjectileModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.NEEDLE) { ProjectileRenderer(NeedleModel(it.bakeLayer(NeedleModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.CABBAGE) { ProjectileRenderer(CabbageModel(it.bakeLayer(CabbageModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.KERNEL) { ProjectileRenderer(KernelModel(it.bakeLayer(KernelModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.BUTTER) { ProjectileRenderer(ButterModel(it.bakeLayer(ButterModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.MELON) { ProjectileRenderer(MelonModel(it.bakeLayer(MelonModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.FROZEN_MELON) { ProjectileRenderer(MelonModel(it.bakeLayer(MelonModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.PAINT_BALL) { ProjectileRenderer(SmallProjectileModel(it.bakeLayer(SmallProjectileModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.LASER_BULLET) { ProjectileRenderer(LaserBulletModel(it.bakeLayer(LaserBulletModel.LAYER_LOCATION)), it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.MISSILE) { ProjectileRenderer(MissileModel(it.bakeLayer(MissileModel.LAYER_LOCATION)), it) }

        PazClientPlatform.registerEntityRenderer(PazEntities.BROWN_COAT) { PazZombieRenderer(it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.NEWSPAPER_ZOMBIE) { PazZombieRenderer(it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.DIGGER_ZOMBIE) { DiggerZombieRenderer(it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.ENGINEER_ZOMBIE) { PazZombieRenderer(it, EngineerZombieModel(it.bakeLayer(EngineerZombieModel.LAYER_LOCATION)), null) }
        PazClientPlatform.registerEntityRenderer(PazEntities.ZOMBIE_YETI) { PazZombieRenderer(it, ZombieYetiModel(it.bakeLayer(ZombieYetiModel.LAYER_LOCATION)), null) }
        PazClientPlatform.registerEntityRenderer(PazEntities.BACKUP_DANCER) { PazZombieRenderer(it, DiscoZombieModel(it.bakeLayer(DiscoZombieModel.LAYER_LOCATION)), null) }
        PazClientPlatform.registerEntityRenderer(PazEntities.DISCO_ZOMBIE) { PazZombieRenderer(it, DiscoZombieModel(it.bakeLayer(DiscoZombieModel.LAYER_LOCATION)), null) }
        PazClientPlatform.registerEntityRenderer(PazEntities.ALL_STAR) { PazZombieRenderer(it, AllStarModel(it.bakeLayer(AllStarModel.LAYER_LOCATION)), null) }
        PazClientPlatform.registerEntityRenderer(PazEntities.GRAVE_DIGGER) { PazZombieRenderer(it, GraveDiggerModel(it.bakeLayer(GraveDiggerModel.LAYER_LOCATION)), null) }
        PazClientPlatform.registerEntityRenderer(PazEntities.SOLDIER_ZOMBIE) { PazZombieRenderer(it, SoldierZombieModel(it.bakeLayer(SoldierZombieModel.LAYER_LOCATION)), null) }
        PazClientPlatform.registerEntityRenderer(PazEntities.RA_ZOMBIE) { PazZombieRenderer(it, RaZombieModel(it.bakeLayer(RaZombieModel.LAYER_LOCATION)), null) }
        PazClientPlatform.registerEntityRenderer(PazEntities.PIRATE_CAPTAIN) { PirateCaptainRenderer(it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.PIRATE_CAPTAIN_GHOST) { PirateCaptainRenderer(it, PirateCaptainGhostModel(it.bakeLayer(PirateCaptainGhostModel.LAYER_LOCATION))) }
        PazClientPlatform.registerEntityRenderer(PazEntities.ROBO_ZOMBIE) { RoboZombieRenderer(it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.SUPER_BRAINZ) { SuperBrainzRenderer(it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.IMP) { PazZombieRenderer(it, ImpModel(it.bakeLayer(ImpModel.LAYER_LOCATION)), null) }
        PazClientPlatform.registerEntityRenderer(PazEntities.GARGANTUAR) { GargantuarRenderer(it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.BARON_VON_BATS) { BaronVonBatsRenderer(it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.ELECTRIC_SLIDE) { PazZombieRenderer(it, ElectricSlideModel(it.bakeLayer(ElectricSlideModel.LAYER_LOCATION)), null) }
        PazClientPlatform.registerEntityRenderer(PazEntities.ZOMBAT) { ZombatRenderer(it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.ZOMBIE_GOAT) { ZombieGoatRenderer(it) }

        PazClientPlatform.registerEntityRenderer(PazEntities.ZOMBIE_TURRET) { BlueprintMachineRenderer(it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.ELECTRO_TURRET) { BlueprintMachineRenderer(it, ElectroTurretModel(it.bakeLayer(ElectroTurretModel.LAYER_LOCATION))) }
        PazClientPlatform.registerEntityRenderer(PazEntities.ZOMBIE_DRONE) { BlueprintMachineRenderer(it, ZombieDroneModel(it.bakeLayer(ZombieDroneModel.LAYER_LOCATION))) }
        PazClientPlatform.registerEntityRenderer(PazEntities.LAWN_MOWER_HANDLE) { NoopRenderer(it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.LAWN_MOWER) { BlueprintMachineRenderer(it, LawnMowerModel(it.bakeLayer(LawnMowerModel.LAYER_LOCATION))) }

        PazClientPlatform.registerEntityRenderer(PazEntities.GNOME) { GnomeRenderer(it) }

        PazClientPlatform.registerEntityRenderer(PazEntities.PLANT_POT_MINECART) { PlantPotMinecartRenderer(it, ModelLayers.MINECART) }
        PazClientPlatform.registerEntityRenderer(PazEntities.SUN) { SunRenderer(it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.THROWN_SUN_BOTTLE) { ThrownItemRenderer(it) }
        PazClientPlatform.registerEntityRenderer(PazEntities.BALLOON) { BalloonRenderer(it) }

        PazClientPlatform.registerBlockEntityRenderer(PazBlocks.FLAG_BLOCK_ENTITY) { FlagRenderer(FlagBlockModel(it.bakeLayer(FlagBlockModel.LAYER_LOCATION))) }
        PazClientPlatform.registerBlockEntityRenderer(PazBlocks.GARDEN_GNOME_ENTITY) { GardenGnomeBlockRenderer(GnomeModel(it.bakeLayer(GnomeModel.LAYER_LOCATION))) }
        PazClientPlatform.registerBlockEntityRenderer(PazBlocks.SUN_BATTERY_BLOCK_ENTITY) { SunBatteryRenderer() }
        PazClientPlatform.registerBlockEntityRenderer(PazBlocks.TIME_MACHINE_ENTITY) { TimeMachineRenderer() }
        PazClientPlatform.registerBlockEntityRenderer(PazBlocks.SOLAR_MONITOR_ENTITY) { SolarDisplayRenderer<SolarMonitorBlockEntity>() }
        PazClientPlatform.registerBlockEntityRenderer(PazBlocks.PLANT_CONDENSER_BLOCK_ENTITY) { SolarDisplayRenderer<PlantCondenserBlockEntity>() }
        PazClientPlatform.registerBlockEntityRenderer(PazBlocks.TIME_PORTAL_ENTITY) { TimePortalRenderer() }
        PazClientPlatform.registerBlockEntityRenderer(PazBlocks.MAILBOX_ENTITY) { MailboxRenderer() }
    }
}