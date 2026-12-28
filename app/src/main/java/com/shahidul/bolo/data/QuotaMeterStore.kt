package com.shahidul.bolo.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId

data class QuotaBucket(
    val ptDate: String,
    val keyId: String,
    val keyLabel: String,
    val modelId: String,
    val stage: Int,
    val requestCount: Int,
    val lastErrorCode: Int?,
)

data class DailyQuotaSnapshot(
    val ptDate: String,
    val buckets: List<QuotaBucket> = emptyList(),
) {
    val stage1Total: Int get() = buckets.filter { it.stage == 1 }.sumOf { it.requestCount }
    val stage2Total: Int get() = buckets.filter { it.stage == 2 }.sumOf { it.requestCount }
    val totalRequests: Int get() = stage1Total + stage2Total
}

/**
 * Local daily API request counter aligned to midnight America/Los_Angeles (Pacific Time),
 * matching Google AI Studio free-tier RPD reset schedule (Contract §2.2).
 */
class QuotaMeterStore(
    context: Context,
    private val clockProvider: () -> Instant = { Instant.now() },
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _snapshot = MutableStateFlow(loadToday())
    val snapshot: StateFlow<DailyQuotaSnapshot> = _snapshot.asStateFlow()

    @Synchronized
    fun recordAttempt(
        keyId: String,
        keyLabel: String,
        modelId: String,
        stage: Int,
        httpStatus: Int?,
    ) {
        val today = currentPtDate(clockProvider())
        val existing = loadBucketsForDate(today).toMutableList()
        val idx = existing.indexOfFirst {
            it.keyId == keyId && it.modelId == modelId && it.stage == stage
        }
        val errCode = httpStatus?.takeIf { it >= 400 }
        if (idx >= 0) {
            val prev = existing[idx]
            existing[idx] = prev.copy(
                keyLabel = keyLabel,
                requestCount = prev.requestCount + 1,
                lastErrorCode = errCode ?: prev.lastErrorCode,
            )
        } else {
            existing.add(
                QuotaBucket(
                    ptDate = today,
                    keyId = keyId,
                    keyLabel = keyLabel,
                    modelId = modelId,
                    stage = stage,
                    requestCount = 1,
                    lastErrorCode = errCode,
                )
            )
        }
        save(today, existing)
        _snapshot.value = DailyQuotaSnapshot(ptDate = today, buckets = existing)
    }

    @Synchronized
    fun refreshDay() {
        _snapshot.value = loadToday()
    }

    private fun loadToday(): DailyQuotaSnapshot {
        val today = currentPtDate(clockProvider())
        return DailyQuotaSnapshot(ptDate = today, buckets = loadBucketsForDate(today))
    }

    private fun loadBucketsForDate(ptDate: String): List<QuotaBucket> {
        val storedDate = prefs.getString(KEY_PT_DATE, null)
        if (storedDate != ptDate) return emptyList()
        val raw = prefs.getString(KEY_BUCKETS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        QuotaBucket(
                            ptDate = ptDate,
                            keyId = o.optString("keyId", ""),
                            keyLabel = o.optString("keyLabel", "Key"),
                            modelId = o.optString("modelId", ""),
                            stage = o.optInt("stage", 1),
                            requestCount = o.optInt("requestCount", 0),
                            lastErrorCode = if (o.isNull("lastErrorCode")) null else o.optInt("lastErrorCode"),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun save(ptDate: String, buckets: List<QuotaBucket>) {
        val arr = JSONArray()
        buckets.forEach { b ->
            arr.put(
                JSONObject()
                    .put("keyId", b.keyId)
                    .put("keyLabel", b.keyLabel)
                    .put("modelId", b.modelId)
                    .put("stage", b.stage)
                    .put("requestCount", b.requestCount)
                    .put("lastErrorCode", b.lastErrorCode ?: JSONObject.NULL)
            )
        }
        prefs.edit()
            .putString(KEY_PT_DATE, ptDate)
            .putString(KEY_BUCKETS_JSON, arr.toString())
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "bolo_quota_meter"
        private const val KEY_PT_DATE = "pt_date"
        private const val KEY_BUCKETS_JSON = "buckets_json"
        private val PACIFIC_ZONE: ZoneId = ZoneId.of("America/Los_Angeles")

        fun currentPtDate(instant: Instant = Instant.now()): String =
            instant.atZone(PACIFIC_ZONE).toLocalDate().toString()
    }
}
