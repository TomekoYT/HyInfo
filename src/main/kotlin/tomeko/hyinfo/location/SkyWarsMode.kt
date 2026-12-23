package tomeko.hyinfo.location

enum class SkyWarsMode(
    val modeId: String,
    val modeName: String
) {
    SOLO_LUCKY("solo_insane_lucky", "SkyWars Solo Lucky Block"),
    DOUBLES_NORMAL_TOURNEY("teams_normal_tourney", "SkyWars Doubles Normal (Tournament)"),
    SOLO_SLIME("solo_insane_slime", "SkyWars Solo Slime"),
    TEAMS_SLIME("teams_insane_slime", "SkyWars Teams Slime"),
    TEAMS_RUSH("teams_insane_rush", "SkyWars Teams Rush"),
    TEAMS_LUCKY("teams_insane_lucky", "SkyWars Teams Lucky Block"),
    SOLO_CRAZY_INSANE("solo_crazyinsane", "SkyWars Solo Crazy Insane (Tournament)"),
    SOLO_NORMAL("solo_normal", "SkyWars Solo Normal"),
    TEAMS_INSANE("teams_insane", "SkyWars Teams Insane"),
    TEAMS_INSANE_TOURNEY("teams_insane_tourney", "SkyWars Doubles Insane (Tournament)"),
    SOLO_HUNTERS_VS_BEASTS("solo_insane_hunters_vs_beasts", "SkyWars Solo Hunters vs Beasts"),
    RANKED("ranked_normal", "SkyWars Ranked"),
    SOLO_TNT_MADNESS("solo_insane_tnt_madness", "SkyWars Solo TNT Madness"),
    MEGA_DOUBLES("mega_doubles", "SkyWars Mega Doubles"),
    SOLO_RUSH("solo_insane_rush", "SkyWars Solo Rush"),
    SOLO_INSANE("solo_insane", "SkyWars Solo Insane"),
    TEAMS_TNT_MADNESS("teams_insane_tnt_madness", "SkyWars Teams TNT Madness"),
    TEAMS_NORMAL("teams_normal", "SkyWars Teams Normal"),
    MEGA("mega_normal", "SkyWars Mega");

    companion object {
        fun fromId(id: String): SkyWarsMode? =
            entries.firstOrNull { Regex(it.modeId).matches(id) }
    }
}