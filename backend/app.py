import os
from datetime import datetime, timedelta
from flask import Flask, jsonify, render_template, request
from scrapes import (
    WEEKDAYS,
    get_all_today_schedules,
    hae_tamtkd_treenit,
    hae_tka_treenit,
)

app = Flask(__name__)

# Ääkköset näkyvät JSONissa sellaisenaan (ei ä-muodossa), jolloin
# curl-tulostetta on helpompi lukea. JSON on joka tapauksessa UTF-8:aa.
app.json.ensure_ascii = False


# ---------------------------------------------------------------------------
# Alkuperäinen HTML-näkymä (aiempi oma projekti)
# ---------------------------------------------------------------------------

@app.route("/")
def home():
    date_str_param = request.args.get("date")

    if date_str_param:
        try:
            selected_date = datetime.strptime(date_str_param, "%Y-%m-%d").date()
        except ValueError:
            selected_date = datetime.now().date()
    else:
        selected_date = datetime.now().date()

    weekday = WEEKDAYS[selected_date.weekday()]
    date_str = f"{weekday} {selected_date.day}.{selected_date.month}.{selected_date.year}"

    schedules = get_all_today_schedules(selected_date)

    prev_date = (selected_date - timedelta(days=1)).isoformat()
    next_date = (selected_date + timedelta(days=1)).isoformat()

    return render_template(
        "index.html",
        date_str=date_str,
        schedules=schedules,
        prev_date=prev_date,
        next_date=next_date
    )


# ---------------------------------------------------------------------------
# JSON-rajapinta mobiilisovellukselle
# ---------------------------------------------------------------------------

# Seura ja sen hakufunktio. Kumpikin palauttaa (treenit, varoitus) tai heittää
# poikkeuksen, jos seuran sivua ei saatu haettua tai luettua.
SEUROJEN_HAUT = (
    ("TKA", hae_tka_treenit),
    ("TamTKD", hae_tamtkd_treenit),
)


@app.route("/api/health")
def api_health():
    return jsonify({"status": "ok"})


@app.route("/api/treenit")
def api_treenit():
    pvm_teksti = request.args.get("pvm")
    if not pvm_teksti:
        return jsonify({"virhe": "Parametri pvm puuttuu. Käytä muotoa YYYY-MM-DD."}), 400

    try:
        pvm = datetime.strptime(pvm_teksti, "%Y-%m-%d").date()
    except ValueError:
        return jsonify({"virhe": f"Päivämäärä '{pvm_teksti}' ei ole muotoa YYYY-MM-DD."}), 400

    treenit = []
    varoitukset = []
    onnistuneet_haut = 0

    for seura, hae in SEUROJEN_HAUT:
        try:
            seuran_treenit, varoitus = hae(pvm)
        except Exception as virhe:
            # Yhden seuran virhe ei kaada koko vastausta: palautetaan toisen
            # seuran treenit ja kerrotaan ongelmasta varoituksena.
            app.logger.warning("%s-haku epäonnistui: %s", seura, virhe)
            varoitukset.append(f"{seura}-aikataulua ei saatu haettua.")
            continue

        onnistuneet_haut += 1
        treenit.extend(seuran_treenit)
        if varoitus:
            varoitukset.append(varoitus)

    if onnistuneet_haut == 0:
        return jsonify({"virhe": "Seurojen aikatauluja ei saatu haettua."}), 502

    # Alkuaika on aina muodossa HH:MM, joten merkkijonojärjestys = aikajärjestys.
    treenit.sort(key=lambda t: (t["alku"], t["seura"], t["nimi"]))

    return jsonify({
        "pvm": pvm.isoformat(),
        "treenit": treenit,
        "varoitukset": varoitukset,
    })


if __name__ == "__main__":
    # 0.0.0.0: palvelin kuuntelee kaikissa verkkoliitännöissä, jotta Android-
    # emulaattori (10.0.2.2) tai saman verkon puhelin pääsee siihen käsiksi.
    # Debug-tila vain erikseen pyydettäessä (FLASK_DEBUG=1), koska debuggeria
    # ei pidä jättää auki verkkoon kuuntelevaan palvelimeen.
    app.run(host="0.0.0.0", port=5000, debug=os.environ.get("FLASK_DEBUG") == "1")
