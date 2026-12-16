package joshxviii.plantz.client

import joshxviii.plantz.PazServerParticles
import joshxviii.plantz.particles.*
import joshxviii.plantz.pazResource
import joshxviii.plantz.platform.PazClientPlatform
import net.minecraft.client.particle.CritParticle
import net.minecraft.client.particle.ParticleRenderType
import net.minecraft.client.particle.SpellParticle
import net.minecraft.client.particle.SplashParticle

object PazParticles {
    @JvmField
    val ELECTRIC_ARC = ParticleRenderType(pazResource("electric_arc").toString(), "electric_arc")
    @JvmField
    val BEAM = ParticleRenderType(pazResource("beam").toString(), "beam")
    @JvmField
    val TRAIL = ParticleRenderType(pazResource("trail").toString(), "trail")

    fun registerAll() {
        // particle groups
        PazClientPlatform.registerParticleGroup(ELECTRIC_ARC) {
            ElectricArcParticleGroup(it)
        }
        PazClientPlatform.registerParticleGroup(BEAM) {
            BeamParticleGroup(it)
        }
        PazClientPlatform.registerParticleGroup(TRAIL) {
            TrailParticleGroup(it)
        }

        // particle providers
        PazClientPlatform.registerParticleProvider(PazServerParticles.BUTTER_DRIP) { sprite ->
            SplashParticle.Provider(sprite)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.CHILLED) { sprite ->
            SplashParticle.Provider(sprite)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.PEA_HIT) { spriteSet ->
            PeaParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.ICE_PEA_HIT) { spriteSet ->
            PeaParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.FIRE_PEA_HIT) { spriteSet ->
            PeaParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.ELECTRIC_PEA_HIT) { spriteSet ->
            PeaParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.HYPNO_SPORE) { spriteSet ->
            HypnoSporeParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.SPORE) { spriteSet ->
            SporeParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.SPORE_HIT) {
            spriteSet -> CritParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.FUME_BUBBLE) { spriteSet ->
            FumeBubbleParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.EMBER) { spriteSet ->
            EmberParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.ELECTRIFIED) { spriteSet ->
            ElectrifiedParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.ELECTRIC_ARC) { _ ->
            ElectricArcParticle.Provider()
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.BEAM) { _ ->
            BeamParticle.Provider()
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.TRAIL) { _ ->
            TrailParticle.Provider()
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.ENERGIZED) { spriteSet ->
            EnergizedParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.POWERED_UP) { spriteSet ->
            PoweredUpParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.POP) { sprite ->
            PopParticle.Provider(sprite)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.SLEEP) { spriteSet ->
            SleepParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.NOTIFY) { spriteSet ->
            NotifyParticle.Provider(spriteSet)
        }
        PazClientPlatform.registerParticleProvider(PazServerParticles.NEEDS_SUN) { spriteSet ->
            NotifyParticle.Provider(spriteSet)
        }
        PazClientPlatform.registerParticleProvider(PazServerParticles.NEEDS_WATER) { spriteSet ->
            NotifyParticle.Provider(spriteSet)
        }
        PazClientPlatform.registerParticleProvider(PazServerParticles.NEEDS_TIME) { spriteSet ->
            NotifyParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.NUKE_WAVE) { spriteSet ->
            NukeWaveParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.NUKE_BLAST) { spriteSet ->
            NukeBlastParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.NUKE_BLAST) { spriteSet ->
            NukeBlastParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.NUKE_SMOKE) { spriteSet ->
            NukeSmokeParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.PLASMA_BURST) { spriteSet ->
            PlasmaBurstParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.PAINT_BALL) { spriteSet ->
            PaintBallParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.CONFETTI) { spriteSet ->
            ConfettiParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.GRIND_SPARK) { spriteSet ->
            EmberParticle.Provider(spriteSet)
        }

        PazClientPlatform.registerParticleProvider(PazServerParticles.ZOMBIE_OMEN) { sprite ->
            SpellParticle.Provider(sprite)
        }
    }
}