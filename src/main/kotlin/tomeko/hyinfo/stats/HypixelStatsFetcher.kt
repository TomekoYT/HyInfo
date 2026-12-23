package tomeko.hyinfo.stats

import com.google.gson.JsonObject
import com.google.gson.JsonParser
//? if 1.8.9 {
import net.minecraft.util.ChatComponentText
import net.minecraft.util.ChatStyle
import net.minecraft.util.EnumChatFormatting as ChatFormatting
import net.minecraft.util.EnumChatFormatting.*
import net.minecraft.util.IChatComponent as Component
//?} else {
/*import net.minecraft.ChatFormatting
import net.minecraft.ChatFormatting.*
import net.minecraft.network.chat.Component
*///?}
import tomeko.hyinfo.config.HyInfoConfig
import tomeko.hyinfo.location.DuelsMode
import tomeko.hyinfo.location.DuelsModeType
import tomeko.hyinfo.location.HypixelPackets
import tomeko.hyinfo.utils.Constants
import tomeko.hyinfo.utils.Debug
import tomeko.hyinfo.utils.toRoman
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.util.Locale
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadFactory
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.GZIPInputStream
import kotlin.String
import kotlin.math.sqrt

object HypixelStatsFetcher {
    private enum class ApiType {
        HYPIXEL,
        ABYSS,
        BEDLIFY,
        BORDIC
    }

    private data class ApiEndpoint(
        val name: String,
        val type: ApiType,
        val baseUrl: String,
        val cooldownOnFailure: Boolean = true
    )

    private class HttpStatusException(val code: Int, val retryAfterSeconds: Long?) : Exception("HTTP $code")

    private data class CachedRaw(
        val fetchedAt: Long,
        val json: JsonObject?
    )

    private val ENDPOINTS = listOf(
        ApiEndpoint("Hypixel", ApiType.HYPIXEL, "https://api.hypixel.net/v2/player?uuid="),
        ApiEndpoint("Abyss", ApiType.ABYSS, "http://api.abyssoverlay.com/player?uuid="),
        ApiEndpoint("Bedlify", ApiType.BEDLIFY, "https://api.bedlify.xyz/v1/player/cache?uuid="),
        ApiEndpoint(
            "Bordic",
            ApiType.BORDIC,
            "https://api.bordic.xyz/v3/cache/hypixel?uuid=",
            cooldownOnFailure = false
        ),
    )

    private val endpointCooldowns = ConcurrentHashMap<String, Long>()

    private val consecutiveFailures = ConcurrentHashMap<String, AtomicInteger>()
    private const val MAX_CONSECUTIVE_FAILURES = 3
    private const val OUTAGE_COOLDOWN_MS = 30_000L

    private fun recordOutage(endpoint: ApiEndpoint) {
        if (!endpoint.cooldownOnFailure) return
        val failures = consecutiveFailures.computeIfAbsent(endpoint.name) { AtomicInteger() }
        if (failures.incrementAndGet() >= MAX_CONSECUTIVE_FAILURES) {
            endpointCooldowns[endpoint.name] = System.currentTimeMillis() + OUTAGE_COOLDOWN_MS
            failures.set(0)
        }
    }

    private fun parseJson(body: String): JsonObject =
        //? if 1.8.9
        JsonParser().parse(body).asJsonObject
    //? else
    //JsonParser.parseString(body).asJsonObject

    private const val DEFAULT_COOLDOWN_SECONDS = 60L
    private const val CONNECT_TIMEOUT_MS = 1500
    private const val READ_TIMEOUT_MS = 2500

    private const val NETWORK_POOL_SIZE = 12
    private val networkThreadCounter = AtomicInteger(0)
    private val networkThreadFactory = ThreadFactory { runnable ->
        Thread(runnable, "${Constants.MOD_ID}-stats-fetch-${networkThreadCounter.incrementAndGet()}").apply {
            isDaemon = true
        }
    }
    private val networkExecutor = ThreadPoolExecutor(
        NETWORK_POOL_SIZE,
        NETWORK_POOL_SIZE,
        30L,
        TimeUnit.SECONDS,
        LinkedBlockingQueue(),
        networkThreadFactory
    ).apply { allowCoreThreadTimeOut(true) }

    private val statsCache = ConcurrentHashMap<String, CachedRaw>()
    private val pendingRequests = ConcurrentHashMap<String, CompletableFuture<JsonObject?>>()
    val rateLimitedIndicators: ConcurrentHashMap.KeySetView<String, Boolean> = ConcurrentHashMap.newKeySet()

    private const val CACHE_TTL_MS = 900_000L
    private const val FAILURE_TTL_MS = 15_000L

    private fun requestEndpoint(endpoint: ApiEndpoint, uuid: String): JsonObject? {
        val connection = URI.create(endpoint.baseUrl + uuid).toURL().openConnection() as HttpURLConnection

        connection.requestMethod = "GET"
        connection.connectTimeout = CONNECT_TIMEOUT_MS
        connection.readTimeout = READ_TIMEOUT_MS
        if (endpoint.type == ApiType.ABYSS) connection.setRequestProperty("User-Agent", "node-ao/2.0.3")
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("Accept-Encoding", "gzip")
        if (endpoint.type == ApiType.HYPIXEL) connection.setRequestProperty("API-Key", HyInfoConfig.hypixelApiKey)

        val responseCode = connection.responseCode
        if (responseCode != HttpURLConnection.HTTP_OK) {
            runCatching { connection.errorStream?.use { it.readBytes() } }
            throw HttpStatusException(
                responseCode,
                connection.getHeaderField("Retry-After")?.toLongOrNull()
            )
        }

        val stream = if ("gzip".equals(connection.contentEncoding, ignoreCase = true)) {
            GZIPInputStream(connection.inputStream)
        } else {
            connection.inputStream
        }
        val body = stream.bufferedReader().use { it.readText() }
        return parseJson(body).getAsJsonObject("player")
    }

    private const val HTTP_TOO_MANY_REQUESTS = 429

    private fun isCoolingDown(key: String): Boolean {
        val limitedUntil = endpointCooldowns[key] ?: return false
        if (System.currentTimeMillis() < limitedUntil) return true
        endpointCooldowns.remove(key, limitedUntil)
        return false
    }

