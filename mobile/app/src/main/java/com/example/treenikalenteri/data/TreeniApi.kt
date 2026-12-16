package com.example.treenikalenteri.data

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Retrofit-rajapinta Flask-backendiin. Retrofit generoi tästä toteutuksen,
 * ja kotlinx.serialization muuttaa JSON-vastauksen TreeniVastausDto-olioksi.
 */
interface TreeniApi {

    /** Esim. GET http://10.0.2.2:5000/api/treenit?pvm=2026-12-17 */
    @GET("api/treenit")
    suspend fun haeTreenit(
        @Query("pvm") pvm: String
    ): TreeniVastausDto
}
