package tomeko.hyinfo.config

import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.annotations.*
import tomeko.hyinfo.utils.Constants

object HyInfoConfig : Config(
    "${Constants.MOD_ID}.json",
    Constants.MOD_ICON,
    Constants.MOD_NAME,
    Category.HYPIXEL
) {
    val DEPENDENCIES: List<Pair<String, List<String>>> = listOf(
        "useFancyTablist" to listOf(
            "showBedwarsFKDRInTablist",
            "showBedwarsWLRInTablist",
            "showSkywarsKDRInTablist",
            "showSkywarsWLRInTablist",
            "showDuelsKDRInTablist",
            "showDuelsWLRInTablist",
            "useFancyTablistInLobby"
        )
    )

    fun register() {
        preload()
        for ([condition, dependencies] in DEPENDENCIES) {
            for (dependency in dependencies) {
                addDependency(dependency, condition)
            }
        }
    }

    @MasterToggle
    var enabled: Boolean = true

    private const val CATEGORY_BEDWARS = "BedWars"

    @Switch(
        title = "Show BedWars Stars In Tablist",
        description = "Show in tablist stars of every player while in Hypixel BedWars",
        category = CATEGORY_BEDWARS,
    )
    var showBedwarsStarsInTablist = true

    @Switch(
        title = "Show BedWars FKDR In Tablist",
        description = "Show in tablist FKDR of every player while in Hypixel BedWars",
        category = CATEGORY_BEDWARS,
    )
    var showBedwarsFKDRInTablist = true

    @Switch(
        title = "Show BedWars WLR In Tablist",
        description = "Show in tablist WLR of every player while in Hypixel BedWars",
        category = CATEGORY_BEDWARS,
    )
    var showBedwarsWLRInTablist = true

    @Switch(
        title = "Show BedWars Stars Above Nametag",
        description = "Show above nametag stars of every player while in Hypixel BedWars",
        category = CATEGORY_BEDWARS,
    )
    var showBedwarsStarsAboveNametag = true

    @Text(
        title = "BedWars Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_BEDWARS,
    )
    var bedwarsTextAboveNametag = "§fBed§cWars§f: "



    private const val CATEGORY_SKYWARS = "SkyWars"

    @Switch(
        title = "Show SkyWars Stars In TabList",
        description = "Show in tablist stars of every player while in Hypixel SkyWars",
        category = CATEGORY_SKYWARS,
    )
    var showSkywarsStarsInTablist = true

    @Switch(
        title = "Show SkyWars KDR In Tablist",
        description = "Show in tablist KDR of every player while in Hypixel SkyWars",
        category = CATEGORY_SKYWARS,
    )
    var showSkywarsKDRInTablist = true

    @Switch(
        title = "Show SkyWars WLR In Tablist",
        description = "Show in tablist WLR of every player while in Hypixel SkyWars",
        category = CATEGORY_SKYWARS,
    )
    var showSkywarsWLRInTablist = true

    @Switch(
        title = "Show SkyWars Stars Above Nametag",
        description = "Show above nametag stars of every player while in Hypixel SkyWars",
        category = CATEGORY_SKYWARS,
    )
    var showSkywarsStarsAboveNametag = true

    @Text(
        title = "SkyWars Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_SKYWARS,
    )
    var skywarsTextAboveNametag = "§bSky§aWars§f: "



    private const val CATEGORY_DUELS = "Duels"

    @Switch(
        title = "Show Duels Division In Tablist",
        description = "Show in tablist division of every player while in Hypixel Duels",
        category = CATEGORY_DUELS,
    )
    var showDuelsDivisionInTablist = true

    @Switch(
        title = "Show Duels KDR In Tablist",
        description = "Show in tablist KDR of every player while in Hypixel Duels",
        category = CATEGORY_DUELS,
    )
    var showDuelsKDRInTablist = true

    @Switch(
        title = "Show Duels WLR In Tablist",
        description = "Show in tablist WLR of every player while in Hypixel Duels",
        category = CATEGORY_DUELS,
    )
    var showDuelsWLRInTablist = true

    @Switch(
        title = "Show Duels Division Above Nametag",
        description = "Show above nametag division of every player while in Hypixel Duels",
        category = CATEGORY_DUELS,
    )
    var showDuelsDivisionAboveNametag = true

    @Text(
        title = "Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var duelsTextAboveNametag = " §3Duels§f: "

    @Text(
        title = "Overall Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var overallDuelsTextAboveNametag = "§eOverall"

    @Text(
        title = "SkyWars Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var skywarsDuelsTextAboveNametag = "§bSky§aWars"

    @Text(
        title = "The Bridge Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var theBridgeDuelsTextAboveNametag = "§5The Bridge"

    @Text(
        title = "BedWars Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var bedwarsDuelsTextAboveNametag = "§fBed§cWars"

    @Text(
        title = "Classic Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var classicDuelsTextAboveNametag = "§fClassic"

    @Text(
        title = "UHC Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var uhcDuelsTextAboveNametag = "§6UHC"

    @Text(
        title = "Sumo Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var sumoDuelsTextAboveNametag = "§bSumo"

    @Text(
        title = "Bow Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var bowDuelsTextAboveNametag = "§6Bow"

    @Text(
        title = "Mega Walls Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var megaWallsDuelsTextAboveNametag = "§8Mega Walls"

    @Text(
        title = "Parkour Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var parkourDuelsTextAboveNametag = "§eParkour"

    @Text(
        title = "Quakecraft Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var quakecraftDuelsTextAboveNametag = "§7Quakecraft"

    @Text(
        title = "Spleef Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var spleefDuelsTextAboveNametag = "§9Spleef"

    @Text(
        title = "OP Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var opDuelsTextAboveNametag = "§5OP"

    @Text(
        title = "Blitz Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var blitzDuelsTextAboveNametag = "§6Blitz"

    @Text(
        title = "Combo Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var comboDuelsTextAboveNametag = "§cCombo"

    @Text(
        title = "Boxing Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var boxingDuelsTextAboveNametag = "§4Boxing"

    @Text(
        title = "NoDebuff Duels Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_DUELS,
    )
    var noDebuffDuelsTextAboveNametag = "§dNoDebuff"


    private const val CATEGORY_NETWORK = "Network"

    private const val SUBCATEGORY_NETWORK_STATS = "Stats"

    @Switch(
        title = "Show Network Level Above Nametag",
        description = "Show above nametag network level of every player while on Hypixel",
        category = CATEGORY_NETWORK,
        subcategory = SUBCATEGORY_NETWORK_STATS
    )
    var showNetworkLevelAboveNametag = true

    @Text(
        title = "Network Level Text Above Nametag",
        description = "§ codes set colors",
        category = CATEGORY_NETWORK,
        subcategory = SUBCATEGORY_NETWORK_STATS
    )
    var networkLevelTextAboveNametag = "§9Level§f: §e"


    private const val SUBCATEGORY_CHEATERS = "Cheaters"

    @Switch(
        title = "Enable Cheater Tags Fetcher",
        description = "Enable fetching cheater tags through Urchin, Xadia and Watcher APIs",
        category = CATEGORY_NETWORK,
        subcategory = SUBCATEGORY_CHEATERS
    )
    var cheatersFetcherEnabled = true

    @Switch(
        title = "Show Cheater Indicator In Tablist",
        description = "Show indicator of a cheater in tablist while on Hypixel",
        category = CATEGORY_NETWORK,
        subcategory = SUBCATEGORY_CHEATERS
    )
    var showCheaterIndicatorInTablist = true

    @Switch(
        title = "Show Cheater Indicator Above Nametag",
        description = "Show indicator of a cheater above nametag while on Hypixel",
        category = CATEGORY_NETWORK,
        subcategory = SUBCATEGORY_CHEATERS
    )
    var showCheaterIndicatorAboveNametag = true

    @Text(
        title = "Cheater Indicator Text",
        description = "§ codes set colors",
        category = CATEGORY_NETWORK,
        subcategory = SUBCATEGORY_CHEATERS
    )
    var cheaterIndicatorText = "§4§l[CHEATS]"


    private const val SUBCATEGORY_NICKED_PLAYERS = "Nicked Players"

    @Switch(
        title = "Show Nicked Indicator In Tablist",
        description = "Show indicator of a nicked player in tablist while on Hypixel",
        category = CATEGORY_NETWORK,
        subcategory = SUBCATEGORY_NICKED_PLAYERS
    )
    var showNickedIndicatorInTablist = true

    @Switch(
        title = "Show Nicked Indicator Above Nametag",
        description = "Show indicator of a nicked player above nametag while on Hypixel",
        category = CATEGORY_NETWORK,
        subcategory = SUBCATEGORY_NICKED_PLAYERS
    )
    var showNickedIndicatorAboveNametag = true

    @Text(
        title = "Nicked Indicator Text",
        description = "§ codes set colors",
        category = CATEGORY_NETWORK,
        subcategory = SUBCATEGORY_NICKED_PLAYERS
    )
    var nickedIndicatorText = "§5§l[NICKED]"


    private const val CATEGORY_FANCY_TABLIST = "Fancy Tablist"

    @Switch(
        title = "Use Fancy Tablist",
        description = "Use fancy tablist with stars/division, (f)kdr and wlr columns in Hypixel BedWars/SkyWars/Duels",
        category = CATEGORY_FANCY_TABLIST
    )
    var useFancyTablist = true

    @Switch(
        title = "Show Fancy Tablist in Lobby",
        description = "Show fancy tablist in Hypixel BedWars/SkyWars/Duels lobbies",
        category = CATEGORY_FANCY_TABLIST
    )
    var useFancyTablistInLobby = true


    private const val CATEGORY_SETTINGS = "Settings"

    private const val SUBCATEGORY_API = "API"

    @Text(
        title = "Hypixel API Key",
        description = "Optional. Paste your Hypixel API key from https://developer.hypixel.net to get more stats. Leave empty if you don't have one.",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_API
    )
    var hypixelApiKey = ""

    @Text(
        title = "Urchin API Key",
        description = "Optional. Paste your Urchin API key from https://discord.gg/jgKEVUJj3H to detect cheaters. Leave empty if you don't have one.",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_API
    )
    var urchinApiKey = ""

    @Text(
        title = "Xadia API Key",
        description = "Optional. Paste your Xadia API key from https://discord.gg/GefXRfdewW to detect cheaters. Leave empty if you don't have one.",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_API
    )
    var xadiaApiKey = ""

    @Text(
        title = "Watcher API Key",
        description = "Optional. Paste your Watcher API Key from https://discord.gg/ssFmCKnuGS to detect cheaters. Leave empty if you don't have one.",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_API
    )
    var watcherApiKey = ""


    private const val SUBCATEGORY_NAMETAGS_ADJUSTMENTS = "Nametags Adjustments"

    @Slider(
        title = "Height Offset",
        description = "Move the stats above nametags up or down.",
        min = -10f, max = 10f,
        step = 1f,
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_NAMETAGS_ADJUSTMENTS
    )
    var nametagsHeightOffset = 0f

    @Switch(
        title = "Show Stats Above Nametag only in Lobby",
        description = "Show stats above nametags",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_NAMETAGS_ADJUSTMENTS
    )
    var showStatsAboveNametagOnlyInLobby = false


    private const val SUBCATEGORY_MULTIPLE_STATS = "Multiple Stats"

    @Switch(
        title = "Show Multiple Stats In Tablist",
        description = "Show more than one stat in tablist while on Hypixel",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_MULTIPLE_STATS
    )
    var showMultipleStatsInTablist = false

    @Switch(
        title = "Show Multiple Stats Above Nametag",
        description = "Show more than one stat above nametag while on Hypixel",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_MULTIPLE_STATS
    )
    var showMultipleStatsAboveNametag = false


    private const val SUBCATEGORY_RATE_LIMITS = "Rate Limits"

    @Switch(
        title = "Show Rate Limited Indicator In Tablist",
        description = "Show indicator of a rate limit in tablist while on Hypixel",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_RATE_LIMITS
    )
    var showRateLimitedIndicatorInTablist = true

    @Switch(
        title = "Show Rate Limited Indicator Above Nametag",
        description = "Show indicator of a rate limit above nametag while on Hypixel",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_RATE_LIMITS
    )
    var showRateLimitedIndicatorAboveNametag = true

    @Text(
        title = "Rate Limited Indicator Text",
        description = "§ codes set colors",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_RATE_LIMITS
    )
    var rateLimitedIndicatorText = "§8§l[LIMIT]"


    private const val SUBCATEGORY_DEBUG = "Debug"

    @Info(
        title = "Probably should stay disabled",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_DEBUG
    )
    var debugModeInfo: Nothing? = null

    @Switch(
        title = "Debug Mode",
        category = CATEGORY_SETTINGS,
        subcategory = SUBCATEGORY_DEBUG
    )
    var debugModeEnabled = false
}
