from datetime import datetime
import json
import re
import time
import requests
from bs4 import BeautifulSoup



HEADERS = {
    "User-Agent": (
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
        "AppleWebKit/537.36 (KHTML, like Gecko) "
        "Chrome/124.0 Safari/537.36"
    )
}

TKA_URL = "https://www.tampereenkamppailuakatemia.fi/kalenteri/"
TAMTKD_URL = "https://www.tamtkd.net/seuran-toiminta/harjoitukset/"

WEEKDAYS = [
    "Maanantai",
    "Tiistai",
    "Keskiviikko",
    "Torstai",
    "Perjantai",
    "Lauantai",
    "Sunnuntai",
]



def get_day_info(selected_date=None):
    if selected_date is None:
        selected_date = datetime.now().date()

    weekday = WEEKDAYS[selected_date.weekday()]
    return selected_date, weekday


def normalize_space(text: str) -> str:
    return " ".join(text.split())


# Yksinkertainen välimuisti: url -> (hakuhetki, html).
# Seurojen sivuja ei haeta uudelleen jokaisella API-pyynnöllä, vaan
# korkeintaan kerran 10 minuutissa. Päivän vaihto sovelluksessa ei siis
# kuormita seurojen sivuja, koska sama sivu sisältää koko viikon/kuukauden.
VALIMUISTIN_KESTO_S = 10 * 60
_valimuisti = {}


def fetch_html(url: str) -> str:
    nyt = time.monotonic()
    if url in _valimuisti:
        hakuhetki, html = _valimuisti[url]
        if nyt - hakuhetki < VALIMUISTIN_KESTO_S:
            return html

    response = requests.get(url, headers=HEADERS, timeout=20)
    response.raise_for_status()
    response.encoding = response.apparent_encoding

    # Tallennetaan vain onnistuneet haut (raise_for_status heitti jo virheet).
    _valimuisti[url] = (nyt, response.text)
    return response.text


def extract_text_lines(html: str):
    soup = BeautifulSoup(html, "lxml")
    lines = []

    for line in soup.get_text("\n").splitlines():
        cleaned = normalize_space(line)
        if cleaned:
            lines.append(cleaned)

    return lines


def get_tka_today_schedule(selected_date=None):
    selected_date, weekday = get_day_info(selected_date)
    text_lines = extract_text_lines(fetch_html(TKA_URL))

    day_pattern = re.compile(
        rf"^{weekday}\s+{selected_date.day}\.{selected_date.month}\.?$",
        re.IGNORECASE
    )

    next_day_pattern = re.compile(
        rf"^({'|'.join(WEEKDAYS)})\s+\d+\.\d+\.?$",
        re.IGNORECASE
    )

    time_only_pattern = re.compile(r"^\d{1,2}:\d{2}$")

    start_index = None
    for i, line in enumerate(text_lines):
        if day_pattern.match(line):
            start_index = i
            break

    if start_index is None:
        return {
            "source": "Tampereen Kamppailuakatemia",
            "items": [],
            "error": "Tämän päivän osiota ei löytynyt."
        }

    items = []
    current_time = None

    for line in text_lines[start_index + 1:]:
        if next_day_pattern.match(line):
            break

        if time_only_pattern.match(line):
            current_time = line
            continue

        if current_time:
            items.append({
                "time": current_time,
                "title": line
            })
            current_time = None

    return {
        "source": "Tampereen Kamppailuakatemia",
        "items": items,
        "error": None if items else "Tälle päivälle ei löytynyt harjoituksia."
    }


