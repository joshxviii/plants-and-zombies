package joshxviii.plantz

import joshxviii.plantz.PazEntities.ALL_STAR
import joshxviii.plantz.PazEntities.BACKUP_DANCER
import joshxviii.plantz.PazEntities.BARON_VON_BATS
import joshxviii.plantz.PazEntities.BROWN_COAT
import joshxviii.plantz.PazEntities.DIGGER_ZOMBIE
import joshxviii.plantz.PazEntities.DISCO_ZOMBIE
import joshxviii.plantz.PazEntities.ELECTRIC_SLIDE
import joshxviii.plantz.PazEntities.ELECTRO_TURRET
import joshxviii.plantz.PazEntities.ENGINEER_ZOMBIE
import joshxviii.plantz.PazEntities.GARGANTUAR
import joshxviii.plantz.PazEntities.GNOME
import joshxviii.plantz.PazEntities.GRAVE_DIGGER
import joshxviii.plantz.PazEntities.IMP
import joshxviii.plantz.PazEntities.NEWSPAPER_ZOMBIE
import joshxviii.plantz.PazEntities.PIRATE_CAPTAIN
import joshxviii.plantz.PazEntities.PIRATE_CAPTAIN_GHOST
import joshxviii.plantz.PazEntities.RA_ZOMBIE
import joshxviii.plantz.PazEntities.ROBO_ZOMBIE
import joshxviii.plantz.PazEntities.SOLDIER_ZOMBIE
import joshxviii.plantz.PazEntities.SUPER_BRAINZ
import joshxviii.plantz.PazEntities.ZOMBAT
import joshxviii.plantz.PazEntities.ZOMBIE_DRONE
import joshxviii.plantz.PazEntities.ZOMBIE_GOAT
import joshxviii.plantz.PazEntities.ZOMBIE_TURRET
import joshxviii.plantz.PazEntities.ZOMBIE_YETI
import joshxviii.plantz.PazTags.ItemTags.BUCKET_WEARABLE
import joshxviii.plantz.entity.zombie.PazZombie
import joshxviii.plantz.item.*
import joshxviii.plantz.item.component.*
import joshxviii.plantz.platform.PazPlatform
import net.minecraft.core.Direction
import net.minecraft.core.Holder
import net.minecraft.core.HolderSet
import net.minecraft.core.Registry
import net.minecraft.core.component.DataComponentGetter
import net.minecraft.core.component.DataComponentMap
import net.minecraft.core.component.DataComponents
import net.minecraft.core.dispenser.BlockSource
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior
import net.minecraft.core.dispenser.MinecartDispenseItemBehavior
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import net.minecraft.sounds.SoundEvents
import net.minecraft.tags.DamageTypeTags
import net.minecraft.tags.ItemTags
import net.minecraft.world.damagesource.DamageType
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.*
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.food.FoodProperties
import net.minecraft.world.item.*
import net.minecraft.world.item.Item.BASE_ATTACK_DAMAGE_ID
import net.minecraft.world.item.Item.BASE_ATTACK_SPEED_ID
import net.minecraft.world.item.Items.GLASS_BOTTLE
import net.minecraft.world.item.component.*
import net.minecraft.world.item.component.BlocksAttacks.DamageReduction
import net.minecraft.world.item.component.BlocksAttacks.ItemDamageFunction
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect
import net.minecraft.world.item.enchantment.Enchantable
import net.minecraft.world.item.equipment.ArmorMaterials
import net.minecraft.world.item.equipment.ArmorType
import net.minecraft.world.item.equipment.EquipmentAssets
import net.minecraft.world.item.equipment.Equippable
import net.minecraft.world.level.block.DispenserBlock
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders
import net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import java.util.*
import java.util.function.Function

