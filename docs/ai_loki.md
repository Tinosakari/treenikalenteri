# AI-käytön loki

Työkalu: **Claude Code** (AI-agentti, desktop-sovellus). Agentille annettiin kirjallinen ohje (`Agentin ohje: Treenikalenteri-mobiilisovellus`), jossa olivat vaatimukset, arkkitehtuuri, rajapinnan muoto ja testauslista. Agentti teki pohjatyön itsenäisesti 16.12.2026 illalla. Viimeistely ja läpikäynti tehdään yhdessä 17.12. aamulla.

Alla merkittävimmät kohdat. Kohdat 1, 3, 4 ja 5 ovat niitä, joissa **ensimmäinen ratkaisu tai oletus ei toiminut**. Ne sopivat parhaiten päiväkirjan 2–4 esimerkiksi.

> ✏️ "Mitä opittiin" -kohdat ovat agentin luonnoksia. Muokkaa ne omin sanoin ennen kuin käytät niitä päiväkirjassa.

---

## 1. TamTKD:n aikataulu oli kadonnut sivulta (sivuston uudistus)

- **Tehtävä:** lisätä JSON-rajapinta olemassa olevan scraperin päälle.
- **Prompti / ohje:** "Älä kirjoita parsintaa uudelleen. Käytä olemassa olevaa logiikkaa ja lisää sen päälle JSON-rajapinta." + "Varmista: curl … palauttaa oikeaa dataa."
- **AI:n havainto ja muutos:** Vanhaa parseria ajettaessa TKA toimi, mutta TamTKD palautti aina "Tämän päivän osiota ei löytynyt". Agentti tulosti sivun tekstirivit ja huomasi, että TamTKD oli uudistanut sivustonsa: aikataulua ei ollut enää tekstinä, vaan sivulla oli myClub-palvelun upotus (`<div class="myclub-embed" data-url=…>`). Upotuksen HTML:ssä tapahtumat ovat valmiiksi JSONina (`data-react-props`). Agentti kirjoitti uuden funktion `parse_tamtkd_myclub` ja jätti vanhan "Klo"-korjauksen sisältävän funktion paikalleen kommentin kera.
- **Arvio:** Hyväksytty. Ohjeen "älä kirjoita parsintaa uudelleen" -periaatteesta jouduttiin poikkeamaan TamTKD:n osalta, koska lähde oli muuttunut. Agentti yritti ensin kutsua myClubin sisäistä kalenterirajapintaa (`/events/for_calendar`) muiden kuukausien hakemiseksi, mutta se **hylättiin**: käytetään vain julkista upotussivua, jonka seura itse linkittää sivullaan. Seurauksena TamTKD:n dataa saadaan vain kuluvalta kuukaudelta, ja tämä kerrotaan käyttäjälle varoituksena.
- **Miten testattiin:** curl-haku oikeaa dataa vasten; pytest-testit tallennettua upotussivua vasten (torstain 3 treeniä loppuaikoineen).
- **Mitä opittiin (luonnos):** Tämä osoitti käytännössä, miksi parsinta kannattaa pitää palvelimella. Lähdesivu muuttui kesken projektin, ja korjaus tehtiin vain backendiin, eikä mobiilisovellukseen tarvinnut koskea.

## 2. myClubin kuukaudet ovat 0-pohjaisia

- **Tehtävä:** muuntaa myClubin ajat (`"start": [2026, 11, 17, 18, 0]`) päivämääriksi.
- **AI:n ehdotus:** Agentti huomasi, että ensimmäinen haku päiville "12" ei löytänyt mitään. Data alkoi `[2026, 10, 30]` ja päättyi `[2027, 0, 3]`. Kuukausi 0 ei ole mahdollinen, joten kuukaudet ovat JavaScriptin tapaan 0-pohjaisia (0 = tammikuu).
- **Arvio:** Hyväksytty sen jälkeen, kun asia oli tarkistettu: 30.11.2026 on maanantai ja 3.1.2027 sunnuntai, eli jakso on täsmälleen joulukuun kuukausinäkymän ruudukko (ma–su). Muunnos `kuukausi + 1` on omassa funktiossaan `myclub_aika`, ja siinä on kommentti.
- **Miten testattiin:** pytest `test_tamtkd_kuukausi_on_nollapohjainen`; sovelluksessa ke 16.12. "Potkutreeni 19:00–20:30".
- **Mitä opittiin (luonnos):** Ulkoisen datan muotoa ei kannata olettaa. Pieni järkevyystarkistus (onko viikonpäivä oikein?) paljastaa virheen nopeasti.

