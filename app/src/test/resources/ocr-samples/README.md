# Campioni OCR sintetici

Tutti i dati sono INVENTATI: PIN (prefisso 9000), S/N, codici di autorizzazione, P.IVA 00000000000, carte mascherate, negozi e luoghi. Riproducono solo la struttura di scontrini e ricevute reali, che non entrano mai nel repository.

- `A1`–`A5`: scontrino di un supermercato con eGift card Q8 (A1 6 buoni, A2 1 buono, A3 3 buoni con scadenze diverse, A4 10 buoni, A5 lo stesso buono stampato due volte).
- `B1`, `B2`: singolo blocco buono fotografato (50E, 100E).
- `C1`–`C4`: ricevuta della colonnina (C3 incoerente; C4 usata per la foto stropicciata e inclinata).
- `D1`–`D3`: ricevuta Q8 Easy (D3 senza la riga del residuo).

I testi di `B*`, `C*`, `D*` rispettano l'impaginazione a 40 colonne della stampante (etichetta a sinistra, valore allineato a destra o a colonna fissa): gli spazi fanno parte del campione.

Varianti `*_ocr.txt` (trascrizioni con errori tipici OCR/ML Kit, per i test JVM del parser); ogni voce in `expected.json` ha `errors` con un elenco degli errori introdotti:
- `A1_ocr`: un PIN con 11 cifre: quel buono e' scartato (5 buoni attesi, `droppedSerials`).
- `A2_ocr`: PIN spezzato da spazi `9000 0000 0011`.
- `B1_ocr`: `PlN:`, `C0d.Aut.`, caratteri spuri, riga mancante, righe unite, scadenza illeggibile (`expiresOn` null).
- `C1_ocr`: colonne separate (etichetta e valore su righe distinte, come ML Kit).
- `C2_ocr`: residuo `23,4O` (O per 0), `Tota1e`, `5TAN`.
- `D1_ocr`: residuo `14.99` con punto, `C0DE`, asterisco spurio, riga Prodotto mancante.
- `D3_ocr`: `IMPORTO : 35, 01 E` (spazio e euro letto E), righe TML e AUTH. CODE fuse.

`expected.json` contiene i valori attesi; `currentCents` è il credito del buono prima del rifornimento. Rigenerali con `python samples/ocr/tools/gen_samples.py`.