    private fun fetchFromEndpoints(uuid: String): JsonObject? {
        for (endpoint in ENDPOINTS) {
            if (endpoint.type == ApiType.HYPIXEL && HyInfoConfig.hypixelApiKey.isEmpty()) continue
            val cooldownKey = "${endpoint.name}:$uuid"

            if (isCoolingDown(endpoint.name) || isCoolingDown(cooldownKey)) {
                Debug.log("Skipping ${endpoint.name} for $uuid (cooldown)")
                continue
            }

            try {
                Debug.log("Fetching ${endpoint.name} player data for $uuid")
                val player = requestEndpoint(endpoint, uuid)
                consecutiveFailures.remove(endpoint.name)

                rateLimitedIndicators.remove(uuid)
                Debug.log("${endpoint.name} API request succeeded for $uuid")
                return player
            } catch (e: HttpStatusException) {
                if (e.code >= 500) recordOutage(endpoint) else consecutiveFailures.remove(endpoint.name)

                Debug.log("${endpoint.name} API request failed for $uuid (HTTP ${e.code})")

                if (endpoint.cooldownOnFailure) {
                    val seconds = e.retryAfterSeconds ?: DEFAULT_COOLDOWN_SECONDS
                    val key = if (e.code == HTTP_TOO_MANY_REQUESTS) endpoint.name else cooldownKey
                    endpointCooldowns[key] = System.currentTimeMillis() + seconds * 1000L
                }
            } catch (e: Exception) {
                if (e is IOException) recordOutage(endpoint)
                Debug.log("${endpoint.name} API request failed for $uuid: ${e::class.simpleName}: ${e.message}")
            }
        }

        rateLimitedIndicators.add(uuid)
        return null
    }

    private fun getPlayerData(uuid: String): CompletableFuture<JsonObject?> {
        val now = System.currentTimeMillis()

        val cached = statsCache[uuid]
        if (cached != null) {
            val ttl = if (cached.json != null) CACHE_TTL_MS else FAILURE_TTL_MS

            if (now - cached.fetchedAt < ttl) {
                return CompletableFuture.completedFuture(cached.json)
            }

            statsCache.remove(uuid, cached)
        }

        return pendingRequests.computeIfAbsent(uuid) {
            CompletableFuture.supplyAsync({ fetchFromEndpoints(uuid) }, networkExecutor)
                .whenComplete { result, _ ->
                    statsCache[uuid] = CachedRaw(System.currentTimeMillis(), result)
                    pendingRequests.remove(uuid)
                }
        }
    }

    data class CachedStats(
        val level: String? = null,
        val bedwars: Component? = null,
        val skywars: Component? = null,
        val duels: Component? = null,
        val duelsMode: DuelsMode? = null,
        val bedwarsFkdr: Component? = null,
        val bedwarsWlr: Component? = null,
        val skywarsKdr: Component? = null,
        val skywarsWlr: Component? = null,
        val duelsKdr: Component? = null,
        val duelsWlr: Component? = null
    )

    private val displayCache = ConcurrentHashMap<String, CachedStats>()

    private val pendingLevel: ConcurrentHashMap.KeySetView<String, Boolean> = ConcurrentHashMap.newKeySet()
    private val pendingBedwars: ConcurrentHashMap.KeySetView<String, Boolean> = ConcurrentHashMap.newKeySet()
    private val pendingSkywars: ConcurrentHashMap.KeySetView<String, Boolean> = ConcurrentHashMap.newKeySet()
    private val pendingDuels = ConcurrentHashMap.newKeySet<String>()

    private val lastRequested = ConcurrentHashMap<String, Long>()
    private const val REQUEST_INTERVAL_MS = 1000L

    fun getCachedStats(uuid: String): CachedStats {
        val cached = displayCache[uuid] ?: return CachedStats()

        if (cached.duelsMode != null && HypixelPackets.inDuels && cached.duelsMode != HypixelPackets.duelsMode)
            return cached.copy(duels = null, duelsKdr = null, duelsWlr = null, duelsMode = null)

        return cached
    }

    fun requestStats(uuid: String) {
        if (!HypixelPackets.onHypixel) return

        val now = System.currentTimeMillis()
        val last = lastRequested[uuid]
        if (last != null && now - last < REQUEST_INTERVAL_MS) return
        lastRequested[uuid] = now

        val wantsBedwars = HypixelPackets.inBedwars &&
                (HyInfoConfig.showBedwarsStarsAboveNametag || HyInfoConfig.showBedwarsStarsInTablist ||
                        HyInfoConfig.showBedwarsFKDRInTablist || HyInfoConfig.showBedwarsWLRInTablist)
        val wantsSkywars = HypixelPackets.inSkywars &&
                (HyInfoConfig.showSkywarsStarsAboveNametag || HyInfoConfig.showSkywarsStarsInTablist ||
                        HyInfoConfig.showSkywarsKDRInTablist || HyInfoConfig.showSkywarsWLRInTablist)
        val wantsDuels = HypixelPackets.inDuels &&
                (HyInfoConfig.showDuelsDivisionAboveNametag || HyInfoConfig.showDuelsDivisionInTablist ||
                        HyInfoConfig.showDuelsKDRInTablist || HyInfoConfig.showDuelsWLRInTablist)

        if (wantsBedwars || wantsSkywars || wantsDuels) requestRatios(uuid)

        if (wantsBedwars && pendingBedwars.add(uuid)) {
            getBedwarsStars(uuid)
                .thenAccept { component ->
                    if (component != null) {
                        displayCache.compute(uuid) { _, old -> (old ?: CachedStats()).copy(bedwars = component) }
                    }
                }
                .whenComplete { _, _ -> pendingBedwars.remove(uuid) }
        }

        if (wantsSkywars && pendingSkywars.add(uuid)) {
            getSkywarsStars(uuid)
                .thenAccept { component ->
                    if (component != null) {
                        displayCache.compute(uuid) { _, old -> (old ?: CachedStats()).copy(skywars = component) }
                    }
                }
                .whenComplete { _, _ -> pendingSkywars.remove(uuid) }
        }

        if (wantsDuels) {
            val duelsMode = HypixelPackets.duelsMode
            val pendingKey = "$uuid:$duelsMode"

            if (pendingDuels.add(pendingKey)) {
                getDuelsDivision(uuid, duelsMode)
                    .thenAccept { component ->
                        if (component != null && HypixelPackets.inDuels && HypixelPackets.duelsMode == duelsMode) {
                            displayCache.compute(uuid) { _, old ->
                                (old ?: CachedStats()).copy(duels = component, duelsMode = duelsMode)
                            }
                        }
                    }
                    .whenComplete { _, _ ->
                        pendingDuels.remove(pendingKey)
                    }
            }
        }

        if (HyInfoConfig.showNetworkLevelAboveNametag && pendingLevel.add(uuid)) {
            getHypixelLevel(uuid)
                .thenAccept { string ->
                    if (string != null) {
                        displayCache.compute(uuid) { _, old -> (old ?: CachedStats()).copy(level = string) }
                    }
                }
                .whenComplete { _, _ -> pendingLevel.remove(uuid) }
        }
    }