def get_tamtkd_today_schedule(selected_date=None):
    # HUOM (12/2026): TamTKD uudisti sivustonsa, eikä aikataulu ole enää
    # tekstinä sivulla vaan myClub-upotuksena. Tämä alkuperäinen tekstiparseri
    # ("Klo"-rivien korjauksineen) ei siksi enää löydä treenejä. Uusi toteutus
    # on alempana: hae_tamtkd_treenit / parse_tamtkd_myclub.
    selected_date, weekday = get_day_info(selected_date)
    html = fetch_html(TAMTKD_URL)
    soup = BeautifulSoup(html, "lxml")

    text_lines = []
    for line in soup.get_text("\n").splitlines():
        cleaned = normalize_space(line)
        if cleaned:
            text_lines.append(cleaned)

    start_index = None
    for i, line in enumerate(text_lines):
        if line.lower() == weekday.lower():
            start_index = i
            break

    if start_index is None:
        return {
            "source": "Tampereen Taekwon-Do Seura",
            "items": [],
            "error": "Tämän päivän osiota ei löytynyt."
        }

    items = []

    weekday_only_pattern = re.compile(
        rf"^({'|'.join(WEEKDAYS)})$",
        re.IGNORECASE
    )

    time_pattern = re.compile(r"^Klo\s+(.+)$", re.IGNORECASE)
    klo_partial_pattern = re.compile(r"^Klo\s+\d+$", re.IGNORECASE)

    current_time = None
    pending_klo = None

    for line in text_lines[start_index + 1:]:
        if weekday_only_pattern.match(line):
            break

        if line.startswith("Ajankohtaiset uutiset") or line.startswith("Arkisto"):
            break

        if pending_klo is not None:
            current_time = (pending_klo + line).strip()
            pending_klo = None
            continue

        if klo_partial_pattern.match(line):
            pending_klo = line[3:].strip()
            continue

        time_match = time_pattern.match(line)
        if time_match:
            current_time = time_match.group(1).strip()
            continue

        if current_time and line:
            items.append({
                "time": current_time,
                "title": line
            })
            current_time = None

    return {
        "source": "Tampereen Taekwon-Do Seura",
        "items": items,
        "error": None if items else "Tälle päivälle ei löytynyt harjoituksia."
    }


def get_tamtkd_schedule_for_web(selected_date=None):
    """Vanhan HTML-näkymän (/) muotoon sovitettu TamTKD-haku, joka käyttää
    uutta myClub-parseria."""
    selected_date, _ = get_day_info(selected_date)
    treenit, varoitus = hae_tamtkd_treenit(selected_date)
    items = []
    for treeni in treenit:
        aika = treeni["alku"] if not treeni["loppu"] else f"{treeni['alku']} – {treeni['loppu']}"
        items.append({"time": aika, "title": treeni["nimi"]})
    return {
        "source": "Tampereen Taekwon-Do Seura",
        "items": items,
        "error": varoitus or (None if items else "Tälle päivälle ei löytynyt harjoituksia.")
    }


def get_all_today_schedules(selected_date=None):
    results = []

    for func in (get_tka_today_schedule, get_tamtkd_schedule_for_web):
        try:
            results.append(func(selected_date))
        except Exception as e:
            results.append({
                "source": func.__name__,
                "items": [],
                "error": f"Virhe haussa: {e}"
            })

    return results

# ---------------------------------------------------------------------------
# JSON-rajapintaa (/api/treenit) varten lisätyt funktiot
#
# Alla olevat funktiot palauttavat treenit valmiiksi rajapinnan muodossa:
#   {"id", "seura", "nimi", "alku", "loppu", "paikka", "url"}
#
# Jokainen hae_*-funktio palauttaa parin (treenit, varoitus):
#   - treenit: lista sanakirjoja (voi olla tyhjä, se ei ole virhe)
#   - varoitus: merkkijono tai None. Varoitus kerrotaan käyttäjälle, kun
#     seuran sivu haettiin, mutta valitun päivän tietoja ei sillä ole.
# Jos sivun haku tai parsinta epäonnistuu kokonaan, funktio heittää
# poikkeuksen. app.py muuttaa sen varoitukseksi tai 502-virheeksi.
# ---------------------------------------------------------------------------

# TKA:n salit näkyvät treenin nimen lopussa sulkeissa, esim. "Lukkopaini (Häkki)".
# Muut sulkeet (esim. "(kaikki lajit)") ovat osa nimeä.
TKA_SALIT = ("Häkki", "Kehä")

