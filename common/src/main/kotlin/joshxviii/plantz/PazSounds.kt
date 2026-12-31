package joshxviii.plantz

import joshxviii.plantz.entity.gnome.GnomeSoundVariant
import net.minecraft.core.Holder
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents

object PazSounds {

    @JvmField val WATERING_CAN = register("item.watering_can")
    @JvmField val DYE_BLASTER = register("item.dye_blaster")

    @JvmField val BALLOON_INFLATE = register("item.balloon.inflate")
    @JvmField val BALLOON_POP = register("item.balloon.pop")

    @JvmField val ROLLER_SKATE_GRIND = register("item.roller_skates.grind")
    @JvmField val ROLLER_SKATE_GRIND_START = register("item.roller_skates.grind_start")

    @JvmField val PROJECTILE_SHOOT = register("entity.projectile.shoot")
    @JvmField val PROJECTILE_HIT_CONE = register("entity.projectile.hit_cone")
    @JvmField val PROJECTILE_HIT_BUCKET = register("entity.projectile.hit_bucket")
    @JvmField val PROJECTILE_HIT_PAPER = registerForHolder("entity.projectile.hit_paper")

    @JvmField val ELECTRIC_ZAP = register("entity.projectile.electric_zap")
    @JvmField val MISSILE_EXPLODE = registerForHolder("entity.projectile.missile.explode")

    @JvmField val CHOMPER_ATTACK = register("entity.chomper.attack")
    @JvmField val SCAREDYSHROOM_HIDE = register("entity.scaredyshroom.hide")
    @JvmField val SCAREDYSHROOM_PEEK = register("entity.scaredyshroom.peek")
    @JvmField val BONKCHOY_WINDUP = register("entity.bonkchoy.windup")
    @JvmField val BONKCHOY_HARD_PUNCH = register("entity.bonkchoy.hardpunch")
    @JvmField val BONKCHOY_LIGHT_PUNCH = register("entity.bonkchoy.lightpunch")

    @JvmField val ZOMBIE_EATS = register("entity.zombie.eat")

    @JvmField val BROWNCOAT_AMBIENT = register("entity.browncoat.ambient")
    @JvmField val BROWNCOAT_HURT = register("entity.browncoat.hurt")
    @JvmField val BROWNCOAT_DEATH = register("entity.browncoat.death")
    @JvmField val DIGGER_ZOMBIE_AMBIENT = register("entity.digger_zombie.ambient")
    @JvmField val DIGGER_ZOMBIE_HURT = register("entity.digger_zombie.hurt")
    @JvmField val DIGGER_ZOMBIE_DEATH = register("entity.digger_zombie.death")
    @JvmField val ZOMBIE_YETI_AMBIENT = register("entity.zombie_yeti.ambient")
    @JvmField val ZOMBIE_YETI_HURT = register("entity.zombie_yeti.hurt")
    @JvmField val ZOMBIE_YETI_DEATH = register("entity.zombie_yeti.death")
    @JvmField val BACKUP_DANCER_AMBIENT = register("entity.backup_dancer.ambient")
    @JvmField val BACKUP_DANCER_HURT = register("entity.backup_dancer.hurt")
    @JvmField val BACKUP_DANCER_DEATH = register("entity.backup_dancer.death")
    @JvmField val DISCO_ZOMBIE_AMBIENT = register("entity.disco_zombie.ambient")
    @JvmField val DISCO_ZOMBIE_HURT = register("entity.disco_zombie.hurt")
    @JvmField val DISCO_ZOMBIE_DEATH = register("entity.disco_zombie.death")
    @JvmField val DISCO_ZOMBIE_BOOGIE = register("entity.disco_zombie.boogie")
    @JvmField val DISCO_ZOMBIE_SUMMON = register("entity.disco_zombie.summon")
    @JvmField val IMP_AMBIENT = register("entity.imp.ambient")
    @JvmField val IMP_HURT = register("entity.imp.hurt")
    @JvmField val IMP_DEATH = register("entity.imp.death")
    @JvmField val IMP_DISCO_EXPLOSION = register("entity.imp.disco_explosion")
    @JvmField val ALL_STAR_AMBIENT = register("entity.all_star.ambient")
    @JvmField val ALL_STAR_HURT = register("entity.all_star.hurt")
    @JvmField val ALL_STAR_DEATH = register("entity.all_star.death")
    @JvmField val ALL_STAR_WHISTLE = register("entity.all_star.whistle")
    @JvmField val ENGINEER_BUILD = register("entity.engineer.build")
    @JvmField val PIRATE_CAPTAIN_AMBIENT = register("entity.pirate_captain.ambient")
    @JvmField val PIRATE_CAPTAIN_HURT = register("entity.pirate_captain.hurt")
    @JvmField val PIRATE_CAPTAIN_DEATH = register("entity.pirate_captain.death")
    @JvmField val PIRATE_CAPTAIN_GHOST_AMBIENT = register("entity.pirate_captain_ghost.ambient")
    @JvmField val PIRATE_CAPTAIN_GHOST_HURT = register("entity.pirate_captain_ghost.hurt")
    @JvmField val ZOMBIE_TURRET_SHOOT = register("entity.zombie_turret.shoot")
    @JvmField val ROBO_ZOMBIE_AMBIENT = register("entity.robo_zombie.ambient")
    @JvmField val ROBO_ZOMBIE_HURT = register("entity.robo_zombie.hurt")
    @JvmField val ROBO_ZOMBIE_DEATH = register("entity.robo_zombie.death")
    @JvmField val ROBO_ZOMBIE_SHOOT = register("entity.robo_zombie.shoot")
    @JvmField val SUPER_BRAINZ_AMBIENT = register("entity.super_brainz.ambient")
    @JvmField val SUPER_BRAINZ_HURT = register("entity.super_brainz.hurt")
    @JvmField val SUPER_BRAINZ_DEATH = register("entity.super_brainz.death")
    @JvmField val SUPER_BRAINZ_PUNCH = register("entity.super_brainz.punch")
    @JvmField val SUPER_BRAINZ_LAZER = register("entity.super_brainz.lazer")
    @JvmField val GARGANTUAR_AMBIENT = register("entity.gargantuar.ambient")
    @JvmField val GARGANTUAR_HURT = register("entity.gargantuar.hurt")
    @JvmField val GARGANTUAR_DEATH = register("entity.gargantuar.death")
    @JvmField val GARGANTUAR_DIG = register("entity.gargantuar.dig")

