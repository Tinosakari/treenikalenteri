package com.example.treenikalenteri.ui

import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeParseException

/*
 * Pienet muotoilufunktiot. Ne on kirjoitettu itse (eikä DateTimeFormatterin
 * lokaalin varaan), jotta tulos on sama jokaisella laitteella ja sitä on
 * helppo testata yksikkötesteillä.
 */

private val VIIKONPAIVAT = listOf("ma", "ti", "ke", "to", "pe", "la", "su")

private val VIIKONPAIVAT_PITKA = listOf(
    "maanantai", "tiistai", "keskiviikko", "torstai", "perjantai", "lauantai", "sunnuntai"
)

/** 2026-12-17 -> "to 17.12.2026" */
fun lyhytPaivaTeksti(paiva: LocalDate): String {
    val viikonpaiva = VIIKONPAIVAT[paiva.dayOfWeek.value - 1]
    return "$viikonpaiva ${paiva.dayOfMonth}.${paiva.monthValue}.${paiva.year}"
}

/** 2026-12-17 -> "torstai 17.12.2026" */
fun pitkaPaivaTeksti(paiva: LocalDate): String {
    val viikonpaiva = VIIKONPAIVAT_PITKA[paiva.dayOfWeek.value - 1]
    return "$viikonpaiva ${paiva.dayOfMonth}.${paiva.monthValue}.${paiva.year}"
}

/** ("18:00", "19:30") -> "18:00–19:30", ("18:00", null) -> "18:00" */
fun aikavali(alku: String, loppu: String?): String =
    if (loppu == null) alku else "$alku–$loppu"

/**
 * Treenin kesto tekstinä, esim. "1 h 30 min", "45 min" tai "2 h".
 * Palauttaa null, jos loppuaikaa ei ole tai ajat ovat virheellisiä.
 */
fun kestoTeksti(alku: String, loppu: String?): String? {
    if (loppu == null) return null
    return try {
        val minuutit = Duration.between(LocalTime.parse(alku), LocalTime.parse(loppu)).toMinutes()
        if (minuutit <= 0) return null
        val tunnit = minuutit / 60
        val loput = minuutit % 60
        when {
            tunnit == 0L -> "$loput min"
            loput == 0L -> "$tunnit h"
            else -> "$tunnit h $loput min"
        }
    } catch (e: DateTimeParseException) {
        null
    }
}

/** Seuran koko nimi tietonäkymää varten. */
fun seuranKokoNimi(seura: String): String = when (seura) {
    "TKA" -> "Tampereen Kamppailuakatemia"
    "TamTKD" -> "Tampereen Taekwon-Do Seura"
    else -> seura
}

/** Genetiivi tyhjän tilan viestiin: "TKA" -> "TKA:n" */
fun seuranGenetiivi(seura: String): String = "$seura:n"
