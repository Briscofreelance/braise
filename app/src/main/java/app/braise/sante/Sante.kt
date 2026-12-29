package app.braise.sante

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.LocalDate

data class LectureSante(val pas: Int?, val sommeilMinutes: Int?)

/** Pas et sommeil lus dans Health Connect (le remplaçant de Google Fit). Lecture seule. */
object Sante {
    private val pas = HealthPermission.getReadPermission(StepsRecord::class)
    private val sommeil = HealthPermission.getReadPermission(SleepSessionRecord::class)
    val permissions = setOf(pas, sommeil)

    fun disponible(contexte: Context): Boolean = HealthConnectClient.getSdkStatus(contexte) == HealthConnectClient.SDK_AVAILABLE

    suspend fun lireJour(contexte: Context, jour: LocalDate): LectureSante {
        if (!disponible(contexte)) return LectureSante(null, null)
        return runCatching {
            val client = HealthConnectClient.getOrCreate(contexte)
            val accordees = client.permissionController.getGrantedPermissions()
            val nbPas = if (pas in accordees) client.aggregate(
                AggregateRequest(setOf(StepsRecord.COUNT_TOTAL), TimeRangeFilter.between(jour.atStartOfDay(), jour.plusDays(1).atStartOfDay())),
            )[StepsRecord.COUNT_TOTAL]?.toInt() else null
            // La nuit précédente : de 18 h la veille à midi.
            val nuit = if (sommeil in accordees) client.aggregate(
                AggregateRequest(setOf(SleepSessionRecord.SLEEP_DURATION_TOTAL), TimeRangeFilter.between(jour.minusDays(1).atTime(18, 0), jour.atTime(12, 0))),
            )[SleepSessionRecord.SLEEP_DURATION_TOTAL]?.toMinutes()?.toInt() else null
            LectureSante(nbPas, nuit)
        }.getOrDefault(LectureSante(null, null))
    }
}
