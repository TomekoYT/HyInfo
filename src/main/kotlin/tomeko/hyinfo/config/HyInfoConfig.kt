package tomeko.hyinfo.config

//? if forge {
/*import cc.polyfrost.oneconfig.config.Config
import cc.polyfrost.oneconfig.config.annotations.*
import cc.polyfrost.oneconfig.config.data.InfoType
import cc.polyfrost.oneconfig.config.data.Mod
import cc.polyfrost.oneconfig.config.data.ModType
*///?} else {
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.annotations.*
import org.polyfrost.compose.render.PolyColor
//?}
import tomeko.hyinfo.utils.Constants

object HyInfoConfig : Config(
    //? if forge {
    /*Mod(
        Constants.MOD_NAME,
        ModType.HYPIXEL,
        Constants.MOD_ICON
    ),
    "${Constants.MOD_ID}.json"
    *///?} else {
    "${Constants.MOD_ID}.json",
    Constants.MOD_ICON,
    Constants.MOD_NAME,
    Category.HYPIXEL
    //?}
) {
    //? if forge
    //@Exclude
    val DEPENDENCIES: List<Pair<String, List<String>>> = listOf(
        "teammateArrows" to listOf("teammateArrowsThroughWalls", "teammateArrowSize", "teammateArrowCustomColor"),
        "teammateArrowCustomColor" to listOf("teammateArrowColor"),
    )

    fun register() {
        //? if forge
        //initialize()
        //? else
        preload()
        for ((condition, dependencies) in DEPENDENCIES) {
            for (dependency in dependencies) {
                addDependency(dependency, condition)
            }
        }
    }

    //? if !forge {
    @MasterToggle
    var enabled: Boolean = true
    //?}

    //? if forge
    //@Exclude
    private const val CATEGORY_BEDWARS = "BedWars"

    @Switch(
        //? if forge
        //name =
        //? else
        title =
            "Show BedWars Stars In Tablist",
        description = "Show in tablist stars of every player while in Hypixel BedWars",
        category = CATEGORY_BEDWARS,
    )
    var showBedwarsStarsInTablist = true

    @Switch(
        //? if forge
        //name =
        //? else
        title =
            "Show BedWars Stars Above Nametag",
        description = "Show above nametag stars of every player while in Hypixel BedWars",
        category = CATEGORY_BEDWARS,
    )
    var showBedwarsStarsAboveNametag = true

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "BedWars Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_BEDWARS,
    )
    var bedwarsTextAboveNametag = "§fBed§cWars§f: "

    //? if forge {
    /*@Button(
        name = "",
        text = "Reset Text",
        category = CATEGORY_BEDWARS,
    )
    private fun bedwarsTextResetButton() {
        bedwarsTextAboveNametag = "§fBed§cWars§f: "
    }
    *///?}


    //? if forge
    //@Exclude
    private const val CATEGORY_SKYWARS = "SkyWars"

    @Switch(
        //? if forge
        //name =
        //? else
        title =
            "Show SkyWars Stars In TabList",
        description = "Show in tablist stars of every player while in Hypixel SkyWars",
        category = CATEGORY_SKYWARS,
    )
    var showSkywarsStarsInTablist = true

    @Switch(
        //? if forge
        //name =
        //? else
        title =
            "Show SkyWars Stars Above Nametag",
        description = "Show above nametag stars of every player while in Hypixel SkyWars",
        category = CATEGORY_SKYWARS,
    )
    var showSkywarsStarsAboveNametag = true

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "SkyWars Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_SKYWARS,
    )
    var skywarsTextAboveNametag = "§bSky§aWars§f: "

    //? if forge {
    /*@Button(
        name = "",
        text = "Reset Text",
        category = CATEGORY_SKYWARS,
    )
    private fun skywarsTextResetButton() {
        skywarsTextAboveNametag = "§bSky§aWars§f: "
    }
    *///?}


    //? if forge
    //@Exclude
    private const val CATEGORY_DUELS = "Duels"

    @Switch(
        //? if forge
        //name =
        //? else
        title =
            "Show Duels Division In Tablist",
        description = "Show in tablist division of every player while in Hypixel Duels",
        category = CATEGORY_DUELS,
    )
    var showDuelsDivisionInTablist = true

    @Switch(
        //? if forge
        //name =
        //? else
        title =
            "Show Duels Division Above Nametag",
        description = "Show above nametag division of every player while in Hypixel Duels",
        category = CATEGORY_DUELS,
    )
    var showDuelsDivisionAboveNametag = true

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var duelsTextAboveNametag = " §3Duels§f: "

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "Overall Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var overallDuelsTextAboveNametag = "§eOverall"

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "SkyWars Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var skywarsDuelsTextAboveNametag = "§bSky§aWars"

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "The Bridge Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var theBridgeDuelsTextAboveNametag = "§5The Bridge"

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "BedWars Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var bedwarsDuelsTextAboveNametag = "§fBed§cWars"

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "Classic Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var classicDuelsTextAboveNametag = "§fClassic"

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "UHC Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var uhcDuelsTextAboveNametag = "§6UHC"

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "Sumo Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var sumoDuelsTextAboveNametag = "§bSumo"

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "Bow Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var bowDuelsTextAboveNametag = "§6Bow"

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "Mega Walls Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var megaWallsDuelsTextAboveNametag = "§8Mega Walls"

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "Parkour Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var parkourDuelsTextAboveNametag = "§eParkour"

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "Quakecraft Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var quakecraftDuelsTextAboveNametag = "§7Quakecraft"

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "Spleef Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var spleefDuelsTextAboveNametag = "§9Spleef"

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "OP Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var opDuelsTextAboveNametag = "§5OP"

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "Blitz Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var blitzDuelsTextAboveNametag = "§6Blitz"

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "Combo Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var comboDuelsTextAboveNametag = "§cCombo"

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "Boxing Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var boxingDuelsTextAboveNametag = "§4Boxing"

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "NoDebuff Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var noDebuffDuelsTextAboveNametag = "§dNoDebuff"

    //? if forge {
    /*@Button(
        name = "",
        text = "Reset Text",
        category = CATEGORY_DUELS,
    )
    private fun duelsTextResetButton() {
        duelsTextAboveNametag = " §3Duels§f: "
        overallDuelsTextAboveNametag = "§eOverall"
        skywarsDuelsTextAboveNametag = "§bSky§aWars"
        theBridgeDuelsTextAboveNametag = "§5The Bridge"
        bedwarsDuelsTextAboveNametag = "§fBed§cWars"
        classicDuelsTextAboveNametag = "§fClassic"
        uhcDuelsTextAboveNametag = "§6UHC"
        sumoDuelsTextAboveNametag = "§bSumo"
        bowDuelsTextAboveNametag = "§6Bow"
        megaWallsDuelsTextAboveNametag = "§8Mega Walls"
        parkourDuelsTextAboveNametag = "§eParkour"
        quakecraftDuelsTextAboveNametag = "§7Quakecraft"
        spleefDuelsTextAboveNametag = "§9Spleef"
        opDuelsTextAboveNametag = "§5OP"
        blitzDuelsTextAboveNametag = "§6Blitz"
        comboDuelsTextAboveNametag = "§cCombo"
        boxingDuelsTextAboveNametag = "§4Boxing"
        noDebuffDuelsTextAboveNametag = "§dNoDebuff"
    }
    *///?}


    //? if forge
    //@Exclude
    private const val CATEGORY_NETWORK = "Network"

    //? if forge
    //@Exclude
    private const val SUBCATEGORY_NETWORK_STATS = "Stats"

    @Switch(
        //? if forge
        //name =
        //? else
        title =
            "Show Network Level Above Nametag",
        description = "Show above nametag network level of every player while on Hypixel",
        category = CATEGORY_NETWORK,
        subcategory = SUBCATEGORY_NETWORK_STATS
    )
    var showNetworkLevelAboveNametag = true

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "Network Level Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_NETWORK,
        subcategory = SUBCATEGORY_NETWORK_STATS
    )
    var networkLevelTextAboveNametag = "§9Level§f: §e"


    //? if forge
    //@Exclude
    private const val SUBCATEGORY_NICKED_INDICATOR = "Nicked Indicator"

    @Switch(
        //? if forge
        //name =
        //? else
        title =
            "Show Nicked Indicator In Tablist",
        description = "Show indicator of a nicked player in tablist while on Hypixel",
        category = CATEGORY_NETWORK,
        subcategory = SUBCATEGORY_NICKED_INDICATOR
    )
    var showNickedIndicatorInTablist = true

    @Switch(
        //? if forge
        //name =
        //? else
        title =
            "Show Nicked Indicator Above Nametag",
        description = "Show indicator of a nicked player above nametag while on Hypixel",
        category = CATEGORY_NETWORK,
        subcategory = SUBCATEGORY_NICKED_INDICATOR
    )
    var showNickedIndicatorAboveNametag = true

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "Nicked Indicator Text",
        description = "§ codes set colors",
        category = CATEGORY_NETWORK,
        subcategory = SUBCATEGORY_NICKED_INDICATOR
    )
    var nickedIndicatorText = "§5[NICKED]"

    //? if forge {
    /*@Button(
        name = "",
        text = "Reset Text",
        category = CATEGORY_NETWORK,
        subcategory = SUBCATEGORY_NICKED_INDICATOR
    )
    private fun networkTextResetButton() {
        networkLevelTextAboveNametag = "§9Level§f: §e"
        nickedIndicatorText = "§5[NICKED]"
    }
    *///?}


    //? if forge
    //@Exclude
    private const val CATEGORY_TEAMMATES = "Teammates"

    //? if forge
    //@Exclude
    private const val SUBCATEGORY_TEAMMATES_DETECTION = "Detection"

    @Switch(
        //? if forge
        //name =
        //? else
        title =
            "Teammates In All Games",
        description = "Find teammates in every Hypixel team game by the color of their names in the tab list, not only in BedWars.",
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_TEAMMATES_DETECTION
    )
    var teammatesInAllGames = true

    @Switch(
        //? if forge
        //name =
        //? else
        title =
            "Use Lunar Client Apollo Teams",
        description = "On servers running Lunar Client's Apollo, use the teams the server sends (any game mode). This tells the server you support Apollo, like Lunar Client does. Takes effect when you join a server.",
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_TEAMMATES_DETECTION
    )
    var apolloTeams = true


    //? if forge
    //@Exclude
    private const val SUBCATEGORY_TEAMMATES_HUD = "Teammates HUD"

    //? if !forge {
    @Info(
        title = "Teammates HUD can be added by clicking Edit HUD in the top left corner",
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_TEAMMATES_HUD
    )
    var teammateHudInfo: Nothing? = null
    //?}


    //? if forge
    //@Exclude
    private const val SUBCATEGORY_TEAMMATE_ARROWS = "Teammate Arrows"

    @Switch(
        //? if forge
        //name =
        //? else
        title =
            "Teammate Arrows",
        description = "Show an arrow in your team's color above your teammates' heads.",
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_TEAMMATE_ARROWS
    )
    var teammateArrows = true

    @Checkbox(
        //? if forge
        //name =
        //? else
        title =
            "Show Through Walls",
        description = "Keep the arrows visible when your teammates are behind blocks.",
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_TEAMMATE_ARROWS
    )
    var teammateArrowsThroughWalls = true

    @Slider(
        //? if forge
        //name =
        //? else
        title =
            "Arrow Size (%)",
        description = "How big the arrows above your teammates are.",
        min = 50f, max = 200f,
        //? if forge
        //step = 1,
        //? else
        step = 1f,
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_TEAMMATE_ARROWS
    )
    var teammateArrowSize = 100

    @Checkbox(
        //? if forge
        //name =
        //? else
        title =
            "Custom Arrow Color",
        description = "Use your own color for the arrows instead of your team's color.",
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_TEAMMATE_ARROWS
    )
    var teammateArrowCustomColor = false

    //? if !forge {
    @Color(
        title = "Arrow Color",
        description = "The color of the arrows when Custom Arrow Color is enabled.",
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_TEAMMATE_ARROWS
    )
    var teammateArrowColor = PolyColor(0xFF55FF55.toInt(), false, 0f)
    //?}


    //? if forge
    //@Exclude
    private const val CATEGORY_SETTINGS = "Settings"

    //? if forge
    //@Exclude
    private const val SUBCATEGORY_API = "API"

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "Hypixel API Key",
        description = "Optional. Paste your Hypixel API key from https://developer.hypixel.net/ to get more stats. Leave empty if you don't have one.",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_API
    )
    var hypixelApiKey = ""


    //? if forge
    //@Exclude
    private const val SUBCATEGORY_NAMETAGS_ADJUSTMENTS = "Nametags Adjustments"

    @Slider(
        //? if forge
        //name =
        //? else
        title =
            "Height Offset",
        description = "Move the stats above nametags up or down.",
        min = -10f, max = 10f,
        //? if forge
        //step = 1,
        //? else
        step = 1f,
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_NAMETAGS_ADJUSTMENTS
    )
    var nametagsHeightOffset = 0f

    @Switch(
        //? if forge
        //name =
        //? else
        title =
            "Show Stats Above Nametag only in Lobby",
        description = "Show stats above nametags",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_NAMETAGS_ADJUSTMENTS
    )
    var showStatsAboveNametagOnlyInLobby = false

    //? if forge
    //@Exclude
    private const val SUBCATEGORY_MULTIPLE_STATS = "Multiple Stats"

    @Switch(
        //? if forge
        //name =
        //? else
        title =
            "Show Multiple Stats In Tablist",
        description = "Show more than one stat in tablist while on Hypixel",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_MULTIPLE_STATS
    )
    var showMultipleStatsInTablist = false

    @Switch(
        //? if forge
        //name =
        //? else
        title =
            "Show Multiple Stats Above Nametag",
        description = "Show more than one stat above nametag while on Hypixel",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_MULTIPLE_STATS
    )
    var showMultipleStatsAboveNametag = false


    //? if forge
    //@Exclude
    private const val SUBCATEGORY_RATE_LIMITS = "Rate Limits"

    @Switch(
        //? if forge
        //name =
        //? else
        title =
            "Show Rate Limited Indicator In Tablist",
        description = "Show indicator of a rate limit in tablist while on Hypixel",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_RATE_LIMITS
    )
    var showRateLimitedIndicatorInTablist = true

    @Switch(
        //? if forge
        //name =
        //? else
        title =
            "Show Rate Limited Indicator Above Nametag",
        description = "Show indicator of a rate limit above nametag while on Hypixel",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_RATE_LIMITS
    )
    var showRateLimitedIndicatorAboveNametag = true

    @Text(
        //? if forge
        //name =
        //? else
        title =
            "Rate Limited Indicator Text",
        description = "§ codes set colors",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_RATE_LIMITS
    )
    var rateLimitedIndicatorText = "§4[RATE LIMIT]"

    //? if forge {
    /*@Button(
        name = "",
        text = "Reset Text",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_RATE_LIMITS
    )
    private fun rateLimitedTextResetButton() {
        rateLimitedIndicatorText = "§4[RATE LIMIT]"
    }
    *///?}


    //? if forge
    //@Exclude
    private const val SUBCATEGORY_DEBUG = "Debug"

    @Info(
        //? if forge
        //text =
        //? else
        title =
            "Probably should stay disabled",
        //? if forge
        //type = InfoType.WARNING,
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_DEBUG
    )
    var debugModeInfo: Nothing? = null

    @Switch(
        //? if forge
        //name =
        //? else
        title =
            "Debug Mode",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_DEBUG
    )
    var debugModeEnabled = false
}
