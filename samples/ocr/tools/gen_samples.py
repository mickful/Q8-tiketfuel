"""Genera campioni OCR SINTETICI (dati inventati): testi per i test JVM,
expected.json e PDF testuali per le prove su dispositivo.
Uso (dalla radice del repo): python samples/ocr/tools/gen_samples.py"""
import json, os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", ".."))
TXT_DIR = os.path.join(ROOT, "app", "src", "test", "resources", "ocr-samples")
OUT_DIR = os.path.join(ROOT, "samples", "ocr")
STARS = "*" * 44
SHOP = ["SUPERMERCATI ALFA S.p.A.", "Via dei Tigli 7", "00000 Borgo Fiorito (XX)"]
PRICE = {100: "85,00", 50: "42,50"}
NOTE = ["Utilizza il codice Q8 Ticket Fuel", "relativo alla tua Gift Card in", "tutte",
        "le stazioni Q8 abilitate in", "modalit", "servito oppure sui punti vendita",
        "Q8easy inserendo il codice", "nell'accettatore esterno. Ricorda", "di",
        "utilizzare il tuo codice Q8 Ticket", "Fuel entro la data di scadenza.",
        "Informativa completa su www.Q8.it", "Questa gift card non", "n rimborsabile, n riutilizzabile.",
        "Per assistenza 800 000000", "\"servizio non rimborsabile\"."]

def eur(c): return f"{c // 100},{c % 100:02d}"

def iso(d):  # dd/mm/yyyy -> yyyy-mm-dd
    dd, mm, yy = d.split("/"); return f"{yy}-{mm}-{dd}"

def mk(i, value, exp="18/12/2028", pin=None):
    return dict(value=value, exp=exp, pin=pin or f"9000{i:08d}"[:12],
                sn=f"00000001539{i:03d}", rref=f"1280000000{i:03d}", aut=f"7700000{i:04d}")

def voucher_block(v, time="18:17:27"):
    l = [STARS, "**** RICEVUTA SERVIZIO VIRTUALE ****", f"EGIFT CARD Q8 {v['value']}E", "PIN:",
         v["pin"], f"S/N {v['sn']}", f"Scadenza: {v['exp']}"] + NOTE
    l += [f"Cod.Aut.: {v['aut']}", f"R. {v['rref']}", "Term.: 1.68.35", f"19/12/2026 {time}",
          "**** RICEVUTA SERVIZIO VIRTUALE ****", STARS]
    return l

def payment_block(amount_c, residuo_c, i):
    return ["", "**** RICEVUTA DI PAGAMENTO ****", SHOP[0], "Prepagate Virtuali", "S/E-CE 1068",
            "CASSA: 035 ID 00100001", f"OPER: 30001 STAN {100 + i:06d}", "C 400000******0000 typed",
            f"COD.AUT. {700003 + i}", f"RESIDUO: {eur(residuo_c)}", "ACQ.ID 00000000029", "Mod. Online",
            "19/12/2026 18:17", f"EURO {eur(amount_c)}", "TRANSAZIONE AUTORIZZATA", ""]

def supermarket(vs):
    l = SHOP + ["P.I: 00000000000", "", "DOCUMENTO COMMERCIALE", "DI VENDITA O PRESTAZIONE", "",
                f"{'':30}IVA      EURO"]
    total = 0
    for v in vs:
        p = PRICE[v["value"]]; total += int(p.replace(",", ""))
        l += [f"NP EGIFT CARD Q8 {v['value']}E{'':8}*NS {p:>8}", f"R {v['rref']}"]
    l += ["", f"TOTALE EURO{'':20}{eur(total):>9} *", f"di cui IVA{'':25}0,00"]
    # pagamenti: tagli da 100,00 con residuo sull'ultimo
    pays, rest = [], total
    while rest > 0:
        avail = 10000; used = min(avail, rest); pays.append((avail, avail - used)); rest -= used
    for a, r in pays:
        l.append(f"PAGAMENTO CARTA PREPAGATA {eur(a - r):>14}")
    l += ["", "*NS = NON SOGGETTA", "", "19-12-2026 18:17", "DOCUMENTO N. 0001-0001",
          "MATRICOLA SERVER RT 99ZZZ000000", "MATRICOLA CASSA N. 0035 99ZZZ000035",
          "N. CARTA FEDELTA : 000********00", "ART 6 TRANSAZIONE 00001",
          " Op. 30001 Cassa 0035 Neg. 1/068 ", ""]
    for v in vs: l += voucher_block(v)
    for i, (a, r) in enumerate(pays): l += payment_block(a, r, i)
    return l

