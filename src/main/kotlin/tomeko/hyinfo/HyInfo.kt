package tomeko.hyinfo

//? if ornithe {
import net.ornithemc.osl.entrypoints.api.ModInitializer
//?} else {
/*import net.fabricmc.api.ClientModInitializer
*///?}
import tomeko.hyinfo.commands.*
import tomeko.hyinfo.config.*
import tomeko.hyinfo.huds.GameModeHUD
import tomeko.hyinfo.huds.MapNameHUD
import tomeko.hyinfo.location.*
import tomeko.hyinfo.utils.*

class HyInfo
//? if ornithe {
: ModInitializer
//?} elif fabric {
    /*: ClientModInitializer
*///?}
{
    override
    fun
    //? if ornithe {
    init(
    //?} else {
            /*onInitializeClient(
        *///?}
    ) {
        Debug.forceLog("Initializing...")

        HyInfoCommand.register()

        HyInfoConfig.register()

        GameModeHUD.register()
        MapNameHUD.register()

        HypixelPackets.register()

        Debug.forceLog("Initialized!")
    }
}