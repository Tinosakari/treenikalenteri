# Itsearviointi – Treenikalenteri

Rastitettu vain kohdat, jotka testattiin ja todettiin toimiviksi (ks. [testaus.md](testaus.md)).

## Muistilista

**Sovelluksen perusta**
- [x] Käynnistyy ja päätoiminto toimii *(käsitesti 1: päivän treenit molemmista seuroista)*
- [x] Vähintään kaksi mielekästä näkymää *(päivänäkymä + treenin tietonäkymä, testi 4)*
- [x] Navigointi ja käyttöliittymän state *(Navigation Compose; ViewModel + StateFlow; päivä ja suodatin säilyvät käännössä, testit 4 ja 8)*

**Data ja toiminnot**
- [x] REST tai muu merkityksellinen data/toiminto *(oma Flask JSON -rajapinta, jota Retrofit kutsuu; oikea data seurojen sivuilta)*
- [x] Loading/error/empty tarpeen mukaan *(testit 2, 6 ja 7; lisäksi osittainen virhe varoituksena, testi 9)*
- [x] Merkityksellinen käyttäjän toiminto *(päivänvaihto, seurasuodatin, seuran sivun avaus selaimeen, testit 2, 3 ja 5)*

**Valinnaiset**
- [ ] Paikallinen tallennus *(ei toteutettu, rajattu pois)*
- [ ] Device feature ja permission *(ei toteutettu)*
- [ ] Muu perusteltu lisäominaisuus *(harkitse itse: oma backend-rajapinta, jossa välimuisti ja osittaisen virheen käsittely, sekä seurojen sivumuutoksiin reagointi. Rastita vain, jos katsot sen täyttävän kohdan.)*

**Testaus ja ymmärtäminen**
- [x] Pääkäyttötapaus testattu *(käsitesti 1 + yksikkötesti `onnistunutHaku_tilaOnSuccess`)*
- [x] Vähintään yksi poikkeustilanne testattu *(Flask alhaalla → virhe → uudelleenyritys, testi 6; yksikkötestit IOException ja HTTP 502)*
- [ ] Keskeinen toiminta pystytään selittämään *(✏️ rastita itse, kun olet käynyt läpi ViewModelin, UiStaten, Retrofit-kutsun ja navigoinnin)*

## Kolme tärkeintä toimivaa ominaisuutta

1. **Kahden seuran treenit yhdessä päivänäkymässä.** Backend hakee ja yhdistää TKA:n ja TamTKD:n aikataulut, ja sovellus näyttää ne aikajärjestyksessä seuran värillä merkittyinä. Päivää voi vaihtaa eteen- ja taaksepäin, ja "Tänään"-painike palauttaa kuluvaan päivään.
2. **Seurasuodatin ja treenin tietonäkymä.** Suodatus tehdään jo ladatusta datasta ilman uutta verkkokutsua. Tietonäkymä näyttää ajat, keston ja paikan, ja "Avaa seuran sivulla" avaa treenin sivun selaimessa.
3. **Hallittu virheenkäsittely.** Lataus-, virhe- ja tyhjä tila sekä "Yritä uudelleen"; toisen seuran ongelma näytetään varoituksena kaatamatta koko näkymää. Nopea päivänvaihto ei sotke tuloksia (edellinen haku perutaan, varmistettu yksikkötestillä).

## Oma pistearvio (0–15 p)

✏️ **[ ] / 15 p**. Täytä itse.

Perustelu (✏️ omin sanoin):