# TKA:n treenilinkit ovat muotoa /ryhmaliikunta/1/{id}/{nimi}?rl=1
TKA_ID_PATTERN = re.compile(r"/ryhmaliikunta/\d+/(\d+)/")
KELLONAIKA_PATTERN = re.compile(r"^(\d{1,2}):(\d{2})")


def muotoile_kellonaika(tunnit, minuutit) -> str:
    """Palauttaa ajan aina muodossa HH:MM, jotta merkkijonot lajittuvat oikein."""
    return f"{int(tunnit):02d}:{int(minuutit):02d}"


def erota_tka_sali(nimi: str):
    """'Lukkopaini (Häkki)' -> ('Lukkopaini', 'Häkki').
    Jos sulkeissa ei ole tunnettu sali, nimi palautetaan sellaisenaan."""
    osuma = re.match(r"^(.*)\s+\(([^()]+)\)$", nimi)
    if osuma and osuma.group(2) in TKA_SALIT:
        return osuma.group(1).strip(), osuma.group(2)
    return nimi, None


def parse_tka_treenit(html: str, selected_date):
    """Lukee TKA:n kalenterisivun HTML-rakenteesta valitun päivän treenit.

    Alkuperäinen get_tka_today_schedule lukee pelkkää tekstiä, jolloin
    treenien linkit (ja niistä saatava id) katoavat. Siksi tämä funktio
    käy läpi HTML-elementit:
        div.fibo-schedule-weekday
            p.fibo-schedule-dayname   -> "Torstai 17.12."
            ul.fibo-schedule-events
                li -> "18:00 <a href=...>Nyrkkeily (Kehä)</a>"

    Palauttaa (treenit, paiva_loytyi). TKA:n sivulla näkyy vain kuluva
    viikko, joten muille päiville paiva_loytyi on False.
    """
    soup = BeautifulSoup(html, "lxml")
    paivat = soup.select("div.fibo-schedule-weekday")
    if not paivat:
        # Koko kalenteria ei löytynyt: sivun rakenne on todennäköisesti muuttunut.
        raise ValueError("TKA:n kalenterin rakenne ei vastaa odotettua.")

    weekday = WEEKDAYS[selected_date.weekday()]
    paiva_pattern = re.compile(
        rf"^{weekday}\s+{selected_date.day}\.{selected_date.month}\.?$",
        re.IGNORECASE
    )

    for paiva in paivat:
        otsikko = paiva.select_one(".fibo-schedule-dayname")
        if otsikko is None or not paiva_pattern.match(normalize_space(otsikko.get_text())):
            continue

        treenit = []
        for rivi in paiva.select("ul.fibo-schedule-events li"):
            teksti = normalize_space(rivi.get_text(" "))
            aika = KELLONAIKA_PATTERN.match(teksti)
            if not aika:
                continue

            linkki = rivi.find("a")
            if linkki:
                koko_nimi = normalize_space(linkki.get_text())
                url = linkki.get("href")
            else:
                koko_nimi = teksti[aika.end():].strip()
                url = None

            id_osuma = TKA_ID_PATTERN.search(url or "")
            if id_osuma:
                treeni_id = f"tka-{id_osuma.group(1)}"
            else:
                # Varatunniste, jos linkkiä ei ole: päivä + aika + nimi
                treeni_id = f"tka-{selected_date.isoformat()}-{aika.group(0)}-{koko_nimi}"

            nimi, sali = erota_tka_sali(koko_nimi)
            treenit.append({
                "id": treeni_id,
                "seura": "TKA",
                "nimi": nimi,
                "alku": muotoile_kellonaika(aika.group(1), aika.group(2)),
                "loppu": None,   # TKA:n kalenterissa näkyy vain alkamisaika
                "paikka": sali,
                "url": url,
            })
        return treenit, True

    return [], False


