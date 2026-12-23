package tomeko.hyinfo.teammates

import net.minecraft.client.Minecraft
//? if 1.8.9 {
import net.minecraft.client.network.NetworkPlayerInfo
import net.minecraft.entity.player.EntityPlayer
import net.minecraft.util.ResourceLocation
import net.minecraft.world.World
import net.minecraft.world.WorldSettings
//?} else {
/*import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.multiplayer.PlayerInfo
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.FormattedText
import net.minecraft.network.chat.Style
import net.minecraft.resources.Identifier
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.GameType
import net.minecraft.world.scores.DisplaySlot
import net.minecraft.world.scores.PlayerTeam
import net.minecraft.world.scores.ScoreHolder
import java.util.Optional
*///?}
import tomeko.hyinfo.config.HyInfoConfig
import tomeko.hyinfo.location.HypixelPackets
import tomeko.hyinfo.utils.removeFormatting
import java.util.UUID

//? if 1.8.9 {
private typealias TabEntry = NetworkPlayerInfo
private typealias PlayerEntity = EntityPlayer
private typealias LevelType = World
// Texture id of a player's skin
typealias SkinId = ResourceLocation
//?} else {
/*private typealias TabEntry = PlayerInfo
private typealias PlayerEntity = Player
private typealias LevelType = ClientLevel
// Texture id of a player's skin
typealias SkinId = Identifier
*///?}

/**
 * Finds your teammates and their health.
 *
 * Teammates come from, in order:
 * 1. Lunar Client Apollo, when the server sends a team ([ApolloTeams]). Works in every game mode.
 * 2. In BedWars, the color of the team letter in front of names in the tab list (e.g. red "R PlayerName").
 *    Not the scoreboard team: Hypixel often gives every player their own team for nametag prefixes.
 * 3. In other games (when "Teammates In All Games" is on), the color of names in the tab list,
 *    once players of at least two different team colors have been seen in the game.
 */
object Teammates {
    class Teammate(
        /** Name with the team's color code in front. */
        val displayName: String,
        /** Health + Absorption in half hearts, or -1 if unknown. */
        val health: Float,
        val maxHealth: Float,
        val dead: Boolean = false,
        /** Skin to draw the head from, or null for the default skin. */
        val skin: SkinId? = null,
        /** Team color as 0xRRGGBB (the exact Apollo marker color when there is one). */
        val rgb: Int = LEGACY_RGB[legacyIndex(displayName.getOrNull(1))]
    )

    /** Vanilla RGB values of the legacy color codes 0-9 and a-f. */
    private const val LEGACY_CODES = "0123456789abcdef"
    private val LEGACY_RGB = intArrayOf(
        0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
        0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
    )

    private fun legacyIndex(code: Char?): Int =
        code?.let { LEGACY_CODES.indexOf(it.lowercaseChar()) }?.takeIf { it >= 0 } ?: 15

    /** The legacy color code closest to an RGB color. */
    private fun nearestCode(rgb: Int): Char {
        var best = 15
        var bestDistance = Int.MAX_VALUE
        for ((i, c) in LEGACY_RGB.withIndex()) {
            val dr = (rgb shr 16 and 0xFF) - (c shr 16 and 0xFF)
            val dg = (rgb shr 8 and 0xFF) - (c shr 8 and 0xFF)
            val db = (rgb and 0xFF) - (c and 0xFF)
            val distance = dr * dr + dg * dg + db * db
            if (distance < bestDistance) {
                best = i
                bestDistance = distance
            }
        }
        return LEGACY_CODES[best]
    }

    /** Hypixel rank tags, which color names in lobbies and waiting rooms the way team colors do in games. */
    private val RANK_TAG = Regex("""\[(VIP\+?|MVP\+{0,2}|YOUTUBE|YT|ADMIN|MOD|HELPER|GM|OWNER|PIG\+{3}|INNIT|MOJANG|EVENTS|STAFF)]""")

    /** A team tag such as "[R]" or "[RED]". */
    private val TEAM_TAG = Regex("""\[[A-Z]{1,6}]""")

    /**
     * Everyone seen alive on our team this game, with their skin. When a player dies Hypixel either
     * turns them into a gray spectator or drops them from the tab list completely, so after that
     * their team can't be read from the tab list any more.
     */
    private val knownTeammates = LinkedHashMap<String, SkinId>()
    private var knownColor: Char? = null
    private var knownServer: String? = null

    /** Team colors seen on alive players this game, for the generic (non-BedWars) detection. */
    private val seenTeamColors = HashSet<Char>()

