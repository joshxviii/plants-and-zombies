package joshxviii.plantz

import joshxviii.plantz.networking.MailboxListResponsePayload
import joshxviii.plantz.networking.SendMailRequestPayload
import joshxviii.plantz.networking.SendMailRequestPayload.Companion.handleSendMailPacket
import joshxviii.plantz.networking.SendMailResponsePayload
import joshxviii.plantz.networking.OpenOptionsScreenPayload
import joshxviii.plantz.networking.ReleaseLawnMowerPayload
import joshxviii.plantz.networking.ReleaseLawnMowerPayload.Companion.handleReleaseLawnMowerPacket
import joshxviii.plantz.networking.ServerConfigResponsePayload
import joshxviii.plantz.networking.UpdateCollectionBoxPayload
import joshxviii.plantz.networking.UpdateCollectionBoxPayload.Companion.handleUpdateCollectionBoxPacket
import joshxviii.plantz.networking.UpdateLetterPayload
import joshxviii.plantz.networking.UpdateLetterPayload.Companion.handleUpdateLetterPacket
import joshxviii.plantz.networking.ZombieRaidClientData
import joshxviii.plantz.networking.ZombieRaidResponsePayload
import joshxviii.plantz.platform.PazPlatform
import java.util.UUID

object PazNetwork {

    object ZombieRaidClientCache {
        private val active = mutableMapOf<UUID, ZombieRaidClientData>()

        fun get() = active.values.firstOrNull()
        fun get(id: UUID) = active[id]
        fun put(data: ZombieRaidClientData) { active[data.id] = data }
        fun remove(id: UUID) { active.remove(id) }
        fun clear() { active.clear() }

        fun isActive() = active.isNotEmpty()
    }

    fun initialize() {
        // Register server payloads and receivers
        PazPlatform.registerServerboundPayload(SendMailRequestPayload.ID, SendMailRequestPayload.STREAM_CODEC, ::handleSendMailPacket)
        PazPlatform.registerServerboundPayload(UpdateCollectionBoxPayload.ID, UpdateCollectionBoxPayload.STREAM_CODEC, ::handleUpdateCollectionBoxPacket)
        PazPlatform.registerServerboundPayload(UpdateLetterPayload.ID, UpdateLetterPayload.STREAM_CODEC, ::handleUpdateLetterPacket)
        PazPlatform.registerServerboundPayload(ReleaseLawnMowerPayload.ID, ReleaseLawnMowerPayload.STREAM_CODEC, ::handleReleaseLawnMowerPacket)

        // Register client payloads
        PazPlatform.registerClientboundPayload(SendMailResponsePayload.ID, SendMailResponsePayload.STREAM_CODEC)
        PazPlatform.registerClientboundPayload(MailboxListResponsePayload.ID, MailboxListResponsePayload.STREAM_CODEC)
        PazPlatform.registerClientboundPayload(ServerConfigResponsePayload.ID, ServerConfigResponsePayload.STREAM_CODEC)
        PazPlatform.registerClientboundPayload(ZombieRaidResponsePayload.ID, ZombieRaidResponsePayload.STREAM_CODEC)
        PazPlatform.registerClientboundPayload(OpenOptionsScreenPayload.ID, OpenOptionsScreenPayload.STREAM_CODEC)
    }
}