def tka_viikon_url(selected_date) -> str:
    """TKA:n kalenterisivulla on viikkovalitsin (GET-lomake, kenttä date-select),
    jonka arvo on muotoa "52/2026" (ISO-viikko/vuosi). Sama osoite, johon
    selain siirtyy, kun käyttäjä valitsee viikon sivulta."""
    vuosi, viikko, _ = selected_date.isocalendar()
    return f"{TKA_URL}?date-select={viikko:02d}%2F{vuosi}"


def hae_tka_treenit(selected_date):
    html = fetch_html(tka_viikon_url(selected_date))
    treenit, paiva_loytyi = parse_tka_treenit(html, selected_date)
    if not paiva_loytyi:
        # Viikkovalitsimessa on vain rajattu määrä viikkoja (n. 3 vk taakse, 6 kk eteen).
        return [], "TKA:n kalenterissa ei ole tietoja tälle päivälle."
    return treenit, None


def etsi_myclub_upotus(html: str):
    """TamTKD:n uudistetulla sivulla aikataulu on myClub-palvelun upotus:
        <div class="myclub-embed" data-url="https://tamtkd.myclub.fi/event_embeds/...">
    Palauttaa upotuksen osoitteen tai None, jos upotusta ei löydy."""
    soup = BeautifulSoup(html, "lxml")
    upotus = soup.select_one("div.myclub-embed[data-url]")
    return upotus["data-url"] if upotus else None


def myclub_aika(arvo):
    """myClub antaa ajan listana [vuosi, kuukausi, päivä, tunti, minuutti].
    HUOM: kuukausi on JavaScriptin tapaan 0-pohjainen (0 = tammikuu)."""
    vuosi, kuukausi, paiva, tunti, minuutti = arvo[:5]
    return datetime(vuosi, kuukausi + 1, paiva, tunti, minuutti)


def parse_tamtkd_myclub(html: str, selected_date):
    """Lukee myClub-upotuksen sivulta tapahtumat. Upotuksen HTML sisältää
    elementin <div data-react-class="TklCalendar" data-react-props="{JSON}">,
    jonka JSONissa ovat kalenterinäkymän (kuluvan kuukauden) tapahtumat.

    Palauttaa (treenit, paiva_kuuluu_jaksoon)."""
    soup = BeautifulSoup(html, "lxml")
    kalenteri = soup.find(attrs={"data-react-class": "TklCalendar"})
    if kalenteri is None:
        raise ValueError("myClub-kalenteria ei löytynyt upotuksesta.")

    tapahtumat = json.loads(kalenteri["data-react-props"]).get("events", [])
    paivat = [myclub_aika(t["start"]).date() for t in tapahtumat]
    kuuluu_jaksoon = bool(paivat) and min(paivat) <= selected_date <= max(paivat)

    treenit = []
    for tapahtuma in tapahtumat:
        alku = myclub_aika(tapahtuma["start"])
        if alku.date() != selected_date:
            continue
        loppu = myclub_aika(tapahtuma["end"]) if tapahtuma.get("end") else None
        treenit.append({
            "id": f"tamtkd-{tapahtuma['id']}",
            "seura": "TamTKD",
            "nimi": normalize_space(tapahtuma.get("title") or "Harjoitus"),
            "alku": muotoile_kellonaika(alku.hour, alku.minute),
            "loppu": muotoile_kellonaika(loppu.hour, loppu.minute) if loppu else None,
            "paikka": None,      # upotuksessa on vain salin tunnusnumero, ei nimeä
            "url": TAMTKD_URL,   # myClubin tapahtumasivut vaativat kirjautumisen
        })
    return treenit, kuuluu_jaksoon


def hae_tamtkd_treenit(selected_date):
    upotus_url = etsi_myclub_upotus(fetch_html(TAMTKD_URL))
    if upotus_url is None:
        raise ValueError("TamTKD:n sivulta ei löytynyt myClub-aikataulua.")

    treenit, kuuluu_jaksoon = parse_tamtkd_myclub(fetch_html(upotus_url), selected_date)
    if not kuuluu_jaksoon:
        return [], "TamTKD:n sivulla näkyy vain kuluvan kuukauden aikataulu, joten tämän päivän TamTKD-treenejä ei saatu."
    return treenit, None