W = 40  # colonne della stampante termica

def lr(left, right="", w=W):  # etichetta a sinistra, valore allineato a destra
    return left + " " * max(1, w - len(left) - len(right)) + right

def col(left, right, at):  # valore a colonna fissa
    return f"{left:<{at}}{right}"

def ctr(s, w=W):
    return s.center(w).rstrip()

def pump_old(totale, residuo, scade="19/12/2024", prezzo="1,659", litri="30,14"):
    return [ctr("P.V. Q8 9998"), ctr("Via delle Rondini 3"), ctr("00000 Valfresca (XX)"), "",
            lr("Data e Ora :", "29/12/22 17:13"), lr("Scontr. N.:", "100001"), "-" * W,
            col("Pompa", "4", 20), col("Prodotto", "Diesel", 20), lr("Prezzo Eur/L", prezzo),
            lr("Quantita' L", litri), lr("Totale", f"Eur {totale}"), "-" * W,
            lr("PAGAMENTO :", "CODICE Q8"), lr("Doc.Acquisto:", "31"), lr("MODALITA':", "PREPAY"),
            lr("DATA", "29/12/22 17:09"), lr(f"{'Cassa N.':<10}:", "55000001"), lr(f"{'STAN':<10}:", "12345"),
            lr(f"{'N.Batch':<10}:", "1667"), lr(f"{'CRO':<10}:", "90000000000012345"),
            lr(f"{'COD.AUT':<10}:", "700001"), f"{'CODICE':<10}:",
            col("Residuo codice:", residuo, 22), col("Utilizzi disponibili:", "29", 22),
            col("Scade il:", scade, 22), "Il residuo e' spendibile solo su", "questo punto vendita"]

def easy(importo, residuo, prezzo="2,019", vol="17,34"):
    l = [ctr("Stazione di servizio Q8 Easy 9999"), ctr("Via delle Rondini 3"), ctr("00000 Valfresca (XX)"), "",
         "Data 21/12/2026 - 18:58:41", col("Punto vendita", ":9999", 16), col("Terminale N.", ": 4", 16),
         col("Ricevuta N.", "10001", 16), "-" * W, ctr("ACQUISTO"), ctr("Codici Q8"),
         lr("TML", "55049999"), lr("AUTH. CODE", "700002"), lr("A.C.", "002")]
    if residuo is not None: l.append(lr("Residuo conto", residuo))
    l += ["-" * W, col("Pompa N. :", "8", 14), col("Prodotto :", "Diesel", 14),
          col("Prezzo :", f"{prezzo} \u20ac/L", 14), col("Volume :", f"{vol} L", 14),
          f"IMPORTO : {importo} \u20ac", "", ctr("Arrivederci e Grazie")]
    return l

def vexp(vs):
    return {"kind": "voucher", "vouchers": [dict(pin=v["pin"], valueCents=v["value"] * 100,
            expiresOn=iso(v["exp"]), serial=v["sn"], purchasedOn="2026-12-19") for v in vs]}

def rexp(rem, disp, cur, outcome, note=""):
    d = {"kind": "receipt", "remainingCents": rem, "dispensedCents": disp, "currentCents": cur,
         "outcome": outcome}
    if note: d["note"] = note
    return d

samples, expected = {}, {}
a1 = [mk(1, 100), mk(2, 100), mk(3, 100), mk(4, 50), mk(5, 50), mk(6, 50)]
a2 = [mk(11, 50)]
a3 = [mk(21, 100, "31/03/2027"), mk(22, 50, "30/06/2028"), mk(23, 100, "18/12/2028")]
a4 = [mk(31 + i, 100 if i % 2 == 0 else 50, "18/12/2028" if i < 7 else "18/12/2029") for i in range(10)]
dup = mk(41, 100)
for k, vs in {"A1": a1, "A2": a2, "A3": a3, "A4": a4}.items():
    samples[k] = supermarket(vs); expected[k] = vexp(vs)