    private fun requestRatios(uuid: String) {
        val duelsMode = HypixelPackets.duelsMode

        getPlayerData(uuid).thenAccept { player ->
            if (player == null) return@thenAccept

            displayCache.compute(uuid) { _, old ->
                var stats = old ?: CachedStats()

                if (HypixelPackets.inBedwars) {
                    val ratios = bedwarsRatios(player)
                    stats = stats.copy(bedwarsFkdr = ratios.kdr, bedwarsWlr = ratios.wlr)
                }
                if (HypixelPackets.inSkywars) {
                    val ratios = skywarsRatios(player)
                    stats = stats.copy(skywarsKdr = ratios.kdr, skywarsWlr = ratios.wlr)
                }
                if (HypixelPackets.inDuels && HypixelPackets.duelsMode == duelsMode) {
                    val ratios = duelsRatios(player, duelsMode)
                    stats = stats.copy(duelsKdr = ratios.kdr, duelsWlr = ratios.wlr, duelsMode = duelsMode)
                }
                stats
            }
        }
    }

    private class Ratios(val kdr: Component, val wlr: Component)

    private fun bedwarsRatios(player: JsonObject): Ratios {
        val stats = player.getAsJsonObject("stats")?.getAsJsonObject("Bedwars")
        return Ratios(
            ratio(sum(stats, listOf("final_kills_bedwars")), sum(stats, listOf("final_deaths_bedwars"))),
            ratio(sum(stats, listOf("wins_bedwars")), sum(stats, listOf("losses_bedwars")))
        )
    }

    private fun skywarsRatios(player: JsonObject): Ratios {
        val stats = player.getAsJsonObject("stats")?.getAsJsonObject("SkyWars")
        return Ratios(
            ratio(sum(stats, listOf("kills")), sum(stats, listOf("deaths"))),
            ratio(sum(stats, listOf("wins")), sum(stats, listOf("losses")))
        )
    }

    private fun duelsRatios(player: JsonObject, mode: DuelsMode): Ratios {
        val stats = player.getAsJsonObject("stats")?.getAsJsonObject("Duels")

        val prefixes = when (mode) {
            DuelsMode.SKYWARS -> listOf("sw_duel", "sw_doubles")
            DuelsMode.THE_BRIDGE -> listOf("bridge_duel", "bridge_doubles", "bridge_threes", "bridge_four")
            DuelsMode.BEDWARS -> listOf("bedwars_two_one_duels", "bedwars_two_one_duels_rush")
            DuelsMode.CLASSIC -> listOf("classic_duel", "classic_doubles")
            DuelsMode.UHC -> listOf("uhc_duel", "uhc_doubles", "uhc_threes", "uhc_four")
            DuelsMode.SUMO -> listOf("sumo_duel")
            DuelsMode.BOW -> listOf("bow_duel")
            DuelsMode.MEGA_WALLS -> listOf("mw_duel")
            DuelsMode.PARKOUR -> listOf("parkour_eight")
            DuelsMode.QUAKECRAFT -> listOf("quake_duel")
            DuelsMode.SPLEEF -> listOf("spleef_duel", "bowspleef_duel")
            DuelsMode.OP -> listOf("op_duel", "op_doubles")
            DuelsMode.BLITZ -> listOf("blitz_duel")
            DuelsMode.COMBO -> listOf("combo_duel")
            DuelsMode.BOXING -> listOf("boxing_duel")
            DuelsMode.NO_DEBUFF -> listOf("potion_duel")
            else -> listOf("")
        }

        val kills: List<String>
        val deaths: List<String>
        when (mode) {
            DuelsMode.THE_BRIDGE -> {
                kills = listOf("bridge_kills", "kills")
                deaths = listOf("bridge_deaths", "deaths")
            }
            DuelsMode.BEDWARS -> {
                kills = listOf("final_kills", "kills")
                deaths = listOf("final_deaths", "deaths")
            }
            else -> {
                kills = listOf("kills")
                deaths = listOf("deaths")
            }
        }

        return Ratios(
            ratio(sum(stats, kills, prefixes), sum(stats, deaths, prefixes)),
            ratio(sum(stats, listOf("wins"), prefixes), sum(stats, listOf("losses"), prefixes))
        )
    }

    private fun sum(stats: JsonObject?, suffixes: List<String>, prefixes: List<String> = listOf("")): Long? {
        var total: Long? = null
        for (prefix in prefixes) {
            val value = suffixes.asSequence()
                .map { if (prefix.isEmpty()) it else "${prefix}_$it" }
                .firstNotNullOfOrNull { stats?.get(it)?.asLong }
                ?: continue
            total = (total ?: 0L) + value
        }
        return total
    }

    private fun ratio(top: Long?, bottom: Long?): Component {
        if (top == null && bottom == null) return formatStars("-", DARK_GRAY)

        val value = (top ?: 0L).toDouble() / maxOf(bottom ?: 0L, 1L)
        val color = when {
            value >= 10 -> DARK_PURPLE
            value >= 5 -> RED
            value >= 3 -> GOLD
            value >= 1 -> WHITE
            else -> GRAY
        }
        return formatStars(String.format(Locale.US, "%.2f", value), color)
    }

    private fun getHypixelLevel(uuid: String): CompletableFuture<String?> {
        return getPlayerData(uuid).thenApply { player ->
            val exp = player?.get("networkExp")?.asDouble ?: 0.0

            ((sqrt(exp + 15312.5) - 88.38834764831844) / 35.35533905932738).toInt().toString()
        }
    }

