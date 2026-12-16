# Testaus

Testiympäristö: Windows 11, Python 3.11.9, Flask 3.1.3, Android Studio (AGP 9.4.1, Gradle 9.6.0), emulaattori *Medium Phone* (Android 17, API 37, 1080×2400). Testit ajettu 16.12.2026 noin klo 19.00–19.40.

## 1. Käsin testatut tilanteet (emulaattori + oikea backend)

Kuvat ovat kansiossa [`kuvat/`](kuvat/).

| # | Tilanne | Odotettu tulos | Tulos | Kuva |
|---|---|---|---|---|
| 1 | Sovellus käynnistyy | Tämän päivän (ke 16.12.2026) treenit näkyvät | ✅ Läpi. 7 treeniä (6 TKA, 1 TamTKD), aikajärjestyksessä | `01_kaynnistys_tanaan.png` |
| 2 | Päivän vaihto eteen ja taakse | Lista päivittyy, latausilmaisin näkyy hetken | ✅ Läpi. Latausilmaisin näkyi, seuraava päivä (to 17.12.) latautui, paluu ke 16.12. toimi | `02a_paivan_vaihto_lataus.png`, `02b_paivan_vaihto_seuraava.png`, `02c_paivan_vaihto_takaisin.png` |
| 3 | Suodatin TKA / TamTKD / Kaikki | Lista suodattuu oikein | ✅ Läpi. TKA: 8 treeniä, TamTKD: 3 treeniä, Kaikki: 11. Suodatus ei tehnyt uutta verkkokutsua | `03a_suodatin_tka.png`, `03b_suodatin_tamtkd.png`, `03c_suodatin_kaikki.png` |
| 4 | Treenin napautus | Tietonäkymä oikeilla tiedoilla, takaisin toimii | ✅ Läpi. TamTKD-treenillä kesto 1 h 30 min; TKA-treenillä "Loppuaika ei tiedossa". Takaisin-nuoli palasi listaan, ja suodatin säilyi | `04a_tietonakyma_tamtkd.png`, `04b_tietonakyma_tka.png`, `04c_takaisin_listaan.png` |
| 5 | "Avaa seuran sivulla" | Selain avautuu oikealle sivulle | ✅ Läpi. Chrome avasi TKA:n sivun treenille "Elite Muaythai/MMA/SW, Torstai 17.12.2026 16:30". Takaisin-painike palasi sovellukseen | `05_selain_avautui.png` |
| 6 | Flask sammutettu | Error-tila ja "Yritä uudelleen"; Flask päälle, uudelleenyritys toimii | ✅ Läpi. Viesti "Aikataulua ei saatu haettua. Tarkista yhteys." (logcat: `ECONNREFUSED`). Flaskin käynnistyksen jälkeen "Yritä uudelleen" latasi pe 18.12. treenit | `06a_flask_alhaalla_virhe.png`, `06b_uudelleenyritys_onnistui.png` |
| 7 | Päivä, jolla ei treenejä (jouluaatto 24.12.) | Empty-tila | ✅ Läpi. "Ei treenejä tälle päivälle". Lisäksi suodatettu tyhjä tila (ke 23.12., TamTKD): "Ei TamTKD:n treenejä tänä päivänä" | `07a_tyhja_jouluaatto.png`, `07b_tyhja_suodatettu.png` |
| 8 | Näytön kääntö | Valittu päivä ja suodatin säilyvät | ✅ Läpi. Ma 4.1.2027 + TKA säilyivät vaaka- ja pystyasennossa. Flaskin lokiin ei tullut uutta pyyntöä (ViewModel säilyi) | `08a_ennen_kaantoa.png`, `08b_kaannetty_vaaka.png`, `08c_takaisin_pysty.png` |
| 9 | Lisä: päivä, jolle TamTKD:n dataa ei ole (ma 4.1.2027) | TKA:n treenit + varoitus | ✅ Läpi. Keltainen huomautus: "TamTKD:n sivulla näkyy vain kuluvan kuukauden aikataulu…" | `09_varoitus_tamtkd_tammikuu.png` |
| 10 | Lisä: nopea päivänvaihto (12 napautusta peräkkäin) | Lopuksi näkyy viimeisen päivän data | ✅ Läpi. Näkyi ma 4.1.2027 oikeilla treeneillä | (sama kuin 9) |

## 2. Yksikkötestit

### Android (JUnit + kotlinx-coroutines-test, fake-repository)

`mobile/app/src/test/.../TreeniViewModelTest.kt` ja `MuotoiluTest.kt`, ajettu komennolla `gradlew testDebugUnitTest`: **15/15 läpi**.

