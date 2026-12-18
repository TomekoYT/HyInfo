package tomeko.hyinfo.location

import net.hypixel.modapi.HypixelModAPI
import net.hypixel.modapi.packet.impl.clientbound.ClientboundHelloPacket
import net.hypixel.modapi.packet.impl.clientbound.event.ClientboundLocationPacket
//? if forge {
/*import net.minecraftforge.common.MinecraftForge
import net.minecraftforge.fml.common.FMLCommonHandler
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent
import net.minecraftforge.fml.common.gameevent.TickEvent
import net.minecraftforge.fml.common.network.FMLNetworkEvent
*///?} elif ornithe {
//import net.ornithemc.osl.networking.api.client.ClientConnectionEvents
//?} else {
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
//?}
//? if !forge
import tomeko.hyinfo.config.HyInfoConfig
import tomeko.hyinfo.utils.Debug

object HypixelPackets {
    var onHypixel = false
        //? if !forge
        get() = HyInfoConfig.enabled && field
        private set

    var inLobby = false
        private set

    /** True while in a game (not a lobby), e.g. a running BedWars match. */
    var inGame = false
        private set

    /** Server name (e.g. "mini123A"), changes with every new game. */
    var currentServerName: String? = null
        private set

    /** Hypixel mode id, e.g. "BEDWARS_FOUR_FOUR" or "BEDWARS_CASTLE". */
    var currentMode: String? = null
        private set

    var inBedwars = false
        //? if !forge
        get() = HyInfoConfig.enabled && field
        private set
    var inSkywars = false
        //? if !forge
        get() = HyInfoConfig.enabled && field
        private set
    var inDuels = false
        //? if !forge
        get() = HyInfoConfig.enabled && field
        private set
    var inMurderMystery = false
        //? if !forge
        get() = HyInfoConfig.enabled && field
        private set

    var duelsMode: DuelsMode = DuelsMode.OVERALL
        private set
    var inAssassins = false
        //? if !forge
        get() = HyInfoConfig.enabled && field
        private set

    fun register() {
        HypixelModAPI.getInstance().createHandler(ClientboundHelloPacket::class.java, { onHypixel = true })
        //? if forge {
        //MinecraftForge.EVENT_BUS.register(this)
        //?} elif ornithe {
        //ClientConnectionEvents.DISCONNECT.register { disableHypixel() }
        //?} else {
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> disableHypixel() }
        //?}
        HypixelModAPI.getInstance().createHandler(ClientboundLocationPacket::class.java, ::onLocationPacket)
        HypixelModAPI.getInstance().subscribeToEventPacket(ClientboundLocationPacket::class.java)
    }

    //? if forge {
    //@SubscribeEvent
    //?}
    fun disableHypixel(
        //? if forge {
        //event: FMLNetworkEvent.ClientDisconnectionFromServerEvent
        //?}
    ) {
        onHypixel = false
        disableAll()
    }

    private fun onLocationPacket(packet: ClientboundLocationPacket) {
        Debug.log("onHypixel: $onHypixel")

        if (!packet.serverType.isPresent) {
            disableAll()
            return
        }

        val serverTypeName = packet.serverType.get().name
        Debug.log("serverTypeName: $serverTypeName <")

        currentServerName = packet.serverName
        inLobby = packet.lobbyName.isPresent
        inGame = !packet.lobbyName.isPresent

        inBedwars = serverTypeName == "Bed Wars"
        inSkywars = serverTypeName == "SkyWars"
        inDuels = serverTypeName == "Duels"
        inMurderMystery = serverTypeName == "Murder Mystery"

        if (!packet.mode.isPresent) {
            disableModes()
            return
        }

        val modeName = packet.mode.get()
        currentMode = modeName
        Debug.log("modeName: $modeName <")

        duelsMode = DuelsMode.fromId(modeName)
        inSkywars = inSkywars || duelsMode == DuelsMode.SKYWARS
        inDuels = inDuels || duelsMode != DuelsMode.OVERALL
        inAssassins = inMurderMystery && modeName == "MURDER_ASSASSINS"
    }

    private fun disableAll() {
        currentServerName = null
        disableServerTypes()
        disableModes()
    }

    private fun disableServerTypes() {
        inLobby = false
        inGame = false

        inBedwars = false
        inSkywars = false
        inDuels = false
        inMurderMystery = false
    }

    private fun disableModes() {
        currentMode = null
        duelsMode = DuelsMode.OVERALL
        inAssassins = false
    }
}