a5 = supermarket([dup, mk(42, 50)]); i = a5.index(STARS)
samples["A5"] = a5[:i] + voucher_block(dup) + a5[i:]  # stesso buono stampato due volte
expected["A5"] = vexp([dup, mk(42, 50)]); expected["A5"]["note"] = "PIN 900000000041 stampato due volte: un solo buono atteso"
b1, b2 = mk(51, 50), mk(52, 100)
samples["B1"] = ["19/12/2026 18:16:02"] + voucher_block(b1); expected["B1"] = vexp([b1])
samples["B2"] = ["19/12/2026 18:16:02"] + voucher_block(b2); expected["B2"] = vexp([b2])
samples["C1"] = pump_old("50,00", "0,00"); expected["C1"] = rexp(0, 5000, 5000, "Read")
samples["C2"] = pump_old("26,60", "23,40", litri="16,03"); expected["C2"] = rexp(2340, 2660, 5000, "Read")
samples["C3"] = pump_old("30,00", "30,00", litri="18,08")
expected["C3"] = rexp(3000, 3000, 5000, "Inconsistent", "residuo + erogato = 60,00 > 50,00 del buono")
samples["C4"] = pump_old("37,01", "12,99", litri="22,31")  # foto stropicciata e inclinata
expected["C4"] = rexp(1299, 3701, 5000, "Read")
samples["D1"] = easy("35,01", "14,99"); expected["D1"] = rexp(1499, 3501, 5000, "Read")
samples["D2"] = easy("100,00", "0,00", vol="49,53"); expected["D2"] = rexp(0, 10000, 10000, "Read")
samples["D3"] = easy("35,01", None)
expected["D3"] = rexp(None, 3501, 5000, "Computed", "riga residuo assente: 50,00 - 35,01 = 14,99")
expected["D3"]["computedRemainingCents"] = 1499
expected["_note"] = ("Dati INVENTATI. outcome: Read = residuo letto; Computed = currentCents - dispensedCents; "
                     "Inconsistent = residuo+erogato > currentCents; Unavailable = nessun importo leggibile.")


# ---- varianti _ocr: trascrizioni con errori tipici OCR / ML Kit ----
import copy, re
def sub(lines, old, new, n=1):  # sostituisce nella prima riga che contiene old
    out, done = [], 0
    for ln in lines:
        if done < n and old in ln: ln = ln.replace(old, new); done += 1
        out.append(ln)
    assert done, old
    return out

def ocr(key, base, lines, exp, errors):
    samples[key] = lines; e = copy.deepcopy(exp); e["errors"] = errors; expected[key] = e

L = [x for x in samples["B1"]]
L = sub(L, "PIN:", "PlN:"); L = sub(L, "S/N", "S/N ·"); L = sub(L, "Scadenza: 18/12/2028", "Scadenza: 1~/12/2O28")
L = sub(L, "Cod.Aut.:", "C0d.Aut.:"); L = [ln for ln in L if ln != "di"]
L = sub(L, "Questa gift card non", "Questa gift card non n rimborsabile, n riutilizzabile.")
L.remove("n rimborsabile, n riutilizzabile.")
e = vexp([b1]); e["vouchers"][0]["expiresOn"] = None
ocr("B1_ocr", "B1", L, e, ["'PIN:' letto 'PlN:' (l per I): PIN comunque sulla riga seguente",
    "carattere spurio '·' dopo S/N", "scadenza resa illeggibile ('1~/12/2O28'): expiresOn null",
    "'Cod.Aut.' con 0 per o", "riga 'di' mancante", "due righe della nota unite in una"])

L = sub(samples["A2"], b"9000".decode() + "00000011", "9000 0000 0011")
ocr("A2_ocr", "A2", L, expected["A2"], ["PIN spezzato da spazi '9000 0000 0011': atteso ricomposto in 900000000011"])

L = sub(samples["A1"], "900000000003", "90000000003")
e = copy.deepcopy(expected["A1"]); e["vouchers"] = [v for v in e["vouchers"] if v["pin"] != "900000000003"]
e["droppedSerials"] = ["00000001539003"]
ocr("A1_ocr", "A1", L, e, ["PIN 900000000003 letto con una cifra in meno (11 cifre): non e' un PIN valido, il "
    "buono e' SCARTATO (nessun buono senza PIN); attesi 5 buoni, l'utente deve inserirlo a mano"])

L = []
for ln in samples["C1"]:
    t = re.split(r"\s{2,}", ln.strip())
    if len(t) >= 2 and t[-1] == ":": t = [" ".join(t)]
    if len(t) >= 2: L += [" ".join(t[:-1]), t[-1]]
    else: L.append(ln.strip())
# ML Kit: blocco etichette poi blocco valori per la zona pagamento
ocr("C1_ocr", "C1", L, expected["C1"], ["colonne separate: ogni etichetta su una riga e il valore sulla riga "
    "seguente (es. 'Totale' / 'Eur 50,00', 'Residuo codice:' / '0,00')", "rientri di centratura persi"])

