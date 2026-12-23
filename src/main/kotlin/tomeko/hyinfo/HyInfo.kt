package tomeko.hyinfo

//? if ornithe {
import net.ornithemc.osl.entrypoints.api.ModInitializer
//?} else {
/*import net.fabricmc.api.ClientModInitializer
*///?}
import tomeko.hyinfo.commands.*
import tomeko.hyinfo.config.*
import tomeko.hyinfo.location.*
import tomeko.hyinfo.teammates.*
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


        HypixelPackets.register()

        //? if !forge
        TeammateHud.register()
        ApolloTeams.register()
        TeammateArrows.register()

        Debug.forceLog("Initialized!")
    }
}