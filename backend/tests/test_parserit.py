"""Parserien testit tallennettuja HTML-sivuja vasten (tests/fixtures).

Sivut on tallennettu 16.12.2026. TKA:n sivulla näkyy viikko 14.-20.12.2026
ja TamTKD:n myClub-upotuksessa jakso 30.11.2026-3.1.2027.
Testit eivät tee verkkopyyntöjä.
"""
from datetime import date
from pathlib import Path

import pytest

from scrapes import (
    erota_tka_sali,
    etsi_myclub_upotus,
    parse_tamtkd_myclub,
    parse_tka_treenit,
    tka_viikon_url,
)

FIXTURES = Path(__file__).parent / "fixtures"


def lue(nimi):
    return (FIXTURES / nimi).read_text(encoding="utf-8")


def test_tka_torstai_treenit_ja_kentat():
    treenit, loytyi = parse_tka_treenit(lue("tka_kalenteri.html"), date(2026, 12, 17))
    assert loytyi
    assert len(treenit) == 8
    eka = treenit[0]
    assert eka["alku"] == "09:00"
    assert eka["nimi"] == "Kuntopiiri"
    assert eka["seura"] == "TKA"
    assert eka["id"].startswith("tka-")
    assert eka["url"].startswith("https://www.tampereenkamppailuakatemia.fi/ryhmaliikunta/")
    # "Nyrkkeily (Kehä)" -> nimi ja sali erikseen
    nyrkkeily = [t for t in treenit if t["nimi"] == "Nyrkkeily"][0]
    assert nyrkkeily["paikka"] == "Kehä"


def test_tka_paiva_jota_ei_ole_sivulla():
    treenit, loytyi = parse_tka_treenit(lue("tka_kalenteri.html"), date(2026, 12, 24))
    assert treenit == []
    assert not loytyi


def test_tka_rakenne_muuttunut_heittaa_virheen():
    with pytest.raises(ValueError):
        parse_tka_treenit("<html><body>Ei kalenteria</body></html>", date(2026, 12, 17))


def test_tka_salin_erottelu():
    assert erota_tka_sali("Lukkopaini (Häkki)") == ("Lukkopaini", "Häkki")
    assert erota_tka_sali("Sparri (kaikki lajit)") == ("Sparri (kaikki lajit)", None)
    assert erota_tka_sali("Kuntopiiri") == ("Kuntopiiri", None)


def test_tka_viikon_url_iso_viikko():
    assert tka_viikon_url(date(2026, 12, 24)).endswith("?date-select=52%2F2026")
    assert tka_viikon_url(date(2026, 12, 31)).endswith("?date-select=53%2F2026")
    assert tka_viikon_url(date(2027, 1, 4)).endswith("?date-select=01%2F2027")


def test_tamtkd_sivulta_loytyy_myclub_upotus():
    url = etsi_myclub_upotus(lue("tamtkd_harjoitukset.html"))
    assert url.startswith("https://tamtkd.myclub.fi/event_embeds/")


def test_tamtkd_torstai_treenit():
    treenit, kuuluu = parse_tamtkd_myclub(lue("tamtkd_myclub_upotus.html"), date(2026, 12, 17))
    assert kuuluu
    assert [t["alku"] for t in treenit] == ["18:00", "19:00", "20:00"]
    assert treenit[0]["loppu"] == "19:30"
    assert treenit[0]["seura"] == "TamTKD"
    assert treenit[0]["id"].startswith("tamtkd-")


def test_tamtkd_kuukausi_on_nollapohjainen():
    # myClubin [2026, 10, 30, ...] tarkoittaa 30.11.2026 (ei 30.10.)
    treenit, kuuluu = parse_tamtkd_myclub(lue("tamtkd_myclub_upotus.html"), date(2026, 11, 30))
    assert kuuluu
    assert len(treenit) > 0


def test_tamtkd_joulupaiva_on_tyhja_mutta_jaksossa():
    treenit, kuuluu = parse_tamtkd_myclub(lue("tamtkd_myclub_upotus.html"), date(2026, 12, 25))
    assert kuuluu
    assert treenit == []


def test_tamtkd_paiva_jakson_ulkopuolella():
    treenit, kuuluu = parse_tamtkd_myclub(lue("tamtkd_myclub_upotus.html"), date(2027, 2, 1))
    assert not kuuluu
    assert treenit == []