    /** Whether teammates should be looked for right now (the HUD and arrows only show then). */
    fun activeHere(): Boolean =
        HyInfoConfig.debugModeEnabled || ApolloTeams.hasTeam() ||
            (HypixelPackets.inGame && (HypixelPackets.inBedwars || (HyInfoConfig.enabled && HyInfoConfig.teammatesInAllGames)))

    /**
     * Teammates sorted by name, or by distance when [range] is above 0 (then only
     * teammates loaded within that many blocks are listed). At most [max] are returned.
     */
    fun collect(includeSelf: Boolean, includeDead: Boolean, range: Float, max: Int): List<Teammate> {
        ApolloTeams.members()?.let { return collectApollo(it, includeSelf, includeDead, range, max) }
        return collectTabList(includeSelf, includeDead, range, max)
    }

    private fun minecraft(): Minecraft =
        //? if 1.8.9 {
        Minecraft.getMinecraft()
        //?} else {
        /*Minecraft.getInstance()
        *///?}

    /** Sorts teammates (by distance when [nearbyOnly], else by name) and returns at most [max]. */
    private fun finish(result: MutableList<Teammate>, distances: Map<Teammate, Double>, nearbyOnly: Boolean, max: Int): List<Teammate> {
        if (nearbyOnly) {
            result.sortBy { distances[it] }
        } else {
            result.sortBy { it.displayName.removeFormatting().lowercase() }
        }
        return result.take(max.coerceAtLeast(0))
    }

    /** A loaded teammate's entry, or null if they're dead and dead teammates are hidden. */
    private fun fromEntity(displayName: String, player: PlayerEntity, skin: SkinId?, rgb: Int, includeDead: Boolean): Teammate? =
        if (isDead(player)) {
            // Death animation, before the server switches them to spectator
            if (includeDead) Teammate(displayName, 0f, player.maxHealth, true, skin, rgb) else null
        } else {
            Teammate(displayName, player.health + player.absorptionAmount, player.maxHealth, skin = skin, rgb = rgb)
        }

    private fun collectApollo(
        members: List<ApolloTeams.Member>, includeSelf: Boolean, includeDead: Boolean, range: Float, max: Int
    ): List<Teammate> {
        val mc = minecraft()

        //? if 1.8.9 {
        val me = mc.thePlayer ?: return emptyList()
        val world = mc.theWorld ?: return emptyList()
        val net = mc.netHandler ?: return emptyList()
        val myUuid = me.uniqueID
        //?} else {
        /*val me = mc.player ?: return emptyList()
        val world = mc.level ?: return emptyList()
        val net = mc.connection ?: return emptyList()
        val myUuid = me.uuid
        *///?}

        val nearbyOnly = range > 0
        val rangeSq = range.toDouble() * range
        val distances = HashMap<Teammate, Double>()
        val result = ArrayList<Teammate>()

        // Apollo doesn't send the viewer, so we get the team's color
        val teamRgb = members.firstNotNullOfOrNull { it.rgb } ?: 0xFFFFFF
        val everyone = members.map { Triple(it.uuid, it.rgb ?: teamRgb, it.name) }.toMutableList()
        if (includeSelf && members.none { it.uuid == myUuid }) everyone.add(Triple(myUuid, teamRgb, null))

        for ((uuid, rgb, sentName) in everyone) {
            if (!includeSelf && uuid == myUuid) continue

            val info = net.getPlayerInfo(uuid)
            val name = info?.let(::nameOf) ?: sentName ?: continue
            val skin = info?.let(::skinOf)
            val displayName = "§${nearestCode(rgb)}$name"
            val player = playerByUuid(world, uuid)

            if (nearbyOnly) {
                if (player == null) continue
                val distSq = distanceSq(player, me)
                if (distSq > rangeSq) continue
                val teammate = fromEntity(displayName, player, skin, rgb, includeDead) ?: continue
                distances[teammate] = distSq
                result.add(teammate)
                continue
            }

            val teammate = when {
                info != null && isSpectator(info) ->
                    if (includeDead) Teammate(displayName, 0f, 20f, true, skin, rgb) else null

                player != null -> fromEntity(displayName, player, skin, rgb, includeDead)

                // Out of render distance, fall back to the health shown in the tab list.
                else -> Teammate(displayName, tabListHealth(name) ?: -1f, 20f, skin = skin, rgb = rgb)
            }
            teammate?.let(result::add)
        }

        return finish(result, distances, nearbyOnly, max)
    }

