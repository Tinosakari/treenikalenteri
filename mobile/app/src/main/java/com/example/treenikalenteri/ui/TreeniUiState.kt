package com.example.treenikalenteri.ui

import com.example.treenikalenteri.data.TreeniDto

/**
 * Päivänäkymän tila. Sealed interface pakottaa käsittelemään jokaisen tilan
 * `when`-lausekkeessa: kääntäjä huomauttaa, jos jokin tila unohtuu.
 */
sealed interface TreeniUiState {

    /** Haku on käynnissä. */
    data object Loading : TreeniUiState

    /** Treenejä löytyi (suodatuksen jälkeen vähintään yksi). */
    data class Success(
        val treenit: List<TreeniDto>,
        val varoitukset: List<String>
    ) : TreeniUiState

    /**
     * Haku onnistui, mutta näytettäviä treenejä ei ole. Varoitukset kulkevat
     * mukana, koska tyhjä lista voi johtua myös siitä, ettei toisen seuran
     * aikataulua saatu (käyttäjän pitää tietää se).
     */
    data class Empty(
        val varoitukset: List<String>
    ) : TreeniUiState

    /** Haku epäonnistui. viesti on valmiiksi käyttäjälle sopivaa suomea. */
    data class Error(
        val viesti: String
    ) : TreeniUiState
}

/** Seurasuodattimen vaihtoehdot. koodi vastaa backendin "seura"-kenttää. */
enum class SeuraSuodatin(val nimi: String, val koodi: String?) {
    KAIKKI("Kaikki", null),
    TKA("TKA", "TKA"),
    TAMTKD("TamTKD", "TamTKD")
}
