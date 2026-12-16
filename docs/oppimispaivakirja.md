# Oppimispäiväkirja – Mobiilisovellusprojekti: Treenikalenteri

> **POHJA.** ✏️-merkityt kohdat kirjoitetaan omin sanoin. Muut tekstit ovat tosiasiapohjaa, jota voi muokata vapaasti. Lopuksi muunna PDF:ksi (4–6 sivua, kuvat mukaan) ja poista tämä laatikko.

**Tekijä:** ✏️
**Kurssi:** Sovellusohjelmoinnin jatkokurssi, TAMK, syksy 2026
**Palautus:** to 17.12.2026
**Lähdekoodi:** ✏️ GitHub-linkki

---

## 1. Sovelluksen kuvaus

**Nimi:** Treenikalenteri

**Tarkoitus ja käyttäjä:** Sovellus näyttää kahden tamperelaisen kamppailuseuran, Tampereen Kamppailuakatemian (TKA) ja Tampereen Taekwon-Do Seuran (TamTKD), harjoitukset päivittäin yhdessä näkymässä. Käyttäjä on urheilija, joka treenaa molemmissa seuroissa ja haluaa nähdä yhdellä silmäyksellä, mitä treenejä tänään tai tiettynä päivänä on tarjolla. ✏️ *Lisää oma motivaatio: miksi juuri nämä seurat ja tämä ongelma?*

**Ongelma:** Seurojen aikataulut ovat kahdella eri verkkosivulla eri muodoissa, eikä kumpikaan ole mobiiliystävällinen.

**Tärkeimmät toiminnot:**
- valitun päivän treenit molemmista seuroista aikajärjestyksessä (päivänvaihto nuolilla, "Tänään")
- seurasuodatin (Kaikki / TKA / TamTKD)
- treenin tietonäkymä (aika, kesto, paikka) ja "Avaa seuran sivulla"
- lataus-, tyhjä- ja virhetila sekä varoitus, jos toisen seuran tietoja ei saatu

**Teknologia ja valinnan perustelu:**
- **Kotlin + Jetpack Compose + Material 3**: kurssin pääteknologia. ✏️ *Miksi tämä eikä esim. React Native tai Flutter (viikko 1)?*
- **Python + Flask -backend**: pohjana oma aiempi projekti `harjoitus_kalenteri` (kevät 2026), joka scrapeaa seurojen sivut. Tässä työssä sen päälle tehtiin JSON-rajapinta.
- **Miksi parsinta on palvelimella:** seurojen HTML-rakenne voi muuttua, ja silloin korjaus tehdään yhteen paikkaan ilman uutta sovellusversiota. Mobiilisovellus käyttää siistiä REST-rajapintaa, mikä vastaa kurssilla harjoiteltua Retrofit-mallia. *Tämä toteutui käytännössä: TamTKD uudisti sivustonsa työn aikana, ja korjaus tehtiin vain backendiin (ks. luku 4).*

**Rajattu tarkoituksella pois:** kirjautuminen, ilmoittautuminen treeneihin, push-ilmoitukset, muut seurat ja offline-tallennus. ✏️ *Perustele lyhyesti: aika, laajuus, "pieni ja toimiva".*

---

## 2. Tekninen toteutus

### 2.1 Arkkitehtuuri

```
[Seurojen verkkosivut] --HTML--> [Flask-backend] --JSON/REST--> [Android-sovellus (Compose + Retrofit)]
```

Android-sovelluksen kerrokset:

```
PaivaScreen / TreeniDetailScreen   (Compose UI: näyttää tilan, välittää klikkaukset)
          │  uiState (StateFlow)        ▲ edellinenPaiva(), valitseSeura(), ...
          ▼                             │
     TreeniViewModel                 (tila: päivä, suodatin, UiState; haku korutiinissa)
          │
     TreeniRepository                (rajapinta; testeissä fake)
          │
     TreeniApi (Retrofit)            GET /api/treenit?pvm=YYYY-MM-DD
```

Riippuvuudet kootaan `AppContainer`-olioon (yksinkertainen korvike Hiltille), ja ViewModel saa repositoryn factoryn kautta.

### 2.2 Näkymät ja navigointi

