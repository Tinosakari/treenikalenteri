package com.example.treenikalenteri.data

import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Sovelluksen riippuvuudet yhdessä paikassa (yksinkertainen korvike Hiltille).
 * Retrofit ja repository luodaan vasta, kun niitä tarvitaan ensimmäisen kerran (lazy).
 */
object AppContainer {

    /**
     * Backendin osoite. 10.0.2.2 on emulaattorista katsottuna isäntäkoneen
     * localhost. Oikealla puhelimella tähän vaihdetaan koneen IP-osoite
     * (esim. "http://192.168.1.10:5000/") ja sama IP network_security_config.xml:ään.
     */
    const val BASE_URL = "http://10.0.2.2:5000/"

    private val json = Json {
        // Jos backend lisää myöhemmin uusia kenttiä, sovellus ei kaadu niihin.
        ignoreUnknownKeys = true
    }

    private val okHttpClient = OkHttpClient.Builder()
        // Jos palvelin ei vastaa, käyttäjä näkee virheen 10 sekunnissa.
        .connectTimeout(10, TimeUnit.SECONDS)
        // Lukuaika on pidempi, koska backend voi joutua hakemaan seurojen
        // sivut ensin (välimuisti tyhjä), mikä vie muutaman sekunnin.
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    val treeniRepository: TreeniRepository by lazy {
        VerkkoTreeniRepository(retrofit.create(TreeniApi::class.java))
    }
}
