package app.braise

import app.braise.domaine.*
import app.braise.donnees.*
import java.io.File
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ReglesTest {
    private val catalogue = Catalogue.lire(File("src/main/assets/exercices.json").readText())
    private val tous = catalogue.exercices
    private val lundi = LocalDate.parse("2026-12-28")

    @Test fun catalogueCoherent() {
        assertTrue(tous.size >= 60)
        assertEquals(tous.size, catalogue.parId.size)
        tous.forEach {
            assertNotNull(it.id, Muscle.depuis(it.principal))
            assertTrue(it.id, it.repsMin in 1..it.repsMax)
            assertTrue(it.id, it.consignes.isNotEmpty())
        }
    }

    /** Aucun profil ne doit donner une séance vide, un doublon ou un matériel absent. */
    @Test fun toutesLesSeancesSontValides() {
        val materiels = listOf(emptyList(), listOf(Materiel.CHAISE), listOf(Materiel.BARRE), listOf(Materiel.TABLE), listOf(Materiel.PORTE, Materiel.SERVIETTE, Materiel.MARCHE), Materiel.entries.toList())
        for (jours in 2..6) for (pompes in listOf(0, 4, 12, 25, 45, 80)) for (duree in listOf(15, 30, 45, 60)) for (m in materiels) {
            val profil = Profil(joursParSemaine = jours, pompesMax = pompes, dureeMinutes = duree, materiel = m)
            val d = Donnees(profil = profil, debut = "2026-12-28")
            val seances = (0L..6L).mapNotNull { Programme.seanceDuJour(d, tous, lundi.plusDays(it)) }
            assertEquals(jours, seances.size)
            for (s in seances) {
                assertTrue("$profil ${s.id}", s.exercices.size >= 2)
                assertEquals(s.exercices.size, s.exercices.map { it.exercice.id }.distinct().size)
                s.exercices.forEach {
                    assertTrue(it.exercice.id, it.exercice.faisableAvec(Programme.materielPossible(profil)))
                    assertTrue(it.exercice.force)
                }
            }
        }
    }

    /** Un exercice que le programme ne propose jamais ne sert à rien : au sol comme avec tout le matériel, tous doivent finir par sortir. */
    @Test fun toutLeCatalogueFinitParServir() {
        for (m in listOf(emptyList(), Materiel.entries.toList())) {
            val permis = Programme.materielPossible(Profil(materiel = m))
            val vus = mutableSetOf<String>()
            // Plafond : on réussit tant que le niveau est en dessous, puis on stagne. 0 = ne progresse jamais, 7 = progresse toujours.
            for (jours in 2..6) for (pompes in listOf(0, 12, 45, 80)) for (plafond in listOf(0, 3, 5, 7)) {
                var d = Donnees(profil = Profil(joursParSemaine = jours, pompesMax = pompes, dureeMinutes = 60, materiel = m), debut = "2026-12-28")
                for (j in 0L..363L) for (e in Programme.seanceDuJour(d, tous, lundi.plusDays(j))?.exercices.orEmpty()) {
                    vus += e.exercice.id
                    d = d.copy(progressions = Programme.apresSeance(e.exercice, List(3) { if (e.exercice.niveau < plafond) e.exercice.repsMax else e.exercice.repsMin }, d.progressions, tous, permis))
                }
            }
            val oublies = tous.filter { it.force && it.faisableAvec(permis) && it.id !in vus }
                // Les avant-bras n'ont pas de jour à eux, et le dos au sol s'efface dès qu'on peut tirer.
                .filterNot { it.principal == "avant_bras" || (m.isNotEmpty() && it.chaine == "dos_sol") }
            assertTrue("$m : ${oublies.map { it.id }}", oublies.isEmpty())
        }
    }

    @Test fun progressionMonteApresDeuxReussites() {
        val pompe = catalogue.parId.getValue("pompe")
        val materiel = setOf("aucun")
        var p = Programme.apresSeance(pompe, List(3) { pompe.repsMax }, emptyMap(), tous, materiel)
        assertNull(p[pompe.piste])
        p = Programme.apresSeance(pompe, List(3) { pompe.repsMax }, p, tous, materiel)
        assertTrue(catalogue.parId.getValue(p.getValue(pompe.piste).exercice).niveau > pompe.niveau)
    }

    @Test fun progressionAjouteUneRepetitionEtRedescend() {
        val pompe = catalogue.parId.getValue("pompe")
        val plus = Programme.apresSeance(pompe, List(3) { pompe.repsMin }, emptyMap(), tous, setOf("aucun"))
        assertEquals(pompe.repsMin + 1, plus.getValue("pompe").cible)
        val moins = Programme.apresSeance(pompe, listOf(1, 1), emptyMap(), tous, setOf("aucun"))
        assertTrue(catalogue.parId.getValue(moins.getValue(pompe.piste).exercice).niveau < pompe.niveau)
    }

    /** Réussir une variante facile ne fait pas redescendre la variante en cours. */
    @Test fun varianteFacileNeRetrogradePas() {
        val genoux = catalogue.parId.getValue("pompe_genoux")
        val depart = mapOf(genoux.piste to Progression("pompe_archer", 5))
        var p: Map<String, Progression> = depart
        repeat(3) { p = Programme.apresSeance(genoux, List(3) { genoux.repsMax }, p, tous, setOf("aucun")) }
        assertEquals("pompe_archer", p.getValue(genoux.piste).exercice)
    }

    @Test fun scoreVaDeZeroACent() {
        val r = Reglages()
        assertEquals(0, Score.calculer(Journee("x"), r, 120, 10).total)
        val plein = Journee("x", 8, 480, 120, 0, 7000, List(10) { SerieFaite("pompe", 10, 0) })
        assertEquals(100, Score.calculer(plein, r, 120, 10).total)
        assertEquals(100, Score.calculer(plein.copy(series = emptyList()), r, 120, 0).total)
    }

    @Test fun joursDAffilee() {
        val fait = List(6) { SerieFaite("pompe", 10, 0) }
        fun j(d: String, s: List<SerieFaite> = fait) = d to Journee(d, series = s)
        val d = Donnees(jours = mapOf(j("2026-12-21"), j("2026-12-22"), j("2026-12-24")))
        val prevues = { jour: LocalDate -> if (jour.toString() == "2026-12-23") 0 else 10 }
        // Le 23 est un repos : il ne casse rien. Le 25 (aujourd'hui, rien de fait) non plus.
        assertEquals(3, Score.joursDAffilee(d, LocalDate.parse("2026-12-25"), prevues))
        assertEquals(0, Score.joursDAffilee(d, LocalDate.parse("2026-12-26"), prevues))
    }

    @Test fun muscleRefroiditEn72Heures() {
        val d = Donnees(jours = mapOf("a" to Journee("a", series = List(4) { SerieFaite("pompe", 10, 0L) })))
        fun chaleur(h: Int) = Recuperation.parMuscle(d, catalogue.parId, h * 3_600_000L).getValue(Muscle.PECTORAUX)
        assertEquals(1f, chaleur(0), 0.01f)
        assertEquals(0.5f, chaleur(36), 0.01f)
        assertEquals(0f, chaleur(72), 0f)
    }

    @Test fun formulesDuCorps() {
        assertEquals(17.2, Corps.graisseMarine(Sexe.HOMME, 180.0, 85.0, 38.0, null)!!, 1.5)
        assertEquals(64 - 20 * 180 / 85.0, Corps.graisseRfm(Sexe.HOMME, 180.0, 85.0)!!, 1e-9)
        assertNull(Corps.graisseMarine(Sexe.HOMME, 180.0, 35.0, 38.0, null))
        assertEquals(-0.7, Corps.tendanceParSemaine(listOf(lundi to 80.0, lundi.plusDays(10) to 79.0))!!, 0.01)
    }

    @Test fun energie() {
        assertEquals(254, Energie.kcalPas(10_000, 70.0, 175.0), 2)
        assertEquals(120, Energie.objectifProteines(Profil(poidsKg = 75.0), Reglages()))
    }

    private fun assertEquals(attendu: Int, obtenu: Int, ecart: Int) = assertTrue("$obtenu", kotlin.math.abs(attendu - obtenu) <= ecart)

    /** La séance express reste courte quel que soit le profil : trois exercices, deux séries chacun. */
    @Test fun seanceExpressCourte() {
        for (duree in listOf(15, 60)) for (m in listOf(emptyList(), listOf(Materiel.CHAISE, Materiel.BARRE))) {
            val d = Donnees(profil = Profil(dureeMinutes = duree, materiel = m), debut = "2026-12-28")
            val s = Programme.seanceLibre("express", d, tous)!!
            assertEquals(3, s.exercices.size)
            assertEquals(6, s.totalSeries)
        }
    }

    /** Un ressenti corrige la récupération 48 h, sauf si le groupe a été retravaillé depuis. */
    @Test fun ressentiCorrigeLaRecuperation() {
        val maintenant = 1_000_000_000_000L
        val heure = 3_600_000L
        val pompe = catalogue.parId.getValue("pompe")
        val seance = Journee("2026-12-27", series = List(4) { SerieFaite("pompe", 10, maintenant - 2 * heure) })
        val base = Donnees(jours = mapOf("2026-12-27" to seance))
        assertTrue(Recuperation.parGroupeCorrige(base, catalogue.parId, maintenant).getValue(Groupe.PECTORAUX) > 0.5f)
        val recupere = base.copy(ressentis = mapOf("PECTORAUX" to Ressenti(maintenant - heure, courbatures = false)))
        assertEquals(0f, Recuperation.parGroupeCorrige(recupere, catalogue.parId, maintenant).getValue(Groupe.PECTORAUX))
        val courbatures = Donnees(ressentis = mapOf("JAMBES" to Ressenti(maintenant - heure, courbatures = true)))
        assertTrue(Recuperation.parGroupeCorrige(courbatures, catalogue.parId, maintenant).getValue(Groupe.JAMBES) >= 0.6f)
        val vieux = Donnees(ressentis = mapOf("JAMBES" to Ressenti(maintenant - 50 * heure, courbatures = true)))
        assertEquals(0f, Recuperation.parGroupeCorrige(vieux, catalogue.parId, maintenant).getValue(Groupe.JAMBES))
        val retravaille = recupere.copy(jours = mapOf("2026-12-27" to seance.copy(series = seance.series + SerieFaite("pompe", 10, maintenant - heure / 2))))
        assertTrue(Recuperation.parGroupeCorrige(retravaille, catalogue.parId, maintenant).getValue(Groupe.PECTORAUX) > 0.5f)
        assertEquals(pompe.musclePrincipal.groupe, Groupe.PECTORAUX)
    }
}
