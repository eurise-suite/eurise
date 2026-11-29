package eu.eurise.feature.launcher.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import eu.eurise.core.designsystem.theme.EuriseTheme
import eu.eurise.feature.launcher.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** I dati di salute di oggi: battiti più recenti, passi, sonno della notte e calorie. */
data class HealthToday(
    val heartRate: Long?,
    val steps: Long?,
    val sleep: Duration?,
    val kcal: Double?,
    val updatedAt: Instant?,
    /** Battito più basso e più alto di oggi. */
    val heartMin: Long? = null,
    val heartMax: Long? = null,
    /** L'ultima notte (sessione di sonno più recente): quando è cominciata e finita, e i minuti per fase se l'orologio li dà. */
    val sleepStart: Instant? = null,
    val sleepEnd: Instant? = null,
    val sleepPhases: SleepPhases? = null,
    /** I passi degli ultimi sette giorni, dal più vecchio a oggi. */
    val weekSteps: List<Long> = emptyList(),
)

/** Minuti di sonno per fase (profondo, leggero, REM, sveglio nel letto). */
data class SleepPhases(val deep: Int, val light: Int, val rem: Int, val awake: Int) {
    val total: Int get() = deep + light + rem + awake

    companion object {
        /** «Sveglio a letto» (STAGE_TYPE_AWAKE_IN_BED nelle versioni più nuove di Health Connect). */
        private const val AWAKE_IN_BED = 7

        /** Somma le fasi di Health Connect per tipo; null se l'orologio non ne ha date. */
        fun of(stages: List<SleepSessionRecord.Stage>): SleepPhases? {
            if (stages.isEmpty()) return null
            fun min(vararg t: Int) = stages.filter { it.stage in t }.sumOf { Duration.between(it.startTime, it.endTime).toMinutes().coerceAtLeast(0) }.toInt()
            val p = SleepPhases(
                deep = min(SleepSessionRecord.STAGE_TYPE_DEEP),
                light = min(SleepSessionRecord.STAGE_TYPE_LIGHT, SleepSessionRecord.STAGE_TYPE_SLEEPING),
                rem = min(SleepSessionRecord.STAGE_TYPE_REM),
                awake = min(SleepSessionRecord.STAGE_TYPE_AWAKE, AWAKE_IN_BED, SleepSessionRecord.STAGE_TYPE_OUT_OF_BED),
            )
            return p.takeIf { it.total > 0 }
        }
    }
}

enum class HealthState { Unavailable, NeedsPermission, Ready }

/**
 * Lettura da Health Connect, dove le app di orologi e band (Gadgetbridge sulle versioni recenti, e molte
 * altre) scrivono i loro dati. Si legge soltanto: Eurise non scrive nulla e nulla lascia il telefono.
 */
class HealthRepository(private val context: Context) {

    val permissions = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
    )

    private fun client(): HealthConnectClient? =
        if (HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE) runCatching { HealthConnectClient.getOrCreate(context) }.getOrNull() else null

    suspend fun state(): HealthState {
        val c = client() ?: return HealthState.Unavailable
        val granted = runCatching { c.permissionController.getGrantedPermissions() }.getOrDefault(emptySet())
        return if (granted.containsAll(permissions)) HealthState.Ready else HealthState.NeedsPermission
    }

    suspend fun today(): HealthToday? = withContext(Dispatchers.IO) {
        val c = client() ?: return@withContext null
        val zone = ZoneId.systemDefault()
        val start = LocalDate.now().atStartOfDay(zone).toInstant()
        val now = Instant.now()
        runCatching {
            val totals = c.aggregate(
                AggregateRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL, TotalCaloriesBurnedRecord.ENERGY_TOTAL, HeartRateRecord.BPM_MIN, HeartRateRecord.BPM_MAX),
                    timeRangeFilter = TimeRangeFilter.between(start, now),
                ),
            )
            val sleep = c.aggregate(
                AggregateRequest(
                    metrics = setOf(SleepSessionRecord.SLEEP_DURATION_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(start.minus(Duration.ofHours(8)), now),
                ),
            )
            val heart = c.readRecords(
                ReadRecordsRequest(HeartRateRecord::class, TimeRangeFilter.between(now.minus(Duration.ofHours(12)), now), ascendingOrder = false, pageSize = 1),
            ).records.firstOrNull()
            val lastSample = heart?.samples?.maxByOrNull { it.time }
            // L'ultima notte: la sessione più recente finita da meno di 18 ore.
            val night = runCatching {
                c.readRecords(
                    ReadRecordsRequest(SleepSessionRecord::class, TimeRangeFilter.between(now.minus(Duration.ofHours(18)), now), ascendingOrder = false, pageSize = 1),
                ).records.firstOrNull()
            }.getOrNull()
            // I passi giorno per giorno dell'ultima settimana (per la fila di barrette).
            val today0 = LocalDate.now()
            val week = runCatching {
                val groups = c.aggregateGroupByPeriod(
                    androidx.health.connect.client.request.AggregateGroupByPeriodRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(today0.minusDays(6).atStartOfDay(), java.time.LocalDateTime.now()),
                        timeRangeSlicer = java.time.Period.ofDays(1),
                    ),
                )
                (0..6).map { i -> val d = today0.minusDays((6 - i).toLong()); groups.firstOrNull { it.startTime.toLocalDate() == d }?.result?.get(StepsRecord.COUNT_TOTAL) ?: 0L }
            }.getOrDefault(emptyList())
            HealthToday(
                heartRate = lastSample?.beatsPerMinute,
                steps = totals[StepsRecord.COUNT_TOTAL],
                sleep = sleep[SleepSessionRecord.SLEEP_DURATION_TOTAL],
                kcal = totals[TotalCaloriesBurnedRecord.ENERGY_TOTAL]?.inKilocalories,
                updatedAt = lastSample?.time ?: heart?.endTime,
                heartMin = totals[HeartRateRecord.BPM_MIN],
                heartMax = totals[HeartRateRecord.BPM_MAX],
                sleepStart = night?.startTime,
                sleepEnd = night?.endTime,
                sleepPhases = night?.let { SleepPhases.of(it.stages) },
                weekSteps = week,
            )
        }.getOrNull()
    }

    /** Gadgetbridge su F-Droid: sincronizza orologi e band senza account. */
    fun gadgetbridgeIntent(): Intent =
        context.packageManager.getLaunchIntentForPackage("nodomain.freeyourgadget.gadgetbridge")
            ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://f-droid.org/packages/nodomain.freeyourgadget.gadgetbridge/"))
}

/** Spiega a Health Connect (e all'utente) perché Eurise legge i dati di salute e cosa ne fa. */
class HealthPrivacyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            EuriseTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.padding(24.dp)) {
                        Text(stringResource(R.string.health_privacy_title), style = MaterialTheme.typography.headlineMedium)
                        Text(stringResource(R.string.health_privacy_text), modifier = Modifier.padding(top = 16.dp))
                    }
                }
            }
        }
    }
}
