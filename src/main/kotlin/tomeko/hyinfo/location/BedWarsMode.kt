package tomeko.hyinfo.location

enum class BedWarsMode(
    val modeId: String,
    val modeName: String
) {
    FOUR_FOUR("BEDWARS_TWO_FOUR", "BedWars 4v4"),
    FOUR_FOUR_TOURNEY("BEDWARS_TWO_FOUR_TOURNEY", "BedWars 4v4 (Tournament)"),
    RUSH_DOUBLES("BEDWARS_EIGHT_TWO_RUSH", "BedWars Rush Doubles"),
    ARMED_FOUR_FOUR_FOUR("BEDWARS_FOUR_FOUR_ARMED", "BedWars Armed 4v4v4v4"),
    UNDERWORLD_DOUBLES("BEDWARS_EIGHT_TWO_UNDERWORLD", "BedWars Underworld Doubles"),
    SWAPPAGE_DOUBLES("BEDWARS_EIGHT_TWO_SWAP", "BedWars Swappage Doubles"),
    DOUBLES("BEDWARS_EIGHT_TWO", "BedWars Doubles"),
    FOUR_FOUR_FOUR_FOUR("BEDWARS_FOUR_FOUR", "BedWars 4v4v4v4"),
    UNDERWORLD_FOUR_FOUR_FOUR("BEDWARS_FOUR_FOUR_UNDERWORLD", "BedWars Underworld 4v4v4v4"),
    RUSH_SOLO("BEDWARS_EIGHT_ONE_RUSH", "BedWars Rush Solo"),
    ULTIMATE_FOUR_FOUR_FOUR("BEDWARS_FOUR_FOUR_ULTIMATE", "BedWars Ultimate 4v4v4v4"),
    FOUR_FOUR_FOUR_FOUR_TOURNEY("BEDWARS_FOUR_FOUR_TOURNEY", "BedWars 4v4v4v4 (Tournament)"),
    LUCKY_DOUBLES("BEDWARS_EIGHT_TWO_LUCKY", "BedWars Lucky Doubles"),
    PRACTICE("BEDWARS_PRACTICE", "BedWars Practice"),
    THREE_THREE_THREE_THREE("BEDWARS_FOUR_THREE", "BedWars 3v3v3v3"),
    LUCKY_FOUR_FOUR_FOUR("BEDWARS_FOUR_FOUR_LUCKY", "BedWars Lucky 4v4v4v4"),
    CASTLE("BEDWARS_CASTLE", "BedWars Castle"),
    DUELS("BEDWARS_TWO_ONE_DUELS", "BedWars Bed Wars Duel"),
    DOUBLES_TOURNEY("BEDWARS_EIGHT_TWO_TOURNEY", "BedWars Doubles (Tournament)"),
    RUSH_DUELS("BEDWARS_TWO_ONE_DUELS_RUSH", "BedWars Bed Rush Duel"),
    SOLO("BEDWARS_EIGHT_ONE", "BedWars Solo"),
    RUSH_FOUR_FOUR_FOUR("BEDWARS_FOUR_FOUR_RUSH", "BedWars Rush 4v4v4v4"),
    ONE_BLOCK("BEDWARS_EIGHT_ONE_ONEBLOCK", "BedWars One Block"),
    VOIDLESS_DOUBLES("BEDWARS_EIGHT_TWO_VOIDLESS", "BedWars Voidless Doubles"),
    ARMED_DOUBLES("BEDWARS_EIGHT_TWO_ARMED", "BedWars Armed Doubles"),
    SWAPPAGE_FOUR_FOUR_FOUR("BEDWARS_FOUR_FOUR_SWAP", "BedWars Swappage 4v4v4v4"),
    VOIDLESS_FOUR_FOUR_FOUR("BEDWARS_FOUR_FOUR_VOIDLESS", "BedWars Voidless 4v4v4v4"),
    ULTIMATE_SOLO("BEDWARS_EIGHT_ONE_ULTIMATE", "BedWars Ultimate Solo"),
    ULTIMATE_DOUBLES("BEDWARS_EIGHT_TWO_ULTIMATE", "BedWars Ultimate Doubles");

    companion object {
        fun fromId(id: String): BedWarsMode? =
            entries.firstOrNull { Regex(it.modeId).matches(id) }
    }
}