    @JvmField var GNOME_SOUNDS: Map<GnomeSoundVariant, GnomeSoundVariant.GnomeSoundSet> = registerGnomeSoundVariants()
    @JvmField var GNOME_JUMP = register("entity.gnome.jump")

    @JvmField val LAWN_MOWER_START = register("entity.lawn_mower.start")
    @JvmField val LAWN_MOWER_MOW = register("entity.lawn_mower.mow")

    @JvmField val HYPNOTIZED = register("event.mob_effect.hypnotized")
    @JvmField val APPLY_ZOMBIE_OMEN = register("event.mob_effect.zombie_omen")

    @JvmField val SUN_PICKUP = register("entity.sun.pickup")

    @JvmField val PLANT_GLOW = register("entity.plant.glow")
    @JvmField val PLANT_GENERATE_SUN = register("entity.plant.generate_sun")
    @JvmField val PLANT_HURT = register("entity.plant.hurt")
    @JvmField val PLANT_EXPLODE = registerForHolder("entity.plant_explode")
    @JvmField val POTATOMINE_EXPLODE = registerForHolder("entity.potatomine.explode")
    @JvmField val SNOWCHUNK_HIT = registerForHolder("entity.snowchunk")

    @JvmField var TACO_REWARD = register("event.raid.taco_reward")

    @JvmField val MUSIC_DISC_GRASSY_GROOVE = registerForHolder("music_disc.grassy_groove")

    @JvmField val GNOME_SPACE_MUSIC = registerForHolder("music.gnome_space")

    @JvmField val RAID_MUSIC_LOW = registerForHolder("music.raid.low")
    @JvmField val RAID_MUSIC_MEDIUM = registerForHolder("music.raid.medium")
    @JvmField val RAID_MUSIC_HIGH = registerForHolder("music.raid.high")
    @JvmField val RAID_MUSIC_BUCKET = registerForHolder("music.raid.bucket")
    @JvmField val RAID_MUSIC_HALFTIME = registerForHolder("music.raid.halftime")
    @JvmField val RAID_MUSIC_DISCO = registerForHolder("music.raid.disco")
    @JvmField val RAID_MUSIC_WINTER = registerForHolder("music.raid.winter")
    @JvmField val RAID_MUSIC_ZOMBOWEEN = registerForHolder("music.raid.zomboween")
    @JvmField val RAID_MUSIC_PIRATE = registerForHolder("music.raid.pirate")
    @JvmField val RAID_MUSIC_ARMY = registerForHolder("music.raid.army")
    @JvmField val RAID_MUSIC_LEAGUE = registerForHolder("music.raid.league")
    @JvmField val RAID_MUSIC_ZOMBOSS = registerForHolder("music.raid.zomboss")

    @JvmField val SPECIAL_WAVE = registerForHolder("event.raid.special_wave")// TODO: Custom sounds
    @JvmField val BOSS_SPAWN = registerForHolder("event.raid.boss_spawn")// TODO: Custom sounds
    @JvmField val RAID_VICTORY = registerForHolder("event.raid.victory")
    @JvmField val RAID_DEFEAT = registerForHolder("event.raid.defeat")

    private fun registerGnomeSoundVariants(): Map<GnomeSoundVariant, GnomeSoundVariant.GnomeSoundSet> {
        return GnomeSoundVariant.entries.associateWith { soundVariant ->
            val id = soundVariant.serializedName
            GnomeSoundVariant.GnomeSoundSet(
                ambientSound = registerForHolder("entity.gnome.$id.ambient"),
                deathSound   = registerForHolder("entity.gnome.$id.death"),
                hurtSound    = registerForHolder("entity.gnome.$id.hurt"),
                jumpSound    = registerForHolder("entity.gnome.$id.jump"),
                stepSound    = SoundEvents.WOLF_STEP
            )
        }
    }

    fun register(name: String): SoundEvent {
        val soundId = pazResource(name)
        return Registry.register(BuiltInRegistries.SOUND_EVENT, soundId, SoundEvent.createVariableRangeEvent(soundId))
    }

    fun registerForHolder(name: String): Holder.Reference<SoundEvent> {
        val soundId = pazResource(name)
        return Registry.registerForHolder(BuiltInRegistries.SOUND_EVENT, soundId, SoundEvent.createVariableRangeEvent(soundId))
    }

    fun initialize() {

    }
}