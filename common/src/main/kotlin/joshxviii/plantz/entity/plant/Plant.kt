package joshxviii.plantz.entity.plant

import joshxviii.plantz.*
import joshxviii.plantz.PazDataSerializers.DATA_PLANT_STATE
import joshxviii.plantz.PazDataSerializers.DATA_PLANT_TIER
import joshxviii.plantz.PazPoiTypes.PLANTZ_FLAG
import joshxviii.plantz.PazTags.BlockTags.PLANTABLE
import joshxviii.plantz.ai.PlantState
import joshxviii.plantz.ai.goal.SleepGoal
import joshxviii.plantz.api.PlantAffinityManager
import joshxviii.plantz.api.SeedMutationManager
import joshxviii.plantz.block.entity.FlagBlockEntity
import joshxviii.plantz.entity.Sun
import joshxviii.plantz.item.GardeningGloveItem
import joshxviii.plantz.item.SeedPacketItem
import joshxviii.plantz.raid.isNearRaid
import net.minecraft.ChatFormatting
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.SectionPos
import net.minecraft.core.component.DataComponents
import net.minecraft.core.particles.BlockParticleOption
import net.minecraft.core.particles.ParticleOptions
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.network.syncher.EntityDataAccessor
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.tags.FluidTags
import net.minecraft.tags.ItemTags
import net.minecraft.util.Mth
import net.minecraft.util.ProblemReporter.ScopedCollector
import net.minecraft.util.RandomSource
import net.minecraft.world.DifficultyInstance
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.damagesource.DamageTypes
import net.minecraft.world.entity.*
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.AttributeSupplier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.ai.control.BodyRotationControl
import net.minecraft.world.entity.ai.control.LookControl
import net.minecraft.world.entity.ai.goal.FloatGoal
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal
import net.minecraft.world.entity.ai.goal.RandomStrollGoal
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal
import net.minecraft.world.entity.ai.village.poi.PoiManager
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.monster.Enemy
import net.minecraft.world.entity.monster.zombie.Zombie
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.TypedEntityData
import net.minecraft.world.level.*
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.levelgen.Heightmap
import net.minecraft.world.level.portal.TeleportTransition
import net.minecraft.world.level.storage.TagValueOutput
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import org.joml.Quaternionf
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.util.*
import kotlin.jvm.optionals.getOrElse
import kotlin.jvm.optionals.getOrNull

/**
 * Base class for all the other plant entities.
 * Provides basic behavior for the plants.
 */
abstract class Plant(type: EntityType<out Plant>, level: Level) : TamableAnimal(type, level) {
    companion object {
        val LOGGER: Logger = LoggerFactory.getLogger(Plant::class.java)
        private const val NUTRIENT_SUPPLY_MAX = 160  // ticks before suffocating when on invalid ground

        /**
         * Default plant spawn rules
         */
        fun checkPlantSpawnRules(
            type: EntityType<out Plant>,
            level: LevelAccessor,
            spawnReason: EntitySpawnReason,
            pos: BlockPos,
            random: RandomSource
        ): Boolean {
            val blockBelow = level.getBlockState(pos.below())
            val isValid = checkValidSpawn(level, pos, spawnReason, random) && blockBelow.`is`(PLANTABLE) && pos.y > level.seaLevel - 8
            return isValid
        }

        fun checkMushroomSpawnRules(
            type: EntityType<out Plant>,
            level: LevelAccessor,
            spawnReason: EntitySpawnReason,
            pos: BlockPos,
            random: RandomSource
        ): Boolean {
            val blockBelow = level.getBlockState(pos.below())
            val isValid = checkValidSpawn(level, pos, spawnReason, random) && blockBelow.`is`(PazTags.BlockTags.CAVE_SPAWNABLE_ON)
            return isValid
        }

        /**
         * General Plant spawn rules. Should use this is for other plants custom spawn rules.
         * Ensure plant groups are spread out and not clumped too close together. And then roll a 60% chance.
         */
        fun checkValidSpawn(level: LevelAccessor, pos: BlockPos, spawnReason: EntitySpawnReason, random: RandomSource): Boolean {
            val blockAtPos = level.getBlockState(pos)
            if (level.isNearRaid(pos)) return false
            return (level.getEntitiesOfClass(Plant::class.java, AABB(pos).inflate(42.0)) { it.tickCount > 0 }.isEmpty()
                    && blockAtPos.getCollisionShape(level, pos.above()).isEmpty) || EntitySpawnReason.isSpawner(spawnReason) && random.nextFloat() < 0.6f
        }

        fun checkWaterSpawn(level: LevelAccessor, pos: BlockPos, spawnReason: EntitySpawnReason, random: RandomSource): Boolean {
            val inWater = level.getFluidState(pos).`is`(FluidTags.WATER)
            val waterHeight = level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.x, pos.z)
            return checkValidSpawn(level, pos.above(waterHeight - pos.y), spawnReason, random) && inWater
        }

        val PLANT_STATE: EntityDataAccessor<PlantState> = SynchedEntityData.defineId<PlantState>(Plant::class.java, DATA_PLANT_STATE)
        val PLANT_TIER: EntityDataAccessor<PlantTier> = SynchedEntityData.defineId<PlantTier>(Plant::class.java, DATA_PLANT_TIER)
        val ATTACHED_PLAYER: EntityDataAccessor<Optional<EntityReference<LivingEntity>>> = SynchedEntityData.defineId(Plant::class.java, EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE)
        val COOLDOWN: EntityDataAccessor<Int> = SynchedEntityData.defineId<Int>(Plant::class.java, EntityDataSerializers.INT)
        val COFFEE_BUFF: EntityDataAccessor<Int> = SynchedEntityData.defineId<Int>(Plant::class.java, EntityDataSerializers.INT)
        val PUMPKIN_ARMOR: EntityDataAccessor<Float> = SynchedEntityData.defineId<Float>(Plant::class.java, EntityDataSerializers.FLOAT)
        val RECEIVED_SUN: EntityDataAccessor<Int> = SynchedEntityData.defineId<Int>(Plant::class.java, EntityDataSerializers.INT)
        val RECEIVED_WATER: EntityDataAccessor<Int> = SynchedEntityData.defineId<Int>(Plant::class.java, EntityDataSerializers.INT)
        val SEED_GROW_COOLDOWN: EntityDataAccessor<Int> = SynchedEntityData.defineId<Int>(Plant::class.java, EntityDataSerializers.INT)
        val SLEEPING: EntityDataAccessor<Boolean> = SynchedEntityData.defineId<Boolean>(Plant::class.java, EntityDataSerializers.BOOLEAN)
        val POWERED_UP: EntityDataAccessor<Boolean> = SynchedEntityData.defineId<Boolean>(Plant::class.java, EntityDataSerializers.BOOLEAN)
        val ROLLING: EntityDataAccessor<Boolean> = SynchedEntityData.defineId<Boolean>(Plant::class.java, EntityDataSerializers.BOOLEAN)
        val CLASSIC_MODE: EntityDataAccessor<Boolean> = SynchedEntityData.defineId<Boolean>(Plant::class.java, EntityDataSerializers.BOOLEAN)