    private fun getBedwarsStars(uuid: String): CompletableFuture<Component?> {
        return getPlayerData(uuid).thenApply { player ->
            val stars = player?.getAsJsonObject("achievements")?.get("bedwars_level")?.asInt ?: 0

            when {
                stars >= 10000 -> formatStars("[$stars✭]", BLUE, AQUA, WHITE, WHITE, WHITE, WHITE, RED, DARK_RED)
                stars >= 9900 -> formatStars("[$stars✭]", DARK_GRAY, GRAY, WHITE, WHITE, WHITE, YELLOW, WHITE)
                stars >= 9800 -> formatStars(
                    "[$stars✭]",
                    BLACK,
                    DARK_GRAY,
                    DARK_GRAY,
                    DARK_GRAY,
                    DARK_GRAY,
                    DARK_GRAY,
                    BLACK
                )

                stars >= 9700 -> formatStars(
                    "[$stars✭]",
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    YELLOW,
                    YELLOW,
                    AQUA,
                    YELLOW
                )

                stars >= 9600 -> formatStars("[$stars✭]", YELLOW, YELLOW, YELLOW, BLACK, BLACK, YELLOW, BLACK)
                stars >= 9500 -> formatStars("[$stars✭]", BLACK, BLACK, DARK_GRAY, DARK_GRAY, GRAY, GRAY, WHITE)
                stars >= 9400 -> formatStars(
                    "[$stars✭]",
                    YELLOW,
                    GOLD,
                    DARK_RED,
                    DARK_GRAY,
                    DARK_GRAY,
                    DARK_GRAY,
                    DARK_GRAY
                )

                stars >= 9300 -> formatStars(
                    "[$stars✭]",
                    WHITE,
                    DARK_GRAY,
                    DARK_GRAY,
                    DARK_GRAY,
                    DARK_GRAY,
                    WHITE,
                    WHITE
                )

                stars >= 9200 -> formatStars(
                    "[$stars✭]",
                    DARK_GREEN,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    GREEN,
                    DARK_GREEN
                )

                stars >= 9100 -> formatStars("[$stars✭]", BLACK, RED, GOLD, GOLD, RED, RED, DARK_RED)
                stars >= 9000 -> formatStars(
                    "[$stars✭]",
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    DARK_PURPLE,
                    DARK_GRAY
                )

                stars >= 8900 -> formatStars("[$stars✭]", BLUE, AQUA, AQUA, AQUA, DARK_AQUA, DARK_AQUA, BLUE)
                stars >= 8800 -> formatStars("[$stars✭]", DARK_RED, DARK_RED, DARK_RED, RED, RED, WHITE, WHITE)
                stars >= 8700 -> formatStars("[$stars✭]", DARK_GRAY, GOLD, GOLD, GOLD, GOLD, GOLD, DARK_GRAY)
                stars >= 8600 -> formatStars(
                    "[$stars✭]",
                    LIGHT_PURPLE,
                    WHITE,
                    WHITE,
                    WHITE,
                    WHITE,
                    YELLOW,
                    LIGHT_PURPLE
                )

                stars >= 8500 -> formatStars("[$stars✭]", DARK_AQUA, GOLD, GOLD, GOLD, GOLD, YELLOW, DARK_AQUA)
                stars >= 8400 -> formatStars(
                    "[$stars✭]",
                    WHITE,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    GREEN,
                    GREEN,
                    WHITE
                )

                stars >= 8300 -> formatStars("[$stars✭]", DARK_GRAY, DARK_GRAY, DARK_RED, DARK_RED, RED, RED, DARK_GRAY)
                stars >= 8200 -> formatStars("[$stars✭]", WHITE, WHITE, WHITE, WHITE, WHITE, GREEN, WHITE)
                stars >= 8100 -> formatStars("[$stars✭]", DARK_GRAY, GRAY, WHITE, AQUA, DARK_AQUA, BLUE, DARK_BLUE)
                stars >= 8000 -> formatStars("[$stars✭]", DARK_GREEN, GREEN, GREEN, GREEN, RED, DARK_RED, DARK_GREEN)

                stars >= 7900 -> formatStars("[$stars✭]", GOLD, WHITE, DARK_GREEN, GOLD, DARK_GREEN, WHITE, GOLD)
                stars >= 7800 -> formatStars("[$stars✭]", DARK_GRAY, GRAY, WHITE, WHITE, WHITE, YELLOW, DARK_GRAY)
                stars >= 7700 -> formatStars("[$stars✭]", LIGHT_PURPLE, RED, RED, RED, RED, GOLD, LIGHT_PURPLE)
                stars >= 7600 -> formatStars("[$stars✭]", WHITE, WHITE, WHITE, GRAY, GRAY, RED, DARK_GRAY)
                stars >= 7500 -> formatStars("[$stars✭]", GOLD, GOLD, DARK_GREEN, DARK_GREEN, WHITE, WHITE, WHITE)
                stars >= 7400 -> formatStars(
                    "[$stars✭]",
                    DARK_GRAY,
                    DARK_GRAY,
                    DARK_GRAY,
                    DARK_GRAY,
                    DARK_GRAY,
                    LIGHT_PURPLE,
                    DARK_GRAY
                )

                stars >= 7300 -> formatStars(
                    "[$stars✭]",
                    DARK_GREEN,
                    DARK_AQUA,
                    DARK_AQUA,
                    AQUA,
                    AQUA,
                    GREEN,
                    DARK_GREEN
                )

                stars >= 7200 -> formatStars("[$stars✭]", DARK_GREEN, GREEN, WHITE, DARK_GREEN, GREEN, WHITE, DARK_GRAY)
                stars >= 7100 -> formatStars("[$stars✭]", DARK_RED, RED, GOLD, YELLOW, RED, GOLD, YELLOW)
                stars >= 7000 -> formatStars("[$stars✭]", DARK_AQUA, AQUA, AQUA, AQUA, AQUA, WHITE, DARK_AQUA)

                stars >= 6900 -> formatStars("[$stars✭]", GREEN, GREEN, GREEN, GREEN, DARK_GREEN, DARK_GREEN, DARK_GRAY)
                stars >= 6800 -> formatStars("[$stars✭]", BLACK, GOLD, GOLD, YELLOW, YELLOW, WHITE, WHITE)
                stars >= 6700 -> formatStars(
                    "[$stars✭]",
                    DARK_PURPLE,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    WHITE,
                    DARK_PURPLE
                )

                stars >= 6600 -> formatStars(
                    "[$stars✭]",
                    BLUE,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    AQUA,
                    BLUE
                )

                stars >= 6500 -> formatStars("[$stars✭]", DARK_AQUA, DARK_AQUA, GREEN, GREEN, WHITE, GREEN, DARK_AQUA)
                stars >= 6400 -> formatStars("[$stars✭]", AQUA, AQUA, RED, RED, RED, GREEN, GREEN)
                stars >= 6300 -> formatStars("[$stars✭]", GREEN, YELLOW, YELLOW, YELLOW, YELLOW, GREEN, DARK_GREEN)
                stars >= 6200 -> formatStars("[$stars✭]", YELLOW, WHITE, YELLOW, GOLD, GOLD, WHITE, YELLOW)
                stars >= 6100 -> formatStars("[$stars✭]", GOLD, YELLOW, WHITE, WHITE, WHITE, AQUA, DARK_AQUA)
                stars >= 6000 -> formatStars("[$stars✭]", RED, WHITE, WHITE, WHITE, WHITE, RED, WHITE)

                stars >= 5900 -> formatStars("[$stars✭]", GRAY, BLACK, DARK_GRAY, GRAY, WHITE, WHITE, GRAY)
                stars >= 5800 -> formatStars("[$stars✭]", DARK_PURPLE, RED, GOLD, WHITE, AQUA, DARK_AQUA, BLUE)
                stars >= 5700 -> formatStars(
                    "[$stars✭]",
                    DARK_RED,
                    GOLD,
                    DARK_GREEN,
                    DARK_AQUA,
                    BLUE,
                    DARK_PURPLE,
                    DARK_GRAY
                )

                stars >= 5600 -> formatStars("[$stars✭]", DARK_RED, RED, YELLOW, WHITE, YELLOW, RED, DARK_RED)
                stars >= 5500 -> formatStars(
                    "[$stars✭]",
                    DARK_GREEN,
                    GREEN,
                    YELLOW,
                    WHITE,
                    AQUA,
                    LIGHT_PURPLE,
                    DARK_PURPLE
                )

                stars >= 5400 -> formatStars(
                    "[$stars✭]",
                    DARK_AQUA,
                    GREEN,
                    DARK_GREEN,
                    DARK_GRAY,
                    DARK_GREEN,
                    GREEN,
                    DARK_AQUA
                )

                stars >= 5300 -> formatStars(
                    "[$stars✭]",
                    DARK_PURPLE,
                    LIGHT_PURPLE,
                    YELLOW,
                    WHITE,
                    YELLOW,
                    LIGHT_PURPLE,
                    DARK_PURPLE
                )

                stars >= 5200 -> formatStars("[$stars✭]", DARK_BLUE, BLUE, DARK_AQUA, AQUA, WHITE, YELLOW, DARK_BLUE)
                stars >= 5100 -> formatStars("[$stars✭]", DARK_RED, RED, RED, GOLD, YELLOW, WHITE, DARK_RED)
                stars >= 5000 -> formatStars("[$stars✭]", DARK_RED, DARK_RED, DARK_PURPLE, BLUE, BLUE, DARK_BLUE, BLACK)

                stars >= 4900 -> formatStars("[$stars✭]", DARK_GREEN, GREEN, WHITE, WHITE, WHITE, GREEN, DARK_GREEN)
                stars >= 4800 -> formatStars("[$stars✭]", DARK_PURPLE, DARK_PURPLE, RED, GOLD, GOLD, AQUA, DARK_AQUA)
                stars >= 4700 -> formatStars("[$stars✭]", WHITE, DARK_RED, RED, RED, BLUE, DARK_BLUE, BLUE)
                stars >= 4600 -> formatStars(
                    "[$stars✭]",
                    DARK_AQUA,
                    AQUA,
                    YELLOW,
                    GOLD,
                    GOLD,
                    LIGHT_PURPLE,
                    DARK_PURPLE
                )

                stars >= 4500 -> formatStars("[$stars✭]", WHITE, WHITE, AQUA, AQUA, DARK_AQUA, DARK_AQUA, DARK_AQUA)
                stars >= 4400 -> formatStars(
                    "[$stars✭]",
                    DARK_GREEN,
                    DARK_GREEN,
                    GREEN,
                    YELLOW,
                    GOLD,
                    DARK_PURPLE,
                    LIGHT_PURPLE
                )

                stars >= 4300 -> formatStars(
                    "[$stars✭]",
                    BLACK,
                    DARK_PURPLE,
                    DARK_GRAY,
                    DARK_GRAY,
                    DARK_PURPLE,
                    DARK_PURPLE,
                    BLACK
                )

                stars >= 4200 -> formatStars("[$stars✭]", DARK_BLUE, BLUE, DARK_AQUA, AQUA, WHITE, GRAY, GRAY)
                stars >= 4100 -> formatStars(
                    "[$stars✭]",
                    YELLOW,
                    YELLOW,
                    GOLD,
                    RED,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    DARK_PURPLE
                )

                stars >= 4000 -> formatStars("[$stars✭]", DARK_PURPLE, DARK_PURPLE, RED, RED, GOLD, GOLD, YELLOW)

                stars >= 3900 -> formatStars("[$stars✥]", RED, RED, GREEN, GREEN, DARK_AQUA, BLUE, BLUE)
                stars >= 3800 -> formatStars(
                    "[$stars✥]",
                    DARK_BLUE,
                    DARK_BLUE,
                    BLUE,
                    DARK_PURPLE,
                    DARK_PURPLE,
                    LIGHT_PURPLE,
                    DARK_BLUE
                )

                stars >= 3700 -> formatStars("[$stars✥]", DARK_RED, DARK_RED, RED, RED, AQUA, DARK_AQUA, DARK_AQUA)
                stars >= 3600 -> formatStars("[$stars✥]", GREEN, GREEN, GREEN, AQUA, BLUE, BLUE, DARK_BLUE)
                stars >= 3500 -> formatStars("[$stars✥]", RED, RED, DARK_RED, DARK_RED, DARK_GREEN, GREEN, GREEN)
                stars >= 3400 -> formatStars(
                    "[$stars✥]",
                    DARK_GREEN,
                    GREEN,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    DARK_PURPLE,
                    DARK_PURPLE,
                    DARK_GREEN
                )

                stars >= 3300 -> formatStars("[$stars✥]", BLUE, BLUE, BLUE, LIGHT_PURPLE, RED, RED, DARK_RED)
                stars >= 3200 -> formatStars("[$stars✥]", RED, DARK_RED, GRAY, GRAY, DARK_RED, RED, RED)
                stars >= 3100 -> formatStars("[$stars✥]", BLUE, BLUE, DARK_AQUA, DARK_AQUA, GOLD, GOLD, YELLOW)
                stars >= 3000 -> formatStars("[$stars✥]", YELLOW, YELLOW, GOLD, GOLD, RED, RED, DARK_RED)

                stars >= 2900 -> formatStars("[$stars⚝]", AQUA, AQUA, DARK_AQUA, DARK_AQUA, BLUE, BLUE, DARK_BLUE)
                stars >= 2800 -> formatStars("[$stars⚝]", GREEN, GREEN, DARK_GREEN, DARK_GREEN, GOLD, GOLD, YELLOW)
                stars >= 2700 -> formatStars("[$stars⚝]", YELLOW, YELLOW, WHITE, WHITE, DARK_GRAY, DARK_GRAY, DARK_GRAY)
                stars >= 2600 -> formatStars(
                    "[$stars⚝]",
                    DARK_RED,
                    DARK_RED,
                    RED,
                    RED,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    DARK_PURPLE
                )

                stars >= 2500 -> formatStars(
                    "[$stars⚝]",
                    WHITE,
                    WHITE,
                    GREEN,
                    GREEN,
                    DARK_GREEN,
                    DARK_GREEN,
                    DARK_GREEN
                )

                stars >= 2400 -> formatStars("[$stars⚝]", AQUA, AQUA, WHITE, WHITE, GRAY, GRAY, DARK_GRAY)
                stars >= 2300 -> formatStars(
                    "[$stars⚝]",
                    DARK_PURPLE,
                    DARK_PURPLE,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    GOLD,
                    YELLOW,
                    YELLOW
                )

                stars >= 2200 -> formatStars("[$stars⚝]", GOLD, GOLD, WHITE, WHITE, AQUA, DARK_AQUA, DARK_AQUA)
                stars >= 2100 -> formatStars("[$stars⚝]", WHITE, WHITE, YELLOW, YELLOW, GOLD, GOLD, GOLD)
                stars >= 2000 -> formatStars("[$stars⚝]", DARK_GRAY, GRAY, WHITE, WHITE, GRAY, GRAY, DARK_GRAY)

                stars >= 1900 -> formatStars(
                    "[$stars✪]",
                    GRAY,
                    DARK_PURPLE,
                    DARK_PURPLE,
                    DARK_PURPLE,
                    DARK_PURPLE,
                    DARK_GRAY,
                    GRAY
                )

                stars >= 1800 -> formatStars("[$stars✪]", GRAY, BLUE, BLUE, BLUE, BLUE, DARK_BLUE, GRAY)
                stars >= 1700 -> formatStars(
                    "[$stars✪]",
                    GRAY,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    DARK_PURPLE,
                    GRAY
                )

                stars >= 1600 -> formatStars("[$stars✪]", GRAY, RED, RED, RED, RED, DARK_RED, GRAY)
                stars >= 1500 -> formatStars("[$stars✪]", GRAY, DARK_AQUA, DARK_AQUA, DARK_AQUA, DARK_AQUA, BLUE, GRAY)
                stars >= 1400 -> formatStars("[$stars✪]", GRAY, GREEN, GREEN, GREEN, GREEN, DARK_GREEN, GRAY)
                stars >= 1300 -> formatStars("[$stars✪]", GRAY, AQUA, AQUA, AQUA, AQUA, DARK_AQUA, GRAY)
                stars >= 1200 -> formatStars("[$stars✪]", GRAY, YELLOW, YELLOW, YELLOW, YELLOW, GOLD, GRAY)
                stars >= 1100 -> formatStars("[$stars✪]", GRAY, WHITE, WHITE, WHITE, WHITE, GRAY, GRAY)
                stars >= 1000 -> formatStars("[$stars✪]", RED, GOLD, YELLOW, GREEN, AQUA, LIGHT_PURPLE, DARK_PURPLE)

                stars >= 900 -> formatStars("[$stars✫]", DARK_PURPLE)
                stars >= 800 -> formatStars("[$stars✫]", BLUE)
                stars >= 700 -> formatStars("[$stars✫]", LIGHT_PURPLE)
                stars >= 600 -> formatStars("[$stars✫]", DARK_RED)
                stars >= 500 -> formatStars("[$stars✫]", DARK_AQUA)
                stars >= 400 -> formatStars("[$stars✫]", DARK_GREEN)
                stars >= 300 -> formatStars("[$stars✫]", AQUA)
                stars >= 200 -> formatStars("[$stars✫]", GOLD)
                stars >= 100 -> formatStars("[$stars✫]", WHITE)

                else -> formatStars("[$stars✫]", GRAY)
            }
        }
    }

