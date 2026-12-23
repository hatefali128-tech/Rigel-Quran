package ir.fena.rigel_quran

import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Multi-threaded, self-healing audio downloader. */
object AudioEngine {
    private val pool = Executors.newFixedThreadPool(4)
    private val timer = Executors.newSingleThreadScheduledExecutor()
    private val locks = ConcurrentHashMap<String, Any>()
    private val queued = ConcurrentHashMap.newKeySet<String>()
    @Volatile private var plan: () -> List<Pair<String, File>> = { emptyList() }

    init { timer.scheduleWithFixedDelay({ tick() }, 10, 10, TimeUnit.SECONDS) }

    /** The plan is rebuilt from the current verse; failed files stay missing and are retried every 10 s. */
    fun follow(newPlan: () -> List<Pair<String, File>>) { plan = newPlan; timer.execute { tick() } }
    fun stop() { plan = { emptyList() } }

    private fun tick() {
        try {
            val items = plan().filter { it.second.length() == 0L }
            if (items.isEmpty()) return
            ServerSelector.ensureSelected()
            for ((path, dest) in items) if (queued.add(dest.path)) pool.execute {
                try {
                    // skip files that fell out of the window while waiting
                    if (plan().any { it.second == dest }) fetch(path, dest)
                } finally { queued.remove(dest.path) }
            }
        } catch (_: Exception) {}
    }

    fun fetch(path: String, dest: File): Boolean {
        synchronized(locks.getOrPut(dest.path) { Any() }) {
        if (dest.length() > 0L) return true
        for (server in ServerSelector.rankedServers()) {
            val tmp = File(dest.path + ".part")
            var c: HttpURLConnection? = null
            try {
                c = URL(server.baseUrl + path).openConnection() as HttpURLConnection
                c.connectTimeout = 8000; c.readTimeout = 15000
                c.setRequestProperty("User-Agent", "QuranTVApp")
                if (c.responseCode != 200) continue
                dest.parentFile?.mkdirs()
                val size = c.inputStream.use { i -> tmp.outputStream().use { i.copyTo(it) } }
                val expected = c.contentLength.toLong()
                if (size > 0 && (expected < 0 || size == expected) && tmp.renameTo(dest)) return true
            } catch (_: Exception) {
            } finally { c?.disconnect(); tmp.delete() }
        }
        return false
        }
    }
}
