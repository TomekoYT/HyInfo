package tomeko.hyinfo.stats

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import tomeko.hyinfo.config.HyInfoConfig
import tomeko.hyinfo.location.HypixelPackets
import tomeko.hyinfo.utils.Constants
import tomeko.hyinfo.utils.Debug
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadFactory
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.GZIPInputStream

object CheatersFetcher {
    enum class Status {
        PENDING,
        CHEATER,
        CLEAN
    }

    private enum class ApiType {
        CORAL,
        XADIA,
        WATCHER
    }

    private data class ApiEndpoint(
        val name: String,
        val type: ApiType,
        val baseUrl: String
    )

    private class HttpStatusException(val code: Int, val retryAfterSeconds: Long?) : Exception("HTTP $code")

    private data class CachedVerdict(
        val fetchedAt: Long,
        val ttl: Long,
        val cheater: Boolean
    )

    private val ENDPOINTS = listOf(
        ApiEndpoint("Coral", ApiType.CORAL, "https://api.urchin.gg/v3/player/tags?player="),
        ApiEndpoint("Xadia", ApiType.XADIA, "https://xadia.club/v1/players"),
        ApiEndpoint("Watcher", ApiType.WATCHER, "https://api.watchertag.com/api/v1/cubelify")
    )

    private val CORAL_CHEATER_TAGS = setOf("blatant_cheater", "closet_cheater", "confirmed_cheater")
    private val XADIA_CHEATER_TAGS = setOf("hacker")
    private val WATCHER_CHEATER_TAGS = setOf("blatant", "bc", "closet", "cc")

    private const val CONNECT_TIMEOUT_MS = 1500
    private const val READ_TIMEOUT_MS = 2500

    private const val HTTP_UNAUTHORIZED = 401
    private const val HTTP_FORBIDDEN = 403
    private const val HTTP_TOO_MANY_REQUESTS = 429

    private const val DEFAULT_COOLDOWN_SECONDS = 60L
    private const val WATCHER_MAX_COOLDOWN_SECONDS = 300L
    private val cooldowns = ConcurrentHashMap<String, Long>()

    private val consecutiveFailures = ConcurrentHashMap<String, AtomicInteger>()
    private const val MAX_CONSECUTIVE_FAILURES = 3
    private const val OUTAGE_COOLDOWN_MS = 30_000L

    private const val WATCHER_MAX_REQUESTS = 60
    private const val WATCHER_WINDOW_MS = 60_000L
    private val watcherRequestTimes = ArrayDeque<Long>()
    private var watcherRequestKey = ""

