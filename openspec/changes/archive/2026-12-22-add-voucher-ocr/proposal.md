# Proposal

## Why

Il brief chiede di aggiungere i buoni e aggiornare il credito residuo tramite OCR, ma oggi l'app accetta solo l'inserimento manuale: digitare PIN da 12 cifre, importi e scadenze è lento e soggetto a errori. Il wallet è ora stabile (`voucher-wallet`), quindi è il momento di aggiungere l'acquisizione automatica.

## What Changes

- **Buoni da documento**: l'utente può acquisire i dati di uno o più buoni da:
  - una foto scattata con la fotocamera di sistema;
  - un'immagine scelta dal dispositivo;
  - un PDF (tipicamente lo scontrino del supermercato da cui il buono è stato acquistato), anche di più pagine. Se il PDF contiene testo, l'app lo legge direttamente; altrimenti ne riconosce le pagine via OCR.
- Un documento può contenere più buoni: l'app propone i buoni riconosciuti e l'utente li conferma, li corregge o li scarta uno per uno, prima di salvarli.
- **Residuo da ricevuta del distributore**: dal dettaglio di un buono l'utente può fotografare la ricevuta della colonnina; l'app precompila l'aggiornamento del residuo. Il formato della ricevuta dipende dalla colonnina: se riconosce il credito residuo lo usa direttamente; se riconosce solo l'importo erogato, propone il residuo attuale meno l'importo; se riconosce entrambi e non sono coerenti, lo segnala. Per la ricevuta è accettata solo la foto.
- I dati riconosciuti non vengono mai salvati senza conferma esplicita dell'utente e passano sempre per le regole esistenti (formato e unicità del PIN, valore, residuo).
- Tutto il riconoscimento avviene sul dispositivo (ML Kit Text Recognition): nessun account, nessuna rete. Le immagini e i PDF acquisiti non vengono conservati dall'app dopo il riconoscimento.
- L'acquisizione usa la fotocamera e il selettore di sistema: nessuna fotocamera integrata (CameraX) e nessun permesso `CAMERA` in questa change.

## Capabilities

### New Capabilities
- `voucher-ocr`: riconoscimento dei dati dei buoni (PIN, valore, scadenza, S/N, data d'acquisto) da foto, immagini e PDF, e dell'importo erogato dalla ricevuta del distributore; regole di estrazione, gestione di più buoni per documento, conferma obbligatoria, trattamento dei file acquisiti.

### Modified Capabilities
- `voucher-wallet`: l'inserimento di un buono e l'aggiornamento del residuo acquisiscono un punto d'ingresso da documento, in aggiunta a quello manuale; il requisito "Nessuna diffusione del PIN" si estende a immagini, PDF e testo riconosciuto.

## Impact

- Nuove dipendenze: ML Kit Text Recognition (modello latino, incluso nell'app); una libreria per estrarre il testo dai PDF testuali (da scegliere nel design, es. PdfBox-Android). Il rendering delle pagine PDF usa `PdfRenderer` di Android.
- Nuovo package `ui/scan` (o simile) e logica di parsing pura in `domain`, testabile su JVM con testi inventati.
- Navigazione: nuove route per acquisizione e revisione dei buoni riconosciuti.
- Aumento della dimensione dell'APK per il modello ML Kit.
- Test e fixture solo con buoni e scontrini inventati; nessun documento reale nel repository.