## 3. Oletus "TKA:n sivulla näkyy vain kuluva viikko" oli väärä

- **Tehtävä:** saada TKA:n treenit myös muille kuin kuluvan viikon päiville.
- **AI:n ensimmäinen ratkaisu:** Agentti etsi viikkonavigointia kalenteriosion (`div.fibo-schedule`) sisältä, ei löytänyt sitä ja päätteli, että vain kuluva viikko on saatavilla. Rajapinta palautti muille päiville varoituksen.
- **Korjaus:** Kun yksi treeni tarkistettiin käsin selaimella, sivulla näkyi "Valitse viikko" -pudotusvalikko. Se on GET-lomake (`date-select=52/2026`), ja se oli kalenteriosion *ulkopuolella*. Agentti lisäsi funktion `tka_viikon_url`, joka muodostaa ISO-viikon (`date.isocalendar()`).
- **Arvio:** Ensimmäinen ratkaisu **hylättiin**, korjattu hyväksytty. Käsin tarkistus selaimessa paljasti puutteen, jota koodi ei olisi paljastanut.
- **Miten testattiin:** selaimessa viikko 52 (jouluaatto tyhjä); pytest `test_tka_viikon_url_iso_viikko` (myös viikko 53/2026 ja 01/2027); sovelluksessa 4.1.2027 näkyi TKA:n treenit.
- **Mitä opittiin (luonnos):** AI:n päätelmä "ominaisuutta ei ole" perustui liian kapeaan hakuun. Käsin tehty tarkistus lähteestä kannattaa aina.

## 4. Emulaattori ei saanut yhteyttä backendiin (cleartext ja Android 17)

- **Tehtävä:** yhteys emulaattorista Flaskiin osoitteeseen `http://10.0.2.2:5000`.
- **Prompti / ohje:** "Salli cleartext HTTP vain kehitysosoitteille network_security_config.xml:llä (10.0.2.2 ja localhost). Älä laita usesCleartextTraffic="true" koko sovellukselle."
- **AI:n ratkaisu, vaihe 1:** `network_security_config.xml`, jossa `base-config cleartextTrafficPermitted="false"` ja poikkeus vain kahdelle kehitysosoitteelle. Perustelu: `usesCleartextTraffic="true"` sallisi salaamattoman HTTP:n mihin tahansa osoitteeseen.
- **Ongelma:** Sovellus näytti virhetilan, vaikka Flask vastasi koneella, ja Flaskin lokiin ei tullut yhtään pyyntöä. Agentti lisäsi ViewModeliin `Log.w`-lokituksen ja löysi syyn: `SocketTimeoutException: failed to connect to /10.0.2.2 (port 5000) from /10.0.2.16`.
- **Väärä ensimmäinen hypoteesi:** "Wi-Fi-liitäntä (wlan0) ei reititä 10.0.2.2:een." Wi-Fi kytkettiin pois, mutta yhteys aikakatkaistiin edelleen (nyt eth0:n kautta). Hypoteesi **hylättiin**.
- **Oikea syy:** Emulaattorin komentorivi (`nc 10.0.2.2 5000`) pääsi läpi, mutta sovellus ei, joten kyse oli sovelluskohtaisesta estosta. Android 17 (API 37) rajoittaa sovelluksia, jotka kohdistuvat API 37:ään, ottamasta yhteyttä paikallisverkon osoitteisiin ilman erillistä lupaa. Kokeilu `targetSdk = 36` kopiossa toi pyynnön heti perille.
- **Arvio:** `targetSdk = 36` hyväksytty, perustelu kommenttina `build.gradle.kts`:ssä. Tuotannossa backend olisi julkisessa osoitteessa HTTPS:llä, jolloin rajoitus ei koskisi sovellusta. Vaihtoehto (paikallisverkkoluvan pyytäminen ajonaikaisesti) olisi lisännyt monimutkaisuutta pelkkää kehityskäyttöä varten.
- **Miten testattiin:** Flaskin lokiin tuli `GET /api/treenit?pvm=2026-12-16 200`, ja lista näkyi emulaattorilla sekä Wi-Fin että mobiilidatan kautta.
- **Mitä opittiin (luonnos):** Lokitus on vianetsinnän perusta, sillä ilman `Log.w`-riviä virhe näkyi vain yleisenä viestinä. Lisäksi: uusi Android-versio voi muuttaa verkkokäyttäytymistä kohdetason (targetSdk) perusteella.