object PazItems {
    @JvmField
    val SUN: Item = registerItem(
        "sun", ::SunItem,
        properties = Item.Properties()
            .cookingFuel(ContextIntProviders.COOKING_TIME_BAMBOO)
    )
    @JvmField
    val BRAIN: Item = registerItem(
        "brain",
        properties = Item.Properties()
            .food(FoodProperties.Builder().nutrition(5).saturationModifier(0.1F).build(), Consumables.defaultFood()
                .sound(SoundEvents.GENERIC_EAT)// TODO custom sounds
                .onConsume(
                    ApplyStatusEffectsConsumeEffect(
                        listOf(
                            MobEffectInstance(MobEffects.HUNGER, 180, 3),
                            MobEffectInstance(MobEffects.NAUSEA, 200, 0)
                        )
                    )
                )
                .build())
    )
    @JvmField
    val SUN_BOTTLE: Item = registerItem(
        "sun_bottle", ::SunBottleItem,
        properties = Item.Properties().craftRemainder(GLASS_BOTTLE)
    )
    @JvmField
    val SUN_BATTERY: Item = registerItem(
        "sun_battery", ::SunBatteryItem,
        properties = Item.Properties()
            .stacksTo(1)
            .rarity(Rarity.RARE)
            .component(PazComponents.STORED_SUN, StoredSun())
    )
    @JvmField
    val WATERING_CAN: Item = registerItem(
        "watering_can", ::WateringCanItem,
        properties = Item.Properties()
            .stacksTo(1)
            .component(PazComponents.STORED_WATER, StoredWater())
    )
    @JvmField
    val GARDENING_GLOVE: Item = registerItem(
        "gardening_glove", ::GardeningGloveItem,
        properties = Item.Properties()
            .stacksTo(1)
            .rarity(Rarity.UNCOMMON)
            .repairable(Items.LEATHER)
            .durability(325)
            .enchantable(10)
            .component(DataComponents.TOOL, GardeningGloveItem.createToolProperties())
            .attributes(
                ItemAttributeModifiers.builder()
                    .add(Attributes.ENTITY_INTERACTION_RANGE, AttributeModifier(BASE_ATTACK_DAMAGE_ID, 1.5, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.ANY)
                    .add(Attributes.ATTACK_SPEED, AttributeModifier(BASE_ATTACK_SPEED_ID, -0.1, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.ANY)
                    .build()
            )
    )
    @JvmField
    val BRAINZIUM: Item = registerItem(
        "brainzium",
        properties = Item.Properties()
            .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
    )
    @JvmField
    val BRAINZ_ALLOY: Item = registerItem(
        "brainz_alloy",
        properties = Item.Properties()
    )
    @JvmField
    val NEWSPAPER: Item = registerItem(
        "newspaper", ::NewspaperItem,
        properties = Item.Properties()
            .component(DataComponents.COOKING_FUEL,
                CookingFuel(
                    ResolvableInt.Constant(1),
                    ResolvableFloat.fromKey(ContextFloatProviders.COOKING_DEFAULT_SPEED_MULTIPLIER)
                ))
            .component(DataComponents.BREAK_SOUND, SoundEvents.SHIELD_BREAK)
            .delayedComponent(DataComponents.BLOCKS_ATTACKS, {
                BlocksAttacks(
                    0.25f,
                    1.0f,
                    listOf(DamageReduction(90.0f, Optional.empty<HolderSet<DamageType>>(), 0.0f, 0.9f)),
                    ItemDamageFunction.DEFAULT,
                    Optional.of<HolderSet<DamageType>>(it.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)),
                    Optional.of(PazSounds.PROJECTILE_HIT_PAPER),
                    Optional.of(SoundEvents.SHIELD_BREAK)
                )
            }
            )
            .component(PazComponents.BLOCK_BREAK_CHANCE, BlockBreakChanceComponent(0.08f))
    )
    @JvmField
    val TACO: Item = registerItem(
        "taco",
        properties = Item.Properties().food(FoodProperties.Builder().nutrition(10).saturationModifier(1.1f).build())
    )
    @JvmField
    val ZOMBURGER: Item = registerItem(
        "zomburger",
        properties = Item.Properties().food(FoodProperties.Builder().nutrition(7).saturationModifier(0.8f).build())
    )
    @JvmField
    val DOOR_SHIELD: Item = registerItem(
        "door_shield", ::DoorShieldItem,
        properties = Item.Properties()
            .durability(336)
            .equippableUnswappable(EquipmentSlot.OFFHAND)
            .component(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
                .add(
                    Attributes.ARMOR,
                    AttributeModifier(pazResource("door_shield"), 2.0, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.HAND
                ).build())
            .component(PazComponents.DOOR_SHIELD, DoorShieldComponent())
            .component(DataComponents.BREAK_SOUND, SoundEvents.SHIELD_BREAK)
            .delayedComponent(DataComponents.BLOCKS_ATTACKS, {
                BlocksAttacks(
                    0.25f,
                    1.0f,
                    listOf(DamageReduction(90.0f, Optional.empty<HolderSet<DamageType>>(), 0.0f, 1.0f)),
                    ItemDamageFunction.DEFAULT,
                    Optional.of<HolderSet<DamageType>>(it.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)),
                    Optional.of(SoundEvents.SHIELD_BLOCK),
                    Optional.of(SoundEvents.SHIELD_BREAK)
                )
            })
    )
    val DUCKY_EQUIP_ASSET = ResourceKey.create(EquipmentAssets.ROOT_ID, pazResource("ducky_tube"))
    @JvmField
    val DUCKY_TUBE: Item = registerItem(
        "ducky_tube", ::DuckTubeItem,
        properties = Item.Properties()
            .durability(200)
            .repairable(Items.PHANTOM_MEMBRANE)
            .enchantable(1)
            .attributes(
                ItemAttributeModifiers.builder()
                    .add(
                        Attributes.WATER_MOVEMENT_EFFICIENCY,
                        AttributeModifier(pazResource("ducky_tube"), 1.5, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.LEGS
                    ).build())
            .component(DataComponents.EQUIPPABLE,
                Equippable.builder(EquipmentSlot.LEGS)
                .setAsset(DUCKY_EQUIP_ASSET)
                .build())
    )
    val COFFIN_EQUIP_ASSET = ResourceKey.create(EquipmentAssets.ROOT_ID, pazResource("coffin"))
    @JvmField
    val COFFIN: Item = registerItem(
        "coffin",
        properties = Item.Properties()
            .durability(60)
            .repairable(ItemTags.PLANKS)
            .enchantable(1)
            .component(DataComponents.EQUIPPABLE,
                Equippable.builder(EquipmentSlot.CHEST)
                    .setEquipSound(SoundEvents.ARMOR_EQUIP_TURTLE)
                    .setAsset(COFFIN_EQUIP_ASSET)
                    .build())
            .component(PazComponents.WORN_BODY_BLOCKER, WornBodyBlockerComponent)
            .component(DataComponents.BREAK_SOUND, SoundEvents.SHIELD_BREAK)
            .delayedComponent(DataComponents.BLOCKS_ATTACKS, {
                BlocksAttacks(
                    0.0f,
                    1.0f,
                    listOf(DamageReduction(360.0f, Optional.empty<HolderSet<DamageType>>(), 0.0f, 1.0f)),
                    ItemDamageFunction.DEFAULT,
                    Optional.of<HolderSet<DamageType>>(it.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)),
                    Optional.of(SoundEvents.SHIELD_BLOCK),
                    Optional.of(Holder.direct(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR))
                )
            })
    )
    @JvmField val WHITE_BALLOON: Item = registerItem("white_balloon", {BalloonItem(it, DyeColor.WHITE)}, properties = Item.Properties())
    @JvmField val LIGHT_GRAY_BALLOON: Item = registerItem("light_gray_balloon", {BalloonItem(it, DyeColor.LIGHT_GRAY)}, properties = Item.Properties())
    @JvmField val GRAY_BALLOON: Item = registerItem("gray_balloon", {BalloonItem(it, DyeColor.GRAY)}, properties = Item.Properties())
    @JvmField val BLACK_BALLOON: Item = registerItem("black_balloon", {BalloonItem(it, DyeColor.BLACK)}, properties = Item.Properties())
    @JvmField val BROWN_BALLOON: Item = registerItem("brown_balloon", {BalloonItem(it, DyeColor.BROWN)}, properties = Item.Properties())
    @JvmField val RED_BALLOON: Item = registerItem("red_balloon", {BalloonItem(it, DyeColor.RED)}, properties = Item.Properties())
    @JvmField val ORANGE_BALLOON: Item = registerItem("orange_balloon", {BalloonItem(it, DyeColor.ORANGE)}, properties = Item.Properties())
    @JvmField val YELLOW_BALLOON: Item = registerItem("yellow_balloon", {BalloonItem(it, DyeColor.YELLOW)}, properties = Item.Properties())
    @JvmField val LIME_BALLOON: Item = registerItem("lime_balloon", {BalloonItem(it, DyeColor.LIME)}, properties = Item.Properties())
    @JvmField val GREEN_BALLOON: Item = registerItem("green_balloon", {BalloonItem(it, DyeColor.GREEN)}, properties = Item.Properties())
    @JvmField val CYAN_BALLOON: Item = registerItem("cyan_balloon", {BalloonItem(it, DyeColor.CYAN)}, properties = Item.Properties())
    @JvmField val LIGHT_BLUE_BALLOON: Item = registerItem("light_blue_balloon", {BalloonItem(it, DyeColor.LIGHT_BLUE)}, properties = Item.Properties())
    @JvmField val BLUE_BALLOON: Item = registerItem("blue_balloon", {BalloonItem(it, DyeColor.BLUE)}, properties = Item.Properties())
    @JvmField val PURPLE_BALLOON: Item = registerItem("purple_balloon", {BalloonItem(it, DyeColor.PURPLE)}, properties = Item.Properties())
    @JvmField val MAGENTA_BALLOON: Item = registerItem("magenta_balloon", {BalloonItem(it, DyeColor.MAGENTA)}, properties = Item.Properties())
    @JvmField val PINK_BALLOON: Item = registerItem("pink_balloon", {BalloonItem(it, DyeColor.PINK)}, properties = Item.Properties())
    val balloonByColor = mapOf(
        DyeColor.WHITE to      WHITE_BALLOON,
        DyeColor.LIGHT_GRAY to LIGHT_GRAY_BALLOON,
        DyeColor.GRAY to       GRAY_BALLOON,
        DyeColor.BLACK to      BLACK_BALLOON,
        DyeColor.BROWN to      BROWN_BALLOON,
        DyeColor.RED to        RED_BALLOON,
        DyeColor.ORANGE to     ORANGE_BALLOON,
        DyeColor.YELLOW to     YELLOW_BALLOON,
        DyeColor.LIME to       LIME_BALLOON,
        DyeColor.GREEN to      GREEN_BALLOON,
        DyeColor.CYAN to       CYAN_BALLOON,
        DyeColor.LIGHT_BLUE to LIGHT_BLUE_BALLOON,
        DyeColor.BLUE to       BLUE_BALLOON,
        DyeColor.PURPLE to     PURPLE_BALLOON,
        DyeColor.MAGENTA to    MAGENTA_BALLOON,
        DyeColor.PINK to       PINK_BALLOON
    )
    @JvmField
    val DYE_BLASTER: Item = registerItem(
        "dye_blaster", ::DyeBlasterItem,
        properties = Item.Properties()
            .durability(855)
            .enchantable(1)
            .repairable(BRAINZ_ALLOY)
            .stacksTo(1)
    )
    @JvmField
    val SUN_STAFF: Item = registerItem(
        "sun_staff", ::SunStaffItem,
        properties = Item.Properties()
            .rarity(Rarity.RARE)
            .useCooldown(2f)
            .durability(560)
            .enchantable(1)
            .stacksTo(1)
    )
    @JvmField
    val BARON_STAFF: Item = registerItem(
        "baron_staff", ::BaronStaffItem,
        properties = Item.Properties()
            .rarity(Rarity.EPIC)
            .useCooldown(1f)
            .durability(560)
            .enchantable(1)
            .stacksTo(1)
    )
    val ROLLER_SKATES_EQUIP_ASSET = ResourceKey.create(EquipmentAssets.ROOT_ID, pazResource("roller_skates"))
    @JvmField
    val ROLLER_SKATES: Item = registerItem(
        "roller_skates", ::RollerSkatesItem,
        properties = Item.Properties()
            .rarity(Rarity.RARE)
            .durability(750)
            .repairable(BRAINZ_ALLOY)
            .enchantable(1)
            .attributes(
                ItemAttributeModifiers.builder()
                    .add(
                        Attributes.MOVEMENT_SPEED,
                        AttributeModifier(pazResource("roller_skates"), 0.75, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                        EquipmentSlotGroup.FEET
                    ).build())
            .component(DataComponents.EQUIPPABLE,
                Equippable.builder(EquipmentSlot.FEET)
                    .setAsset(ROLLER_SKATES_EQUIP_ASSET)
                    .build())
    )
    @JvmField
    val FOOTBALL_HELMET: Item = registerItem(
        "football_helmet", ::FootballHelmetItem,
        properties = Item.Properties()
            .humanoidArmor(ArmorMaterials.CHAINMAIL, ArmorType.HELMET)
            .component(PazComponents.PROTECTS_HEAD, ProtectsHeadDataComponent()
            )
            .component(
                DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD)
                    .setEquipSound(SoundEvents.ARMOR_EQUIP_IRON)
                    .build()
            )
            .component(
                DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
                    .add(
                        Attributes.ARMOR,
                        AttributeModifier(pazResource("football_helmet"), 2.0, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.HEAD
                    ).build()
            )
    )
    @JvmField
    val PARTY_HAT: Item = registerItem(
        "party_hat",
        properties = Item.Properties()
            .durability(85)
            .enchantable(1)
            .component(
                DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD)
                    .setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER)
                    .build()
            )
            .component(
                DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
                    .add(
                        Attributes.ARMOR,
                        AttributeModifier(pazResource("party_hat"), 1.0, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.HEAD
                    ).build()
            )
    )
    @JvmField
    val BLUEPRINT: Item = registerItem(
        "blueprint", ::BlueprintItem,
        properties = Item.Properties()
            .stacksTo(1)
            .durability(20)
            .component(PazComponents.BRAINZ_ALLOY_COST, BrainzAlloyCost())
            .component(DataComponents.BREAK_SOUND, SoundEvents.WOLF_ARMOR_BREAK)
    )
    @JvmField
    val LETTER: Item = registerItem(
        "letter", ::LetterItem,
        properties = Item.Properties().stacksTo(1)
            .component(PazComponents.LETTER_DATA, LetterDataComponent())
    )
    @JvmField
    val REWARD_LETTER: Item = registerItem(
        "reward_letter", ::RewardLetterItem,
        properties = Item.Properties()
            .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
    )
    @JvmField
    val ALMANAC: Item = registerItem(
        "almanac", ::AlmanacItem,
        properties = Item.Properties().stacksTo(1)
            .component(PazComponents.ALMANAC_DATA, AlmanacDataComponent())
    )
    @JvmField
    val SEED_PACKET: Item = registerItem(
        "seed_packet", ::SeedPacketItem,
        properties = Item.Properties()
            .component(PazComponents.SUN_COST, SunCost())
            .component(DataComponents.USE_COOLDOWN, UseCooldown(0f))
    )
    @JvmField
    val PLANT_POT_MINECART: Item = registerItem(
        "plant_pot_minecart", { p: Item.Properties -> MinecartItem(PazEntities.PLANT_POT_MINECART ,p) },
        properties = Item.Properties().stacksTo(1)
    )
    @JvmField
    val PLANT_POT_HELMET: Item = registerItem(
        "plant_pot_helmet", ::PlantPotHelmetItem,
        properties = Item.Properties()
            .durability(385)
            .enchantable(1)
            .rarity(Rarity.UNCOMMON)
            .repairable(Items.BRICK)
            .component(
                DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD)
                    .setEquipSound(SoundEvents.ARMOR_EQUIP_GENERIC)
                    .build())
    )
    @JvmField
    val MUSIC_DISC_GRASSY_GROOVE: Item = registerItem(
        "music_disc_grassy_groove",
        properties = Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).jukeboxPlayable(PazJukeboxSongs.GRASSY_GROOVE)
    )

    @JvmField val BROWN_COAT_SPAWN_EGG: Item = registerSpawnEgg(BROWN_COAT)
    @JvmField val NEWSPAPER_ZOMBIE_SPAWN_EGG: Item = registerSpawnEgg(NEWSPAPER_ZOMBIE)
    @JvmField val DIGGER_ZOMBIE_SPAWN_EGG: Item = registerSpawnEgg(DIGGER_ZOMBIE)
    @JvmField val ENGINEER_ZOMBIE_SPAWN_EGG: Item = registerSpawnEgg(ENGINEER_ZOMBIE)
    @JvmField val ZOMBIE_DRONE_SPAWN_EGG: Item = registerSpawnEgg(ZOMBIE_DRONE)
    @JvmField val ZOMBIE_TURRET_SPAWN_EGG: Item = registerSpawnEgg(ZOMBIE_TURRET)
    @JvmField val ELECTRO_TURRET_SPAWN_EGG: Item = registerSpawnEgg(ELECTRO_TURRET)
    @JvmField val ZOMBIE_YETI_SPAWN_EGG: Item = registerSpawnEgg(ZOMBIE_YETI)
    @JvmField val DISCO_ZOMBIE_SPAWN_EGG: Item = registerSpawnEgg(DISCO_ZOMBIE)
    @JvmField val BACKUP_DANCER_SPAWN_EGG: Item = registerSpawnEgg(BACKUP_DANCER)
    @JvmField val ALL_STAR_SPAWN_EGG: Item = registerSpawnEgg(ALL_STAR)
    @JvmField val GRAVE_DIGGER_SPAWN_EGG: Item = registerSpawnEgg(GRAVE_DIGGER)
    @JvmField val RA_ZOMBIE_SPAWN_EGG: Item = registerSpawnEgg(RA_ZOMBIE)
    @JvmField val SOLDIER_ZOMBIE_SPAWN_EGG: Item = registerSpawnEgg(SOLDIER_ZOMBIE)
    @JvmField val ROBO_ZOMBIE_SPAWN_EGG: Item = registerSpawnEgg(ROBO_ZOMBIE)
    @JvmField val PIRATE_CAPTAIN_SPAWN_EGG: Item = registerSpawnEgg(PIRATE_CAPTAIN)
    @JvmField val PIRATE_CAPTAIN_GHOST_SPAWN_EGG: Item = registerSpawnEgg(PIRATE_CAPTAIN_GHOST)
    @JvmField val SUPER_BRAINZ_SPAWN_EGG: Item = registerSpawnEgg(SUPER_BRAINZ)
    @JvmField val IMP_SPAWN_EGG: Item = registerSpawnEgg(IMP)
    @JvmField val GARGANTUAR_SPAWN_EGG: Item = registerSpawnEgg(GARGANTUAR)
    @JvmField val ELECTRIC_SLIDE_SPAWN_EGG: Item = registerSpawnEgg(ELECTRIC_SLIDE)
    @JvmField val BARON_VON_BATS_SPAWN_EGG: Item = registerSpawnEgg(BARON_VON_BATS)
    @JvmField val ZOMBAT_SPAWN_EGG: Item = registerSpawnEgg(ZOMBAT)
    @JvmField val ZOMBIE_GOAT_SPAWN_EGG: Item = registerSpawnEgg(ZOMBIE_GOAT)

    @JvmField val GNOME_SPAWN_EGG: Item = registerSpawnEgg(GNOME)

    private fun registerItem(
        name: String,
        itemFactory: Function<Item.Properties, Item> = { p: Item.Properties -> Item(p) },
        properties: Item.Properties = Item.Properties()
    ) : Item {

        val key = ResourceKey.create(Registries.ITEM, pazResource(name) )
        val item = itemFactory.apply(properties.setId(key))
        Registry.register(BuiltInRegistries.ITEM, key, item)

        return item
    }

    private fun registerSpawnEgg(type: EntityType<*>): Item {
        val entityId = EntityType.getKey(type).path
        return registerItem(
           "${entityId}_spawn_egg", ::SpawnEggItem,
            Item.Properties().spawnEgg(type)
        )
    }

    fun bucketHeadItem(builder: DataComponentMap.Builder, components: DataComponentGetter) {
        builder.set(PazComponents.PROTECTS_HEAD, ProtectsHeadDataComponent(
            blockSound = PazSounds.PROJECTILE_HIT_BUCKET
        ))
        builder.set(DataComponents.ENCHANTABLE, Enchantable(10))
        builder.set(PazComponents.BLOCK_BREAK_CHANCE, BlockBreakChanceComponent(0.05f))
        builder.set(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD)
            .setEquipSound(SoundEvents.ARMOR_EQUIP_IRON)
            .build()
        )
        builder.set(DataComponents.ATTRIBUTE_MODIFIERS, components.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder().build())
            .withModifierAdded(
                Attributes.ARMOR,
                AttributeModifier(pazResource("bucket"), 15.0, AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.HEAD
            ).withModifierAdded(
                Attributes.ARMOR_TOUGHNESS,
                AttributeModifier(pazResource("bucket"), 8.0, AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.HEAD
            ).withModifierAdded(
                Attributes.KNOCKBACK_RESISTANCE,
                AttributeModifier(pazResource("bucket"), 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                EquipmentSlotGroup.HEAD
            )
        )
    }

    fun initialize() {
        // Modify components
        PazPlatform.registerComponentTooltip(PazComponents.REWARD_LETTER_DATA, true)
        PazPlatform.registerComponentTooltip(PazComponents.PROTECTS_HEAD, true)
        PazPlatform.registerComponentTooltip(PazComponents.WORN_BODY_BLOCKER, true)
        PazPlatform.registerComponentTooltip(PazComponents.DOOR_SHIELD, false)
        PazPlatform.registerComponentTooltip(PazComponents.BLOCK_BREAK_CHANCE, true)
        PazPlatform.registerComponentTooltip(PazComponents.STORED_WATER, false)
        PazPlatform.registerComponentTooltip(PazComponents.STORED_SUN, false)
        PazPlatform.registerComponentTooltip(PazComponents.SUN_COST, false)
        PazPlatform.registerComponentTooltip(PazComponents.BRAINZ_ALLOY_COST, false)
        PazPlatform.registerComponentTooltip(PazComponents.LETTER_DATA, false)
        PazPlatform.registerComponentTooltip(PazComponents.ALMANAC_DATA, false)

        PazPlatform.modifyDefaultComponents({ it.builtInRegistryHolder().`is`(BUCKET_WEARABLE) }, ::bucketHeadItem)

        // Dispenser behavior
        DispenserBlock.registerBehavior(
            SEED_PACKET, object : DefaultDispenseItemBehavior() {
            public override fun execute(source: BlockSource, dispensed: ItemStack): ItemStack {
                val level = source.level

                val dispenserPos = source.pos
                val facing = source.state().getValue(DispenserBlock.FACING)
                val plantPos = dispenserPos.relative(facing)

                val result = SeedPacketItem.tryPlantFromDispenser(
                    level = level,
                    itemStack = dispensed,
                    dispenserPos = dispenserPos,
                    pos = plantPos,
                    face = facing,
                    horizontalDir = if (facing.axis.isHorizontal) facing else Direction.getRandom(level.random),
                )

                if (result) {
                    dispensed.shrink(1)
                    playAnimation(source, facing)
                    return dispensed
                }
                else return dispensed
            }
        })

        balloonByColor.values.forEach {
            DispenserBlock.registerBehavior(
                it, object : DefaultDispenseItemBehavior() {
                    public override fun execute(source: BlockSource, dispensed: ItemStack): ItemStack {
                        val level = source.level

                        val dispenserPos = source.pos
                        val facing = source.state().getValue(DispenserBlock.FACING)
                        val balloonPos = dispenserPos.relative(facing)

                        val balloonItem = dispensed.item as? BalloonItem ?: return super.execute(source, dispensed)
                        val balloonEntity = PazEntities.BALLOON.create(level, EntitySpawnReason.DISPENSER)?: return dispensed
                        balloonEntity.dyeColor = balloonItem.color
                        balloonEntity.snapTo(Vec3.atCenterOf(balloonPos))
                        balloonEntity.applyImpulse(facing.unitVec3, pow = 0.15f, uncertainty = 20.0f)

                        if (level.addFreshEntity(balloonEntity)) {
                            balloonEntity.playSound(PazSounds.BALLOON_INFLATE)
                            dispensed.shrink(1)
                            playAnimation(source, facing)

                            for (entity in level.getEntitiesOfClass(
                                LivingEntity::class.java,
                                AABB(balloonPos),
                                EntitySelector.NO_SPECTATORS
                            )) {
                                if (entity is PazZombie && !entity.canEquipBalloons()) continue
                                balloonEntity.setLeashedTo(entity, true)
                                break
                            }

                            return dispensed
                        } else {
                            balloonEntity.discard()
                            return dispensed
                        }
                    }
                }
            )
        }


        DispenserBlock.registerProjectileBehavior(SUN_BOTTLE)

        DispenserBlock.registerBehavior(
            PLANT_POT_MINECART, object : MinecartDispenseItemBehavior(PazEntities.PLANT_POT_MINECART) {}
        )
    }
}