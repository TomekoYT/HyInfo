package tomeko.hyinfo.stats

import com.google.gson.JsonParser
import tomeko.hyinfo.utils.Constants
import java.net.HttpURLConnection
import java.net.URI
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

object MojangFetcher {
    private const val ENDPOINT = "https://api.mojang.com/users/profiles/minecraft/"
    private const val RETRY_DELAY_MS = 60_000L

    private val validName = Regex("[A-Za-z0-9_]{1,16}")
    private val dashlessUuid = Regex("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})")

    private class Entry(val uuid: UUID?, val expiresAt: Long = Long.MAX_VALUE)

    private val cache = ConcurrentHashMap<String, Entry>()
    private val pending = ConcurrentHashMap.newKeySet<String>()
    private val executor = Executors.newSingleThreadExecutor { task ->
        Thread(task, "${Constants.MOD_NAME}-Mojang").apply { isDaemon = true }
    }

    @Volatile
    private var pausedUntil = 0L

    fun getUuid(name: String): UUID? {
        if (!validName.matches(name)) return null

        val key = name.lowercase()
        val now = System.currentTimeMillis()

        cache[key]?.let { if (now < it.expiresAt) return it.uuid }

        if (now >= pausedUntil && pending.add(key)) {
            executor.execute { fetch(key) }
        }
        return null
    }

    private fun fetch(name: String) {
        try {
            if (System.currentTimeMillis() < pausedUntil) return

            val connection = URI.create(ENDPOINT + name).toURL().openConnection() as HttpURLConnection
            connection.connectTimeout = 5000
            connection.readTimeout = 5000

            when (connection.responseCode) {
                200 -> {
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    val id = JsonParser().parse(body).asJsonObject.get("id").asString
                    cache[name] = Entry(UUID.fromString(id.replaceFirst(dashlessUuid, "$1-$2-$3-$4-$5")))
                }
                204, 404 -> cache[name] = Entry(null)
                429 -> pausedUntil = System.currentTimeMillis() + RETRY_DELAY_MS
                else -> retryLater(name)
            }
        } catch (_: Exception) {
            retryLater(name)
        } finally {
            pending.remove(name)
        }
    }

    private fun retryLater(name: String) {
        cache[name] = Entry(null, System.currentTimeMillis() + RETRY_DELAY_MS)
    }
}