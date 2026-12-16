from datetime import datetime
import re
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


def fetch_html(url: str) -> str:
    response = requests.get(url, headers=HEADERS, timeout=20)
    response.raise_for_status()
    response.encoding = response.apparent_encoding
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


def get_all_today_schedules(selected_date=None):
    results = []

    for func in (get_tka_today_schedule, get_tamtkd_today_schedule):
        try:
            results.append(func(selected_date))
        except Exception as e:
            results.append({
                "source": func.__name__,
                "items": [],
                "error": f"Virhe haussa: {e}"
            })

    return results