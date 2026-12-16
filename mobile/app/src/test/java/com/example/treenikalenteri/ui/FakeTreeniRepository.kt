package com.example.treenikalenteri.ui

import com.example.treenikalenteri.data.TreeniDto
import com.example.treenikalenteri.data.TreeniRepository
import com.example.treenikalenteri.data.TreeniVastausDto
import java.time.LocalDate
import kotlinx.coroutines.delay

/**
 * Testeissä käytettävä repository, joka ei käytä verkkoa.
 * Testi päättää, mitä haku palauttaa tai heittää ja kuinka kauan se kestää.
 */
class FakeTreeniRepository : TreeniRepository {

    /** Palautettavat treenit päivittäin. Puuttuva päivä = tyhjä lista. */
    var treenitPaivittain: Map<LocalDate, List<TreeniDto>> = emptyMap()

    var varoitukset: List<String> = emptyList()

    /** Jos asetettu, haku heittää tämän poikkeuksen. */
    var virhe: Exception? = null

    /** Keinotekoinen viive päivittäin (millisekunteina, testin virtuaaliaikaa). */
    var viivePaivittain: Map<LocalDate, Long> = emptyMap()

    /** Kirjaa, mille päiville hakuja tehtiin. */
    val haetutPaivat = mutableListOf<LocalDate>()

    override suspend fun haeTreenit(paiva: LocalDate): TreeniVastausDto {
        haetutPaivat.add(paiva)
        delay(viivePaivittain[paiva] ?: 0L)
        virhe?.let { throw it }
        return TreeniVastausDto(
            pvm = paiva.toString(),
            treenit = treenitPaivittain[paiva].orEmpty(),
            varoitukset = varoitukset
        )
    }
}

fun testiTreeni(id: String, seura: String, alku: String, nimi: String = "Treeni $id") = TreeniDto(
    id = id,
    seura = seura,
    nimi = nimi,
    alku = alku,
    loppu = null,
    paikka = null,
    url = null
)
