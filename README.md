# Treenikalenteri

Android-sovellus, joka näyttää kahden tamperelaisen kamppailuseuran, **Tampereen Kamppailuakatemian (TKA)** ja **Tampereen Taekwon-Do Seuran (TamTKD)**, harjoitukset päivittäin yhdessä näkymässä. Se on tehty urheilijalle, joka treenaa molemmissa seuroissa ja haluaa nähdä yhdellä silmäyksellä, mitä treenejä tänään tai tiettynä päivänä on tarjolla. Seurojen aikataulut ovat kahdella eri verkkosivulla eri muodoissa, eikä kumpikaan ole mobiiliystävällinen.

Harjoitustyö: Sovellusohjelmoinnin jatkokurssi (TAMK), Mobiilisovellusprojekti.

<p>
  <img src="docs/kuvat/01_kaynnistys_tanaan.png" width="240" alt="Päivän treenit">
  <img src="docs/kuvat/04a_tietonakyma_tamtkd.png" width="240" alt="Treenin tiedot">
  <img src="docs/kuvat/06a_flask_alhaalla_virhe.png" width="240" alt="Virhetila">
</p>

## Arkkitehtuuri

```
[Seurojen verkkosivut] --HTML--> [Flask-backend] --JSON/REST--> [Android-sovellus (Compose + Retrofit)]
```

- **backend/** – Python + Flask. Hakee seurojen sivut, parsii treenit ja tarjoaa ne JSON-rajapintana. Scraper-osa on tekijän aiempi oma projekti (`harjoitus_kalenteri`), jonka päälle tässä työssä tehtiin JSON-rajapinta.
- **mobile/** – Kotlin, Jetpack Compose, Material 3, Navigation Compose, ViewModel + StateFlow, Retrofit + kotlinx.serialization.

Parsinta tehdään palvelimella, koska seurojen HTML-rakenne voi muuttua. Silloin korjaus tehdään yhteen paikkaan ilman uutta sovellusversiota. Näin kävi tämän työn aikana: TamTKD uudisti sivustonsa, ja korjaus tehtiin pelkästään backendiin.

## Käynnistys

### 1. Backend (pitää olla käynnissä, kun sovellusta käytetään)

PowerShellissä:

```powershell
cd backend
python -m venv venv
.\venv\Scripts\python -m pip install -r requirements.txt
.\venv\Scripts\python app.py
```

(Virtuaaliympäristöä ei tarvitse aktivoida, kun komennot ajetaan sen omalla `python`-tiedostolla.)

Palvelin kuuntelee osoitteessa `http://0.0.0.0:5000`. Testaa selaimella tai curlilla:

```powershell
curl "http://localhost:5000/api/treenit?pvm=2026-12-17"
```

### 2. Android-sovellus

1. Avaa kansio `mobile/` Android Studiossa ja odota, että Gradle Sync valmistuu.
2. Käynnistä emulaattori (testattu: Medium Phone, Android 17 / API 37).
3. Aja sovellus (Run 'app').

Sovellus ottaa yhteyden osoitteeseen `http://10.0.2.2:5000/`, joka on emulaattorista katsottuna isäntäkoneen `localhost`.

**Oikealla puhelimella** vaihda koneen IP-osoite (esim. `192.168.1.10`) kahteen paikkaan:
- `mobile/app/src/main/java/com/example/treenikalenteri/data/AppContainer.kt` → `BASE_URL`
- `mobile/app/src/main/res/xml/network_security_config.xml` → uusi `<domain>`-rivi

### Testit

```powershell
cd backend
.\venv\Scripts\python -m pip install pytest
.\venv\Scripts\python -m pytest
```

```powershell
cd mobile
.\gradlew testDebugUnitTest
```

Testitulokset ja käsin tehdyt testit: [docs/testaus.md](docs/testaus.md).

### Windows-huomio: ääkköset polussa

Jos projektin polussa on ääkkösiä (esim. `...\käytettävyys\lopputyö`), Android Gradle -plugin varoittaa siitä, ja yksikkötestit kaatuvat `ClassNotFoundException`-virheeseen. Siksi:
- `mobile/gradle.properties` sisältää `android.overridePathCheck=true`
- `mobile/app/build.gradle.kts` ohjaa tällöin build-kansion polkuun `%USERPROFILE%\.treenikalenteri-build\app` (APK löytyy sieltä kansiosta `outputs\apk\debug`).

Ääkkösettömässä polussa mikään tästä ei vaikuta.

## Rajapinta

### `GET /api/health`

```json
{"status": "ok"}
```

### `GET /api/treenit?pvm=YYYY-MM-DD`

`200 OK`:

```json
{
  "pvm": "2026-12-17",
  "treenit": [
    {
      "id": "tka-4521",
      "seura": "TKA",
      "nimi": "Nyrkkeily",
      "alku": "19:00",
      "loppu": null,
      "paikka": "Kehä",
      "url": "https://www.tampereenkamppailuakatemia.fi/ryhmaliikunta/1/4521/Nyrkkeily%20(Kehä)?rl=1"
    },
    {
      "id": "tamtkd-11119559",
      "seura": "TamTKD",
      "nimi": "Sinisten ja Punaisten vöiden tekniikkaharjoitus",
      "alku": "19:00",
      "loppu": "20:30",
      "paikka": null,
      "url": "https://www.tamtkd.net/seuran-toiminta/harjoitukset/"
    }
  ],
  "varoitukset": []
}
```

- Treenit on lajiteltu alkuajan mukaan. Tyhjä lista on validi vastaus.
- Jos toisen seuran haku epäonnistuu, vastaus sisältää toisen seuran treenit ja `varoitukset`-listassa esim. `"TamTKD-aikataulua ei saatu haettua."`
- `400 {"virhe": "..."}`: `pvm` puuttuu tai on väärässä muodossa.
- `502 {"virhe": "..."}`: kummankaan seuran sivua ei saatu haettua.
- Seurojen sivut pidetään välimuistissa 10 minuuttia.

## Datalähteet ja rajoitukset

| Seura | Lähde | Mitä saadaan | Rajoitus |
|---|---|---|---|
| TKA | `tampereenkamppailuakatemia.fi/kalenteri/?date-select=VV/VVVV` (sivun oma viikkovalitsin) | alkuaika, nimi, sali (Häkki/Kehä), linkki | loppuaika ei näy kalenterissa |
| TamTKD | `tamtkd.net/seuran-toiminta/harjoitukset/` → sivulle upotettu myClub-kalenteri | alku- ja loppuaika, nimi | vain kuluvan kuukauden näkymä; salin nimeä ei ole |

Tarkoituksella rajattu pois: kirjautuminen, ilmoittautuminen treeneihin, push-ilmoitukset, muut seurat ja offline-tallennus.

## Projektin rakenne

```
backend/
  app.py              Flask-reitit (/, /api/health, /api/treenit)
  scrapes.py          seurojen sivujen haku, välimuisti ja parsinta
  tests/              pytest-testit + tallennetut HTML-sivut (fixtures)
mobile/app/src/main/java/com/example/treenikalenteri/
  data/               TreeniDto, TreeniApi (Retrofit), TreeniRepository, AppContainer
  ui/                 TreeniUiState, TreeniViewModel, PaivaScreen, TreeniDetailScreen, Navigation
  MainActivity.kt
docs/
  testaus.md, ai_loki.md, oppimispaivakirja.md, itsearviointi.md, kuvat/
```