| Päivänäkymä | Tietonäkymä | Tyhjä tila | Virhetila |
|---|---|---|---|
| ![](kuvat/01_kaynnistys_tanaan.png) | ![](kuvat/04a_tietonakyma_tamtkd.png) | ![](kuvat/07a_tyhja_jouluaatto.png) | ![](kuvat/06a_flask_alhaalla_virhe.png) |

- **Näkymä 1, `PaivaScreen`:** yläpalkissa päivämäärä ("to 17.12.2026"), nuolet ja "Tänään"; FilterChip-suodatin; `LazyColumn`-korttilista.
- **Näkymä 2, `TreeniDetailScreen`:** nimi, seura, päivämäärä, kellonaika, kesto, paikka ja "Avaa seuran sivulla" (`Intent.ACTION_VIEW`).
- **Navigointi:** Navigation Compose, reitit `paiva` ja `treeni/{treeniId}`. Navigoinnissa välitetään vain treenin **id**, ja tietonäkymä hakee treenin jaetun ViewModelin jo ladatusta listasta (ei uutta verkkokutsua).

✏️ *Selitä omin sanoin, miksi välitetään id eikä koko oliota.*

### 2.3 Tila: UiState ja ViewModel

```kotlin
sealed interface TreeniUiState {
    data object Loading : TreeniUiState
    data class Success(val treenit: List<TreeniDto>, val varoitukset: List<String>) : TreeniUiState
    data class Empty(val varoitukset: List<String>) : TreeniUiState
    data class Error(val viesti: String) : TreeniUiState
}
```

- `TreeniViewModel` pitää `uiState`-, `valittuPaiva`- ja `valittuSeura`-StateFlow't. Compose lukee ne `collectAsStateWithLifecycle()`-funktiolla.
- Seurasuodatus tehdään ViewModelissa jo ladatusta datasta.
- Kun päivää vaihdetaan, edellinen haku perutaan (`hakuJob?.cancel()`), jotta hidas vanha vastaus ei ylikirjoita uutta.
- `IOException`, `HttpException` ja `SerializationException` muutetaan `Error`-tilaksi suomenkielisellä viestillä; sovellus ei kaadu.
- ViewModel säilyy näytön käännön yli (testattu).

✏️ *Kerro, miksi sealed interface on tähän parempi kuin esim. kolme erillistä muuttujaa (`isLoading`, `error`, `data`), joita käytettiin viikon 3 weatherappissa.*

### 2.4 Data: Flask JSON API ja Retrofit

- `GET /api/treenit?pvm=2026-12-17` → `{ "pvm", "treenit": [...], "varoitukset": [...] }`
- 400 väärästä päivämäärästä, 502 jos kumpaakaan seuraa ei saatu. Jos vain toinen epäonnistuu, palautetaan toisen treenit + varoitus.
- Seurojen sivut pidetään välimuistissa 10 min.
- TKA: kalenterisivu + sivun oma viikkovalitsin (`?date-select=52/2026`). TamTKD: sivulle upotettu myClub-kalenteri, jonka tapahtumat ovat JSONina.
- Android: `TreeniApi` (Retrofit-rajapinta, `suspend`-funktio) + `kotlinx.serialization`-muunnin + `@Serializable`-DTO:t.

### 2.5 Kirjastot

| Kirjasto | Käyttö |
|---|---|
| Jetpack Compose + Material 3 | käyttöliittymä |
| Navigation Compose | näkymien välinen navigointi |
| Lifecycle ViewModel + runtime-compose | tila, `viewModelScope`, `collectAsStateWithLifecycle` |
| Retrofit 3 + converter-kotlinx-serialization | REST-kutsut |
| kotlinx.serialization | JSON ↔ Kotlin-oliot |
| JUnit 4 + kotlinx-coroutines-test | ViewModelin yksikkötestit |
| Flask, requests, BeautifulSoup, lxml | backend |
| pytest | backendin testit |

### 2.6 Verkkoasetukset

- `INTERNET`-lupa manifestissa.
- Salaamaton HTTP sallitaan **vain** kehitysosoitteille `10.0.2.2` ja `localhost` (`network_security_config.xml`), ei koko sovellukselle (`usesCleartextTraffic="true"` olisi sallinut sen kaikkiin osoitteisiin).
- OkHttp: yhteyden aikakatkaisu 10 s, lukemisen 20 s.
- `targetSdk = 36`, koska Android 17 (API 37) estää paikallisverkon osoitteet (kuten emulaattorin 10.0.2.2) sovelluksilta, jotka kohdistuvat API 37:ään (ks. luku 4).

