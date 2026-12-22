package us.zhixing.ai.server

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.searchmob.engine.EngineRegistry
import org.searchmob.engine.SearchQuery
import org.searchmob.engine.adapters.DuckDuckGoAdapter
import org.searchmob.engine.adapters.MarginaliaAdapter
import org.searchmob.engine.adapters.MojeekAdapter
import org.searchmob.engine.adapters.MwmblAdapter
import org.searchmob.engine.adapters.WikipediaAdapter
import org.searchmob.engine.aggregate.Aggregator
import org.searchmob.engine.http.HttpClientFactory
import java.net.URI

/**
 * In-process bridge between Chaquopy/Python and the SearchMob metasearch core.
 *
 * The existing ServerForegroundService owns this runtime. No companion app, secondary foreground
 * service, loopback socket, or extra notification is created.
 */
object LocalSearchBridge {
    private const val MAX_QUERY_LENGTH = 512
    private const val MAX_RESULTS = 8
    private const val SEARCH_TIMEOUT_MS = 20_000L
    private const val UPSTREAM_REVISION = "e9ee5a414f4781a0b95b153bb3347bed1d9ba5a2"

    private val lock = Any()

    private data class Runtime(
        val client: OkHttpClient,
        val registry: EngineRegistry,
        val aggregator: Aggregator,
    )

    @Volatile
    private var runtime: Runtime? = null

    private val engineNames =
        listOf("DuckDuckGo", "Mojeek", "Marginalia", "Mwmbl", "Wikipedia")

    /** Start the engine runtime once; safe to call again after Android service recreation. */
    @JvmStatic
    fun start(): String =
        synchronized(lock) {
            if (runtime == null) {
                val client =
                    HttpClientFactory.create(
                        connectTimeoutMs = 5_000,
                        readTimeoutMs = 5_000,
                        callTimeoutMs = 10_000,
                    )
                val adapters =
                    listOf(
                        DuckDuckGoAdapter(),
                        MojeekAdapter(),
                        MarginaliaAdapter(),
                        MwmblAdapter(),
                        WikipediaAdapter(),
                    )
                runtime =
                    Runtime(
                        client = client,
                        registry = EngineRegistry(adapters = adapters, timeoutMs = 6_000),
                        aggregator = Aggregator(maxConcurrent = 3),
                    )
            }
            healthJson()
        }

    /** Stop the engine and release OkHttp resources when the owning foreground service stops. */
    @JvmStatic
    fun stop() {
        synchronized(lock) {
            val previous = runtime
            runtime = null
            previous?.client?.let { client ->
                runCatching { client.dispatcher.executorService.shutdown() }
                runCatching { client.connectionPool.evictAll() }
            }
        }
    }

    /** Stable health payload consumed by the Python admin API. */
    @JvmStatic
    fun healthJson(): String {
        val ready = runtime != null
        return buildJsonObject {
            put("available", ready)
            put("execution", "in_process_android_service")
            put("engine", "SearchMob metasearch core")
            put("upstream_revision", UPSTREAM_REVISION)
            put("engines", JsonArray(engineNames.map(::JsonPrimitive)))
            put(
                "detail",
                if (ready) {
                    "知行内置搜索引擎运行正常（SearchMob 核心，5 个免 Key 搜索源）。"
                } else {
                    "知行内置搜索引擎未启动；请先启动知行 AI 服务端。"
                },
            )
        }.toString()
    }

    /** Execute one bounded metasearch request and return the JSON shape expected by Python. */
    @JvmStatic
    fun searchJson(rawQuery: String): String {
        val query = rawQuery.trim().replace(Regex("\\s+"), " ").take(MAX_QUERY_LENGTH)
        require(query.isNotBlank()) { "本地搜索关键词不能为空。" }

        val current =
            runtime ?: throw IllegalStateException(
                "知行内置搜索引擎未启动；请先启动知行 AI 服务端。本次不会回退到 DeepSeek 云端搜索。",
            )

        val aggregated =
            runBlocking {
                withTimeout(SEARCH_TIMEOUT_MS) {
                    current.aggregator.aggregate(
                        SearchQuery(terms = query),
                        current.registry.activeEngines(current.client),
                    )
                }
            }

        val results =
            buildJsonArray {
                aggregated.results.asSequence().take(MAX_RESULTS).forEach { item ->
                    if (!isSafeResultUrl(item.url)) return@forEach
                    add(
                        buildJsonObject {
                            put("title", item.title.take(240))
                            put("url", item.url)
                            put("snippet", item.snippet.take(1_200))
                            put("engine", item.engines.joinToString(",").take(80))
                        },
                    )
                }
            }
        val engineStatus =
            buildJsonArray {
                aggregated.engineStatus.forEach { status ->
                    add(
                        buildJsonObject {
                            put("name", status.name)
                            put("status", status.status.name.lowercase())
                            put("count", status.count)
                        },
                    )
                }
            }

        return buildJsonObject {
            put("query", query)
            put("results", results)
            put("engine_status", engineStatus)
        }.toString()
    }

    private fun isSafeResultUrl(value: String): Boolean =
        runCatching {
            val uri = URI(value)
            (uri.scheme.equals("http", ignoreCase = true) ||
                uri.scheme.equals("https", ignoreCase = true)) &&
                !uri.host.isNullOrBlank() &&
                uri.userInfo == null
        }.getOrDefault(false)
}
