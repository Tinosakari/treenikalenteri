package com.example.treenikalenteri.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.treenikalenteri.R
import com.example.treenikalenteri.data.TreeniDto
import java.time.LocalDate

/**
 * Näkymä 2: yhden treenin tiedot.
 *
 * Navigoinnissa välitetään vain treenin id. Itse treeni haetaan jaetun
 * ViewModelin jo ladatusta listasta, joten uutta verkkokutsua ei tarvita.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TreeniDetailScreen(
    treeniId: String,
    viewModel: TreeniViewModel,
    onTakaisin: () -> Unit
) {
    val treeni = remember(treeniId) { viewModel.haeTreeni(treeniId) }
    val paiva by viewModel.valittuPaiva.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Treenin tiedot") },
                navigationIcon = {
                    IconButton(onClick = onTakaisin) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Takaisin")
                    }
                }
            )
        }
    ) { sisennys ->
        if (treeni == null) {
            // Esim. jos sovellus on ollut pitkään taustalla ja käyttöjärjestelmä
            // on tyhjentänyt sen muistin, ladattua listaa ei enää ole.
            Text(
                text = "Treeniä ei löytynyt. Palaa takaisin ja valitse treeni uudelleen.",
                modifier = Modifier
                    .padding(sisennys)
                    .padding(24.dp)
            )
        } else {
            TreeninTiedot(
                treeni = treeni,
                paiva = paiva,
                modifier = Modifier.padding(sisennys)
            )
        }
    }
}

@Composable
private fun TreeninTiedot(treeni: TreeniDto, paiva: LocalDate, modifier: Modifier = Modifier) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(treeni.nimi, style = MaterialTheme.typography.headlineSmall)

        Row {
            SeuraMerkki(treeni.seura)
            Spacer(Modifier.width(8.dp))
            Text(
                text = seuranKokoNimi(treeni.seura),
                style = MaterialTheme.typography.bodyLarge
            )
        }

        HorizontalDivider()

        TietoRivi("Päivämäärä", pitkaPaivaTeksti(paiva))
        TietoRivi("Kellonaika", aikavali(treeni.alku, treeni.loppu))
        TietoRivi("Kesto", kestoTeksti(treeni.alku, treeni.loppu) ?: "Loppuaika ei tiedossa")
        TietoRivi("Paikka", treeni.paikka ?: "Ei ilmoitettu")

        // Painike näytetään vain, jos treenillä on linkki seuran sivulle.
        if (treeni.url != null) {
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { avaaSelaimessa(context, treeni.url) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_open_in_new),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Avaa seuran sivulla")
            }
        }
    }
}

@Composable
private fun TietoRivi(otsikko: String, arvo: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = otsikko,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(min = 110.dp)
        )
        Text(text = arvo, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Avaa osoitteen selaimessa implisiittisellä intentillä (ACTION_VIEW). */
private fun avaaSelaimessa(context: android.content.Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // Laitteessa ei ole selainta: kerrotaan käyttäjälle, ei kaaduta.
        Toast.makeText(context, "Selainta ei löytynyt", Toast.LENGTH_SHORT).show()
    }
}
