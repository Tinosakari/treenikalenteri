"""Rajapinnan /api/treenit testit. Seurojen hakufunktiot korvataan
testeissä valmiilla vastauksilla (monkeypatch), joten verkkoa ei tarvita."""
import pytest

import app as sovellus


@pytest.fixture
def client():
    sovellus.app.config["TESTING"] = True
    return sovellus.app.test_client()


def treeni(seura, alku, nimi):
    return {"id": f"{seura}-{alku}", "seura": seura, "nimi": nimi,
            "alku": alku, "loppu": None, "paikka": None, "url": None}


def aseta_haut(monkeypatch, tka, tamtkd):
    monkeypatch.setattr(sovellus, "SEUROJEN_HAUT", (("TKA", tka), ("TamTKD", tamtkd)))


def epaonnistuu(_pvm):
    raise ConnectionError("verkko poikki")


def test_health(client):
    vastaus = client.get("/api/health")
    assert vastaus.status_code == 200
    assert vastaus.get_json() == {"status": "ok"}


def test_pvm_puuttuu_400(client):
    vastaus = client.get("/api/treenit")
    assert vastaus.status_code == 400
    assert "virhe" in vastaus.get_json()


def test_pvm_vaarassa_muodossa_400(client):
    vastaus = client.get("/api/treenit?pvm=17.12.2026")
    assert vastaus.status_code == 400


def test_treenit_lajitellaan_alkuajan_mukaan(client, monkeypatch):
    aseta_haut(monkeypatch,
               lambda p: ([treeni("TKA", "18:00", "Nyrkkeily"), treeni("TKA", "09:00", "Kuntopiiri")], None),
               lambda p: ([treeni("TamTKD", "17:00", "Potkutreeni")], None))
    data = client.get("/api/treenit?pvm=2026-12-17").get_json()
    assert data["pvm"] == "2026-12-17"
    assert [t["alku"] for t in data["treenit"]] == ["09:00", "17:00", "18:00"]
    assert data["varoitukset"] == []


def test_tyhja_lista_ei_ole_virhe(client, monkeypatch):
    aseta_haut(monkeypatch, lambda p: ([], None), lambda p: ([], None))
    vastaus = client.get("/api/treenit?pvm=2026-12-25")
    assert vastaus.status_code == 200
    assert vastaus.get_json()["treenit"] == []


def test_toisen_seuran_virhe_antaa_varoituksen(client, monkeypatch):
    aseta_haut(monkeypatch, lambda p: ([treeni("TKA", "18:00", "Nyrkkeily")], None), epaonnistuu)
    vastaus = client.get("/api/treenit?pvm=2026-12-17")
    assert vastaus.status_code == 200
    data = vastaus.get_json()
    assert len(data["treenit"]) == 1
    assert data["varoitukset"] == ["TamTKD-aikataulua ei saatu haettua."]


def test_molempien_virhe_502(client, monkeypatch):
    aseta_haut(monkeypatch, epaonnistuu, epaonnistuu)
    vastaus = client.get("/api/treenit?pvm=2026-12-17")
    assert vastaus.status_code == 502
    assert "virhe" in vastaus.get_json()
