package app.braise.domaine

import app.braise.donnees.Mesure
import app.braise.donnees.Sexe
import java.time.LocalDate
import kotlin.math.log10

/** Estimations à partir des mesures. Ce sont des repères de tendance, pas des diagnostics. */
object Corps {
    /** Méthode de la marine américaine (tours en cm). */
    fun graisseMarine(sexe: Sexe, tailleCm: Double, ventre: Double?, cou: Double?, hanches: Double?): Double? {
        if (ventre == null || cou == null || tailleCm <= 0) return null
        return when (sexe) {
            Sexe.FEMME -> {
                if (hanches == null || ventre + hanches <= cou) return null
                495 / (1.29579 - 0.35004 * log10(ventre + hanches - cou) + 0.22100 * log10(tailleCm)) - 450
            }
            else -> {
                if (ventre <= cou) return null
                495 / (1.0324 - 0.19077 * log10(ventre - cou) + 0.15456 * log10(tailleCm)) - 450
            }
        }.takeIf { it in 2.0..70.0 }
    }

    /** Masse grasse relative (RFM, Woolcott 2018) : seulement la taille et le tour de ventre. */
    fun graisseRfm(sexe: Sexe, tailleCm: Double, ventre: Double?): Double? {
        if (ventre == null || ventre <= 0 || tailleCm <= 0) return null
        val base = if (sexe == Sexe.FEMME) 76.0 else 64.0
        return (base - 20 * tailleCm / ventre).takeIf { it in 2.0..70.0 }
    }

    /** Tour de taille / taille : au-dessus de 0,5, la graisse abdominale devient un sujet de santé. */
    fun ratioTaille(tailleCm: Double, ventre: Double?): Double? =
        if (ventre == null || tailleCm <= 0) null else ventre / tailleCm

    fun imc(poidsKg: Double, tailleCm: Double): Double = poidsKg / ((tailleCm / 100) * (tailleCm / 100))

    /** Pente par semaine (droite des moindres carrés) sur les mesures disponibles. */
    fun tendanceParSemaine(points: List<Pair<LocalDate, Double>>): Double? {
        if (points.size < 2) return null
        val origine = points.first().first.toEpochDay()
        val xs = points.map { (it.first.toEpochDay() - origine).toDouble() }
        val ys = points.map { it.second }
        val mx = xs.average()
        val my = ys.average()
        val sxx = xs.sumOf { (it - mx) * (it - mx) }
        if (sxx == 0.0) return null
        return 7 * xs.indices.sumOf { (xs[it] - mx) * (ys[it] - my) } / sxx
    }

    fun serie(mesures: List<Mesure>, champ: (Mesure) -> Double?): List<Pair<LocalDate, Double>> =
        mesures.mapNotNull { m -> champ(m)?.let { LocalDate.parse(m.date) to it } }.sortedBy { it.first }
}
