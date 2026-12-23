package tomeko.hyinfo.location

import tomeko.hyinfo.config.HyInfoConfig

enum class DuelsModeType {
    OVERALL,
    SHORT,
    LONG
}

enum class DuelsMode(
    val modeId: String,
    val modeRawName: String,
    val modeName: String,
    val modeType: DuelsModeType
) {
    OVERALL("OVERALL", "Overall Duels", HyInfoConfig.overallDuelsTextAboveNametag, DuelsModeType.OVERALL),
    SKYWARS("DUELS_SW_\\w+", "SkyWars Duels", HyInfoConfig.skywarsDuelsTextAboveNametag, DuelsModeType.SHORT),
    THE_BRIDGE(
        "DUELS_BRIDGE_\\w+",
        "The Bridge Duels",
        HyInfoConfig.theBridgeDuelsTextAboveNametag,
        DuelsModeType.LONG
    ),
    BEDWARS(
        "BEDWARS_TWO_ONE_DUELS(?:_RUSH)?",
        "BedWars Duels",
        HyInfoConfig.bedwarsDuelsTextAboveNametag,
        DuelsModeType.SHORT
    ),
    CLASSIC("DUELS_CLASSIC_\\w+", "Classic Duels", HyInfoConfig.classicDuelsTextAboveNametag, DuelsModeType.SHORT),
    UHC("DUELS_UHC_\\w+", "UHC Duels", HyInfoConfig.uhcDuelsTextAboveNametag, DuelsModeType.SHORT),
    SUMO("DUELS_SUMO_DUEL", "Sumo Duels", HyInfoConfig.sumoDuelsTextAboveNametag, DuelsModeType.SHORT),
    BOW("DUELS_BOW_DUEL", "Bow Duels", HyInfoConfig.bowDuelsTextAboveNametag, DuelsModeType.SHORT),
    MEGA_WALLS("DUELS_MW_DUEL", "Mega Walls Duels", HyInfoConfig.megaWallsDuelsTextAboveNametag, DuelsModeType.LONG),
    PARKOUR("DUELS_PARKOUR_EIGHT", "Parkour Duels", HyInfoConfig.parkourDuelsTextAboveNametag, DuelsModeType.LONG),
    QUAKECRAFT(
        "DUELS_QUAKE_DUEL",
        "Quakecraft Duels",
        HyInfoConfig.quakecraftDuelsTextAboveNametag,
        DuelsModeType.SHORT
    ),
    SPLEEF("DUELS_(?:BOW)?SPLEEF_DUEL", "Spleef Duels", HyInfoConfig.spleefDuelsTextAboveNametag, DuelsModeType.SHORT),
    OP("DUELS_OP_\\w+", "OP Duels", HyInfoConfig.opDuelsTextAboveNametag, DuelsModeType.SHORT),
    BLITZ("DUELS_BLITZ_DUEL", "Blitz Duels", HyInfoConfig.blitzDuelsTextAboveNametag, DuelsModeType.SHORT),
    COMBO("DUELS_COMBO_DUEL", "Combo Duels", HyInfoConfig.comboDuelsTextAboveNametag, DuelsModeType.SHORT),
    BOXING("DUELS_BOXING_DUEL", "Boxing Duels", HyInfoConfig.boxingDuelsTextAboveNametag, DuelsModeType.LONG),
    NO_DEBUFF("DUELS_POTION_DUEL", "NoDebuff Duels", HyInfoConfig.noDebuffDuelsTextAboveNametag, DuelsModeType.LONG);

    companion object {
        fun fromId(id: String): DuelsMode =
            entries.firstOrNull { it != OVERALL && Regex(it.modeId).matches(id) } ?: OVERALL
    }
}