| Testi | Mitä varmistaa |
|---|---|
| `onnistunutHaku_tilaOnSuccess` | Pääkäyttötapaus: Loading → Success |
| `tyhjaLista_tilaOnEmpty` | Tyhjä lista → Empty, varoitukset mukana |
| `ioException_tilaOnError` | Poikkeustilanne: verkkovirhe → Error, ei kaatumista |
| `seurasuodatin_naytetaanVainValitunSeuranTreenit` | Suodatin näyttää vain valitun seuran treenit, ilman uutta hakua |
| `suodatinPiilottaaKaikki_tilaOnEmpty` | Suodatettu tyhjä lista → Empty |
| `nopeaPaivanvaihto_vanhaVastausEiYlikirjoitaUutta` | Kilpatilanne: hidas vanha vastaus ei ylikirjoita uutta (Job perutaan) |
| `yritaUudelleen_virheenJalkeenOnnistuu` | Error → Yritä uudelleen → Success |
| `http502_tilaOnErrorSelkeallaViestilla` | HTTP 502 → ymmärrettävä virheviesti |
| `haeTreeni_loytaaIdllaJaPalauttaaNullTuntemattomalle` | Tietonäkymä löytää treenin id:llä |
| `paivanvaihto_eteenTaakseJaTanaan` | Päivänvaihtofunktiot |
| `MuotoiluTest` (5 kpl) | "to 17.12.2026", kesto "1 h 30 min", aikaväli |

**Testin oma varmistus (mutaatiotesti):** `hakuJob?.cancel()`-rivi poistettiin väliaikaisesti, ja kilpatilannetesti kaatui viestiin `expected:<[uusi]> but was:<[vanha]>`. Testi siis oikeasti havaitsee virheen, jota sen kuuluu testata. Rivi palautettiin.

### Backend (pytest)

`backend/tests/`, ajettu komennolla `python -m pytest`: **17/17 läpi**. Parserit testataan 16.12.2026 tallennettuja HTML-sivuja vasten (ei verkkoa), ja rajapinta Flaskin test clientillä niin, että seurojen haut on korvattu.

- TKA: torstain 8 treeniä, salin erottelu nimestä, päivä jota ei ole sivulla, rakenteen muuttuminen → virhe, ISO-viikon URL (myös viikko 53)
- TamTKD: myClub-upotuksen löytyminen, torstain 3 treeniä loppuaikoineen, 0-pohjainen kuukausi, joulupäivä tyhjä, jakson ulkopuolinen päivä
- API: `/api/health`, 400 (puuttuva / väärä pvm), lajittelu, tyhjä lista ≠ virhe, toisen seuran virhe → varoitus, molempien virhe → 502

## 3. Backendin tarkistus oikeaa dataa vasten

- `curl "http://localhost:5000/api/treenit?pvm=2026-12-17"` palautti 11 treeniä (8 TKA + 3 TamTKD).
- Tarkistettu käsin TKA:n sivulta selaimella: "Torstai 17.12. – 19:00 Nyrkkeily (Kehä)" löytyy sivulta ja rajapinnasta (`tka-4521`, paikka "Kehä").
- TKA viikko 52 tarkistettu selaimella (`?date-select=52/2026`): to 24.12., pe 25.12. ja la 26.12. ovat tyhjiä, joten jouluaaton tyhjä tila on oikea tulos.
- Lähteen oma epäjohdonmukaisuus: TamTKD:n 22.12. tapahtuman otsikko on "Vapaavuoro 17-21", mutta myClubin aika on 12:00–13:00. Sovellus näyttää lähteen datan sellaisenaan; kyse ei ole parserin virheestä.

## 4. Löydetyt ja korjatut ongelmat testauksen aikana

| Ongelma | Syy | Korjaus |
|---|---|---|
| TamTKD:n treenejä ei löytynyt lainkaan | TamTKD uudisti sivustonsa; aikataulu on nyt myClub-upotus | Uusi parseri upotuksen JSONille (`parse_tamtkd_myclub`) |
| TKA näytti vain kuluvan viikon | Haettiin vain oletussivu | Käytetään sivun omaa viikkovalitsinta (`?date-select=`) |
| Yksikkötestit: `ClassNotFoundException` | Ääkköset projektin polussa (Windows) | Build-kansio ASCII-polkuun (`app/build.gradle.kts`) |
| Sovellus ei saanut yhteyttä 10.0.2.2:een (aikakatkaisu) | Android 17 estää paikallisverkon osoitteet sovelluksilta, joiden targetSdk on 37 | `targetSdk = 36` (perustelu kommentissa) |
| Lista jäi vierityskohtaan suodattimen vaihdon jälkeen | LazyColumnin tila säilyi | `key(valittuPaiva, valittuSeura)` nollaa listan |

## 5. Testaamatta / tiedossa olevat rajoitukset

- Oikealla puhelimella ei testattu (vain emulaattori).
- Tumma teema on määritelty, mutta sitä ei testattu erikseen.
- Prosessin kuolema (Android tyhjentää sovelluksen muistin taustalla) tietonäkymässä: koodissa on käsittely ("Treeniä ei löytynyt"), mutta sitä ei testattu.