    private const val NETWORK_POOL_SIZE = 6
    private val networkThreadCounter = AtomicInteger(0)
    private val networkThreadFactory = ThreadFactory { runnable ->
        Thread(runnable, "${Constants.MOD_ID}-cheaters-fetch-${networkThreadCounter.incrementAndGet()}").apply {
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

    private val verdictCache = ConcurrentHashMap<String, CachedVerdict>()
    private val pendingRequests: ConcurrentHashMap.KeySetView<String, Boolean> = ConcurrentHashMap.newKeySet()

    private const val CACHE_TTL_MS = 900_000L
    private const val FAILURE_TTL_MS = 15_000L

    fun check(uuid: UUID): Status {
        if (!HypixelPackets.onHypixel) return Status.CLEAN
        if (!HyInfoConfig.showCheaterIndicatorInTablist && !HyInfoConfig.showCheaterIndicatorAboveNametag) return Status.CLEAN
        if (ENDPOINTS.all { apiKey(it.type).isEmpty() }) return Status.CLEAN

        val id = uuid.toString()
        val cached = verdictCache[id]
        if (cached == null || System.currentTimeMillis() - cached.fetchedAt >= cached.ttl) refresh(id)

        val verdict = cached ?: return Status.PENDING
        return if (verdict.cheater) Status.CHEATER else Status.CLEAN
    }

    private fun refresh(uuid: String) {
        if (!pendingRequests.add(uuid)) return

        networkExecutor.execute {
            var cheater: Boolean? = null
            try {
                cheater = fetchFromEndpoints(uuid)
            } finally {
                val now = System.currentTimeMillis()
                verdictCache.compute(uuid) { _, old ->
                    val result = cheater
                    if (result != null) CachedVerdict(now, CACHE_TTL_MS, result)
                    else CachedVerdict(now, FAILURE_TTL_MS, old?.cheater ?: false)
                }
                pendingRequests.remove(uuid)
            }
        }
    }

    private fun apiKey(type: ApiType): String =
        when (type) {
            ApiType.CORAL -> HyInfoConfig.urchinApiKey
            ApiType.XADIA -> HyInfoConfig.xadiaApiKey
            ApiType.WATCHER -> HyInfoConfig.watcherApiKey
        }.trim()

    private fun fetchFromEndpoints(uuid: String): Boolean? {
        for (endpoint in ENDPOINTS) {
            val key = apiKey(endpoint.type)
            if (key.isEmpty()) continue

            val providerKey = "${endpoint.name}:${key.hashCode()}"
            val playerKey = "$providerKey:$uuid"

            if (isCoolingDown(endpoint.name) || isCoolingDown(providerKey) || isCoolingDown(playerKey)) {
                Debug.log("Skipping ${endpoint.name} for $uuid (cooldown)")
                continue
            }

            if (endpoint.type == ApiType.WATCHER && !tryAcquireWatcher(key)) {
                Debug.log("Skipping ${endpoint.name} for $uuid (request limit)")
                continue
            }

            try {
                Debug.log("Checking $uuid for cheating with ${endpoint.name}")
                val cheater = requestEndpoint(endpoint, uuid, key)
                consecutiveFailures.remove(endpoint.name)
                Debug.log("${endpoint.name} API request succeeded for $uuid (cheater: $cheater)")
                return cheater
            } catch (e: HttpStatusException) {
                if (e.code >= 500) recordOutage(endpoint) else consecutiveFailures.remove(endpoint.name)

                Debug.log("${endpoint.name} API request failed for $uuid (HTTP ${e.code})")

                var seconds = e.retryAfterSeconds ?: DEFAULT_COOLDOWN_SECONDS
                if (endpoint.type == ApiType.WATCHER && e.code == HTTP_TOO_MANY_REQUESTS) {
                    seconds = seconds.coerceIn(DEFAULT_COOLDOWN_SECONDS, WATCHER_MAX_COOLDOWN_SECONDS)
                }
                val wholeProvider = e.code == HTTP_TOO_MANY_REQUESTS ||
                        e.code == HTTP_UNAUTHORIZED || e.code == HTTP_FORBIDDEN
                cooldowns[if (wholeProvider) providerKey else playerKey] = System.currentTimeMillis() + seconds * 1000L
            } catch (e: Exception) {
                if (e is IOException) recordOutage(endpoint)
                Debug.log("${endpoint.name} API request failed for $uuid: ${e::class.simpleName}")
            }
        }

        return null
    }

    private fun isCoolingDown(key: String): Boolean {
        val limitedUntil = cooldowns[key] ?: return false
        if (System.currentTimeMillis() < limitedUntil) return true
        cooldowns.remove(key, limitedUntil)
        return false
    }

    private fun recordOutage(endpoint: ApiEndpoint) {
        val failures = consecutiveFailures.computeIfAbsent(endpoint.name) { AtomicInteger() }
        if (failures.incrementAndGet() >= MAX_CONSECUTIVE_FAILURES) {
            cooldowns[endpoint.name] = System.currentTimeMillis() + OUTAGE_COOLDOWN_MS
            failures.set(0)
        }
    }

    @Synchronized
    private fun tryAcquireWatcher(key: String): Boolean {
        if (key != watcherRequestKey) {
            watcherRequestKey = key
            watcherRequestTimes.clear()
        }

        val now = System.currentTimeMillis()
        while (watcherRequestTimes.isNotEmpty() && now - watcherRequestTimes.first() >= WATCHER_WINDOW_MS) {
            watcherRequestTimes.removeFirst()
        }
        if (watcherRequestTimes.size >= WATCHER_MAX_REQUESTS) return false

        watcherRequestTimes.addLast(now)
        return true
    }

    private fun requestEndpoint(endpoint: ApiEndpoint, uuid: String, key: String): Boolean {
        val compactUuid = uuid.replace("-", "")
        val url = when (endpoint.type) {
            ApiType.CORAL -> endpoint.baseUrl + compactUuid
            ApiType.XADIA -> endpoint.baseUrl
            ApiType.WATCHER -> "${endpoint.baseUrl}?key=${URLEncoder.encode(key, "UTF-8")}&uuid=$uuid"
        }
        val connection = URI.create(url).toURL().openConnection() as HttpURLConnection

        connection.requestMethod = if (endpoint.type == ApiType.XADIA) "POST" else "GET"
        connection.connectTimeout = CONNECT_TIMEOUT_MS
        connection.readTimeout = READ_TIMEOUT_MS
        connection.instanceFollowRedirects = false
        connection.setRequestProperty("User-Agent", Constants.MOD_NAME)
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("Accept-Encoding", "gzip")
        if (endpoint.type != ApiType.WATCHER) connection.setRequestProperty("X-API-Key", key)

        if (endpoint.type == ApiType.XADIA) {
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            val body = """{"players":["$compactUuid"],"verified_only":false}"""
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }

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
        val json = parseJson(stream.bufferedReader().use { it.readText() })

        return when (endpoint.type) {
            ApiType.CORAL -> isCoralCheater(json)
            ApiType.XADIA -> isXadiaCheater(json)
            ApiType.WATCHER -> isWatcherCheater(json)
        }
    }

    private fun parseJson(body: String): JsonObject =
        //? if 1.8.9
        JsonParser().parse(body).asJsonObject
    //? else
    //JsonParser.parseString(body).asJsonObject

    private fun isCoralCheater(json: JsonObject): Boolean {
        val tags = json.getAsJsonArray("tags") ?: throw IOException("Missing tags")
        return tags.any { it.asJsonObject.get("tag_type").asString.lowercase(Locale.ROOT) in CORAL_CHEATER_TAGS }
    }

    private fun isXadiaCheater(json: JsonObject): Boolean {
        val results = json.getAsJsonArray("results")
        if (results == null || results.size() != 1) throw IOException("Missing results")

        val player = results.get(0).asJsonObject
        if (!player.get("found").asBoolean) return false

        val tags = player.getAsJsonArray("tags") ?: throw IOException("Missing tags")
        return tags.any { it.asJsonObject.get("type").asString in XADIA_CHEATER_TAGS }
    }

    private fun isWatcherCheater(json: JsonObject): Boolean {
        val error = json.get("error")
        if (error != null && !error.isJsonNull && error.asString != "false") throw IOException("Watcher error")

        val tags = json.getAsJsonArray("tags") ?: throw IOException("Missing tags")
        return tags.any { it.asJsonObject.get("text").asString.trim().lowercase(Locale.ROOT) in WATCHER_CHEATER_TAGS }
    }
}