    private fun getSkywarsStars(uuid: String): CompletableFuture<Component?> {
        return getPlayerData(uuid).thenApply { player ->
            val exp =
                player?.getAsJsonObject("stats")?.getAsJsonObject("SkyWars")?.get("skywars_experience")?.asLong ?: 0

            val stars = when {
                exp >= 31800 -> 19 + (exp - 26800) / 5000
                exp >= 26800 -> 19
                exp >= 22300 -> 18
                exp >= 18300 -> 17
                exp >= 14800 -> 16
                exp >= 11800 -> 15
                exp >= 9300 -> 14
                exp >= 7300 -> 13
                exp >= 5550 -> 12
                exp >= 4000 -> 11
                exp >= 2750 -> 10
                exp >= 1750 -> 9
                exp >= 1000 -> 8
                exp >= 500 -> 7
                exp >= 250 -> 6
                exp >= 125 -> 5
                exp >= 75 -> 4
                exp >= 35 -> 3
                exp >= 10 -> 2
                else -> 1
            }

            when {
                stars >= 500 -> formatStarsObfuscated("[$stars✯]", AQUA, LIGHT_PURPLE, RED, GOLD, YELLOW, GREEN)
                stars >= 490 -> formatStars("[$stars✯]", BLUE, AQUA, WHITE, WHITE, RED, DARK_RED)
                stars >= 480 -> formatStars("[$stars✯]", DARK_BLUE, DARK_BLUE, BLUE, DARK_AQUA, AQUA, WHITE)
                stars >= 470 -> formatStars("[$stars✯]", BLACK, DARK_GRAY, GRAY, WHITE, GRAY, DARK_GRAY)
                stars >= 460 -> formatStars("[$stars✯]", BLUE, AQUA, DARK_AQUA, LIGHT_PURPLE, DARK_RED, DARK_RED)
                stars >= 450 -> formatStars("[$stars✯]", DARK_RED, DARK_RED, RED, GOLD, YELLOW, WHITE)
                stars >= 440 -> formatStars("[$stars✯]", GREEN, DARK_GREEN, GREEN, YELLOW, WHITE, WHITE)
                stars >= 430 -> formatStars("[$stars✯]", GOLD, GOLD, WHITE, WHITE, AQUA, DARK_AQUA)
                stars >= 420 -> formatStars("[$stars✯]", BLACK, DARK_PURPLE, GRAY, GRAY, DARK_PURPLE, BLACK)
                stars >= 410 -> formatStars("[$stars✯]", DARK_AQUA, AQUA, AQUA, AQUA, AQUA, DARK_AQUA)
                stars >= 400 -> formatStarsObfuscated("[$stars✯]", GREEN, AQUA, LIGHT_PURPLE, RED, GOLD, YELLOW)
                stars >= 390 -> formatStars("[$stars✯]", DARK_GREEN, GREEN, GREEN, GREEN, GREEN, DARK_GREEN)
                stars >= 380 -> formatStars("[$stars✯]", RED, WHITE, RED, RED, WHITE, RED)
                stars >= 370 -> formatStars("[$stars✯]", YELLOW, YELLOW, WHITE, WHITE, DARK_GRAY, DARK_GRAY)
                stars >= 360 -> formatStars("[$stars✯]", DARK_BLUE, DARK_AQUA, AQUA, WHITE, YELLOW, YELLOW)
                stars >= 350 -> formatStars("[$stars✯]", WHITE, WHITE, YELLOW, YELLOW, GOLD, GOLD)
                stars >= 340 -> formatStars("[$stars✯]", AQUA, GREEN, AQUA, LIGHT_PURPLE, GREEN, GREEN)
                stars >= 330 -> formatStars("[$stars✯]", YELLOW, RED, RED, RED, RED, YELLOW)
                stars >= 320 -> formatStars("[$stars✯]", LIGHT_PURPLE, GREEN, GREEN, GREEN, GREEN, LIGHT_PURPLE)
                stars >= 310 -> formatStars("[$stars✯]", DARK_GRAY, GRAY, GRAY, GRAY, GRAY, DARK_GRAY)
                stars >= 300 -> formatStarsObfuscated("[$stars✯]", YELLOW, GREEN, AQUA, LIGHT_PURPLE, RED, GOLD)
                stars >= 290 -> formatStars("[$stars✯]", BLUE, AQUA, AQUA, AQUA, AQUA, BLUE)
                stars >= 280 -> formatStars("[$stars✯]", GREEN, DARK_GREEN, GREEN, YELLOW, GREEN, DARK_GREEN)
                stars >= 270 -> formatStars(
                    "[$stars✯]",
                    DARK_BLUE,
                    DARK_AQUA,
                    DARK_AQUA,
                    DARK_AQUA,
                    DARK_AQUA,
                    DARK_BLUE
                )

                stars >= 260 -> formatStars("[$stars✯]", BLACK, YELLOW, GOLD, GOLD, YELLOW, BLACK)
                stars >= 250 -> formatStars("[$stars✯]", RED, GOLD, YELLOW, YELLOW, GOLD, RED)
                stars >= 240 -> formatStars("[$stars✯]", BLACK)
                stars >= 230 -> formatStars("[$stars✯]", LIGHT_PURPLE, AQUA, AQUA, AQUA, AQUA, LIGHT_PURPLE)
                stars >= 220 -> formatStars("[$stars✯]", DARK_GRAY)
                stars >= 210 -> formatStars(
                    "[$stars✯]",
                    DARK_PURPLE,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    LIGHT_PURPLE,
                    DARK_PURPLE
                )

                stars >= 200 -> formatStarsObfuscated("[$stars✯]", GOLD, YELLOW, GREEN, LIGHT_PURPLE, AQUA, RED)
                stars >= 190 -> formatStars("[$stars✯]", DARK_RED, YELLOW, YELLOW, YELLOW, YELLOW, DARK_RED)
                stars >= 180 -> formatStars("[$stars✯]", DARK_AQUA)
                stars >= 170 -> formatStars("[$stars✯]", DARK_BLUE, BLUE, BLUE, BLUE, BLUE, DARK_BLUE)
                stars >= 160 -> formatStars("[$stars✯]", DARK_GREEN)
                stars >= 150 -> formatStars("[$stars✯]", GOLD, YELLOW, YELLOW, YELLOW, YELLOW, GOLD)
                stars >= 140 -> formatStars("[$stars✯]", DARK_RED)
                stars >= 130 -> formatStars("[$stars✯]", RED, WHITE, WHITE, WHITE, WHITE, RED)
                stars >= 120 -> formatStars("[$stars✯]", DARK_BLUE)
                stars >= 110 -> formatStars("[$stars✯]", DARK_RED, RED, RED, RED, RED, DARK_RED)
                stars >= 100 -> formatStarsObfuscated("[$stars✯]", RED, GOLD, YELLOW, GREEN, AQUA, LIGHT_PURPLE)
                stars >= 90 -> formatStars("[$stars✯]", GREEN)
                stars >= 80 -> formatStars("[$stars✯]", YELLOW)
                stars >= 70 -> formatStars("[$stars✯]", DARK_BLUE)
                stars >= 60 -> formatStars("[$stars✯]", DARK_PURPLE)
                stars >= 50 -> formatStars("[$stars✯]", LIGHT_PURPLE)
                stars >= 40 -> formatStars("[$stars✯]", RED)
                stars >= 30 -> formatStars("[$stars✯]", AQUA)
                stars >= 20 -> formatStars("[$stars✯]", GOLD)
                stars >= 10 -> formatStars("[$stars✯]", WHITE)
                else -> formatStars("[$stars✯]", GRAY)
            }
        }
    }