    private fun collectTabList(includeSelf: Boolean, includeDead: Boolean, range: Float, max: Int): List<Teammate> {
        val mc = minecraft()

        //? if 1.8.9 {
        val me = mc.thePlayer ?: return emptyList()
        val world = mc.theWorld ?: return emptyList()
        val net = mc.netHandler ?: return emptyList()
        val myInfo = net.getPlayerInfo(me.uniqueID)
        val entries: Collection<TabEntry> = net.playerInfoMap
        val myName = me.name
        //?} else {
        /*val me = mc.player ?: return emptyList()
        val world = mc.level ?: return emptyList()
        val net = mc.connection ?: return emptyList()
        val myInfo = net.getPlayerInfo(me.uuid)
        val entries: Collection<TabEntry> = net.onlinePlayers
        val myName = me.gameProfile.name()
        *///?}

        // Forget the old team when we move to another server (a new game)
        val server = HypixelPackets.currentServerName
        if (server != knownServer) {
            knownServer = server
            knownTeammates.clear()
            knownColor = null
            seenTeamColors.clear()
        }

        // BedWars keeps its strict team letter rule, other games use the color of names
        val generic = !HypixelPackets.inBedwars && HyInfoConfig.enabled && HyInfoConfig.teammatesInAllGames
        val colors = HashMap<TabEntry, Char?>()
        for (info in entries) {
            val color = teamColor(info, generic)
            colors[info] = color
            if (color != null && !isSpectator(info)) seenTeamColors.add(color)
        }
        // A single color means this isn't a team game (or teams aren't shown yet), so nobody is a teammate
        if (generic && seenTeamColors.size < 2) return emptyList()

        var myColor = myInfo?.let { colors[it] ?: teamColor(it, generic) }
        // Gray is used for spectators and players without a team, so it never counts as a team.
        if (myColor == null || myColor == '7') {
            // We may have died ourselves (or dropped out of the tab list), keep showing the team we were on.
            if (!includeDead) return emptyList()
            myColor = knownColor ?: return emptyList()
        } else if (myColor != knownColor) {
            knownTeammates.clear()
            knownColor = myColor
        }

        val nearbyOnly = range > 0
        val rangeSq = range.toDouble() * range
        val distances = HashMap<Teammate, Double>()
        val result = ArrayList<Teammate>()
        val inTabList = HashSet<String>()
        val rgb = LEGACY_RGB[legacyIndex(myColor)]

        for (info in entries) {
            val name = nameOf(info)
            val skin = skinOf(info)
            val color = colors[info]
            val spectator = isSpectator(info)
            val alive = !spectator && color == myColor
            if (alive) {
                knownTeammates[name] = skin
            } else if (!spectator && color != null && color != '7') {
                // Alive on another team, so never one of ours
                knownTeammates.remove(name)
            }
            inTabList.add(name)
            if (!includeSelf && name == myName) continue

            val displayName = "§$myColor$name"
            val player = playerByName(world, name)

            if (nearbyOnly) {
                // Unloaded players and spectators have no usable position, so they can't be "nearby".
                if (!alive || player == null) continue
                val distSq = distanceSq(player, me)
                if (distSq > rangeSq) continue
                val teammate = fromEntity(displayName, player, skin, rgb, includeDead) ?: continue
                distances[teammate] = distSq
                result.add(teammate)
                continue
            }

            if (!alive) {
                if (includeDead && name in knownTeammates) result.add(Teammate(displayName, 0f, 20f, true, skin, rgb))
                continue
            }

            val teammate =
                if (player != null) fromEntity(displayName, player, skin, rgb, includeDead)
                // Out of render distance, fall back to the health Hypixel shows in the tab list.
                else Teammate(displayName, tabListHealth(name) ?: -1f, 20f, skin = skin, rgb = rgb)
            teammate?.let(result::add)
        }

        // Teammates who dropped out of the tab list after dying (they can't be "nearby", so not in Castle mode)
        if (includeDead && !nearbyOnly) {
            for ((name, skin) in knownTeammates) {
                if (name in inTabList || (!includeSelf && name == myName)) continue
                result.add(Teammate("§$myColor$name", 0f, 20f, true, skin, rgb))
            }
        }

        return finish(result, distances, nearbyOnly, max)
    }

    private fun playerByName(world: LevelType, name: String): PlayerEntity? =
        //? if 1.8.9 {
        world.getPlayerEntityByName(name)
        //?} else {
        /*world.players().firstOrNull { it.gameProfile.name() == name }
        *///?}

    private fun playerByUuid(world: LevelType, uuid: UUID): PlayerEntity? =
        //? if 1.8.9 {
        world.getPlayerEntityByUUID(uuid)
        //?} else {
        /*world.getPlayerByUUID(uuid)
        *///?}

