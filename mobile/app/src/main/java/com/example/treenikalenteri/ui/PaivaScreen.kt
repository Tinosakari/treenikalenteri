package com.example.treenikalenteri.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.treenikalenteri.R
import com.example.treenikalenteri.data.TreeniDto
import java.time.LocalDate

/**
 * Näkymä 1: valitun päivän treenit molemmista seuroista.
 *
 * Näkymä ei itse hae dataa, vaan lukee tilan ViewModelista ja kertoo
 * käyttäjän toiminnot ViewModelille (yksisuuntainen tiedonkulku).
 */
@Composable
fun PaivaScreen(
    viewModel: TreeniViewModel,
    onTreeniClick: (String) -> Unit
) {
    // collectAsStateWithLifecycle: Compose piirtää näkymän uudelleen aina,
    // kun StateFlow saa uuden arvon (ja keskeyttää keräämisen taustalla).
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val valittuPaiva by viewModel.valittuPaiva.collectAsStateWithLifecycle()
    val valittuSeura by viewModel.valittuSeura.collectAsStateWithLifecycle()

    PaivaSisalto(
        uiState = uiState,
        valittuPaiva = valittuPaiva,
        valittuSeura = valittuSeura,
        onEdellinen = viewModel::edellinenPaiva,
        onSeuraava = viewModel::seuraavaPaiva,
        onTanaan = viewModel::tanaan,
        onSeuraValittu = viewModel::valitseSeura,
        onYritaUudelleen = viewModel::yritaUudelleen,
        onTreeniClick = onTreeniClick
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PaivaSisalto(
    uiState: TreeniUiState,
    valittuPaiva: LocalDate,
    valittuSeura: SeuraSuodatin,
    onEdellinen: () -> Unit,
    onSeuraava: () -> Unit,
    onTanaan: () -> Unit,
    onSeuraValittu: (SeuraSuodatin) -> Unit,
    onYritaUudelleen: () -> Unit,
    onTreeniClick: (String) -> Unit
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    IconButton(onClick = onEdellinen) {
                        Icon(painterResource(R.drawable.ic_chevron_left), contentDescription = "Edellinen päivä")
                    }
                },
                title = {
                    Text(
                        text = lyhytPaivaTeksti(valittuPaiva),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                actions = {
                    IconButton(onClick = onSeuraava) {
                        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = "Seuraava päivä")
                    }
                    TextButton(
                        onClick = onTanaan,
                        enabled = valittuPaiva != LocalDate.now()
                    ) {
                        Text("Tänään")
                    }
                }
            )
        }
    ) { sisennys ->
        Column(
            modifier = Modifier
                .padding(sisennys)
                .fillMaxSize()
        ) {
            SeuraSuodatinRivi(valittuSeura, onSeuraValittu)

            when (uiState) {
                is TreeniUiState.Loading -> LatausTila()
                is TreeniUiState.Error -> VirheTila(uiState.viesti, onYritaUudelleen)
                is TreeniUiState.Empty -> TyhjaTila(valittuSeura, uiState.varoitukset)
                is TreeniUiState.Success -> {
                    // key(): kun päivä tai suodatin vaihtuu, lista luodaan uudelleen
                    // ja vieritys palaa alkuun (muuten se jäisi edelliseen kohtaan).
                    key(valittuPaiva, valittuSeura) {
                        TreeniLista(uiState.treenit, uiState.varoitukset, onTreeniClick)
                    }
                }
            }
        }
    }
}

@Composable
private fun SeuraSuodatinRivi(
    valittuSeura: SeuraSuodatin,
    onSeuraValittu: (SeuraSuodatin) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SeuraSuodatin.entries.forEach { seura ->
            FilterChip(
                selected = seura == valittuSeura,
                onClick = { onSeuraValittu(seura) },
                // Chip näyttää 32 dp korkealta, mutta Material 3 laajentaa sen
                // kosketusalueen automaattisesti 48 dp:hen.
                label = { Text(seura.nimi) }
            )
        }
    }
}

@Composable
private fun LatausTila() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun VirheTila(viesti: String, onYritaUudelleen: () -> Unit) {
    KeskitettyViesti(
        ikoni = R.drawable.ic_cloud_off,
        otsikko = viesti,
        vihje = null
    ) {
        Spacer(Modifier.height(16.dp))
        Button(onClick = onYritaUudelleen) {
            Text("Yritä uudelleen")
        }
    }
}

@Composable
private fun TyhjaTila(valittuSeura: SeuraSuodatin, varoitukset: List<String>) {
    Column(Modifier.fillMaxSize()) {
        Varoitukset(varoitukset, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))

        // Jos suodatin on päällä, kerrotaan että muita treenejä voi silti olla.
        val koodi = valittuSeura.koodi
        if (koodi == null) {
            KeskitettyViesti(
                ikoni = R.drawable.ic_event_busy,
                otsikko = "Ei treenejä tälle päivälle",
                vihje = "Vaihda päivää yläpalkin nuolista."
            )
        } else {
            KeskitettyViesti(
                ikoni = R.drawable.ic_event_busy,
                otsikko = "Ei ${seuranGenetiivi(koodi)} treenejä tänä päivänä",
                vihje = "Valitse \"Kaikki\" nähdäksesi muidenkin seurojen treenit."
            )
        }
    }
}

@Composable
private fun KeskitettyViesti(
    ikoni: Int,
    otsikko: String,
    vihje: String?,
    lisasisalto: @Composable () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(ikoni),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = otsikko,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )
        if (vihje != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = vihje,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        lisasisalto()
    }
}

@Composable
private fun TreeniLista(
    treenit: List<TreeniDto>,
    varoitukset: List<String>,
    onTreeniClick: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (varoitukset.isNotEmpty()) {
            item { Varoitukset(varoitukset) }
        }
        // key = treenin id: Compose tunnistaa rivit, vaikka lista muuttuu.
        items(treenit, key = { it.id }) { treeni ->
            TreeniKortti(treeni, onClick = { onTreeniClick(treeni.id) })
        }
    }
}

@Composable
private fun TreeniKortti(treeni: TreeniDto, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        // Kevyt varjo erottaa valkoisen kortin harmaasta taustasta.
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Kellonajat vasemmalla omassa sarakkeessa, jotta lista on helppo silmäillä.
            Column(modifier = Modifier.widthIn(min = 56.dp)) {
                Text(
                    text = treeni.alku,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (treeni.loppu != null) {
                    Text(
                        text = "–${treeni.loppu}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(treeni.nimi, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SeuraMerkki(treeni.seura)
                    if (treeni.paikka != null) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = treeni.paikka,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