### 2.7 Testaus

Tarkemmin: [testaus.md](testaus.md).
- 8 käsin testattua tilannetta emulaattorilla, kaikki läpi (+ 2 lisätestiä), kuvat kansiossa `kuvat/`.
- Android-yksikkötestit 15/15 (ViewModel fake-repositorylla: Success, Empty, Error, suodatin, kilpatilanne, uudelleenyritys, HTTP 502 …).
- Backendin pytest-testit 17/17 (parserit tallennettuja sivuja vasten, rajapinnan virhetilanteet).

---

## 3. Eteneminen

> ✏️ Kirjoita tämä luku **todenmukaisesti** omin sanoin. Alla tosiasiat, joiden päälle voit rakentaa.

**Tosiasiat:**
- Scraper-backend `harjoitus_kalenteri` (Flask-verkkosivu, joka näyttää molempien seurojen päivän treenit) on tehty aiemmin omana projektina keväällä 2026. Siinä korjattiin mm. TamTKD:n "Klo"-rivien katkeamisbugi.
- Mobiilisovellus ja JSON-rajapinta tehtiin pääosin **viimeisenä iltana ennen palautusta (ke 16.12.2026)** AI-agentin (Claude Code) avulla kirjallisen ohjeen pohjalta. Viimeistely, koodin läpikäynti ja dokumentit tehtiin to 17.12. aamulla.
- Illan työvaiheet: (1) backend: TamTKD:n sivu oli muuttunut, joten tehtiin uusi parseri ja JSON-rajapinta; (2) Android-sovellus; (3) yksikkötestit; (4) emulaattoritestit, joissa löytyi kaksi ympäristöongelmaa (ääkköset polussa ja Android 17:n paikallisverkkorajoitus); (5) dokumentaatio.

✏️ *Omat muistikuvat:*
- *Milloin projektin idea syntyi? Harkitsitko muita aiheita?*
- *Mitä kurssin viikkoharjoituksista hyödynsit? (esim. viikko 2: Retrofit + JSONPlaceholder, viikko 3: weatherapp, kaksi näkymää + navigointi + ViewModel-tilat)*
- *Miten aika jakautui viikoille? Mitä teit ennen viimeistä iltaa?*

---

## 4. AI:n käyttö ja arviointi

**Työkalu ja tapa:** Claude Code -agentti. Kirjoitin agentille ohjeen, jossa olivat vaatimukset, arkkitehtuuri, rajapinnan muoto, testauslista ja periaatteet ("pieni ja toimiva", ei raskasta arkkitehtuuria, ei reflektiota opiskelijan puolesta). Agentti teki pohjatyön itsenäisesti, ja kävin sen läpi ✏️ *(miten? mitä tarkistit itse?)*.

**Miten tarkistin toimivuuden:** käsin tehdyt testit emulaattorilla kuvineen, yksikkötestit, curl-kutsut rajapintaan ja vähintään yhden treenin vertaaminen seuran omaan sivuun. ✏️ *Lisää oma osuutesi.*

Alla neljä esimerkkiä (koko loki: [ai_loki.md](ai_loki.md)).

### Esimerkki 1: Lähdesivu oli muuttunut (TamTKD → myClub)

- **Tehtävä:** JSON-rajapinta olemassa olevan scraperin päälle.
- **Ohje agentille:** "Älä kirjoita parsintaa uudelleen. Käytä olemassa olevaa logiikkaa… Varmista curlilla, että rajapinta palauttaa oikeaa dataa."
- **AI:n ehdotus:** Vanha TamTKD-parseri ei löytänyt mitään. Agentti selvitti, että sivu oli uudistettu ja aikataulu on myClub-upotus, jonka HTML sisältää tapahtumat JSONina, ja kirjoitti sille uuden parserin. Agentti yritti myös kutsua myClubin sisäistä rajapintaa muiden kuukausien hakemiseksi, mutta se hylättiin, ja käytetään vain seuran julkisesti linkittämää upotussivua.
- **Arvio:** Hyväksytty. Poikkeama ohjeesta ("älä kirjoita parsintaa uudelleen") oli perusteltu, koska vanha lähde oli kadonnut. Rajoitus (vain kuluva kuukausi) kerrotaan käyttäjälle varoituksena.
- **Testaus:** curl, pytest tallennettua sivua vasten, emulaattori.
- **Opittu:** ✏️