    private fun getDuelsDivision(uuid: String, duelsMode: DuelsMode): CompletableFuture<Component?> {
        return getPlayerData(uuid).thenApply { player ->
            fun wins(field: String): Int =
                player?.getAsJsonObject("stats")?.getAsJsonObject("Duels")?.get(field)?.asInt ?: 0

            fun division(duelsMode: DuelsMode, wins: Int): String {
                return when (duelsMode.modeType) {
                    DuelsModeType.SHORT -> when {
                        wins >= 100_000 -> "§cAscended " + ((wins - 100_000) / 10_000 + 1).toRoman()
                        wins >= 50_000 -> "§dDivine " + ((wins - 50_000) / 10_000 + 1).toRoman()
                        wins >= 25_000 -> "§9Celestial " + ((wins - 25_000) / 5_000 + 1).toRoman()
                        wins >= 10_000 -> "§5Godlike " + ((wins - 10_000) / 3_000 + 1).toRoman()
                        wins >= 5_000 -> "§cGrandmaster " + ((wins - 5_000) / 1_000 + 1).toRoman()
                        wins >= 2_000 -> "§4Legend " + ((wins - 2_000) / 600 + 1).toRoman()
                        wins >= 1_000 -> "§2Master " + ((wins - 1_000) / 200 + 1).toRoman()
                        wins >= 500 -> "§bDiamond " + ((wins - 500) / 100 + 1).toRoman()
                        wins >= 250 -> "§6Gold " + ((wins - 250) / 50 + 1).toRoman()
                        wins >= 100 -> "§fIron " + ((wins - 100) / 30 + 1).toRoman()
                        wins >= 50 -> "§7Rookie " + ((wins - 50) / 10 + 1).toRoman()
                        else -> "§8Unranked"
                    }

                    DuelsModeType.LONG -> when {
                        wins >= 50_000 -> "§cAscended " + ((wins - 50_000) / 5_000 + 1).toRoman()
                        wins >= 25_000 -> "§dDivine " + ((wins - 25_000) / 5_000 + 1).toRoman()
                        wins >= 12_500 -> "§9Celestial " + ((wins - 12_500) / 2_500 + 1).toRoman()
                        wins >= 5_000 -> "§5Godlike " + ((wins - 5_000) / 1_500 + 1).toRoman()
                        wins >= 2_500 -> "§cGrandmaster " + ((wins - 2_500) / 500 + 1).toRoman()
                        wins >= 1_000 -> "§4Legend " + ((wins - 1_000) / 300 + 1).toRoman()
                        wins >= 500 -> "§2Master " + ((wins - 500) / 100 + 1).toRoman()
                        wins >= 250 -> "§bDiamond " + ((wins - 250) / 50 + 1).toRoman()
                        wins >= 125 -> "§6Gold " + ((wins - 125) / 25 + 1).toRoman()
                        wins >= 50 -> "§fIron " + ((wins - 50) / 15 + 1).toRoman()
                        wins >= 25 -> "§7Rookie " + ((wins - 25) / 5 + 1).toRoman()
                        else -> "§8Unranked"
                    }

                    else -> when {
                        wins >= 200_000 -> "§cAscended " + ((wins - 200_000) / 20_000 + 1).toRoman()
                        wins >= 100_000 -> "§dDivine " + ((wins - 100_000) / 20_000 + 1).toRoman()
                        wins >= 50_000 -> "§9Celestial " + ((wins - 50_000) / 10_000 + 1).toRoman()
                        wins >= 20_000 -> "§5Godlike " + ((wins - 20_000) / 6_000 + 1).toRoman()
                        wins >= 10_000 -> "§cGrandmaster " + ((wins - 10_000) / 2_000 + 1).toRoman()
                        wins >= 4_000 -> "§4Legend " + ((wins - 4_000) / 1_200 + 1).toRoman()
                        wins >= 2_000 -> "§2Master " + ((wins - 2_000) / 400 + 1).toRoman()
                        wins >= 1_000 -> "§bDiamond " + ((wins - 1_000) / 200 + 1).toRoman()
                        wins >= 500 -> "§6Gold " + ((wins - 500) / 100 + 1).toRoman()
                        wins >= 200 -> "§fIron " + ((wins - 200) / 60 + 1).toRoman()
                        wins >= 100 -> "§7Rookie " + ((wins - 100) / 20 + 1).toRoman()
                        else -> "§8Unranked"
                    }
                }
            }

            val divisionText = division(
                duelsMode, when (duelsMode) {
                    DuelsMode.SKYWARS -> wins("sw_duel_wins") + wins("sw_doubles_wins")
                    DuelsMode.THE_BRIDGE -> wins("bridge_duel_wins") + wins("bridge_doubles_wins") + wins("bridge_threes_wins") + wins(
                        "bridge_four_wins"
                    )
                    DuelsMode.BEDWARS -> wins("bedwars_two_one_duels_wins") + wins("bedwars_two_one_duels_rush_wins")
                    DuelsMode.CLASSIC -> wins("classic_duel_wins") + wins("classic_doubles_wins")
                    DuelsMode.UHC -> wins("uhc_duel_wins") + wins("uhc_doubles_wins") + wins("uhc_threes_wins") + wins("uhc_four_wins")
                    DuelsMode.SUMO -> wins("sumo_duel_wins")
                    DuelsMode.BOW -> wins("bow_duel_wins")
                    DuelsMode.MEGA_WALLS -> wins("mw_duel_wins")
                    DuelsMode.PARKOUR -> wins("parkour_eight_wins")
                    DuelsMode.QUAKECRAFT -> wins("quake_duel_wins")
                    DuelsMode.SPLEEF -> wins("spleef_duel_wins") + wins("bowspleef_duel_wins")
                    DuelsMode.OP -> wins("op_duel_wins") + wins("op_doubles_wins")
                    DuelsMode.BLITZ -> wins("blitz_duel_wins")
                    DuelsMode.COMBO -> wins("combo_duel_wins")
                    DuelsMode.BOXING -> wins("boxing_duel_wins")
                    DuelsMode.NO_DEBUFF -> wins("potion_duel_wins")
                    else -> wins("wins")
                }
            )

            //? if 1.8.9 {
            ChatComponentText(
                //?} else {
                /*Component.literal(
                    *///?}
                divisionText
            )
        }
    }

