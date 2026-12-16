package com.example.treenikalenteri.data

import kotlinx.serialization.Serializable

/**
 * Backendin vastaus kutsuun GET /api/treenit?pvm=YYYY-MM-DD.
 *
 * Kenttien nimet vastaavat JSONin avaimia, joten erillisiä @SerialName-
 * merkintöjä ei tarvita.
 */
@Serializable
data class TreeniVastausDto(
    val pvm: String,
    val treenit: List<TreeniDto> = emptyList(),
    // Esim. "TamTKD-aikataulua ei saatu haettua." Tyhjä, jos kaikki meni hyvin.
    val varoitukset: List<String> = emptyList()
)

/** Yksi treeni. loppu, paikka ja url voivat puuttua (null). */
@Serializable
data class TreeniDto(
    val id: String,          // esim. "tka-4514" tai "tamtkd-11119378"
    val seura: String,       // "TKA" tai "TamTKD"
    val nimi: String,
    val alku: String,        // "HH:MM"
    val loppu: String? = null,
    val paikka: String? = null,
    val url: String? = null
)