L = sub(samples["C2"], "23,40", "23,4O"); L = sub(L, "Totale", "Tota1e"); L = sub(L, "STAN", "5TAN")
ocr("C2_ocr", "C2", L, expected["C2"], ["residuo '23,4O' con lettera O al posto di 0: recuperabile 2340",
    "'Tota1e' con 1 per l", "'5TAN' con 5 per S"])

L = sub(samples["D1"], "14,99", "14.99"); L = sub(L, "AUTH. CODE", "AUTH. C0DE"); L = sub(L, "IMPORTO", "*IMPORTO")
L = [ln for ln in L if not ln.startswith("Prodotto")]
ocr("D1_ocr", "D1", L, expected["D1"], ["residuo '14.99' con punto decimale: recuperabile 1499",
    "'C0DE' con 0 per O", "asterisco spurio prima di IMPORTO", "riga 'Prodotto' mancante"])

L = sub(samples["D3"], "35,01 \u20ac", "35, 01 E"); L = sub(L, "Volume", "Vo1ume")
L = [("TML 55049999 AUTH. CODE 700002" if ln.startswith("TML") else ln) for ln in L if not ln.startswith("AUTH.")]
ocr("D3_ocr", "D3", L, expected["D3"], ["IMPORTO '35, 01 E': spazio nel numero e simbolo euro letto 'E': "
    "recuperabile 3501", "'Vo1ume' con 1 per l", "righe TML e AUTH. CODE fuse su una riga"])

os.makedirs(TXT_DIR, exist_ok=True)
for k, lines in samples.items():
    with open(os.path.join(TXT_DIR, f"{k}.txt"), "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines) + "\n")
with open(os.path.join(TXT_DIR, "expected.json"), "w", encoding="utf-8", newline="\n") as f:
    json.dump(expected, f, indent=2, ensure_ascii=False); f.write("\n")

# ---- PDF testuale minimale (Courier, WinAnsi) ----
def pdf(path, lines, per_page=140, size=8, lead=10):
    pages = [lines[i:i + per_page] for i in range(0, len(lines), per_page)]
    w = 260
    objs = []  # 1 catalog, 2 pages, 3 font
    kids, bodies = [], []
    for pl in pages:
        h = 40 + lead * len(pl)
        ops = [f"BT /F1 {size} Tf {lead} TL 12 {h - 20} Td"]
        for ln in pl:
            big = ln.isdigit() and len(ln) == 12
            s = ln.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
            ops.append(f"/F1 {12 if big else size} Tf ({s}) Tj T*")
        ops.append("ET")
        bodies.append((w, h, "\n".join(ops).encode("cp1252")))
    n = 3
    out = []
    for w_, h_, data in bodies:
        page_id, cont_id = n + 1, n + 2; n += 2; kids.append(page_id)
        out.append((page_id, f"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 {w_} {h_}] /Resources << /Font << /F1 3 0 R >> >> /Contents {cont_id} 0 R >>".encode()))
        out.append((cont_id, b"<< /Length %d >>\nstream\n" % len(data) + data + b"\nendstream"))
    objs = [(1, b"<< /Type /Catalog /Pages 2 0 R >>"),
            (2, f"<< /Type /Pages /Kids [{' '.join(f'{k} 0 R' for k in kids)}] /Count {len(kids)} >>".encode()),
            (3, b"<< /Type /Font /Subtype /Type1 /BaseFont /Courier /Encoding /WinAnsiEncoding >>")] + out
    buf = bytearray(b"%PDF-1.4\n%\xe2\xe3\xcf\xd3\n"); offs = {}
    for oid, body in objs:
        offs[oid] = len(buf); buf += f"{oid} 0 obj\n".encode() + body + b"\nendobj\n"
    x = len(buf)
    buf += f"xref\n0 {n + 1}\n0000000000 65535 f \n".encode()
    for oid in range(1, n + 1): buf += f"{offs[oid]:010d} 00000 n \n".encode()
    buf += f"trailer\n<< /Size {n + 1} /Root 1 0 R >>\nstartxref\n{x}\n%%EOF\n".encode()
    with open(path, "wb") as f: f.write(buf)

os.makedirs(OUT_DIR, exist_ok=True)
for k in ["A1", "A2", "A3", "A4", "A5"]:
    pdf(os.path.join(OUT_DIR, f"{k}.pdf"), samples[k])
print("ok", len(samples), "campioni")
