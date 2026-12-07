package joshxviii.plantz.audio

import joshxviii.plantz.PazSounds
import joshxviii.plantz.entity.blueprint_machines.LawnMower
import net.minecraft.client.Minecraft
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance
import net.minecraft.client.resources.sounds.SoundInstance
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.LivingEntity

class LawnMowerSoundInstance(
    private val mower: LawnMower,
) : AbstractTickableSoundInstance(PazSounds.LAWN_MOWER_MOW, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom()) {

    var finished = false
        private set

    init {
        looping = true
        delay = 0
        volume = 1.0f
        pitch = 1.0f
        attenuation = SoundInstance.Attenuation.LINEAR
        x = mower.x
        y = mower.y
        z = mower.z
    }

    override fun canStartSilent(): Boolean = true

    override fun tick() {
        if (mower.isRemoved || !mower.isMowing) {
            finish()
            return
        }
        x = mower.x
        y = mower.y
        z = mower.z
    }

    private fun finish() {
        finished = true
        stop()
    }
}

object LawnMowerSoundManager {
    private val sounds = HashMap<LawnMower, LawnMowerSoundInstance>()

    fun tick(minecraft: Minecraft) {
        val level = minecraft.level
        if (level == null) {
            sounds.clear()
            return
        }

        sounds.entries.removeIf { (mower, sound) -> mower.isRemoved || sound.finished }

        val soundManager = minecraft.soundManager
        level.entitiesForRendering().forEach { entity ->
            if (entity !is LawnMower) return@forEach
            val mowing = entity.isMowing
            val existing = sounds[entity]
            if (existing == null && mowing) {
                val sound = LawnMowerSoundInstance(entity)
                sounds[entity] = sound
                soundManager.play(sound)
            }
        }
    }
}
