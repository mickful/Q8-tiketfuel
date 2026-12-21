# Campioni OCR sintetici

Tutti i dati sono INVENTATI: PIN (prefisso 9000), S/N, codici di autorizzazione, P.IVA 00000000000, carte mascherate, negozi e luoghi. Riproducono solo la struttura di scontrini e ricevute reali, che non entrano mai nel repository.

- `A1`–`A5`: scontrino di un supermercato con eGift card Q8 (A1 6 buoni, A2 1 buono, A3 3 buoni con scadenze diverse, A4 10 buoni, A5 lo stesso buono stampato due volte).
- `B1`, `B2`: singolo blocco buono fotografato (50E, 100E).
- `C1`–`C3`: ricevuta della colonnina (C3 incoerente).
- `D1`–`D3`: ricevuta Q8 Easy (D3 senza la riga del residuo).

`expected.json` contiene i valori attesi; `currentCents` è il credito del buono prima del rifornimento. Rigenerali con `python samples/ocr/tools/gen_samples.py`.
