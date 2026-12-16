package com.example.treenikalenteri.data

import java.time.LocalDate

/**
 * Repository erottaa ViewModelin tiedon lähteestä. ViewModel tuntee vain
 * tämän rajapinnan, joten testeissä sen tilalle voi antaa fake-toteutuksen
 * ilman verkkoa.
 *
 * Virheet (esim. IOException, HttpException) heitetään eteenpäin, ja
 * ViewModel muuttaa ne Error-tilaksi.
 */
interface TreeniRepository {
    suspend fun haeTreenit(paiva: LocalDate): TreeniVastausDto
}

/** Oikea toteutus, joka hakee treenit backendiltä Retrofitilla. */
class VerkkoTreeniRepository(
    private val api: TreeniApi
) : TreeniRepository {

    override suspend fun haeTreenit(paiva: LocalDate): TreeniVastausDto {
        // LocalDate.toString() antaa ISO-muodon YYYY-MM-DD, jota backend odottaa.
        return api.haeTreenit(paiva.toString())
    }
}
