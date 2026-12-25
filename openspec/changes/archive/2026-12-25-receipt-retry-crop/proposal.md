# Proposal

## Why

Su una ricevuta vera, stropicciata e fotografata inclinata, ML Kit riconosce l'etichetta "Residuo codice:" ma non il valore accanto: unisce in diagonale due righe e il numero sparisce dal testo riconosciuto. Il parser è corretto, manca il dato. Un modello di visione (Gemini Nano) legge la ricevuta, ma richiede un download di 4 GB o il cloud: l'utente ha scelto di restare su ML Kit sul dispositivo.

## What Changes

- **Secondo tentativo mirato**: quando la ricevuta contiene l'etichetta del residuo ma nessun importo attribuibile, l'app ritaglia dalla stessa immagine la fascia della riga dell'etichetta (dall'etichetta al bordo destro, con un margine sopra e sotto), la raddrizza con l'inclinazione della riga, la ingrandisce e ripete il riconoscimento solo su quel ritaglio. Se ne esce un importo, viene proposto come residuo letto. Tutto sul dispositivo, senza rete, nessuna libreria nuova.
- **Ritaglio nella conferma**: se il residuo non è stato letto nemmeno al secondo tentativo, la schermata di conferma mostra il ritaglio della zona dell'etichetta, così l'utente legge il numero e lo scrive senza cercarlo sulla ricevuta. Il ritaglio resta in memoria e non viene salvato.
- Vale per la foto e per l'immagine dalla galleria. I buoni non cambiano.

## Capabilities

### New Capabilities
<!-- nessuna -->

### Modified Capabilities
- `voucher-ocr`: lettura del residuo con secondo tentativo sul ritaglio dell'etichetta e ritaglio mostrato quando il residuo non è leggibile.

## Impact

- Codice: `TextRecognizer` restituisce anche le righe con posizione (oggi solo il testo); funzione pura in `domain/ocr` che trova l'etichetta del residuo senza importo e calcola il rettangolo e l'angolo del ritaglio; in `data/ocr` ritaglio, rotazione e ingrandimento della bitmap e secondo riconoscimento; `ReceiptViewModel` usa il secondo tentativo e passa il ritaglio alla UI; `ReceiptScreen` lo mostra.
- Test: funzione del ritaglio (posizione, inclinazione, bordi dell'immagine, nessuna etichetta), ViewModel con riconoscitore finto (secondo tentativo riuscito, fallito con ritaglio mostrato); esempio sintetico di ricevuta stropicciata e inclinata con dati inventati in `samples/ocr`; verifica sull'emulatore.