    private fun formatStars(text: String, vararg colors: ChatFormatting): Component {
        val result =
            //? if 1.8.9 {
            ChatComponentText("")
        //?} else {
        /*Component.empty()
    *///?}
        text.forEachIndexed { i, char ->
            val color = if (i < colors.size) colors[i] else colors.last()
            //? if 1.8.9 {
            result.appendSibling(ChatComponentText(char.toString()).setChatStyle(ChatStyle().setColor(color)))
            //?} else {
            /*result.append(Component.literal(char.toString()).withStyle(color))
            *///?}
        }
        return result
    }

    private fun formatStarsObfuscated(text: String, vararg colors: ChatFormatting): Component {
        val result =
            //? if 1.8.9 {
            ChatComponentText("")
        //?} else {
        /*Component.empty()
    *///?}
        text.forEachIndexed { i, char ->
            val color = if (i < colors.size) colors[i] else colors.last()

            if (i == 0 || i == text.length - 1)
            //? if 1.8.9 {
                result.appendSibling(
                    ChatComponentText(char.toString()).setChatStyle(
                        ChatStyle().setColor(color).setObfuscated(true)
                    )
                )
            //?} else {
            /*result.append(Component.literal(char.toString()).withStyle(OBFUSCATED, color))
        *///?}
            else
            //? if 1.8.9 {
                result.appendSibling(ChatComponentText(char.toString()).setChatStyle(ChatStyle().setColor(color)))
            //?} else {
            /*result.append(Component.literal(char.toString()).withStyle(color))
        *///?}
        }
        return result
    }
}