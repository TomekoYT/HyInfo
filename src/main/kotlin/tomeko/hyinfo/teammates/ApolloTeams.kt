package tomeko.hyinfo.teammates

import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.lunarclient.apollo.team.v1.ResetTeamMembersMessage
import com.lunarclient.apollo.team.v1.TeamMember
import com.lunarclient.apollo.team.v1.UpdateTeamMembersMessage
import net.minecraft.client.Minecraft
//? if 1.8.9 {
/*import io.netty.buffer.Unpooled
import net.minecraft.client.network.NetHandlerPlayClient
import net.minecraft.network.PacketBuffer
import net.minecraft.network.play.client.C17PacketCustomPayload
import net.ornithemc.osl.networking.api.client.ClientConnectionEvents
import tomeko.hyinfo.event.ClientTickEvents
*///?} else {
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
//?}
import tomeko.hyinfo.config.HyInfoConfig
import tomeko.hyinfo.utils.Debug
import java.util.UUID
import com.google.protobuf.Any as ProtoAny

/**
 * Teammates sent by servers running Lunar Client's Apollo (its Team module), see
 * https://lunarclient.dev/apollo/developers/modules/team
 *
 * Apollo servers only talk to clients that register the `lunar:apollo` plugin channel, so we register it
 * and read the team packets the same way Lunar Client does. When the server sends a team, it is used
 * instead of guessing teammates from the tab list, in any game mode.
 */
object ApolloTeams {
    const val CHANNEL = "lunar:apollo"

    class Member(
        val uuid: UUID,
        /** Marker color as 0xRRGGBB, or null if the server didn't send one. */
        val rgb: Int?,
        /** Name sent by the server (only for teammates out of tracking range), or null. */
        val name: String?,
        /** Position sent by the server for teammates out of tracking range (feet), or null. */
        val x: Double?,
        val y: Double?,
        val z: Double?
    )

    @Volatile
    private var members: List<Member>? = null

    /** Whether Apollo teams may be used: the mod and the option are on. */
    val enabled: Boolean
        get() = HyInfoConfig.enabled && HyInfoConfig.apolloTeams

    /** Teammates the server sent (the viewer is not included), or null if there is no Apollo team. */
    fun members(): List<Member>? = if (enabled) members?.takeIf { it.isNotEmpty() } else null

    fun hasTeam(): Boolean = members() != null

    //? if 1.8.9 {
    /*// The connection we've sent our channel registration on
    private var registeredOn: NetHandlerPlayClient? = null
    *///?} else {
    class Payload(val data: ByteArray) : CustomPacketPayload {
        override fun type(): CustomPacketPayload.Type<Payload> = TYPE

        companion object {
            val TYPE = CustomPacketPayload.Type<Payload>(Identifier.fromNamespaceAndPath("lunar", "apollo"))

            // Apollo packets are raw protobuf bytes taking up the whole payload
            val CODEC: StreamCodec<FriendlyByteBuf, Payload> = StreamCodec.of(
                { buf, payload -> buf.writeBytes(payload.data) },
                { buf -> Payload(ByteArray(buf.readableBytes()).also { buf.readBytes(it) }) }
            )
        }
    }
    //?}

    fun register() {
        //? if 1.8.9 {
        /*// OSL only announces its channels through its own handshake, which Apollo servers don't understand,
        // so send the vanilla REGISTER message ourselves once per connection.
        ClientTickEvents.END_CLIENT_TICK.register { syncRegistration() }
        ClientConnectionEvents.DISCONNECT.register { reset() }
        *///?} else {
        PayloadTypeRegistry.clientboundPlay().register(Payload.TYPE, Payload.CODEC)
        // Registered per connection, so turning the option off takes effect on the next join.
        // Fabric announces the channel to the server (minecraft:register) when joining.
        ClientPlayConnectionEvents.INIT.register { _, _ ->
            if (enabled) ClientPlayNetworking.registerReceiver(Payload.TYPE) { payload, _ -> handle(payload.data) }
        }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> reset() }
        //?}
    }

    fun reset() {
        members = null
    }

    //? if 1.8.9 {
    /*private fun syncRegistration() {
        val mc = Minecraft.getMinecraft()
        val handler = mc.netHandler
        if (handler == null || mc.thePlayer == null) {
            registeredOn = null
            return
        }

        if (enabled && handler !== registeredOn) {
            handler.addToSendQueue(C17PacketCustomPayload("REGISTER", channelBuffer()))
            registeredOn = handler
        } else if (!enabled && handler === registeredOn) {
            handler.addToSendQueue(C17PacketCustomPayload("UNREGISTER", channelBuffer()))
            registeredOn = null
            reset()
        }
    }

    private fun channelBuffer() = PacketBuffer(Unpooled.wrappedBuffer(CHANNEL.toByteArray(Charsets.UTF_8)))
    *///?}

    /** Handles one `lunar:apollo` payload (a protobuf `Any`), on the client thread. */
    @JvmStatic
    fun handle(bytes: ByteArray) {
        if (!enabled) return

        val message = try {
            ProtoAny.parseFrom(bytes)
        } catch (e: Exception) {
            Debug.log("Couldn't read Apollo packet: $e")
            return
        }

        try {
            when {
                message.`is`(UpdateTeamMembersMessage::class.java) ->
                    members = message.unpack(UpdateTeamMembersMessage::class.java).membersList.map(::toMember)

                message.`is`(ResetTeamMembersMessage::class.java) -> reset()
            }
        } catch (e: Exception) {
            Debug.log("Couldn't read Apollo team packet: $e")
        }
    }

    private fun toMember(member: TeamMember): Member {
        val uuid = UUID(member.playerUuid.high64, member.playerUuid.low64)
        val rgb = if (member.hasMarkerColor()) member.markerColor.color and 0xFFFFFF else null
        val name = member.adventureJsonPlayerName.takeIf { it.isNotEmpty() }?.let(::plainText)
        val location = if (member.hasLocation()) member.location else null
        return Member(uuid, rgb, name, location?.x, location?.y, location?.z)
    }

    /** Plain text of an Adventure/vanilla JSON text component. */
    private fun plainText(json: String): String? = try {
        @Suppress("DEPRECATION") // JsonParser.parseString doesn't exist in 1.8.9's Gson
        val text = StringBuilder().also { collectText(JsonParser().parse(json), it) }.toString()
        text.takeIf { it.isNotBlank() }
    } catch (e: Exception) {
        null
    }

    private fun collectText(element: JsonElement, out: StringBuilder) {
        when {
            element.isJsonPrimitive -> out.append(element.asString)
            element.isJsonArray -> element.asJsonArray.forEach { collectText(it, out) }
            element.isJsonObject -> {
                val obj = element.asJsonObject
                obj.get("text")?.let { out.append(it.asString) }
                obj.get("extra")?.let { collectText(it, out) }
            }
        }
    }
}
