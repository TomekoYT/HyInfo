package tomeko.hyinfo.location

import net.hypixel.modapi.HypixelModAPI
import net.hypixel.modapi.packet.impl.clientbound.ClientboundHelloPacket
import net.hypixel.modapi.packet.impl.clientbound.event.ClientboundLocationPacket
//? if ornithe {
import net.ornithemc.osl.networking.api.client.ClientConnectionEvents
//?} else {
/*import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
*///?}
import tomeko.hyinfo.config.HyInfoConfig
import tomeko.hyinfo.utils.Debug

object HypixelPackets {
    var onHypixel = false
        get() = HyInfoConfig.enabled && field
        private set

    var inLobby = false
        private set

    var inGame = false
        private set

    var currentServerName: String? = null
        private set

    var currentMode: String? = null
        private set

    var currentMapName: String? = null
        private set

    var inBedwars = false
        get() = HyInfoConfig.enabled && field
        private set
    var inSkywars = false
        get() = HyInfoConfig.enabled && field
        private set
    var inDuels = false
        get() = HyInfoConfig.enabled && field
        private set
    var inMurderMystery = false
        get() = HyInfoConfig.enabled && field
        private set
    var inRavengard = false
        get() = HyInfoConfig.enabled && field
        private set

    var bedwarsMode: BedWarsMode? = null
        private set
    var skywarsMode: SkyWarsMode? = null
        private set
    var duelsMode: DuelsMode = DuelsMode.OVERALL
        private set
    var inAssassins = false
        get() = HyInfoConfig.enabled && field
        private set

    fun register() {
        HypixelModAPI.getInstance().createHandler(ClientboundHelloPacket::class.java) { onHypixel = true }
        //? if ornithe {
        ClientConnectionEvents.DISCONNECT.register { disableHypixel() }
        //?} else {
        /*ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> disableHypixel() }
        *///?}
        HypixelModAPI.getInstance().createHandler(ClientboundLocationPacket::class.java, ::onLocationPacket)
        HypixelModAPI.getInstance().subscribeToEventPacket(ClientboundLocationPacket::class.java)
    }

    fun disableHypixel() {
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

        if (!packet.map.isPresent) {
            disableMaps()
        } else {
            currentMapName = packet.map.orElse(null)
            Debug.log("mapName: $currentMapName <")
        }

        if (!packet.mode.isPresent) {
            disableModes()
            return
        }

        val modeName = packet.mode.get()
        currentMode = modeName
        Debug.log("modeName: $modeName <")

        inRavengard = modeName.startsWith("RAVENGARD_")
        bedwarsMode = BedWarsMode.fromId(modeName)
        skywarsMode = SkyWarsMode.fromId(modeName)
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

    private fun disableMaps() {
        currentMapName = null
    }

    private fun disableModes() {
        inRavengard = false
        currentMode = null
        bedwarsMode = null
        skywarsMode = null
        duelsMode = DuelsMode.OVERALL
        inAssassins = false
    }
}