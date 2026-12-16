"""
TamTKD debug-skripti — erillinen testityökalu, ei koske app.py:hyn tai scrapes.py:hyn.

Käyttö:
    python tamtkd_debug.py
    python tamtkd_debug.py keskiviikko
    python tamtkd_debug.py tiistai
"""

import re
import sys
import requests
from bs4 import BeautifulSoup

TAMTKD_URL = "https://www.tamtkd.net/seuran-toiminta/harjoitukset/"

HEADERS = {
    "User-Agent": (
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
        "AppleWebKit/537.36 (KHTML, like Gecko) "
        "Chrome/124.0 Safari/537.36"
    )
}

WEEKDAYS = [
    "Maanantai",
    "Tiistai",
    "Keskiviikko",
    "Torstai",
    "Perjantai",
    "Lauantai",
    "Sunnuntai",
]


def normalize_space(text: str) -> str:
    return " ".join(text.split())


def fetch_and_debug(target_weekday: str = None):
    print("=" * 60)
    print(f"Haetaan: {TAMTKD_URL}")
    print("=" * 60)

    response = requests.get(TAMTKD_URL, headers=HEADERS, timeout=20)
    response.raise_for_status()
    response.encoding = response.apparent_encoding
    html = response.text

    print(f"HTTP status: {response.status_code}")
    print(f"Encoding: {response.encoding}")
    print(f"HTML-koko: {len(html)} merkkiä")
    print()

    soup = BeautifulSoup(html, "lxml")

    # --- Vaihe 1: kaikki text_lines raakamuodossa ---
    text_lines = []
    for line in soup.get_text("\n").splitlines():
        cleaned = normalize_space(line)
        if cleaned:
            text_lines.append(cleaned)

    print(f"Text-rivejä yhteensä: {len(text_lines)}")
    print()

    # --- Vaihe 2: etsi kaikki viikonpäivät ja niiden indeksit ---
    weekday_pattern = re.compile(
        rf"^({'|'.join(WEEKDAYS)})$",
        re.IGNORECASE
    )

    print("--- Löydetyt viikonpäivät text_lines-listassa ---")
    found_days = []
    for i, line in enumerate(text_lines):
        if weekday_pattern.match(line):
            found_days.append((i, line))
            print(f"  [{i}] '{line}'")

    if not found_days:
        print("  EI LÖYTYNYT YHTÄÄN VIIKONPÄIVÄÄ!")
        print()
        print("--- Kaikki rivit (debug) ---")
        for i, line in enumerate(text_lines):
            print(f"  [{i}] {repr(line)}")
        return

    print()

    # --- Vaihe 3: näytä jokaisen viikonpäivän jälkeiset rivit ---
    for day_idx, (start_i, day_name) in enumerate(found_days):
        # Seuraavan viikonpäivän indeksi (tai listan loppu)
        if day_idx + 1 < len(found_days):
            end_i = found_days[day_idx + 1][0]
        else:
            end_i = min(start_i + 20, len(text_lines))  # max 20 riviä viimeiseltä

        print(f"--- {day_name} (rivit {start_i}–{end_i - 1}) ---")
        for i in range(start_i, end_i):
            print(f"  [{i}] {repr(text_lines[i])}")
        print()

    # --- Vaihe 4: kokeile parseria valitulle päivälle ---
    if target_weekday:
        target = target_weekday.capitalize()
        print(f"--- Parsintayritys: {target} ---")

        start_index = None
        for i, line in enumerate(text_lines):
            if line.lower() == target.lower():
                start_index = i
                break

        if start_index is None:
            print(f"  PÄIVÄÄ '{target}' EI LÖYDY text_lines-listasta!")
            return

        print(f"  Aloitusindeksi: {start_index}")
        print()

        time_pattern = re.compile(r"^Klo\s+(.+)$", re.IGNORECASE)
        items = []
        current_time = None

        for line in text_lines[start_index + 1:]:
            if weekday_pattern.match(line):
                print(f"  [STOP] Seuraava viikonpäivä: '{line}'")
                break
            if line.startswith("Ajankohtaiset uutiset") or line.startswith("Arkisto"):
                print(f"  [STOP] Lopetusehto osui: '{line}'")
                break

            time_match = time_pattern.match(line)
            if time_match:
                if current_time is not None:
                    print(f"  [VAROITUS] Klo-rivi tuli ennen harjoitusnimeä! current_time='{current_time}', uusi rivi='{line}'")
                current_time = time_match.group(1).strip()
                print(f"  [KLO] '{current_time}'")
                continue

            if current_time and line:
                items.append({"time": current_time, "title": line})
                print(f"  [HARJOITUS] {current_time} → '{line}'")
                current_time = None
            else:
                print(f"  [OHITETTU] current_time={repr(current_time)}, rivi='{line}'")

        print()
        print(f"  Tulokset ({len(items)} harjoitusta):")
        for item in items:
            print(f"    {item['time']}  |  {item['title']}")


if __name__ == "__main__":
    target = sys.argv[1] if len(sys.argv) > 1 else None
    fetch_and_debug(target)