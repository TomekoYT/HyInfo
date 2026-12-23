package tomeko.hyinfo.config

import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.annotations.*
import org.polyfrost.compose.render.PolyColor
import tomeko.hyinfo.utils.Constants
import tomeko.hyinfo.utils.NotifySounds

object HyInfoConfig : Config(
    "${Constants.MOD_ID}.json",
    Constants.MOD_ICON,
    Constants.MOD_NAME,
    Category.HYPIXEL
) {
    val DEPENDENCIES: List<Pair<String, List<String>>> = listOf(
        "teammateArrows" to listOf("teammateArrowsThroughWalls", "teammateArrowSize", "teammateArrowCustomColor"),
        "teammateArrowCustomColor" to listOf("teammateArrowColor"),
    )

    fun register() {
        preload()
        for ([condition, dependencies] in DEPENDENCIES) {
            for (dependency in dependencies) {
                addDependency(dependency, condition)
            }
        }

        addCallback("teammateDeathSoundType") { NotifySounds.play(teammateDeathSoundType, survivalOnly = false) }
    }

    @MasterToggle
    var enabled: Boolean = true

    private const val CATEGORY_BEDWARS = "BedWars"

    @Switch(
        title =
            "Show BedWars Stars In Tablist",
        description = "Show in tablist stars of every player while in Hypixel BedWars",
        category = CATEGORY_BEDWARS,
    )
    var showBedwarsStarsInTablist = true

    @Switch(
        title =
            "Show BedWars Stars Above Nametag",
        description = "Show above nametag stars of every player while in Hypixel BedWars",
        category = CATEGORY_BEDWARS,
    )
    var showBedwarsStarsAboveNametag = true

    @Text(
        title =
            "BedWars Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_BEDWARS,
    )
    var bedwarsTextAboveNametag = "§fBed§cWars§f: "



    private const val CATEGORY_SKYWARS = "SkyWars"

    @Switch(
        title =
            "Show SkyWars Stars In TabList",
        description = "Show in tablist stars of every player while in Hypixel SkyWars",
        category = CATEGORY_SKYWARS,
    )
    var showSkywarsStarsInTablist = true

    @Switch(
        title =
            "Show SkyWars Stars Above Nametag",
        description = "Show above nametag stars of every player while in Hypixel SkyWars",
        category = CATEGORY_SKYWARS,
    )
    var showSkywarsStarsAboveNametag = true

    @Text(
        title =
            "SkyWars Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_SKYWARS,
    )
    var skywarsTextAboveNametag = "§bSky§aWars§f: "



    private const val CATEGORY_DUELS = "Duels"

    @Switch(
        title =
            "Show Duels Division In Tablist",
        description = "Show in tablist division of every player while in Hypixel Duels",
        category = CATEGORY_DUELS,
    )
    var showDuelsDivisionInTablist = true

    @Switch(
        title =
            "Show Duels Division Above Nametag",
        description = "Show above nametag division of every player while in Hypixel Duels",
        category = CATEGORY_DUELS,
    )
    var showDuelsDivisionAboveNametag = true

    @Text(
        title =
            "Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var duelsTextAboveNametag = " §3Duels§f: "

    @Text(
        title =
            "Overall Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var overallDuelsTextAboveNametag = "§eOverall"

    @Text(
        title =
            "SkyWars Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var skywarsDuelsTextAboveNametag = "§bSky§aWars"

    @Text(
        title =
            "The Bridge Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var theBridgeDuelsTextAboveNametag = "§5The Bridge"

    @Text(
        title =
            "BedWars Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var bedwarsDuelsTextAboveNametag = "§fBed§cWars"

    @Text(
        title =
            "Classic Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var classicDuelsTextAboveNametag = "§fClassic"

    @Text(
        title =
            "UHC Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var uhcDuelsTextAboveNametag = "§6UHC"

    @Text(
        title =
            "Sumo Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var sumoDuelsTextAboveNametag = "§bSumo"

    @Text(
        title =
            "Bow Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var bowDuelsTextAboveNametag = "§6Bow"

    @Text(
        title =
            "Mega Walls Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var megaWallsDuelsTextAboveNametag = "§8Mega Walls"

    @Text(
        title =
            "Parkour Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var parkourDuelsTextAboveNametag = "§eParkour"

    @Text(
        title =
            "Quakecraft Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var quakecraftDuelsTextAboveNametag = "§7Quakecraft"

    @Text(
        title =
            "Spleef Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var spleefDuelsTextAboveNametag = "§9Spleef"

    @Text(
        title =
            "OP Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var opDuelsTextAboveNametag = "§5OP"

    @Text(
        title =
            "Blitz Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var blitzDuelsTextAboveNametag = "§6Blitz"

    @Text(
        title =
            "Combo Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var comboDuelsTextAboveNametag = "§cCombo"

    @Text(
        title =
            "Boxing Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var boxingDuelsTextAboveNametag = "§4Boxing"

    @Text(
        title =
            "NoDebuff Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var noDebuffDuelsTextAboveNametag = "§dNoDebuff"



    private const val CATEGORY_NETWORK = "Network"

    private const val SUBCATEGORY_NETWORK_STATS = "Stats"

    @Switch(
        title =
            "Show Network Level Above Nametag",
        description = "Show above nametag network level of every player while on Hypixel",
        category = CATEGORY_NETWORK,
        subcategory = SUBCATEGORY_NETWORK_STATS
    )
    var showNetworkLevelAboveNametag = true

    @Text(
        title =
            "Network Level Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_NETWORK,
        subcategory = SUBCATEGORY_NETWORK_STATS
    )
    var networkLevelTextAboveNametag = "§9Level§f: §e"


    private const val SUBCATEGORY_NICKED_INDICATOR = "Nicked Indicator"

    @Switch(
        title =
            "Show Nicked Indicator In Tablist",
        description = "Show indicator of a nicked player in tablist while on Hypixel",
        category = CATEGORY_NETWORK,
        subcategory = SUBCATEGORY_NICKED_INDICATOR
    )
    var showNickedIndicatorInTablist = true

    @Switch(
        title =
            "Show Nicked Indicator Above Nametag",
        description = "Show indicator of a nicked player above nametag while on Hypixel",
        category = CATEGORY_NETWORK,
        subcategory = SUBCATEGORY_NICKED_INDICATOR
    )
    var showNickedIndicatorAboveNametag = true

    @Text(
        title =
            "Nicked Indicator Text",
        description = "§ codes set colors",
        category = CATEGORY_NETWORK,
        subcategory = SUBCATEGORY_NICKED_INDICATOR
    )
    var nickedIndicatorText = "§5[NICKED]"



    private const val CATEGORY_TEAMMATES = "Teammates"

    private const val SUBCATEGORY_TEAMMATES_DETECTION = "Detection"

    @Switch(
        title =
            "Teammates In All Games",
        description = "Find teammates in every Hypixel team game by the color of their names in the tab list, not only in BedWars.",
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_TEAMMATES_DETECTION
    )
    var teammatesInAllGames = true

    @Switch(
        title =
            "Use Lunar Client Apollo Teams",
        description = "On servers running Lunar Client's Apollo, use the teams the server sends (any game mode). This tells the server you support Apollo, like Lunar Client does. Takes effect when you join a server.",
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_TEAMMATES_DETECTION
    )
    var apolloTeams = true


    private const val SUBCATEGORY_TEAMMATE_ARROWS = "Teammate Arrows"

    @Switch(
        title =
            "Teammate Arrows",
        description = "Show an arrow in your team's color above your teammates' heads.",
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_TEAMMATE_ARROWS
    )
    var teammateArrows = true

    @Checkbox(
        title =
            "Show Through Walls",
        description = "Keep the arrows visible when your teammates are behind blocks.",
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_TEAMMATE_ARROWS
    )
    var teammateArrowsThroughWalls = true

    @Slider(
        title =
            "Arrow Size (%)",
        description = "How big the arrows above your teammates are.",
        min = 50f, max = 200f,
        step = 1f,
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_TEAMMATE_ARROWS
    )
    var teammateArrowSize = 100

    @Checkbox(
        title =
            "Custom Arrow Color",
        description = "Use your own color for the arrows instead of your team's color.",
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_TEAMMATE_ARROWS
    )
    var teammateArrowCustomColor = false

    @Color(
        title = "Arrow Color",
        description = "The color of the arrows when Custom Arrow Color is enabled.",
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_TEAMMATE_ARROWS
    )
    var teammateArrowColor = PolyColor(0xFF55FF55.toInt(), false, 0f)


    private const val SUBCATEGORY_DEATH_SOUND = "Death Sound"

    @Switch(
        title =
            "Teammate Death Sound",
        description = "Plays a sound when a teammate dies in Hypixel BedWars.",
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_DEATH_SOUND
    )
    var teammateDeathSound = false

    @Dropdown(
        title =
            "Teammate Death Sound Type",
        description = "Choose what sound to play when a teammate dies.",
        options = ["Hypixel Ding", "Golem Hit", "Blaze Hit", "Anvil Land", "Horse Death", "Ghast Scream", "Guardian Floop", "Cat Meow", "Dog Bark"],
        category = CATEGORY_TEAMMATES,
        subcategory = SUBCATEGORY_DEATH_SOUND
    )
    var teammateDeathSoundType = 1


    private const val CATEGORY_SETTINGS = "Settings"

    private const val SUBCATEGORY_API = "API"

    @Text(
        title =
            "Hypixel API Key",
        description = "Optional. Paste your Hypixel API key from https://developer.hypixel.net/ to get more stats. Leave empty if you don't have one.",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_API
    )
    var hypixelApiKey = ""


    private const val SUBCATEGORY_NAMETAGS_ADJUSTMENTS = "Nametags Adjustments"

    @Slider(
        title =
            "Height Offset",
        description = "Move the stats above nametags up or down.",
        min = -10f, max = 10f,
        step = 1f,
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_NAMETAGS_ADJUSTMENTS
    )
    var nametagsHeightOffset = 0f

    @Switch(
        title =
            "Show Stats Above Nametag only in Lobby",
        description = "Show stats above nametags",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_NAMETAGS_ADJUSTMENTS
    )
    var showStatsAboveNametagOnlyInLobby = false

    private const val SUBCATEGORY_MULTIPLE_STATS = "Multiple Stats"

    @Switch(
        title =
            "Show Multiple Stats In Tablist",
        description = "Show more than one stat in tablist while on Hypixel",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_MULTIPLE_STATS
    )
    var showMultipleStatsInTablist = false

    @Switch(
        title =
            "Show Multiple Stats Above Nametag",
        description = "Show more than one stat above nametag while on Hypixel",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_MULTIPLE_STATS
    )
    var showMultipleStatsAboveNametag = false


    private const val SUBCATEGORY_RATE_LIMITS = "Rate Limits"

    @Switch(
        title =
            "Show Rate Limited Indicator In Tablist",
        description = "Show indicator of a rate limit in tablist while on Hypixel",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_RATE_LIMITS
    )
    var showRateLimitedIndicatorInTablist = true

    @Switch(
        title =
            "Show Rate Limited Indicator Above Nametag",
        description = "Show indicator of a rate limit above nametag while on Hypixel",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_RATE_LIMITS
    )
    var showRateLimitedIndicatorAboveNametag = true

    @Text(
        title =
            "Rate Limited Indicator Text",
        description = "§ codes set colors",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_RATE_LIMITS
    )
    var rateLimitedIndicatorText = "§4[RATE LIMIT]"



    private const val SUBCATEGORY_DEBUG = "Debug"

    @Info(
        title =
            "Probably should stay disabled",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_DEBUG
    )
    var debugModeInfo: Nothing? = null

    @Switch(
        title =
            "Debug Mode",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_DEBUG
    )
    var debugModeEnabled = false
}
