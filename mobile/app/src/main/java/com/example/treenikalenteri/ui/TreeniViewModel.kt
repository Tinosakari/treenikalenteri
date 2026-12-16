package com.example.treenikalenteri.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.treenikalenteri.data.AppContainer
import com.example.treenikalenteri.data.TreeniDto
import com.example.treenikalenteri.data.TreeniRepository
import com.example.treenikalenteri.data.TreeniVastausDto
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/**
 * Pitää päivänäkymän tilan: valittu päivä, valittu seura ja haun tila (UiState).
 *
 * ViewModel säilyy näytön käännön ja tietonäkymässä käynnin yli, joten valittu
 * päivä ja suodatin eivät nollaudu. Sama ViewModel jaetaan molemmille näkymille
 * (ks. Navigation.kt), jolloin tietonäkymä löytää treenin jo ladatusta listasta.
 *
 * @param repository mistä treenit haetaan (testeissä fake)
 * @param nykyinenPaiva palauttaa tämän päivän; testeissä kiinteä päivä
 */
class TreeniViewModel(
    private val repository: TreeniRepository,
    private val nykyinenPaiva: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {

    private val _valittuPaiva = MutableStateFlow(nykyinenPaiva())
    val valittuPaiva: StateFlow<LocalDate> = _valittuPaiva.asStateFlow()

    private val _valittuSeura = MutableStateFlow(SeuraSuodatin.KAIKKI)
    val valittuSeura: StateFlow<SeuraSuodatin> = _valittuSeura.asStateFlow()

    private val _uiState = MutableStateFlow<TreeniUiState>(TreeniUiState.Loading)
    val uiState: StateFlow<TreeniUiState> = _uiState.asStateFlow()

    // Viimeisin onnistunut vastaus. Seurasuodatus tehdään tästä listasta,
    // joten suodattimen vaihto ei tee uutta verkkokutsua.
    private var ladattuVastaus: TreeniVastausDto? = null

    // Käynnissä oleva haku. Kun päivää vaihdetaan, edellinen haku perutaan,
    // jotta hitaasti saapuva vanha vastaus ei ylikirjoita uuden päivän tietoja.
    private var hakuJob: Job? = null

    init {
        lataaTreenit()
    }

    fun edellinenPaiva() = vaihdaPaiva(_valittuPaiva.value.minusDays(1))

    fun seuraavaPaiva() = vaihdaPaiva(_valittuPaiva.value.plusDays(1))

    fun tanaan() = vaihdaPaiva(nykyinenPaiva())

    fun valitseSeura(seura: SeuraSuodatin) {
        _valittuSeura.value = seura
        paivitaTila()
    }

    fun yritaUudelleen() = lataaTreenit()

    /** Tietonäkymää varten: etsii treenin jo ladatusta listasta id:n perusteella. */
    fun haeTreeni(id: String): TreeniDto? =
        ladattuVastaus?.treenit?.find { it.id == id }

    private fun vaihdaPaiva(uusiPaiva: LocalDate) {
        _valittuPaiva.value = uusiPaiva
        lataaTreenit()
    }

    private fun lataaTreenit() {
        hakuJob?.cancel()
        ladattuVastaus = null
        _uiState.value = TreeniUiState.Loading

        val paiva = _valittuPaiva.value
        hakuJob = viewModelScope.launch {
            try {
                ladattuVastaus = repository.haeTreenit(paiva)
                paivitaTila()
            } catch (e: CancellationException) {
                // Haku peruttiin (päivä vaihtui). Ei virhe: annetaan perumisen edetä.
                throw e
            } catch (e: IOException) {
                // Ei yhteyttä, palvelin alhaalla tai aikakatkaisu.
                Log.w(TAG, "Verkkovirhe haettaessa päivää $paiva", e)
                _uiState.value = TreeniUiState.Error("Aikataulua ei saatu haettua. Tarkista yhteys.")
            } catch (e: HttpException) {
                Log.w(TAG, "Palvelin vastasi koodilla ${e.code()}", e)
                _uiState.value = TreeniUiState.Error(httpVirheViesti(e.code()))
            } catch (e: SerializationException) {
                // Palvelin vastasi, mutta JSON ei ollut odotetun muotoinen.
                Log.w(TAG, "Vastauksen JSON ei vastannut odotettua", e)
                _uiState.value = TreeniUiState.Error("Palvelimen vastausta ei voitu lukea.")
            } catch (e: Exception) {
                // Varaverkko: mikään odottamaton virhe ei saa kaataa sovellusta.
                Log.e(TAG, "Odottamaton virhe haussa", e)
                _uiState.value = TreeniUiState.Error("Odottamaton virhe. Yritä uudelleen.")
            }
        }
    }

    /** Muodostaa UI-tilan ladatusta vastauksesta ja valitusta seurasta. */
    private fun paivitaTila() {
        val vastaus = ladattuVastaus ?: return
        val koodi = _valittuSeura.value.koodi

        val naytettavat = if (koodi == null) {
            vastaus.treenit
        } else {
            vastaus.treenit.filter { it.seura == koodi }
        }

        _uiState.value = if (naytettavat.isEmpty()) {
            TreeniUiState.Empty(vastaus.varoitukset)
        } else {
            TreeniUiState.Success(naytettavat, vastaus.varoitukset)
        }
    }

    private fun httpVirheViesti(koodi: Int): String = when (koodi) {
        502 -> "Seurojen sivuilta ei saatu aikataulua juuri nyt. Yritä hetken päästä uudelleen."
        400 -> "Päivämäärä ei kelvannut palvelimelle."
        else -> "Palvelin vastasi virheellä ($koodi). Yritä uudelleen."
    }

    companion object {
        private const val TAG = "TreeniViewModel"

        /** Tehdas, jolla Compose luo ViewModelin oikealla repositoryllä. */
        val Factory = viewModelFactory {
            initializer {
                TreeniViewModel(AppContainer.treeniRepository)
            }
        }
    }
}