        private val LEGACY_ON_HEAD_SCALE: Identifier = pazResource("on_player_head_effects")
        val ROLLING_ID: Identifier = pazResource("rolling")
        private const val ROLL_FRICTION = 0.99
        private val BOUNCINESS_MODIFIER = AttributeModifier(ROLLING_ID, 0.5, AttributeModifier.Operation.ADD_VALUE)
        private val KNOCK_BACK_MODIFIER = AttributeModifier(ROLLING_ID, 99.0, AttributeModifier.Operation.ADD_VALUE)
        private val STEP_HEIGHT_MODIFIER = AttributeModifier(ROLLING_ID, 0.75, AttributeModifier.Operation.ADD_VALUE)

        const val PLANT_DAMAGE = 1.0
        private const val TICK_EPSILON = 1.0e-6

        data class PlantAttributes(
            val maxHealth: Double = 20.0,
            val attackDamage: Double = PLANT_DAMAGE,
            val actionSpeed: Double = 1.0,
            val attackKnockback: Double = 0.001,
            val knockbackResistance: Double = 0.0,
            val attackRange: Double = 2.5,
            val movementSpeed: Double = 0.0,
            val stepHeight: Double = 0.0,
            val followRange: Double = 14.0,
            val armor: Double = 0.0,
            val armorToughness: Double = 0.0,
            val scale: Double = 1.0,
        ) {
            fun apply(builder: AttributeSupplier.Builder): AttributeSupplier.Builder {
                return builder
                    .add(Attributes.MAX_HEALTH, maxHealth)
                    .add(Attributes.FOLLOW_RANGE, followRange)
                    .add(Attributes.ATTACK_DAMAGE, attackDamage)
                    .add(Attributes.ATTACK_SPEED, if (actionSpeed > 0.0) 1.0 / actionSpeed else 0.0)
                    .add(Attributes.ATTACK_KNOCKBACK, attackKnockback)
                    .add(Attributes.KNOCKBACK_RESISTANCE, knockbackResistance)
                    .add(Attributes.ENTITY_INTERACTION_RANGE, attackRange)
                    .add(Attributes.MOVEMENT_SPEED, movementSpeed)
                    .add(Attributes.STEP_HEIGHT, stepHeight)
                    .add(Attributes.ARMOR, armor)
                    .add(Attributes.ARMOR_TOUGHNESS, armorToughness)
                    .add(Attributes.SCALE, scale)
            }
        }
    }

    var clientOldAttachPosition: BlockPos? = null
    var rollRotation: Quaternionf = Quaternionf()
    private var nutrientSupply = NUTRIENT_SUPPLY_MAX
    private var loadedFromSave = false

    val isGrowingSeeds: Boolean
        get() = testGrowConditions() != PlantGrowNeeds.SOIL

    var rolling: Boolean
        get() = this.entityData.get(ROLLING)
        set(value) {
            this.entityData.set(ROLLING, value)
            updateRollModifiers()
        }

    var isAsleep: Boolean
        get() = this.entityData.get(SLEEPING)
        set(value) = this.entityData.set(SLEEPING, value)

    var poweredUp: Boolean
        get() = this.entityData.get(POWERED_UP)
        set(value) = this.entityData.set(POWERED_UP, value)

    val damagedPercent: Float
        get() { return 1.0f - (this.health / this.maxHealth); }

    var state: PlantState
        get() = this.entityData.get(PLANT_STATE)
        set(value) {
            stateUpdated(value)
            this.entityData.set(PLANT_STATE, value)
        }

    var tier: PlantTier
        get() = this.entityData.get(PLANT_TIER)
        set(value) {
            this.entityData.set(PLANT_TIER, value)
            applyAffinity(healToFull = true)
        }

    val affinity: PlantAffinity
        get() = PlantAffinityManager.get(level().registryAccess(), type)

    val actionSpeed: Double
        get() = getAttribute(Attributes.ATTACK_SPEED)?.value ?: 1.0

    val baseActionSpeed: Double
        get() = getAttribute(Attributes.ATTACK_SPEED)?.baseValue ?: 1.0

    val actionSpeedScale: Double
        get() = if (baseActionSpeed > 0.0) (actionSpeed / baseActionSpeed).coerceAtLeast(1.0e-3) else 1.0

    fun baseActionTicks(periods: Double): Int =
        Mth.floor(periods * 20.0 / baseActionSpeed + TICK_EPSILON)

    fun actionTicks(periods: Double, variation: Int = 0, multiplier: Double = 1.0): Int =
        Mth.floor((periods * 20.0 / baseActionSpeed + variation) * multiplier / actionSpeedScale + TICK_EPSILON)

    val specialtyScale: Double
        get() = affinity.scaleAt(PlantAffinity.Stat.SPECIALTY, tier)

    fun specialtyDuration(ticks: Int): Int = Mth.floor(ticks * specialtyScale + 0.5).coerceAtLeast(1)

    fun specialtyAmplifier(base: Int): Int = (base + Mth.floor(specialtyScale - 1.0 + 1.0e-6)).coerceIn(0, 255)

    fun tierUp(): Boolean {
        if (tier.isMax) return false
        tier = tier.next()
        return true
    }


    fun applyAffinity(healToFull: Boolean = false) {
        for (stat in PlantAffinity.Stat.entries) {
            val instance = stat.attribute?.let { getAttribute(it) } ?: continue
            val bonus = affinity.bonusAt(stat, tier)
            if (bonus == 0.0) instance.removeModifier(stat.modifierId)
            else instance.addOrUpdateTransientModifier(AttributeModifier(stat.modifierId, bonus, stat.operation))
            if (instance.baseValue == 0.0 && stat.operation == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL && affinity[stat] != 0.0 && tier.value > 0)
                instance.addOrUpdateTransientModifier(AttributeModifier(stat.baseModifierId, PlantAffinity.ZERO_BASE_FALLBACK, AttributeModifier.Operation.ADD_VALUE))
            else instance.removeModifier(stat.baseModifierId)
        }
        health = if (healToFull) maxHealth else health.coerceAtMost(maxHealth)
    }

    var classicMode: Boolean
        get() = this.entityData.get(CLASSIC_MODE)
        set(value) = this.entityData.set(CLASSIC_MODE, value)

    var cooldown: Int
        get() = this.entityData.get(COOLDOWN)
        set(value) = this.entityData.set(COOLDOWN, value.coerceAtLeast(-1))

    var receivedSun: Int
        get() = this.entityData.get(RECEIVED_SUN)
        set(value) = this.entityData.set(RECEIVED_SUN, value.coerceAtLeast(0))
    var receivedWater: Int
        get() = this.entityData.get(RECEIVED_WATER)
        set(value) {
            if (value>0) seedGrowCooldown = timeRequiredForSeeds()
            this.entityData.set(RECEIVED_WATER, value.coerceAtLeast(0))
        }

    var seedGrowCooldown: Int
        get() = this.entityData.get(SEED_GROW_COOLDOWN)
        set(value) = this.entityData.set(SEED_GROW_COOLDOWN, value.coerceAtLeast(0))

    var coffeeBuff: Int
        get() = this.entityData.get(COFFEE_BUFF)
        private set(value) = this.entityData.set(COFFEE_BUFF, value.coerceAtLeast(0))

    var pumpkinArmor: Float
        get() = this.entityData.get(PUMPKIN_ARMOR)
        private set(value) = this.entityData.set(PUMPKIN_ARMOR, value.coerceAtLeast(0f))
    private var pumpkinEntityData: TypedEntityData<EntityType<*>>? = null

    private var attachedPlayerReference: EntityReference<LivingEntity>?
        get() = this.entityData.get(ATTACHED_PLAYER).getOrNull()
        set(value) {
            this.entityData.set(ATTACHED_PLAYER, Optional.ofNullable(value))
            if (value != null) applyOnHeadEffects() else removeOnHeadEffects()
        }

    val attachedEntity: LivingEntity?
        get() = EntityReference.getLivingEntity(attachedPlayerReference, this.level())?.takeIf { it.level() === this.level() }

    fun isAttachedTo(entity: Entity): Boolean = attachedPlayerReference?.uuid == entity.uuid
    fun isAttached(): Boolean = attachedPlayerReference != null

    fun saveWithId(): CompoundTag {
        ScopedCollector(this.problemPath(), LOGGER).use { reporter ->
            val output = TagValueOutput.createWithContext(reporter, this.registryAccess())
            this.saveWithoutId(output)
            output.putString("id", this.encodeId ?: return CompoundTag())
            return output.buildResult()
        }
    }

    fun applyOnHeadEffects() {
        getAttribute(Attributes.SCALE)?.removeModifier(LEGACY_ON_HEAD_SCALE)
        noPhysics = true
    }

    fun removeOnHeadEffects() {
        getAttribute(Attributes.SCALE)?.removeModifier(LEGACY_ON_HEAD_SCALE)
        noPhysics = false
    }

    var idleAnimationStartTick: Int = 0
    val initAnimationState = AnimationState()
    val idleAnimationState = AnimationState()
    val actionAnimationState = AnimationState()
    val coolDownAnimationState = AnimationState()
    val sleepAnimationState = AnimationState()
    val specialAnimation = AnimationState()
    val bounceAnimation = AnimationState()

    init {
        idleAnimationStartTick = this.random.nextInt(200, 240)
    }

    // disables body control
    override fun getLookControl(): LookControl {
        if (isImmobile || !canLookAround() || isAsleep) return noLookControl
        return super.getLookControl()
    }
    protected val noLookControl = object : LookControl(this) {}
    override fun createBodyControl(): BodyRotationControl = if (canWalk()) super.createBodyControl() else object : BodyRotationControl(this) { override fun clientTick() {} }

    override fun setYBodyRot(yBodyRot: Float) {
        if (canWalk()) super.setYBodyRot(yBodyRot)
        else {
            this.yRotO = yHeadRot
            this.yBodyRotO = yRotO
            this.yHeadRot = yHeadRot
            this.yHeadRotO = yHeadRot
        }
    }
    override fun setYHeadRot(yHeadRot: Float) {
        if (canWalk()) super.setYHeadRot(yHeadRot)
        else {
            this.yRotO = yHeadRot
            this.yBodyRotO = this.yRotO
            this.yHeadRot = yHeadRot
            this.yHeadRotO = this.yHeadRot
        }
    }
    override fun tickHeadTurn(yBodyRotT: Float) {
        if (canWalk()) super.tickHeadTurn(yBodyRotT)
        else {
            this.yBodyRotO = this.yRotO
            this.yBodyRot = this.yRot
        }
    }

    override fun defineSynchedData(entityData: SynchedEntityData.Builder) {
        super.defineSynchedData(entityData)
        entityData.define(PLANT_STATE, PlantState.IDLE)
        entityData.define(PLANT_TIER, PlantTier.TIER_1)
        entityData.define(COOLDOWN, 0)
        entityData.define(RECEIVED_SUN, 0)
        entityData.define(RECEIVED_WATER, 0)
        entityData.define(SEED_GROW_COOLDOWN, 0)
        entityData.define(COFFEE_BUFF, 0)
        entityData.define(PUMPKIN_ARMOR, 0f)
        entityData.define(SLEEPING, false)
        entityData.define(POWERED_UP, false)
        entityData.define(ATTACHED_PLAYER, Optional.empty())
        entityData.define(ROLLING, false)
        entityData.define(CLASSIC_MODE, false)
    }

    override fun onSyncedDataUpdated(accessor: EntityDataAccessor<*>) {
        super.onSyncedDataUpdated(accessor)
        if (level().isClientSide) when (accessor) {
            POWERED_UP -> if (poweredUp) funnyBounce()
        }
        if (state == PlantState.INIT) initAnimationState.startIfStopped(tickCount)
    }

    override fun addAdditionalSaveData(output: ValueOutput) {
        super.addAdditionalSaveData(output)
        plantSaveData(output)
        output.putBoolean("plantz:IsPoweredUp", poweredUp)
        output.putBoolean("plantz:IsRolling", rolling)
        attachedPlayerReference.let { EntityReference.store(it, output, "plantz:AttachedPlayer") }
    }

    fun plantSaveData(output: ValueOutput) {
        output.putBoolean("classic_mode", entityData.get(CLASSIC_MODE))
        output.putInt("tier", tier.ordinal)
        output.putInt("plantz:ReceivedSun", receivedSun)
        output.putInt("plantz:ReceivedWater", receivedWater)
        output.putInt("plantz:SeedGrowTime", seedGrowCooldown)
        output.putInt("plantz:CoffeeBuff", coffeeBuff)
        output.putFloat("plantz:PumpkinArmor", pumpkinArmor)
        pumpkinEntityData?.let { output.store("plantz:PumpkinEntity", TypedEntityData.codec(EntityType.CODEC), it) }
        output.putInt("plantz:Cooldown", cooldown)
        output.putInt("plantz:State", state.ordinal)
        output.putBoolean("plantz:IsAsleep", isAsleep)
    }

    override fun readAdditionalSaveData(input: ValueInput) {
        super.readAdditionalSaveData(input)
        entityData.set(PLANT_TIER, PlantTier.fromOrdinal(input.getInt("tier").getOrElse { 0 }))
        applyAffinity()
        classicMode = input.getBooleanOr("classic_mode", false)
        receivedSun = input.getInt("plantz:ReceivedSun").getOrElse { 0 }
        receivedWater = input.getInt("plantz:ReceivedWater").getOrElse { 0 }
        seedGrowCooldown = input.getInt("plantz:SeedGrowTime").getOrElse { 0 }
        coffeeBuff = input.getInt("plantz:CoffeeBuff").getOrElse { 0 }
        pumpkinArmor = input.getFloatOr("plantz:PumpkinArmor", 0f)
        pumpkinEntityData = input.read("plantz:PumpkinEntity", TypedEntityData.codec(EntityType.CODEC)).orElse(null)
        cooldown = input.getInt("plantz:Cooldown").getOrElse { this.entityData.get(COOLDOWN) }.coerceAtLeast(0)
        state = PlantState.entries[input.getInt("plantz:State").getOrElse { 1 }].takeIf { it != PlantState.ACTION }?: PlantState.IDLE
        isAsleep = input.getBooleanOr("plantz:IsAsleep", false)
        poweredUp = input.getBooleanOr("plantz:IsPoweredUp", false)
        rolling = input.getBooleanOr("plantz:IsRolling", false)
        attachedPlayerReference = Optional.ofNullable((EntityReference.read<LivingEntity>(input, "plantz:AttachedPlayer"))).getOrNull()
        loadedFromSave = true
    }

    fun vanish(level: ServerLevel) {
        level.sendParticles(PazServerParticles.ZOMBIE_OMEN, x, y, z, 10, 0.5, 0.5, 0.5, 0.02)
        discard()
    }

    override fun getAmbientSound(): SoundEvent? = super.getAmbientSound()// TODO make custom sounds
    override fun getHurtSound(source: DamageSource): SoundEvent? {
        if (source.`is`(PazDamageTypes.ZOMBIE_EAT)) return PazSounds.ZOMBIE_EATS
        if (canPumpkinProtect(source)) return null
        return PazSounds.PLANT_HURT
    }
    override fun getDeathSound(): SoundEvent? = PazSounds.PLANT_HURT
    open fun getActionSound(): SoundEvent? = null// TODO make custom sounds

    override fun registerGoals() {
        this.goalSelector.addGoal(1, SleepGoal(this,
            sleepDuringDay = sleepsDuringDay(),
            sleepDuringNight = sleepsDuringNight()
        ))
        if (canLookAround()) {
            this.goalSelector.addGoal(3, RandomLookAroundGoal(this))
            this.goalSelector.addGoal(3, LookAtPlayerGoal(this, Player::class.java, 8.0f))
        }
        if (canWalk()) {
            this.goalSelector.addGoal(4, RandomStrollGoal(this, 1.0))
            this.goalSelector.addGoal(4, FloatGoal(this))
        }
        attackGoals()
    }
    open fun attackGoals() {
        this.targetSelector.addGoal(1, HurtByTargetGoal(this, Plant::class.java).setAlertOthers())
        this.targetSelector.addGoal(1, OwnerHurtByTargetGoal(this))
        this.targetSelector.addGoal(2, OwnerHurtTargetGoal(this))
    }

    open fun stateUpdated(state: PlantState) {}

    override fun getBreedOffspring(
        level: ServerLevel,
        partner: AgeableMob
    ): AgeableMob? { return this }
    override fun checkSpawnObstruction(level: LevelReader): Boolean {
        return if (canBreatheUnderwater()) level.isUnobstructed(this)
        else super.checkSpawnObstruction(level)
    }

    override fun canRide(vehicle: Entity): Boolean = false
    override fun isFood(itemStack: ItemStack): Boolean = false
    override fun getLeashOffset(): Vec3 = super.getLeashOffset()
    override fun getPickResult(): ItemStack = SeedPacketItem.stackFor(this.type, CompoundTag().also { saveRetainedData(it) })
    override fun wantsToAttack(target: LivingEntity, owner: LivingEntity): Boolean {
        return if (this.hasSameOwner(target)) false
        else (target !is Plant && super.wantsToAttack(target, owner))
    }
    override fun canAttack(target: LivingEntity): Boolean = super.canAttack(target) && !this.hasSameOwner(target)
    override fun canUsePortal(ignorePassenger: Boolean): Boolean = super.canUsePortal(ignorePassenger) && !isAttached()
    override fun shouldBeSaved(): Boolean = !isAttached() && super.shouldBeSaved()

    override fun hurtServer(level: ServerLevel, source: DamageSource, damage: Float): Boolean {
        if (source.`is`(PazTags.DamageTypes.IGNORED_BY_PLANTS)) return false
        if (source.directEntity != owner) source.entity?.let { if (hasSameOwner(it)) return false }
        if ( attachedEntity.let { it!=null && source.entity?.`is`(it)==true } ) return false
        val potProtection: Boolean = hasPlantPotProtection() && source.entity is Enemy
        val newDamage = damage * if (potProtection) PazConfig.PLANT_POT_DAMAGE_REDUCTION.toFloat() else 1f
        if (newDamage <= 0) return false
        return super.hurtServer(
            level,
            if (source.entity is Zombie && source.`is`(DamageTypes.MOB_ATTACK)) DamageSource(
                level.registryAccess().get(PazDamageTypes.ZOMBIE_EAT).get(),
                source.directEntity,
                source.entity
            ) else source,
            newDamage
        )
    }

    override fun actuallyHurt(level: ServerLevel, source: DamageSource, dmg: Float) {
        if(!canPumpkinProtect(source)) super.actuallyHurt(level, source, dmg)
        else {
            pumpkinArmor -= dmg
            if (pumpkinArmor <= 0) {
                pumpkinEntityData = null
                playSound(SoundEvents.WOOD_BREAK, 0.5f, 1.0f)
                addParticlesAroundSelf(
                    particle = BlockParticleOption(ParticleTypes.BLOCK, Blocks.PUMPKIN.defaultBlockState()),
                    height = 0.0f,
                    verticalSpreadScale = 0.1,
                    amount = 16..20
                )
            } else {
                playSound(SoundEvents.WOOD_HIT, 0.5f, 1.0f)
                addParticlesAroundSelf(
                    particle = BlockParticleOption(ParticleTypes.BLOCK, Blocks.PUMPKIN.defaultBlockState()),
                    height = 0.0f,
                    verticalSpreadScale = 0.1
                )
            }
        }
    }

    fun hasPlantPotProtection(): Boolean= getBlockBelow().`is`(PazTags.BlockTags.PLANT_POT) || isAttached()
    fun hasPumpkinArmor(): Boolean = pumpkinArmor > 0
    private fun canPumpkinProtect(source: DamageSource): Boolean {
        return hasPumpkinArmor() && !source.`is`(PazTags.DamageTypes.BYPASSES_PUMPKIN_ARMOR)
    }

    fun <T: Plant> convertToPlantType(
        plantType: EntityType<T>,
        afterConversion: (plantEntity: Plant) -> Unit = {}) {
        convertTo(plantType, ConversionParams.single(this, true, true)) { newPlant ->
            owner?.let {
                if (it is Player) newPlant.tame(it)
                else newPlant.owner = it
            }
            // TODO custom sounds
            playSound(SoundEvents.ZOMBIE_VILLAGER_CONVERTED)
            afterConversion(newPlant)
        }
    }

    // only apply up/down movement
    override fun getDeltaMovement(): Vec3 {
        return if (clampToGrid()) Vec3(0.0, super.deltaMovement.y, 0.0)
        else super.getDeltaMovement()
    }
    override fun setDeltaMovement(deltaMovement: Vec3) {
        val m = if (clampToGrid() && !isInWater) {
            if (onGround()) Vec3(0.0, 0.0, 0.0)
            else Vec3(0.0, deltaMovement.y, 0.0)
        }
        else deltaMovement
        super.setDeltaMovement(m)
    }

    override fun isImmobile(): Boolean = state == PlantState.INIT || super.isImmobile()

    override fun travel(input: Vec3) {
        if (clampToGrid() && !isInWater) {
            if (tickCount%20 == 0) super.travel(input)
        } else super.travel(input)
    }

    override fun setPos(x: Double, y: Double, z: Double) {
        if (clampToGrid() && !isPassenger && !isAttached()) {
            super.setPos(Mth.floor(x) + 0.5, y, Mth.floor(z) + 0.5)
        } else super.setPos(x, y, z)
    }

    fun applyGridClamp() {
        val gx = Mth.floor(x) + 0.5
        val gz = Mth.floor(z) + 0.5
        if (x != gx && z != gz) {
            snapTo(gx, y, gz)
        }
        needsSync = true
    }

    override fun teleport(transition: TeleportTransition): Entity? {
        val result = super.teleport(transition)
        val oldLevel = this.level() as? ServerLevel?: return result
        val newLevel = transition.newLevel

        if (!isRemoved) {
            val otherDimension = newLevel.dimension() != oldLevel.dimension()
        }

        return result
    }

    override fun getDefaultGravity(): Double = if (isAttached()) 0.0 else super.getDefaultGravity()
    override fun doPush(entity: Entity) { if ((canWalk() || isOverlappingWithOther()) && !isAttached()) super.doPush(entity) }
    override fun isAffectedByBlocks(): Boolean = if (isAttached()) !isRemoved else super.isAffectedByBlocks()

    override fun tick() {
        super.tick()
        val level = this.level()
        if (level is ServerLevel && isAttached() && !tickAttachment(level)) return
        attachedEntity?.positionPlant(this)

        if (level is ServerLevel) {
            // wild plants that were in unloaded chunks when a raid started get vanished once they load back in
            if (loadedFromSave) {
                loadedFromSave = false
                if (!isTame && level.isNearRaid(blockPosition())) {
                    vanish(level)
                    return
                }
            }

            if (tickCount % 20 == 0) updatePlantPower(level, hasNearbyPlantzFlag(level))

            if (cooldown > 0 && !isAsleep) cooldown--
            if (cooldown == 0) cooldownFinished()
            if (!onValidGround() || isOverlappingWithOther()) {
                if (--nutrientSupply <= 0) {
                    if (tickCount % 20 == 0) hurtServer(level, damageSources().dryOut(), 2.0f)
                }
                //panic particles when low on nutrients
                if (nutrientSupply < 100 && random.nextInt(10) == 0) addParticlesAroundSelf(level)
            } else nutrientSupply = NUTRIENT_SUPPLY_MAX
        }

        if (!this.isNoAi) { updateAnimationState() }

        val target = this.target
        if (target != null) getLookControl().setLookAt(target, 180.0F, 180.0F);

        if (isAsleep && tickCount % 12 == 0 && random.nextFloat()>0.7 && tickCount > 18 && isAlive) {
            val direction = calculateViewVector(xRot, yHeadRot).scale(boundingBox.xsize)
            level.addParticle(
                PazServerParticles.SLEEP,
                direction.x + getRandomX(0.2),
                direction.y.toFloat() + y + eyeHeight.toDouble() - 0.1,
                direction.z + getRandomZ(0.2),
                0.0, 0.0, 0.0,
            )
        }

        if (coffeeBuff > 0) {
            coffeeBuff--
            if (level().isClientSide && getRandom().nextInt(35) == 0) {
                addParticlesAroundSelf(
                    level,
                    PazServerParticles.ENERGIZED,
                    horizontalSpreadScale = 0.0,
                    amount = 1..2,
                )
            }
        }

        if (poweredUp)  {
            if (level().isClientSide && getRandom().nextInt(16) == 0) {
                addParticlesAroundSelf(
                    level,
                    PazServerParticles.POWERED_UP,
                    amount = 1..1,
                )
            }
        }

        val needs = testGrowConditions()
        if (tickCount%25==0) {
            when (needs) {
                PlantGrowNeeds.SUN -> PazServerParticles.NEEDS_SUN
                PlantGrowNeeds.WATER -> PazServerParticles.NEEDS_WATER
                else -> null
            }?.let { level.addParticle(it, x, y+eyeHeight+0.55, z, 0.0, 0.0, 0.0) }
        }

        if (rolling && !level().isClientSide) calculateRollFriction()

        if(clampToGrid()) level().getEntitiesOfClass(Plant::class.java, AABB(blockPosition())) { it != this }
            .forEach { push(it) }
    }

    /**
     * State machine for plant animations
     */
    private fun updateAnimationState() {
        if (state != PlantState.INIT && tickCount == 1) funnyBounce()
        when (state) {
            PlantState.INIT -> {
                initAnimationState.startIfStopped(tickCount)
                idleAnimationState.stop()
                if (tickCount >= 19) {
                    idleAnimationStartTick = 0
                    initAnimationState.stop()
                    idleAnimationState.startIfStopped(tickCount - idleAnimationStartTick)
                    state = if (cooldown > 0) PlantState.COOLDOWN else PlantState.IDLE
                }
            }
            PlantState.IDLE -> {
                idleAnimationState.startIfStopped(tickCount - idleAnimationStartTick)
                initAnimationState.stop()
                actionAnimationState.stop()
                coolDownAnimationState.stop()
                specialAnimation.stop()
                sleepAnimationState.stop()
                if (isAsleep) state = PlantState.SLEEP
                if (cooldown < 0) {
                    state = PlantState.ACTION
                }
            }
            PlantState.ACTION -> {
                actionAnimationState.startIfStopped(tickCount)
                if (cooldown >= 0) state = PlantState.COOLDOWN
            }
            PlantState.COOLDOWN -> {
                idleAnimationState.startIfStopped(tickCount)
                sleepAnimationState.stop()
                if (cooldown == 0) state = PlantState.IDLE
                if (isAsleep) state = PlantState.SLEEP
            }
            PlantState.RECHARGE -> state = PlantState.IDLE
            PlantState.SLEEP -> {
                sleepAnimationState.startIfStopped(tickCount)
                idleAnimationState.stop()
                //initAnimationState.stop()
                actionAnimationState.stop()
                coolDownAnimationState.stop()
                specialAnimation.stop()
                if (!isAsleep) state = PlantState.COOLDOWN
            }
            PlantState.GROWING -> {}
        }
    }
    fun funnyBounce() {
        bounceAnimation.stop()
        bounceAnimation.startIfStopped(tickCount)
    }
    fun applyCoffeeBuff(amount: Int = PazConfig.COFFEE_BUFF_DURATION) {
        coffeeBuff = amount
        playSound(SoundEvents.WITCH_DRINK, 1f, 1.5f)
        addParticlesAroundSelf(
            particle = PazServerParticles.ENERGIZED,
            amount = 16..18
        )
        funnyBounce()
    }
    fun applyPumpkinArmor(
        amount: Float = PazConfig.PUMPKIN_ARMOR_AMOUNT.toFloat(),
        pumpkinData: TypedEntityData<EntityType<*>>? = null
    ) {
        pumpkinArmor = amount
        pumpkinData?.let { pumpkinEntityData = it }
        playSound(SoundEvents.WOLF_ARMOR_REPAIR, 0.5f, 1f)
        funnyBounce()
    }
    fun removePumpkinArmor() {
        if (pumpkinArmor > 0) (level() as? ServerLevel)?.let{ level ->
            val drop = SeedPacketItem.stackFor(PazEntities.PUMPKIN)
            val itemEntity = ItemEntity(level, x, y + 0.5, z, drop)
            level.addFreshEntity(itemEntity)
        }
        pumpkinArmor = 0f
        pumpkinEntityData = null
        playSound(SoundEvents.PUMPKIN_CARVE, 0.5f, 1f)
    }

    fun restorePumpkinFromArmor(asItem: Boolean = false) {
        val armor = pumpkinArmor
        val pumpkinData = pumpkinEntityData ?: return
        if (armor <= 0f) return
        val level = level() as? ServerLevel?: return
        if (asItem) {
            val drop = SeedPacketItem.stackFor(pumpkinData.type()).also { pumpkinData.copyTagWithoutId().getString("CustomName").getOrNull()
                ?.let { name -> it.set(DataComponents.CUSTOM_NAME, Component.literal(name)) } }
            val itemEntity = ItemEntity(level, x, y + 0.5, z, drop)
            level.addFreshEntity(itemEntity)
            return
        }
        val pumpkin = pumpkinData.type().create(level, EntitySpawnReason.LOAD) ?: return
        pumpkinData.loadInto(pumpkin)
        pumpkin.setPos(x, y, z)
        if (pumpkin is Plant) {
            pumpkin.getAttribute(Attributes.MAX_HEALTH)?.baseValue = maxOf(pumpkin.maxHealth, armor).toDouble()
            pumpkin.state = PlantState.IDLE
            pumpkin.health = armor
            pumpkin.yRot = yRot
            pumpkin.yHeadRot = yHeadRot
            pumpkin.yBodyRot = yBodyRot
            (this.owner as? Player)?.let { pumpkin.tame(it) }
        }
        if (level.addFreshEntity(pumpkin)) {
            pumpkinArmor = 0f
            pumpkinEntityData = null
        } else pumpkin.discard()
    }

    /**
     * @param sunAmount the amount of sun used to heal.
     * @return the amount of unused sun.
     */
    fun sunHeal(sunAmount: Int = 1): Boolean {
        val healingMultiplier = 4f
        val healingAmount = sunAmount * healingMultiplier
        val success = health < maxHealth
        if (success) addParticlesAroundSelf(particle = ParticleTypes.HAPPY_VILLAGER)
        heal(healingAmount)
        return success
    }

    fun awardSeedPacket(player: Player) {
        val level = level() as? ServerLevel ?: return
        receivedSun = 0
        receivedWater = 0
        SeedMutationManager.resolve(this).forEach { stack ->
            level.addFreshEntity(ItemEntity(level, x, y + 0.5, z, stack))
        }
        playSound(SoundEvents.ROOTED_DIRT_BREAK)
        if (player is ServerPlayer) PazCriteria.GROW_SEEDS.trigger(player, true)
    }

    open fun sunRequiredForSeeds(): Int {
        return Mth.floor(
            Mth.floor(PazConfig.getSunCost(type)*2f).coerceAtLeast(4) *
            if (receivedWater > 1) PazConfig.HYDRATION_SUN_REDUCTION.toFloat() else 1f// receive a bonus for larger water sources that reduces the sun needed by half.
        )
    }

    open fun timeRequiredForSeeds() : Int {
        val sunCost = PazConfig.getSunCost(type)
        val zenBuff = getBlockBelow().`is`(PazBlocks.ZEN_PLANT_POT)
        return PazConfig.getGrowTime(sunCost, zenBuff)
    }

    fun testGrowConditions(): PlantGrowNeeds {
        if (!canProduceSeeds()) return PlantGrowNeeds.CANNOT_GROW
        val farmBlock = getBlockBelow()
        if (!farmBlock.`is`(PazTags.BlockTags.FARMABLE) || !isTame) return PlantGrowNeeds.SOIL
        if (receivedWater <= 0) {
            if (exposedToRain()) receivedWater+=1
            return PlantGrowNeeds.WATER
        }
        if (seedGrowCooldown > 0) {
            --seedGrowCooldown
            if (coffeeBuff>0) coffeeBuff = 0
            return PlantGrowNeeds.TIME
        }
        return PlantGrowNeeds.SUN
    }

    fun calculateRollFriction() {
        val motion = deltaMovement
        if (motion.horizontalDistance() > 1.0e-4) {
            setDeltaMovement(motion.x * ROLL_FRICTION, motion.y, motion.z * ROLL_FRICTION)
        }
        if (deltaMovement.length() < 0.085 && leashHolder == null) stopRoll()
    }
    fun updateRollModifiers() {
        if (rolling) {
            //val friction = AttributeModifier(ROLLING_ID, -100.0, AttributeModifier.Operation.ADD_VALUE)
            //getAttribute(Attributes.FRICTION_MODIFIER)?.let { if (!it.hasModifier(ROLLING_ID)) it.addTransientModifier(friction) }
            getAttribute(Attributes.BOUNCINESS)?.let { if (!it.hasModifier(ROLLING_ID)) it.addTransientModifier(BOUNCINESS_MODIFIER) }
            getAttribute(Attributes.KNOCKBACK_RESISTANCE)?.let { if (!it.hasModifier(ROLLING_ID)) it.addTransientModifier(KNOCK_BACK_MODIFIER) }
            getAttribute(Attributes.STEP_HEIGHT)?.let { if (!it.hasModifier(ROLLING_ID)) it.addTransientModifier(STEP_HEIGHT_MODIFIER) }
        }
        else {
            //getAttribute(Attributes.FRICTION_MODIFIER)?.removeModifier(ROLLING_ID)
            getAttribute(Attributes.BOUNCINESS)?.removeModifier(ROLLING_ID)
            getAttribute(Attributes.KNOCKBACK_RESISTANCE)?.removeModifier(ROLLING_ID)
            getAttribute(Attributes.STEP_HEIGHT)?.removeModifier(ROLLING_ID)
        }
    }
    open fun stopRoll() {
        rolling = false
        deltaMovement = Vec3.ZERO
    }
    /** if on invalid ground plant should start to suffocate */
    fun onValidGround() : Boolean {
        return canWalk() || (canSurviveOn(getBlockBelow()) && if (canBreatheUnderwater()) isInWater || onGround() else onGround()) || (attachedEntity != null) || hasPumpkinArmor() || vehicle?.`is`(PazEntities.PLANT_POT_MINECART) == true
    }

    fun sunIsVisible() : Boolean {
        return level().isBrightOutside && level().getBrightness(LightLayer.SKY, BlockPos.containing(x, eyeY, z)) >= 7
    }
    fun exposedToRain(): Boolean = level().isRainingAt(blockPosition().above())
    open fun canLookAround(): Boolean = !rolling
    open fun canWalk(): Boolean = false
    open fun sleepsDuringNight(): Boolean = false
    open fun sleepsDuringDay(): Boolean = this.`is`(PazTags.EntityTypes.MUSHROOM)
    open fun canSurviveOn(block: BlockState) : Boolean = canWalk() || block.`is`(PLANTABLE)
    open fun canPlaceOn(block: BlockState) : Boolean = canSurviveOn(block)
    open fun canProduceSeeds(): Boolean = true
    open fun clampToGrid() = !canWalk() && !rolling && onValidGround() && !isOverlappingWithOther()
    open fun cooldownFinished() {}
    open fun rollingFriction(): Float = 0.5f
    override fun shouldDiscardFriction(): Boolean {
        return rolling || super.shouldDiscardFriction()
    }

    fun updatePlantPower(level: ServerLevel, nearFlag: Boolean) {
        if (nearFlag != poweredUp) {
            poweredUp = nearFlag
            if (poweredUp) addParticlesAroundSelf(particle = PazServerParticles.POWERED_UP)
        }
    }

    private fun hasNearbyPlantzFlag(level: ServerLevel): Boolean {
        val flagPos = level.poiManager.findClosest(
            { it.`is`(PLANTZ_FLAG) },
            blockPosition(),
            FlagBlockEntity.FLAG_POWER_RANGE.toInt(),
            PoiManager.Occupancy.ANY
        ).orElse(null) ?: return false

        return level.getBlockState(flagPos).`is`(PazBlocks.PLANTZ_FLAG_BLOCK)
    }

    /** Safely get a block state by using [net.minecraft.world.level.chunk.ChunkSource]
     * Prevents game from hanging when trying to process block states when saving */
    fun safeGetBlockState(pos: BlockPos): BlockState {
        val chunkX = SectionPos.blockToSectionCoord(pos.x)
        val chunkZ = SectionPos.blockToSectionCoord(pos.z)
        val chunk = level().chunkSource.getChunkNow(chunkX, chunkZ)
        return chunk?.getBlockState(pos) ?: Blocks.AIR.defaultBlockState()
    }

    fun getBlockBelow(): BlockState {
        val feetY = y - 0.001
        val blockBelowPos = BlockPos.containing(x, feetY, z)
        return safeGetBlockState(blockBelowPos)
    }

    fun isOverEntityLimit(): Boolean {
        val level = level() as? ServerLevel?: return false
        val entityLimit = PazConfig.getEntityLimit(type)
        if (entityLimit > -1) {
            val nearbySameTypePlants = level.allEntities.filter {
                it is Plant && it.type == type && it.isAlive && (PazConfig.COOP_PLANTING || it.owner == this.owner) && this.blockPosition()
                    .distToCenterSqr(it.position()) < 32.0 * 32.0
            }.size
            return nearbySameTypePlants >= entityLimit
        }
        return false
    }

    // whether another plant is in the same block space as this one
    fun isOverlappingWithOther(): Boolean {
        if (canWalk() || rolling) return false
        val otherPlantsAtPos = level().getEntitiesOfClass(Plant::class.java, AABB(blockPosition())) { it != this }
        return otherPlantsAtPos.any { !(it.canWalk() || it.rolling) && it.isAlive && !it.isDeadOrDying && boundingBox.clampSize().intersects(it.boundingBox.clampSize()) }
    }

    override fun finalizeSpawn(
        level: ServerLevelAccessor,
        difficulty: DifficultyInstance,
        spawnReason: EntitySpawnReason,
        groupData: SpawnGroupData?
    ): SpawnGroupData? {
        if (spawnReason == EntitySpawnReason.SPAWN_ITEM_USE) state = PlantState.INIT
        if (spawnReason == EntitySpawnReason.NATURAL) {
            val yaw = Direction.getRandom(random).toYRot()
            yRot = yaw
        }

        return groupData
    }

    override fun checkDespawn() {
        super.checkDespawn()
    }
    open fun attackedWithGlove(attacker: LivingEntity, item: ItemStack, hand: InteractionHand) {
        funnyBounce()
    }
    override fun skipAttackInteraction(source: Entity): Boolean {
        val item = source.weaponItem ?: ItemStack.EMPTY
        if (source is Player && this.hasSameRootOwner(source) && item.`is`(PazItems.GARDENING_GLOVE)) {
            source.playSound(SoundEvents.PLAYER_ATTACK_NODAMAGE)
            if (!isAttached()) attackedWithGlove(source, item, source.usedItemHand)
            return true
        }
        return super.skipAttackInteraction(source)
    }

    override fun mobInteract(player: Player, hand: InteractionHand): InteractionResult {
        val itemStack = player.getItemInHand(hand)
        val level = level()
        val growNeeds = testGrowConditions()

        if (!isAttached()) {
            // shovel interaction
            if (itemStack.`is`(ItemTags.SHOVELS)) {
                if (!verifyOwner(player)) return InteractionResult.FAIL
                val success = dropAsSeedPacketItem(force = !player.isCreative)
                if (success) {
                    // apply tool damage base on how damaged the plant was
                    itemStack.hurtAndBreak(4, player, hand.asEquipmentSlot())
                    playSound(if (getBlockBelow().fluidState.isFull) SoundEvents.BUCKET_FILL
                    else SoundEvents.ROOTED_DIRT_BREAK)
                    (level as? ServerLevel)?.let {
                        addParticlesAroundSelf(
                            it, ParticleTypes.DUST_PLUME, verticalSpreadScale = 0.5, height = 0f
                        )
                        it.sendParticles(BlockParticleOption(
                            ParticleTypes.BLOCK, getBlockBelow()),
                            x, y+0.05, z, 16, 0.25,0.0,0.25, 0.4)
                    }

                }
                if (player is ServerPlayer) PazCriteria.RELOCATION.trigger(player, success)
                return InteractionResult.SUCCESS_SERVER
            }
            if (itemStack.`is`(Items.SHEARS)) {
                if (hasPumpkinArmor()) {
                    removePumpkinArmor()
                    return InteractionResult.SUCCESS
                }
            }

            // sun iteration
            if (processSunItem(player, itemStack, hand, growNeeds)) return InteractionResult.SUCCESS

            // water interaction
            if (processWateringItem(player, itemStack, hand, growNeeds)) return InteractionResult.SUCCESS

            // glove interaction


            // seed + held glove interactions
            val result = processSeedPacketInteraction(player, itemStack, hand)
            if (result == PacketInteractionResult.SUCCESS) {
                if (itemStack.`is`(PazItems.GARDENING_GLOVE)) GardeningGloveItem.removePlant(itemStack, player, hand)
                else itemStack.consume(1, player)
                return InteractionResult.SUCCESS
            }
            if (result == PacketInteractionResult.FAIL) if (processGloveItem(player, itemStack, hand)) return InteractionResult.SUCCESS

            //pot helmet interaction
            if (
                hand == InteractionHand.MAIN_HAND
                && itemStack.isEmpty
                && player.canWearPlant()
                && player.isSecondaryUseActive
            ) {
                if (!verifyOwner(player)) return InteractionResult.FAIL
                if (attachToEntity(player)) {
                    playSound(SoundEvents.ARMOR_EQUIP_TURTLE.value())// TODO custom sounds
                    return InteractionResult.SUCCESS_SERVER
                }
                return InteractionResult.CONSUME
            }
        }
        return super.mobInteract(player, hand)
    }

    fun attachToEntity(entity: LivingEntity): Boolean {
        if (level().isClientSide || isRemoved || isAttached()) return false
        if (entity.level() !== level() || !entity.canWearPlant() || PlantHeadAttachment.hasWornPlant(entity)) return false
        stopRiding()
        restoreAttachment(entity)
        entity.positionPlant(this)
        onAttachmentChanged()
        return true
    }

    fun restoreAttachment(wearer: LivingEntity) {
        attachedPlayerReference = EntityReference.of(wearer)
        PlantHeadAttachment.link(wearer, this)
    }

    fun detachFromEntity() {
        if (level().isClientSide) return
        val reference = attachedPlayerReference ?: return
        EntityReference.getLivingEntity(reference, level())?.let { wearer ->
            if ((wearer as PlantHeadAttachment).`plantz$getPlantPointer`() === this) PlantHeadAttachment.link(wearer, null)
        }
        attachedPlayerReference = null
        yRot = clampYRot(yRot, true)
        yHeadRot = clampYRot(yHeadRot, true)
        yBodyRot = clampYRot(yBodyRot, true)
        onAttachmentChanged()
    }

    open fun onAttachmentChanged() {}

    private fun tickAttachment(level: ServerLevel): Boolean {
        val wearer = EntityReference.getLivingEntity(attachedPlayerReference, level)// searches all levels
        if (wearer == null) {
            remove(RemovalReason.UNLOADED_WITH_PLAYER)
            return false
        }
        val worn = PlantHeadAttachment.wornPlant(wearer)
        if (wearer.level() !== level) {
            when {
                worn === this -> PlantHeadAttachment.stash(wearer)
                worn == null && !PlantHeadAttachment.hasWornPlant(wearer) -> {
                    (wearer as PlantHeadAttachment).`plantz$setPendingPlant`(PlantHeadAttachment.serializePlant(this))
                    remove(RemovalReason.UNLOADED_WITH_PLAYER)
                }
                else -> remove(RemovalReason.UNLOADED_WITH_PLAYER)// wearer already carries a copy of us
            }
            return false
        }
        when {
            worn == null -> PlantHeadAttachment.link(wearer, this)
            worn !== this -> {
                attachedPlayerReference = null
                dropAsSeedPacketItem(force = true, dropPumpkin = true)
                return false
            }
        }
        if (!wearer.canWearPlant()) {
            detachFromEntity()
            if (dropAsSeedPacketItem(force = true, dropPumpkin = true)) playSound(SoundEvents.ROOTED_DIRT_BREAK)
            return false
        }
        return true
    }

    override fun shouldTryTeleportToOwner(): Boolean = false

    override fun remove(reason: RemovalReason) {
        super.remove(reason)
        if (reason != RemovalReason.UNLOADED_WITH_PLAYER) detachFromEntity()
    }

    override fun die(source: DamageSource) {
        super.die(source)
        if (source.entity is Player) {
            val sunCost = PazConfig.getSunCost(type)
            val level = level() as? ServerLevel
            if (level!=null) Sun.award(level, position(), (sunCost/2) - random.nextInt(0,1))
        }
    }

    fun verifyOwner(player: Player): Boolean {
        if (!isTame || (player != owner && !PazConfig.COOP_PLANTING)) {
            if (!level().isClientSide) player.sendOverlayMessage(Component.translatable("message.plantz.not_yours", name.copy().withStyle(ChatFormatting.BOLD)).withStyle(ChatFormatting.RED))
            return false
        }
        return true
    }

    fun hasSameOwner(target: Entity): Boolean {
        return this.hasSameRootOwner(target)
    }

    /**
     * Write only the save data that should survive being dug up into a seed packet.
     * Keys written here are loaded back into the plant when the packet is planted.
     */
    open fun saveRetainedData(tag: CompoundTag) {
        if (tier.value > 0) tag.putInt("tier", tier.ordinal)
    }

    fun dropAsSeedPacketItem(force: Boolean = false, dropPumpkin: Boolean = false): Boolean {
        val level = level() as? ServerLevel ?: return false
        if (force || customName!=null) {// Spawn a seed packet item containing this plant's data
            val drop = SeedPacketItem.stackFor(this.type, CompoundTag().also { saveRetainedData(it) }).also { if (customName!=null) it.set(DataComponents.CUSTOM_NAME, customName) }
            val itemEntity = ItemEntity(level, x, y + 0.5, z, drop)
            level.addFreshEntity(itemEntity)
        }
        restorePumpkinFromArmor(asItem = dropPumpkin)
        this.discard()
        return true
    }

    fun addParticlesAroundSelf(
        level: Level = level(),
        particle: ParticleOptions = ParticleTypes.SPLASH,
        amount: IntRange = 8..9,
        horizontalSpreadScale: Double = 1.0,
        verticalSpreadScale: Double = 1.0,
        height: Float = 0.2f,
        speed: Double = 0.0,
    ) {
        if (level is ServerLevel) {
            level.sendParticles(
                particle,
                x, y + height + bbHeight*0.5, z,
                amount.random(),
                horizontalSpreadScale/4, verticalSpreadScale/2, horizontalSpreadScale/4,
                speed
            )
        }
        else repeat(amount.random()) {
            val px = getRandomX(horizontalSpreadScale)
            val py = y + height + random.nextDouble() * bbHeight * verticalSpreadScale
            val pz = getRandomZ(horizontalSpreadScale)
            // Random offsets for velocity
            val xa = random.nextGaussian() * 0.02
            val ya = random.nextGaussian() * 0.02
            val za = random.nextGaussian() * 0.02

            level.addParticle(
                particle,
                px, py, pz,
                xa, ya, za,
            )
        }
    }
}