### Esimerkki 2: Emulaattori ei saanut yhteyttä (Android 17)

- **Tehtävä:** yhteys `http://10.0.2.2:5000`.
- **AI:n ehdotus:** network security config vain kehitysosoitteille. Kun yhteys aikakatkaistiin, agentti lisäsi lokituksen, kokeili ensin Wi-Fin poistamista (ei auttanut, hylätty) ja totesi sitten kokeilulla, että `targetSdk 37` estää paikallisverkon osoitteet. Ratkaisu: `targetSdk 36`.
- **Arvio:** Hyväksytty perusteluineen. Tuotannossa backend olisi HTTPS:llä julkisessa osoitteessa.
- **Testaus:** Flaskin loki + lista emulaattorilla.
- **Opittu:** ✏️

### Esimerkki 3: Kilpatilanne päivänvaihdossa ja testin varmistaminen

- **Tehtävä:** vanha hidas vastaus ei saa ylikirjoittaa uutta päivää.
- **AI:n ehdotus:** `hakuJob?.cancel()` + yksikkötesti virtuaaliajalla (hidas 5 s haku vs. nopea 0,1 s).
- **Arvio:** Hyväksytty. Testin hyödyllisyys varmistettiin mutaatiotestillä: kun `cancel()` poistettiin, testi kaatui (`expected [uusi] but was [vanha]`).
- **Opittu:** ✏️

### Esimerkki 4: AI:n väärä päätelmä, joka paljastui käsin tarkistamalla

- **Tehtävä:** TKA:n treenit myös tuleville viikoille.
- **AI:n ensimmäinen päätelmä:** "TKA:n sivulla on vain kuluva viikko" (navigointia etsittiin vain kalenteriosion sisältä).
- **Korjaus:** Selaimessa tehty käsin tarkistus paljasti viikkovalitsimen (`?date-select=52/2026`), ja se otettiin käyttöön.
- **Arvio:** Ensimmäinen ratkaisu hylättiin. AI:n "ei ole mahdollista" -päätelmään ei voinut luottaa sellaisenaan.
- **Opittu:** ✏️

---

## 5. Loppureflektio

> ✏️ Vastaa itse. Apukysymykset ovat vain ajatusten herättelyyn. Poista ne lopullisesta versiosta.

**Mikä onnistui parhaiten ja miksi?**
*Apukysymyksiä: Mikä ominaisuus tuntuu valmiilta? Toimiko backendin ja sovelluksen työnjako niin kuin suunniteltiin?*

**Mikä oli teknisesti vaikeinta?**
*Apukysymyksiä: Lähdesivujen muuttuminen? Emulaattorin verkko? Korutiinit ja tilan hallinta? Mitä et olisi ratkaissut ilman apua?*

**Mikä oli tärkein mobiilisovelluskehityksestä opittu asia?**
*Apukysymyksiä: UiState-malli, ViewModelin elinkaari (kääntö), verkkoturvallisuus (cleartext), Android-versioiden muutokset?*

**Missä AI auttoi eniten? Missä siihen ei voinut luottaa sellaisenaan?**
*Apukysymyksiä: Vrt. esimerkit 2 ja 4 yllä. Mitä tarkistit itse?*

**Miten tarkistit AI-avusteisen työn toimivuuden?**
*Apukysymyksiä: Mitkä testit ajoit tai katsoit itse? Kävitkö koodin läpi? Pystytkö selittämään ViewModelin, UiStaten, Retrofit-kutsun ja navigoinnin?*

**Miten työ jakautui kolmelle viikolle?**

**Kasautuiko paljon työtä viimeiselle viikolle? Miksi?**

**Mitä muuttaisit seuraavan projektin aikataulussa tai työskentelytavassa?**

---

## Liite: kuvakaappaukset

Kaikki testikuvat: `docs/kuvat/` (nimetty testitapausten mukaan, ks. [testaus.md](testaus.md)).