    private fun distanceSq(player: PlayerEntity, me: PlayerEntity): Double =
        //? if 1.8.9 {
        player.getDistanceSqToEntity(me)
        //?} else {
        /*player.distanceToSqr(me)
        *///?}

    private fun nameOf(info: TabEntry): String =
        //? if 1.8.9 {
        info.gameProfile.name
        //?} else {
        /*info.profile.name()
        *///?}

    private fun skinOf(info: TabEntry): SkinId =
        //? if 1.8.9 {
        info.locationSkin
        //?} else {
        /*info.skin.body().texturePath()
        *///?}

    private fun isSpectator(info: TabEntry): Boolean =
        //? if 1.8.9 {
        info.gameType == WorldSettings.GameType.SPECTATOR
        //?} else {
        /*info.gameMode == GameType.SPECTATOR
        *///?}

    private fun isDead(player: PlayerEntity): Boolean =
        //? if 1.8.9 {
        player.isDead || player.health <= 0
        //?} else {
        /*player.isDeadOrDying
        *///?}

    private fun tabListHealth(name: String): Float? {
        //? if 1.8.9 {
        val scoreboard = Minecraft.getMinecraft().theWorld?.scoreboard ?: return null
        val objective = scoreboard.getObjectiveInDisplaySlot(0) ?: return null
        // getObjectivesForEntity doesn't create an empty score like getValueFromObjective would.
        return scoreboard.getObjectivesForEntity(name)[objective]?.scorePoints?.toFloat()
        //?} else {
        /*val scoreboard = Minecraft.getInstance().level?.scoreboard ?: return null
        val objective = scoreboard.getDisplayObjective(DisplaySlot.LIST) ?: return null
        return scoreboard.getPlayerScoreInfo(ScoreHolder.forNameOnly(name), objective)?.value()?.toFloat()
        *///?}
    }

    /** The player's tab list name with legacy color codes. */
    private fun tabListName(info: TabEntry): String {
        //? if 1.8.9 {
        return Minecraft.getMinecraft().ingameGUI.tabList.getPlayerName(info)
        //?} else {
        /*val component = info.tabListDisplayName
            ?: PlayerTeam.formatNameForTeam(info.team, Component.literal(nameOf(info)))

        val text = StringBuilder()
        component.visit(FormattedText.StyledContentConsumer<Unit> { style, part ->
            LEGACY_COLORS[style.color?.value]?.let { text.append('§').append(it) }
            text.append(part)
            Optional.empty()
        }, Style.EMPTY)
        return text.toString()
        *///?}
    }

    //? if !1.8.9 {
    /*// Legacy color code of each vanilla RGB value
    private val LEGACY_COLORS: Map<Int, Char> by lazy { LEGACY_RGB.withIndex().associate { (i, rgb) -> rgb to LEGACY_CODES[i] } }
    *///?}

    /**
     * The color of the player's team in the tab list, or null if the player isn't on a team.
     *
     * BedWars: only a team letter right before the name counts as a team, e.g. "[1152✫] B Name"
     * (the level in front is optional). Before the game starts the tab list is colored by rank
     * ("[MVP+] Name"), and players who share your rank color there must not be remembered as teammates.
     *
     * Other games ([generic]): the color of the name, when nothing but a team tag (like "[R]") is in front of it.
     * A rank tag means the color is a rank color, and gray or white names aren't on a team.
     */
    private fun teamColor(info: TabEntry, generic: Boolean): Char? {
        val formatted = tabListName(info)
        val nameIndex = formatted.indexOf(nameOf(info))
        val prefix = if (nameIndex >= 0) formatted.substring(0, nameIndex) else formatted
        val color = lastColor(prefix)

        val plainPrefix = prefix.removeFormatting().trim()
        val tag = plainPrefix.substringAfterLast(' ')
        if (tag.length == 1 && tag[0].isUpperCase()) return color
        if (!generic || nameIndex < 0) return null

        if (RANK_TAG.containsMatchIn(plainPrefix)) return null
        if (plainPrefix.isNotEmpty() && !TEAM_TAG.matches(plainPrefix)) return null
        return color?.takeUnless { it == '7' || it == 'f' }
    }

    /** The last color code in [text], lowercase, or null if there is none. */
    private fun lastColor(text: String): Char? {
        var color: Char? = null
        for (i in 0 until text.length - 1) {
            if (text[i] != '§') continue
            val code = text[i + 1].lowercaseChar()
            if (code in '0'..'9' || code in 'a'..'f') color = code
        }
        return color
    }
}
