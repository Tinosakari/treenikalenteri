package com.example.treenikalenteri.ui

import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class TreeniViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val paiva = LocalDate.of(2026, 12, 17)
    private val repository = FakeTreeniRepository()

    private fun luoViewModel() = TreeniViewModel(repository, nykyinenPaiva = { paiva })

    // 1. Pääkäyttötapaus: haku onnistuu -> Success
    @Test
    fun onnistunutHaku_tilaOnSuccess() = runTest(mainDispatcherRule.dispatcher) {
        repository.treenitPaivittain = mapOf(
            paiva to listOf(testiTreeni("tka-1", "TKA", "18:00"), testiTreeni("tamtkd-1", "TamTKD", "19:00"))
        )

        val viewModel = luoViewModel()
        assertEquals(TreeniUiState.Loading, viewModel.uiState.value)

        advanceUntilIdle()

        val tila = viewModel.uiState.value
        assertTrue("Odotettiin Success, saatiin $tila", tila is TreeniUiState.Success)
        assertEquals(2, (tila as TreeniUiState.Success).treenit.size)
        assertEquals(listOf(paiva), repository.haetutPaivat)
    }

    // 2. Tyhjä lista -> Empty (ei virhe)
    @Test
    fun tyhjaLista_tilaOnEmpty() = runTest(mainDispatcherRule.dispatcher) {
        repository.treenitPaivittain = emptyMap()
        repository.varoitukset = listOf("TKA:n kalenterissa ei ole tietoja tälle päivälle.")

        val viewModel = luoViewModel()
        advanceUntilIdle()

        val tila = viewModel.uiState.value
        assertTrue("Odotettiin Empty, saatiin $tila", tila is TreeniUiState.Empty)
        // Varoitus kulkee mukana, jotta käyttäjä tietää syyn tyhjälle listalle
        assertEquals(1, (tila as TreeniUiState.Empty).varoitukset.size)
    }

    // 3. Poikkeustilanne: verkkovirhe -> Error, sovellus ei kaadu
    @Test
    fun ioException_tilaOnError() = runTest(mainDispatcherRule.dispatcher) {
        repository.virhe = IOException("Yhteys katkesi")

        val viewModel = luoViewModel()
        advanceUntilIdle()

        val tila = viewModel.uiState.value
        assertTrue("Odotettiin Error, saatiin $tila", tila is TreeniUiState.Error)
        assertEquals("Aikataulua ei saatu haettua. Tarkista yhteys.", (tila as TreeniUiState.Error).viesti)
    }

    // 4. Seurasuodatin näyttää vain valitun seuran treenit, ilman uutta hakua
    @Test
    fun seurasuodatin_naytetaanVainValitunSeuranTreenit() = runTest(mainDispatcherRule.dispatcher) {
        repository.treenitPaivittain = mapOf(
            paiva to listOf(
                testiTreeni("tka-1", "TKA", "09:00"),
                testiTreeni("tamtkd-1", "TamTKD", "18:00"),
                testiTreeni("tka-2", "TKA", "19:00")
            )
        )
        val viewModel = luoViewModel()
        advanceUntilIdle()

        viewModel.valitseSeura(SeuraSuodatin.TAMTKD)

        val tila = viewModel.uiState.value as TreeniUiState.Success
        assertEquals(listOf("tamtkd-1"), tila.treenit.map { it.id })
        assertEquals(SeuraSuodatin.TAMTKD, viewModel.valittuSeura.value)
        // Suodatus tehtiin ladatusta datasta: hakuja on edelleen vain yksi
        assertEquals(1, repository.haetutPaivat.size)

        viewModel.valitseSeura(SeuraSuodatin.KAIKKI)
        assertEquals(3, (viewModel.uiState.value as TreeniUiState.Success).treenit.size)
    }

    // 5. Suodatin piilottaa kaikki -> Empty
    @Test
    fun suodatinPiilottaaKaikki_tilaOnEmpty() = runTest(mainDispatcherRule.dispatcher) {
        repository.treenitPaivittain = mapOf(paiva to listOf(testiTreeni("tka-1", "TKA", "09:00")))
        val viewModel = luoViewModel()
        advanceUntilIdle()

        viewModel.valitseSeura(SeuraSuodatin.TAMTKD)

        assertTrue(viewModel.uiState.value is TreeniUiState.Empty)
    }

    // 6. Kilpatilanne: nopea päivänvaihto. Vanha, hidas vastaus ei saa
    //    ylikirjoittaa uuden päivän tietoja (edellinen Job perutaan).
    @Test
    fun nopeaPaivanvaihto_vanhaVastausEiYlikirjoitaUutta() = runTest(mainDispatcherRule.dispatcher) {
        val huominen = paiva.plusDays(1)
        repository.treenitPaivittain = mapOf(
            paiva to listOf(testiTreeni("vanha", "TKA", "09:00")),
            huominen to listOf(testiTreeni("uusi", "TKA", "10:00"))
        )
        // Tämän päivän haku on hidas (5 s), huomisen nopea (0,1 s)
        repository.viivePaivittain = mapOf(paiva to 5_000L, huominen to 100L)

        val viewModel = luoViewModel()
        advanceTimeBy(50)            // ensimmäinen haku on kesken
        viewModel.seuraavaPaiva()     // käyttäjä vaihtaa päivää
        advanceUntilIdle()           // kaikki ajastimet loppuun

        val tila = viewModel.uiState.value as TreeniUiState.Success
        assertEquals(listOf("uusi"), tila.treenit.map { it.id })
        assertEquals(huominen, viewModel.valittuPaiva.value)
    }

    // 7. Uudelleenyritys virheen jälkeen
    @Test
    fun yritaUudelleen_virheenJalkeenOnnistuu() = runTest(mainDispatcherRule.dispatcher) {
        repository.virhe = IOException("Palvelin alhaalla")
        val viewModel = luoViewModel()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is TreeniUiState.Error)

        // Palvelin palaa
        repository.virhe = null
        repository.treenitPaivittain = mapOf(paiva to listOf(testiTreeni("tka-1", "TKA", "09:00")))
        viewModel.yritaUudelleen()
        assertEquals(TreeniUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value is TreeniUiState.Success)
    }

    // 8. Palvelin vastaa 502 -> Error ymmärrettävällä viestillä
    @Test
    fun http502_tilaOnErrorSelkeallaViestilla() = runTest(mainDispatcherRule.dispatcher) {
        repository.virhe = HttpException(Response.error<Any>(502, "".toResponseBody(null)))

        val viewModel = luoViewModel()
        advanceUntilIdle()

        val tila = viewModel.uiState.value as TreeniUiState.Error
        assertTrue(tila.viesti.startsWith("Seurojen sivuilta ei saatu aikataulua"))
    }

    // 9. Tietonäkymä löytää treenin ladatusta listasta id:llä
    @Test
    fun haeTreeni_loytaaIdllaJaPalauttaaNullTuntemattomalle() = runTest(mainDispatcherRule.dispatcher) {
        repository.treenitPaivittain = mapOf(paiva to listOf(testiTreeni("tka-42", "TKA", "09:00", nimi = "Nyrkkeily")))
        val viewModel = luoViewModel()
        advanceUntilIdle()

        assertNotNull(viewModel.haeTreeni("tka-42"))
        assertEquals("Nyrkkeily", viewModel.haeTreeni("tka-42")?.nimi)
        assertNull(viewModel.haeTreeni("ei-ole"))
    }

    // 10. Päivänvaihto eteen, taakse ja tänään
    @Test
    fun paivanvaihto_eteenTaakseJaTanaan() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = luoViewModel()
        advanceUntilIdle()

        viewModel.seuraavaPaiva()
        viewModel.seuraavaPaiva()
        assertEquals(paiva.plusDays(2), viewModel.valittuPaiva.value)

        viewModel.edellinenPaiva()
        assertEquals(paiva.plusDays(1), viewModel.valittuPaiva.value)

        viewModel.tanaan()
        assertEquals(paiva, viewModel.valittuPaiva.value)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is TreeniUiState.Empty)
    }
}
