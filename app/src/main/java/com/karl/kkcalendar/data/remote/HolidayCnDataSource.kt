package com.karl.kkcalendar.data.remote

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class HolidayCnYearDto(
    val year: Int,
    val days: List<HolidayCnDayDto> = emptyList()
)

@Serializable
data class HolidayCnDayDto(
    val name: String,
    val date: String,
    val isOffDay: Boolean
)

sealed interface HolidayFetchResult {
    data class Success(val data: HolidayCnYearDto) : HolidayFetchResult
    data object NotPublished : HolidayFetchResult
    data class Failure(val reason: String) : HolidayFetchResult
}

/**
 * 读取内置基准节假日 JSON 与远端开源 holiday-cn JSON（含国内 CDN 多线路容灾）。
 * 零第三方网络框架，仅使用系统 HttpURLConnection，体积极小。
 */
class HolidayCnDataSource(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val mirrorTemplates = listOf(
        "https://cdn.jsdelivr.net/gh/NateScarlet/holiday-cn@master/%d.json",
        "https://fastly.jsdelivr.net/gh/NateScarlet/holiday-cn@master/%d.json",
        "https://raw.githubusercontent.com/NateScarlet/holiday-cn/master/%d.json"
    )

    fun parseJson(raw: String): HolidayCnYearDto {
        return json.decodeFromString<HolidayCnYearDto>(raw)
    }

    suspend fun loadBundledYears(): List<HolidayCnYearDto> = withContext(Dispatchers.IO) {
        val files = runCatching { context.assets.list("holidays")?.toList().orEmpty() }
            .getOrDefault(emptyList())
            .filter { it.endsWith(".json") }
            .sorted()

        files.mapNotNull { fileName ->
            runCatching {
                context.assets.open("holidays/$fileName").bufferedReader().use { reader ->
                    parseJson(reader.readText())
                }
            }.getOrNull()
        }
    }

    suspend fun fetchYearFromRemote(year: Int): HolidayFetchResult = withContext(Dispatchers.IO) {
        var lastError = "网络不可用"
        var sawNotFound = false

        for (template in mirrorTemplates) {
            val urlStr = template.format(year)
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "kkCalendar/1.0")
                }
                val code = conn.responseCode
                when (code) {
                    HttpURLConnection.HTTP_OK -> {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        val parsed = parseJson(body)
                        if (parsed.days.isNotEmpty()) {
                            return@withContext HolidayFetchResult.Success(parsed)
                        }
                        lastError = "返回数据为空"
                    }
                    HttpURLConnection.HTTP_NOT_FOUND -> {
                        sawNotFound = true
                        // 若主 CDN 明确返回 404（例如次年国务院尚未公布），无需继续重试全部镜像
                        if (template.contains("cdn.jsdelivr.net")) {
                            return@withContext HolidayFetchResult.NotPublished
                        }
                    }
                    else -> {
                        lastError = "HTTP $code"
                    }
                }
            } catch (e: IOException) {
                lastError = e.message ?: "网络连接超时"
            } catch (e: Exception) {
                lastError = e.message ?: "数据解析失败"
            } finally {
                conn?.disconnect()
            }
        }

        if (sawNotFound) {
            HolidayFetchResult.NotPublished
        } else {
            HolidayFetchResult.Failure(lastError)
        }
    }
}