## 5. Päivänvaihdon kilpatilanne ja sen testaaminen

- **Tehtävä:** "Peruuta edellinen haku, jos päivää vaihdetaan nopeasti (`Job?.cancel()`), jotta vanha vastaus ei ylikirjoita uutta."
- **AI:n ratkaisu:** `hakuJob?.cancel()` ennen uutta hakua; `CancellationException` heitetään eteenpäin (sitä ei käsitellä virheenä). Testi `nopeaPaivanvaihto_vanhaVastausEiYlikirjoitaUutta`: fake-repositoryssa tämän päivän haku kestää 5 s ja huomisen 0,1 s. Päivä vaihdetaan kesken hitaan haun.
- **Arvio:** Hyväksytty. Testin arvo **varmistettiin mutaatiotestillä**: kun `cancel()`-rivi poistettiin, testi kaatui (`expected:<[uusi]> but was:<[vanha]>`). Ilman tätä tarkistusta ei olisi tiedetty, testaako testi oikeasti mitään.
- **Miten testattiin:** yksikkötesti + mutaatiotesti; emulaattorilla 12 nopeaa napautusta peräkkäin, ja lopputila oli oikea (ma 4.1.2027).
- **Mitä opittiin (luonnos):** Korutiinitestien virtuaaliaika (`advanceTimeBy`, `advanceUntilIdle`) tekee ajoitusriippuvaisesta tilanteesta toistettavan.

## 6. Yksikkötestit eivät käynnistyneet: ääkköset polussa

- **Ongelma:** Android Gradle -plugin kieltäytyi buildaamasta ("Your project path contains non-ASCII characters"). Agentti lisäsi `android.overridePathCheck=true`, ja sovellus buildasi, mutta yksikkötestit kaatuivat `ClassNotFoundException`-virheeseen.
- **Väärä ensimmäinen yritys:** `subst T:` -virtuaaliasema ASCII-polulla. Tämä **ei toiminut**, koska Gradle muuttaa polun takaisin oikeaksi (kanoniseksi).
- **Diagnoosi:** Projekti kopioitiin ASCII-polkuun, ja siellä kaikki 15 testiä menivät läpi. Syy oli siis polku (Windowsin merkistö Cp1252 vs. UTF-8).
- **Korjaus:** `app/build.gradle.kts` ohjaa build-kansion polkuun `%USERPROFILE%\.treenikalenteri-build`, jos projektin polussa on ei-ASCII-merkkejä. Bonuksena OneDrive ei enää synkronoi tuhansia build-tiedostoja.
- **Arvio:** Hyväksytty. Vaihtoehto olisi ollut siirtää koko projekti ASCII-polkuun.

## 7. UiState sealed interfacena, ja Empty-tilaan varoitukset

- **Ohje:** `sealed interface: Loading, Success(treenit, varoitukset), Empty, Error(viesti)`.
- **AI:n muutos:** `Empty` sai parametrin `varoitukset`. Muuten käyttäjä näkisi esim. tammikuun päivälle "Ei treenejä", vaikka todellinen syy on se, että TamTKD:n dataa ei saatu.
- **Arvio:** Hyväksytty. Sealed interface pakottaa käsittelemään kaikki tilat `when`-lausekkeessa (kääntäjä valittaa puuttuvasta haarasta).
- **Miten testattiin:** `tyhjaLista_tilaOnEmpty` tarkistaa, että varoitus kulkee mukana; emulaattorikuva `09_varoitus_tamtkd_tammikuu.png`.

## 8. Pieni oma virhe ennen käännöstä

- **AI:n ensimmäinen versio:** ViewModelin konstruktorissa oli parametri `tanaan: () -> LocalDate` ja samalla nimellä julkinen funktio `tanaan()`. Kotlinissa kutsu `tanaan()` viittaa ensisijaisesti jäsenfunktioon, joten alustus `MutableStateFlow(tanaan())` olisi kutsunut väärää funktiota. Koodi ei olisi kääntynyt, koska funktio palauttaa `Unit` eikä `LocalDate`.
- **Korjaus:** Agentti huomasi ristiriidan itse ennen käännöstä ja nimesi parametrin `nykyinenPaiva`:ksi.
- **Mitä opittiin (luonnos):** Myös AI:n tuottama koodi kannattaa lukea läpi. Samannimiset jäsenet ovat helppo virhelähde.
